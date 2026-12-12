package dev.jdgarita.frnk.monetization.revenuecat

import com.revenuecat.purchases.kmp.Purchases
import com.revenuecat.purchases.kmp.PurchasesDelegate
import com.revenuecat.purchases.kmp.ktx.SuccessfulLogin
import com.revenuecat.purchases.kmp.models.CustomerInfo
import com.revenuecat.purchases.kmp.models.DiscountPaymentMode
import com.revenuecat.purchases.kmp.models.EntitlementInfo
import com.revenuecat.purchases.kmp.models.IntroEligibilityStatus
import com.revenuecat.purchases.kmp.models.OfferPaymentMode
import com.revenuecat.purchases.kmp.models.Offering
import com.revenuecat.purchases.kmp.models.Package
import com.revenuecat.purchases.kmp.models.PackageType
import com.revenuecat.purchases.kmp.models.Period
import com.revenuecat.purchases.kmp.models.PeriodType
import com.revenuecat.purchases.kmp.models.PeriodUnit
import com.revenuecat.purchases.kmp.models.PricingPhase
import com.revenuecat.purchases.kmp.models.PurchasesError
import com.revenuecat.purchases.kmp.models.PurchasesErrorCode
import com.revenuecat.purchases.kmp.models.PurchasesException
import com.revenuecat.purchases.kmp.models.PurchasesTransactionException
import com.revenuecat.purchases.kmp.models.RedeemWebPurchaseListener
import com.revenuecat.purchases.kmp.models.StoreProduct
import com.revenuecat.purchases.kmp.models.StoreTransaction
import com.revenuecat.purchases.kmp.result.awaitCustomerInfoResult
import com.revenuecat.purchases.kmp.result.awaitLogInResult
import com.revenuecat.purchases.kmp.result.awaitOfferingsResult
import com.revenuecat.purchases.kmp.result.awaitPurchaseResult
import com.revenuecat.purchases.kmp.result.awaitRestoreResult
import com.revenuecat.purchases.kmp.result.awaitSyncPurchasesResult
import dev.jdgarita.frnk.identity.IdentityError
import dev.jdgarita.frnk.monetization.EntitlementProvider
import dev.jdgarita.frnk.monetization.MonetizationError
import dev.jdgarita.frnk.monetization.ProEntitlementDetails
import dev.jdgarita.frnk.monetization.ProMetadata
import dev.jdgarita.frnk.monetization.ProPeriod
import dev.jdgarita.frnk.monetization.ProPeriodUnit
import dev.jdgarita.frnk.monetization.ProPlan
import dev.jdgarita.frnk.monetization.ProPrice
import dev.jdgarita.frnk.monetization.ProProduct
import dev.jdgarita.frnk.monetization.WebPurchaseRedemptionError
import dev.jdgarita.frnk.utils.AppResult
import dev.jdgarita.frnk.utils.PrintLogger
import dev.jdgarita.frnk.utils.platformLanguageTag
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * [EntitlementProvider] backed by the RevenueCat KMP SDK.
 *
 * The toolkit never calls `Purchases.configure(...)` — the host does (platform context + public SDK key +
 * native iOS pod) before the gate is used. Every SDK access is `runCatching`/`Result`-guarded, so an
 * unconfigured `Purchases.sharedInstance` degrades to a safe failure/no-op instead of throwing.
 */
