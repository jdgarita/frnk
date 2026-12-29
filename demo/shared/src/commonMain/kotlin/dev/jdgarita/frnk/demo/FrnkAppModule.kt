package dev.jdgarita.frnk.demo

import dev.jdgarita.frnk.camera.cameraModule
import dev.jdgarita.frnk.database.KeyValueStore
import dev.jdgarita.frnk.demo.notes.Note
import dev.jdgarita.frnk.demo.notes.NoteStore
import dev.jdgarita.frnk.demo.ui.home.DemoHomeViewModel
import dev.jdgarita.frnk.identity.AnonymousIdentityProvider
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
import dev.jdgarita.frnk.monetization.monetizationModule
import dev.jdgarita.frnk.monetization.ui.paywallScaffoldModule
import dev.jdgarita.frnk.notifications.impl.localNotificationsModule
import dev.jdgarita.frnk.permissions.permissionsModule
import dev.jdgarita.frnk.review.impl.appReviewModule
import dev.jdgarita.frnk.ui.haptics.hapticsPreferenceModule
import dev.jdgarita.frnk.utils.AppResult
import dev.jdgarita.frnk.utils.CommonError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

/**
 * The demo's host-side fakes, installed through `frnkModules { modules(frnkAppModule) }` in
 * [bootstrapDemoKoin] — the builder supplies the scaffold VMs and the mandatory PostHog + Sentry
 * pair; this module only binds what a real host would back with a paid SDK (`revenueCatModule`,
 * `prefsModule`, `databaseModule`). Observability is deliberately NOT faked here: every host ships
 * the real providers, the demo included.
 */
val frnkAppModule =
    module {
        // Capability scaffolds: camera/permissions have no impl yet, so they stay no-op
        // everywhere (demoed as such).
        includes(cameraModule)
        includes(permissionsModule)
        // The REAL local-notifications impl on both platforms (WorkManager / UNUserNotificationCenter
        // — OS APIs only, no paid SDK), driving the Home tab's trial-reminder demo.
        includes(localNotificationsModule)
        // The REAL in-app review impl on both platforms (Play In-App Review / StoreKit), driving the
        // FrnkAppReviewPrompt entry of the Components tab. On Android it reads DatabaseContext.application
        // at Koin start, which DemoApplication sets first.
        includes(appReviewModule)
        // The real frnk monetization layer (DefaultEntitlementManager + FeatureGate) over a
        // FAKE provider — so the demo exercises the actual god-mode / Free-Pro logic
        // cross-platform without a paid SDK. A real host installs `revenueCatModule` instead
        // (iosDemoApp does; demo-android too, when a key is set).
        includes(monetizationModule)
        includes(paywallScaffoldModule)
        single<EntitlementProvider> { FakeEntitlementProvider() }
        // In-memory identity so monetizationModule's SyncAuthUseCase stays resolvable; a real host
        // installs revenueCatIdentityModule (as demo-android does with a RevenueCat key) instead.
        single<AnonymousIdentityProvider> { FakeAnonymousIdentityProvider() }
        // In-memory KeyValueStore so god mode persists for the session without the
        // multiplatform-settings impl; a real host installs prefsModule (:data-prefs-impl) instead.
        single<KeyValueStore> { FakeKeyValueStore() }
        // The Settings "Haptic feedback" switch, stored in that KeyValueStore under the host's own key;
        // FrnkApp builds the ambient LocalFrnkHaptics over it (in-memory store here, so it lasts the
        // session — a real host's prefsModule makes it survive relaunch).
        includes(hapticsPreferenceModule(key = "frnk.demo.haptics.enabled"))
        // In-memory NoteStore default so DemoKit/iOS stays free of the bundled SQLite driver.
        // demo-android overrides it with the REAL path — databaseModule (:data-db-impl) +
        // demoNotesModule (demo-owned DemoDatabase over DatabaseFactory) — and the
        // Robolectric round-trip is covered by NoteStoreRoundTripTest.
        single<NoteStore> { FakeNoteStore() }
        viewModel { DemoHomeViewModel(get(), get(), get(), get(), get(), get(), get(), get()) }
    }

/**
 * In-memory [EntitlementProvider] so the demo exercises offerings + purchase/restore without a paid SDK.
 * Purchases mirror the store's entitlement shape: the yearly plan starts its one-week free trial, the
 * monthly plan renews monthly, lifetime never expires — so the trial-reminder demo has real data.
 */