internal class RevenueCatEntitlementProvider(
    private val config: RevenueCatConfig,
    private val verificationReporter: EntitlementVerificationReporter
) : EntitlementProvider {
    private val _isPro = MutableStateFlow(false)
    override val isPro: StateFlow<Boolean> = _isPro.asStateFlow()

    private val _proDetails = MutableStateFlow(ProEntitlementDetails.None)
    override val proDetails: StateFlow<ProEntitlementDetails> = _proDetails.asStateFlow()

    private companion object {
        const val TAG = "EntitlementProvider"
        val ELIGIBILITY_TIMEOUT = 3.seconds
    }

    override suspend fun identify(id: String): AppResult<Unit, IdentityError> {
        installListenerOnce()
        // An unconfigured SDK throws on the appUserID read — that's the documented
        // graceful-degradation mode (missing/placeholder key), so identify succeeds as a no-op
        // rather than blocking dev builds that never configured Purchases.
        val activeUserId =
            runCatching { Purchases.sharedInstance.appUserID }.getOrNull()
                ?: return AppResult.Success(Unit)
        // Skip the network logIn when already identified as [userId].
        if (activeUserId == id) return AppResult.Success(Unit)
        val result =
            sdkCall { Purchases.sharedInstance.awaitLogInResult(id) }
                ?: return AppResult.Failure(IdentityError.Error)
        return result.fold(
            onSuccess = { successfulLogin ->
                // todo: add analytics
                printIdentityResult(successfulLogin)
                updateFrom(customerInfo = successfulLogin.customerInfo)
                AppResult.Success(Unit)
            },
            onFailure = {
                // todo: add analytics
                PrintLogger.w(TAG, "identify skipped: ${it.message}")
                AppResult.Failure(IdentityError.Error)
            }
        )
    }

    private var listenerInstalled = false

    /** Last fetched packages, keyed by identifier — so [purchase] can resolve the `Package` to buy. */
    private var packagesById: Map<String, Package> = emptyMap()

    private fun printIdentityResult(successfulLogin: SuccessfulLogin) {
        val message =
            when {
                successfulLogin.created -> "New user has been identified"
                else -> "Existing user has been identified"
            }
        PrintLogger.w(TAG, message)
    }

    override suspend fun refresh() {
        installListenerOnce()
        sdkCall { Purchases.sharedInstance.awaitCustomerInfoResult() }
            ?.onSuccess(::updateFrom)
    }

    override suspend fun offerings(): AppResult<List<ProProduct>, MonetizationError> {
        installListenerOnce()
        val result =
            sdkCall { Purchases.sharedInstance.awaitOfferingsResult() }
                ?: return AppResult.Failure(MonetizationError.StoreUnavailable)
        return result.fold(
            onSuccess = { offerings ->
                val packages = offerings.current?.availablePackages.orEmpty()
                packagesById = packages.associateBy { it.identifier }
                AppResult.Success(mapProducts(packages, config.savingsBadgeTemplate(), introEligibility(packages)))
            },
            onFailure = { AppResult.Failure(MonetizationError.NoOfferings) }
        )
    }

    /**
     * iOS: whether this customer can still redeem each product's introductory offer. StoreKit lists the
     * offer whether or not they already used it, so without this a lapsed subscriber would read "7 days
     * free" and be charged at once. Only products that carry an `introductoryDiscount` and no subscription
     * options (the iOS shape) are checked — Android's `defaultOption` is eligible by construction. A check
     * that fails or takes longer than [ELIGIBILITY_TIMEOUT] leaves the map empty: no trial is promised.
     */
    private suspend fun introEligibility(packages: List<Package>): Map<String, IntroEligibilityStatus> {
        val products = packages.map { it.storeProduct }.filter { it.defaultOption == null && it.introductoryDiscount != null }
        if (products.isEmpty()) return emptyMap()
        return withTimeoutOrNull(ELIGIBILITY_TIMEOUT) {
            sdkCall {
                suspendCancellableCoroutine { continuation ->
                    Purchases.sharedInstance.checkTrialOrIntroPriceEligibility(products) { byProduct ->
                        if (continuation.isActive) continuation.resume(byProduct.mapKeys { (product, _) -> product.id })
                    }
                }
            }
        }.orEmpty()
    }

    override suspend fun purchase(productId: String): AppResult<Boolean, MonetizationError> {
        installListenerOnce()
        val pkg =
            packagesById[productId]
                ?: run {
                    // Cache cold (purchase before offerings) — populate then retry the lookup.
                    offerings()
                    packagesById[productId]
                }
                ?: return AppResult.Failure(MonetizationError.NoOfferings)

        val result =
            sdkCall { Purchases.sharedInstance.awaitPurchaseResult(pkg) }
                ?: return AppResult.Failure(MonetizationError.StoreUnavailable)
        return result.fold(
            onSuccess = { success ->
                updateFrom(success.customerInfo)
                AppResult.Success(_isPro.value)
            },
            onFailure = { AppResult.Failure(it.toMonetizationError()) }
        )
    }

    override suspend fun restore(): AppResult<Boolean, MonetizationError> {
        installListenerOnce()
        val result =
            sdkCall { Purchases.sharedInstance.awaitRestoreResult() }
                ?: return AppResult.Failure(MonetizationError.StoreUnavailable)
        return result.fold(
            onSuccess = { info ->
                updateFrom(info)
                // Computed from the restore's own CustomerInfo — `_isPro.value` would conflate a
                // pre-existing Pro state (e.g. god-mode-free Pro before a no-op restore) with a
                // successful restore, telling an already-Pro user "restored" when nothing happened.
                AppResult.Success(isProFor(info.entitlements.active.keys, config.proEntitlementId))
            },
            onFailure = { AppResult.Failure(it.toMonetizationError()) }
        )
    }

    override suspend fun syncPurchases(): AppResult<Boolean, MonetizationError> {
        installListenerOnce()
        val result =
            sdkCall { Purchases.sharedInstance.awaitSyncPurchasesResult() }
                ?: return AppResult.Failure(MonetizationError.StoreUnavailable)
        return result.fold(
            onSuccess = { info ->
                updateFrom(info)
                AppResult.Success(isProFor(info.entitlements.active.keys, config.proEntitlementId))
            },
            onFailure = { AppResult.Failure(it.toMonetizationError()) }
        )
    }

    override suspend fun managementUrl(): AppResult<String?, MonetizationError> {
        installListenerOnce()
        val result =
            sdkCall { Purchases.sharedInstance.awaitCustomerInfoResult() }
                ?: return AppResult.Failure(MonetizationError.StoreUnavailable)
        return result.fold(
            onSuccess = { AppResult.Success(managementUrlFrom(it)) },
            onFailure = { AppResult.Failure(MonetizationError.Unknown) }
        )
    }

    /** Checks the verification too, but publishes nothing: looking up the URL never changes the Pro state. */
    internal fun managementUrlFrom(customerInfo: CustomerInfo): String? {
        reportVerification(customerInfo)
        return customerInfo.managementUrlString
    }

    override suspend fun fetchMetadata(): AppResult<ProMetadata, MonetizationError> {
        installListenerOnce()
        val result =
            sdkCall { Purchases.sharedInstance.awaitOfferingsResult() }
                ?: return AppResult.Failure(MonetizationError.StoreUnavailable)
        return result.fold(
            onSuccess = { offerings ->
                offerings.current
                    ?.let { AppResult.Success(extractPaywallMetadata(it)) }
                    ?: AppResult.Failure(MonetizationError.NoOfferings)
            },
            onFailure = { AppResult.Failure(MonetizationError.Unknown) }
        )
    }

    override suspend fun redeemWebPurchase(url: String): AppResult<Boolean, WebPurchaseRedemptionError> {
        installListenerOnce()
        // The parse is a static on the SDK (no `sharedInstance`), so a null here means "not a
        // redemption link", not "unconfigured" — that surfaces from the redeem call below.
        val redemption =
            sdkCall { Purchases.parseAsWebPurchaseRedemption(url) }
                ?: return AppResult.Failure(WebPurchaseRedemptionError.NotARedemptionLink)
        val result =
            sdkCall {
                suspendCancellableCoroutine<RedeemWebPurchaseListener.Result> { continuation ->
                    Purchases.sharedInstance.redeemWebPurchase(redemption) { result ->
                        // The SDK request outlives a cancelled caller: RevenueCat may have already
                        // attached the purchase to this user by the time the callback lands. Apply
                        // the state here, not in the awaiting coroutine, so a redemption that
                        // succeeded remotely never leaves `isPro` stale until some later refresh —
                        // only the answer to the caller is conditional on it still listening.
                        if (result is RedeemWebPurchaseListener.Result.Success) updateFrom(result.customerInfo)
                        if (continuation.isActive) continuation.resume(result)
                    }
                }
            } ?: return AppResult.Failure(WebPurchaseRedemptionError.StoreUnavailable)
        return when (result) {
            is RedeemWebPurchaseListener.Result.Success ->
                AppResult.Success(isProFor(result.customerInfo.entitlements.active.keys, config.proEntitlementId))

            else -> AppResult.Failure(requireNotNull(webPurchaseRedemptionErrorFor(result)))
        }
    }

    /**
     * The single path every CustomerInfo that updates the Pro state (refresh, purchase, restore, sync,
     * login, web redemption, delegate push) flows through. Details are published before Pro turns on
     * and after it turns off, so `DefaultEntitlementManager`'s combine never pairs Pro with stale
     * details. A failed entitlement verification is reported last and changes neither.
     */
    internal fun updateFrom(customerInfo: CustomerInfo) {
        val active = customerInfo.entitlements.active
        val pro = isProFor(active.keys, config.proEntitlementId)
        val details = proEntitlementDetailsFor(active, config.proEntitlementId)
        if (pro) {
            _proDetails.value = details
            _isPro.value = true
        } else {
            _isPro.value = false
            _proDetails.value = details
        }
        reportVerification(customerInfo)
    }

    private fun reportVerification(customerInfo: CustomerInfo) {
        verificationReporter.onVerification(
            result = customerInfo.entitlements.verification,
            proEntitlementId = config.proEntitlementId,
            isPro = isProFor(customerInfo.entitlements.active.keys, config.proEntitlementId)
        )
    }

    private suspend fun extractPaywallMetadata(offering: Offering): ProMetadata =
        resolvePaywallMetadata(
            metadata = offering.metadata,
            languageTag = platformLanguageTag(),
            // Offline / unconfigured-dashboard copy is the HOST's (RevenueCatConfig.paywallFallback) —
            // app copy must never live in the toolkit.
            fallback = config.paywallFallback()
        )

    /** Install the delegate once, lazily — see [RevenueCatConfig]. Doesn't clobber a host delegate. */
    private fun installListenerOnce() {
        if (listenerInstalled) return
        runCatching {
            val purchases = Purchases.sharedInstance
            if (purchases.delegate == null) {
                purchases.delegate = EntitlementDelegate(::updateFrom)
            }
            listenerInstalled = true
        }
    }
}

/** Minimal [PurchasesDelegate] that forwards customer-info updates; ignores App Store promo purchases. */
private class EntitlementDelegate(
    private val onUpdate: (CustomerInfo) -> Unit
) : PurchasesDelegate {
    override fun onCustomerInfoUpdated(customerInfo: CustomerInfo) = onUpdate(customerInfo)

    override fun onPurchasePromoProduct(
        product: StoreProduct,
        startPurchase: (
            onError: (error: PurchasesError, userCancelled: Boolean) -> Unit,
            onSuccess: (storeTransaction: StoreTransaction, customerInfo: CustomerInfo) -> Unit
        ) -> Unit
    ) = Unit
}

private fun mapProducts(
    packages: List<Package>,
    savingsBadgeTemplate: String,
    introEligibility: Map<String, IntroEligibilityStatus>
): List<ProProduct> {
    // Per-month price of the annual plan vs the monthly plan → savings badge.
    val monthlyMicros =
        packages
            .firstOrNull { it.packageType == PackageType.MONTHLY }
            ?.storeProduct
            ?.price
            ?.amountMicros
    return packages.map { pkg ->
        val product = pkg.storeProduct
        val plan = pkg.packageType.toProPlan()
        val perMonthMicros = product.pricePerMonth?.amountMicros
        // Android reports trials on the subscription option the SDK buys (`defaultOption`, never an
        // `introductoryDiscount`); iOS on the introductory discount (no subscription options).
        val intro = product.introductoryDiscount
        val trial =
            trialInfoOf(
                optionTrial = product.defaultOption?.let { freeTrialOf(it.pricingPhases) },
                hasIntroDiscount = intro != null,
                introTrial = intro?.let { freeTrialOf(it.paymentMode, it.subscriptionPeriod, it.numberOfPeriods) },
                introEligibility = introEligibility[product.id]
            )
        ProProduct(
            id = pkg.identifier,
            plan = plan,
            title = product.title,
            priceFormatted = product.price.formatted,
            pricePerMonthFormatted = product.pricePerMonth?.formatted,
            hasFreeTrial = trial.hasFreeTrial,
            badge = savingsBadge(plan, monthlyMicros, perMonthMicros, savingsBadgeTemplate),
            price = ProPrice(amountMicros = product.price.amountMicros, currencyCode = product.price.currencyCode),
            freeTrialPeriod = trial.freeTrialPeriod
        )
    }
}