class FakeEntitlementProvider(
    private val clock: Clock = Clock.System
) : EntitlementProvider {
    private val _isPro = MutableStateFlow(false)
    override val isPro: StateFlow<Boolean> = _isPro.asStateFlow()

    private val _proDetails = MutableStateFlow(ProEntitlementDetails.None)
    override val proDetails: StateFlow<ProEntitlementDetails> = _proDetails.asStateFlow()

    override suspend fun refresh() = Unit

    override suspend fun identify(id: String): AppResult<Unit, IdentityError> = AppResult.Success(Unit)

    override suspend fun offerings(): AppResult<List<ProProduct>, MonetizationError> =
        AppResult.Success(
            listOf(
                ProProduct(
                    "monthly",
                    ProPlan.Monthly,
                    "Monthly",
                    "$4.99",
                    pricePerMonthFormatted = "$4.99",
                    price = ProPrice(amountMicros = 4_990_000, currencyCode = "USD")
                ),
                ProProduct(
                    "yearly",
                    ProPlan.Yearly,
                    "Yearly",
                    "$39.99",
                    pricePerMonthFormatted = "$3.33",
                    hasFreeTrial = true,
                    badge = "Save 33%",
                    price = ProPrice(amountMicros = 39_990_000, currencyCode = "USD"),
                    freeTrialPeriod = ProPeriod(1, ProPeriodUnit.Week)
                ),
                ProProduct(
                    "lifetime",
                    ProPlan.Lifetime,
                    "Lifetime",
                    "$99.99",
                    price = ProPrice(amountMicros = 99_990_000, currencyCode = "USD")
                )
            )
        )

    override suspend fun purchase(productId: String): AppResult<Boolean, MonetizationError> {
        val now = clock.now()
        // Details first, then Pro — the order EntitlementProvider.proDetails asks for.
        _proDetails.value =
            when (productId) {
                "yearly" -> ProEntitlementDetails(isTrial = true, expiresAt = now + 7.days, willRenew = true)
                "monthly" -> ProEntitlementDetails(isTrial = false, expiresAt = now + 30.days, willRenew = true)
                else -> ProEntitlementDetails.None
            }
        _isPro.value = true
        return AppResult.Success(true)
    }

    override suspend fun restore(): AppResult<Boolean, MonetizationError> = AppResult.Success(_isPro.value)

    override suspend fun syncPurchases(): AppResult<Boolean, MonetizationError> = AppResult.Success(_isPro.value)

    // The fake has no store-managed subscription, so there's nothing to open (real RC returns the
    // App Store / Play Store management URL after a real purchase).
    override suspend fun managementUrl(): AppResult<String?, MonetizationError> = AppResult.Success(null)

    override suspend fun fetchMetadata(): AppResult<ProMetadata, MonetizationError> = AppResult.Success(ProMetadata.DUMMY)

    override suspend fun redeemWebPurchase(url: String): AppResult<Boolean, WebPurchaseRedemptionError> =
        AppResult.Failure(WebPurchaseRedemptionError.NotARedemptionLink)
}

/** In-memory [AnonymousIdentityProvider] so the demo exercises the auth-sync path with no identity backend. */
class FakeAnonymousIdentityProvider : AnonymousIdentityProvider {
    private val _uid = MutableStateFlow<String?>(null)
    override val uid: StateFlow<String?> = _uid.asStateFlow()

    override suspend fun ensureSignedIn(): AppResult<String, CommonError> {
        _uid.value = DEMO_UID
        return AppResult.Success(DEMO_UID)
    }

    companion object {
        private const val DEMO_UID = "demo-anonymous-uid"
    }
}

/** In-memory [KeyValueStore] for the demo (god-mode persistence) — keeps DemoKit free of the settings impl. */
class FakeKeyValueStore : KeyValueStore {
    private val strings = mutableMapOf<String, String>()
    private val booleans = mutableMapOf<String, Boolean>()

    override fun putString(
        key: String,
        value: String
    ) {
        strings[key] = value
    }

    override fun getString(
        key: String,
        default: String?
    ): String? = strings[key] ?: default

    override fun putBoolean(
        key: String,
        value: Boolean
    ) {
        booleans[key] = value
    }

    override fun getBoolean(
        key: String,
        default: Boolean
    ): Boolean = booleans[key] ?: default

    override fun remove(key: String) {
        strings.remove(key)
        booleans.remove(key)
    }
}

/**
 * In-memory [NoteStore] for the demo — same role as [FakeEntitlementProvider]: it lets the demo
 * exercise the persistence api surface without the bundled SQLite driver, keeping DemoKit
 * cinterop-free. The real relational path is `demoNotesModule`'s `RoomNoteStore`
 * (`dev.jdgarita.frnk.demo.notes`), which demo-android installs over this.
 */
class FakeNoteStore : NoteStore {
    private val notes = mutableListOf<Note>()
    private var nextId = 1L

    override suspend fun add(content: String): AppResult<Note, CommonError> {
        val note = Note(id = nextId++, content = content, createdAt = Clock.System.now())
        notes.add(0, note)
        return AppResult.Success(note)
    }

    override suspend fun all(): AppResult<List<Note>, CommonError> = AppResult.Success(notes.toList())

    override suspend fun clear(): AppResult<Unit, CommonError> {
        notes.clear()
        return AppResult.Success(Unit)
    }
}