/** What [ProProduct.hasFreeTrial] / [ProProduct.freeTrialPeriod] report for one product. */
internal data class TrialInfo(
    val hasFreeTrial: Boolean,
    val freeTrialPeriod: ProPeriod?
)

/**
 * Pure trial decision. A Play option's free phase ([optionTrial], Android) is reported as is — Play only
 * offers what the user is eligible for. An iOS introductory offer counts only when RevenueCat says the
 * customer is [IntroEligibilityStatus.ELIGIBLE]: `UNKNOWN` / a failed check ([introEligibility] `null`) shows
 * the regular price, as RevenueCat recommends, so the paywall never promises a trial it won't give.
 * `hasFreeTrial` stays true for an eligible *paid* iOS intro offer (with no [introTrial] length), as before.
 */
internal fun trialInfoOf(
    optionTrial: ProPeriod?,
    hasIntroDiscount: Boolean,
    introTrial: ProPeriod?,
    introEligibility: IntroEligibilityStatus?
): TrialInfo =
    when {
        optionTrial != null -> TrialInfo(hasFreeTrial = true, freeTrialPeriod = optionTrial)
        hasIntroDiscount && introEligibility == IntroEligibilityStatus.ELIGIBLE ->
            TrialInfo(
                hasFreeTrial = true,
                freeTrialPeriod = introTrial
            )
        else -> TrialInfo(hasFreeTrial = false, freeTrialPeriod = null)
    }

/**
 * Pure free-trial length from a Play subscription option's pricing phases (Android): the first
 * phase before the full-price one that is free — flagged `FREE_TRIAL`, or priced at zero — lasting
 * its billing period times its cycle count. `null` when the option has no free phase.
 */
internal fun freeTrialOf(phases: List<PricingPhase>): ProPeriod? {
    val free =
        phases.dropLast(1).firstOrNull {
            it.offerPaymentMode == OfferPaymentMode.FREE_TRIAL || it.price.amountMicros == 0L
        } ?: return null
    return free.billingPeriod.toProPeriod(times = (free.billingCycleCount ?: 1).toLong())
}

/**
 * Pure free-trial length from a StoreKit introductory discount (iOS): only a `FREE_TRIAL` payment
 * mode is a trial (pay-as-you-go / pay-up-front offers are paid); it lasts its period times
 * [numberOfPeriods].
 */
internal fun freeTrialOf(
    paymentMode: DiscountPaymentMode,
    period: Period,
    numberOfPeriods: Long
): ProPeriod? = if (paymentMode == DiscountPaymentMode.FREE_TRIAL) period.toProPeriod(times = numberOfPeriods) else null

/** `null` for an unknown unit or an empty / overflowing length — the copy then just omits the length. */
private fun Period.toProPeriod(times: Long): ProPeriod? {
    val proUnit =
        when (unit) {
            PeriodUnit.DAY -> ProPeriodUnit.Day
            PeriodUnit.WEEK -> ProPeriodUnit.Week
            PeriodUnit.MONTH -> ProPeriodUnit.Month
            PeriodUnit.YEAR -> ProPeriodUnit.Year
            PeriodUnit.UNKNOWN -> return null
        }
    val total = value.toLong() * times.coerceAtLeast(1L)
    return if (total in 1..Int.MAX_VALUE) ProPeriod(total.toInt(), proUnit) else null
}

private fun savingsBadge(
    plan: ProPlan,
    monthlyMicros: Long?,
    perMonthMicros: Long?,
    template: String
): String? {
    if (plan != ProPlan.Yearly || monthlyMicros == null || perMonthMicros == null || monthlyMicros <= 0L) return null
    val savings = ((1.0 - perMonthMicros.toDouble() / monthlyMicros.toDouble()) * 100).toInt()
    return if (savings in 1..99) template.replace("%1\$d", savings.toString()) else null
}

private fun PackageType.toProPlan(): ProPlan =
    when (this) {
        PackageType.WEEKLY -> ProPlan.Weekly
        PackageType.MONTHLY -> ProPlan.Monthly
        PackageType.ANNUAL -> ProPlan.Yearly
        PackageType.LIFETIME -> ProPlan.Lifetime
        else -> ProPlan.Other
    }

/**
 * Runs an SDK access, converting any throw (typically an unconfigured `Purchases.sharedInstance` —
 * the documented graceful-degradation mode) into `null` — except [CancellationException], which must
 * propagate so a cancelled caller isn't handed a bogus `StoreUnavailable`. This replaces the old
 * `runCatching { ... }.getOrNull()` wrappers, which swallowed cancellation.
 */
private inline fun <T> sdkCall(block: () -> T): T? =
    try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Throwable) {
        null
    }

internal fun Throwable.toMonetizationError(): MonetizationError =
    when (this) {
        is PurchasesTransactionException -> monetizationErrorFor(code, userCancelled)
        is PurchasesException -> monetizationErrorFor(code, userCancelled = false)
        else -> MonetizationError.Unknown
    }

/**
 * Pure, statics-free error-code → [MonetizationError] mapping, split out (like [isProFor]) so it is
 * unit-testable without `Purchases.sharedInstance`. `ProductAlreadyPurchasedError` (Play: the user
 * already owns the subscription under this store account) and `ReceiptAlreadyInUseError` (the
 * receipt belongs to another app user) both mean "the store says you own this" — surfaced as
 * [MonetizationError.AlreadyOwned] so callers can fall through to a restore instead of dead-ending.
 */
internal fun monetizationErrorFor(
    code: PurchasesErrorCode,
    userCancelled: Boolean
): MonetizationError =
    when {
        userCancelled || code == PurchasesErrorCode.PurchaseCancelledError -> MonetizationError.UserCancelled
        code == PurchasesErrorCode.ProductAlreadyPurchasedError -> MonetizationError.AlreadyOwned
        code == PurchasesErrorCode.ReceiptAlreadyInUseError -> MonetizationError.AlreadyOwned
        code == PurchasesErrorCode.NetworkError -> MonetizationError.NetworkUnavailable
        else -> MonetizationError.Unknown
    }

/**
 * Pure, statics-free redemption-result → [WebPurchaseRedemptionError] mapping, split out (like
 * [monetizationErrorFor]) so it is unit-testable without `Purchases.sharedInstance`. `null` for a
 * successful redemption, which carries a `CustomerInfo` rather than an error.
 */
internal fun webPurchaseRedemptionErrorFor(result: RedeemWebPurchaseListener.Result): WebPurchaseRedemptionError? =
    when (result) {
        is RedeemWebPurchaseListener.Result.Success -> null
        RedeemWebPurchaseListener.Result.InvalidToken -> WebPurchaseRedemptionError.InvalidToken
        is RedeemWebPurchaseListener.Result.Expired -> WebPurchaseRedemptionError.Expired(result.obfuscatedEmail)
        RedeemWebPurchaseListener.Result.PurchaseBelongsToOtherUser -> WebPurchaseRedemptionError.BelongsToOtherUser
        is RedeemWebPurchaseListener.Result.Error ->
            when (result.error.code) {
                PurchasesErrorCode.NetworkError -> WebPurchaseRedemptionError.NetworkUnavailable
                else -> WebPurchaseRedemptionError.Unknown
            }
    }

/**
 * Pure trial / expiry / renewal mapping for the active [proEntitlementId] entitlement:
 * `periodType == TRIAL`, `expirationDate` (`null` for lifetime) and `willRenew`. No active Pro
 * entitlement maps to [ProEntitlementDetails.None]. Reads the millis field so no
 * `@ExperimentalTime` opt-in leaks from the SDK's `Instant` accessors.
 */
internal fun proEntitlementDetailsFor(
    activeEntitlements: Map<String, EntitlementInfo>,
    proEntitlementId: String
): ProEntitlementDetails {
    val entitlement = activeEntitlements[proEntitlementId] ?: return ProEntitlementDetails.None
    return ProEntitlementDetails(
        isTrial = entitlement.periodType == PeriodType.TRIAL,
        expiresAt = entitlement.expirationDateMillis?.let(Instant::fromEpochMilliseconds),
        willRenew = entitlement.willRenew
    )
}

/**
 * Pure, SDK-free Free-vs-Pro decision, split out so it is unit-testable without the static
 * `Purchases.sharedInstance`. A user is Pro when [proEntitlementId] is among their active entitlements.
 */
internal fun isProFor(
    activeEntitlementIds: Set<String>,
    proEntitlementId: String
): Boolean = proEntitlementId in activeEntitlementIds