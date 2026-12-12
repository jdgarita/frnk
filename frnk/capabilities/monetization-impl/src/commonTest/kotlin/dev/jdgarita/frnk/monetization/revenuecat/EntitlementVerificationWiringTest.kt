package dev.jdgarita.frnk.monetization.revenuecat

import com.revenuecat.purchases.kmp.models.CustomerInfo
import com.revenuecat.purchases.kmp.models.EntitlementInfo
import com.revenuecat.purchases.kmp.models.EntitlementInfos
import com.revenuecat.purchases.kmp.models.OwnershipType
import com.revenuecat.purchases.kmp.models.PeriodType
import com.revenuecat.purchases.kmp.models.Store
import com.revenuecat.purchases.kmp.models.VerificationResult
import dev.jdgarita.frnk.backend.CrashReporter
import dev.jdgarita.frnk.identity.IdentityError
import dev.jdgarita.frnk.monetization.EntitlementProvider
import dev.jdgarita.frnk.monetization.ProEntitlementDetails
import dev.jdgarita.frnk.utils.AppResult
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

/**
 * The verification report is wired into [RevenueCatEntitlementProvider.updateFrom] through the Koin graph,
 * and it never changes the Free/Pro state: that state is published first, and a report (or a failing
 * reporter) does not alter it.
 */
class EntitlementVerificationWiringTest {
    @Test
    fun failed_with_active_pro_reports_once_through_koin_and_leaves_pro_state_as_verified() {
        val verified =
            withProvider(crashReporter = null, config = null) { provider ->
                provider.updateFrom(customerInfo(mapOf("pro" to proEntitlement()), VerificationResult.VERIFIED))
                provider.proDetails.value
            }
        assertNotEquals(ProEntitlementDetails.None, verified)

        val reporter = WiringCrashReporter()
        withProvider(crashReporter = reporter, config = null) { provider ->
            provider.updateFrom(customerInfo(mapOf("pro" to proEntitlement()), VerificationResult.FAILED))

            val report = reporter.reports.single()
            assertIs<EntitlementVerificationFailedException>(report.throwable)
            assertEquals(
                mapOf("verification_result" to "FAILED", "entitlement_id" to "pro", "is_pro" to "true"),
                report.extras
            )
            assertTrue(provider.isPro.value)
            assertEquals(verified, provider.proDetails.value)
        }
    }

    @Test
    fun failed_without_active_pro_reports_with_is_pro_false_and_publishes_not_pro() {
        val reporter = WiringCrashReporter()
        withProvider(crashReporter = reporter, config = null) { provider ->
            provider.updateFrom(
                customerInfo(mapOf("ads_free" to proEntitlement(identifier = "ads_free")), VerificationResult.FAILED)
            )

            val report = reporter.reports.single()
            assertEquals(
                mapOf("verification_result" to "FAILED", "entitlement_id" to "pro", "is_pro" to "false"),
                report.extras
            )
            assertFalse(provider.isPro.value)
            assertEquals(ProEntitlementDetails.None, provider.proDetails.value)
        }
    }

    @Test
    fun failed_with_inactive_pro_reports_with_is_pro_false_and_publishes_not_pro() {
        val reporter = WiringCrashReporter()
        withProvider(crashReporter = reporter, config = null) { provider ->
            provider.updateFrom(
                customerInfo(mapOf("pro" to proEntitlement(isActive = false)), VerificationResult.FAILED)
            )

            val report = reporter.reports.single()
            assertEquals(
                mapOf("verification_result" to "FAILED", "entitlement_id" to "pro", "is_pro" to "false"),
                report.extras
            )
            assertFalse(provider.isPro.value)
            assertEquals(ProEntitlementDetails.None, provider.proDetails.value)
        }
    }

    @Test
    fun state_is_already_published_when_the_report_is_sent() {
        val reporter = WiringCrashReporter()
        withProvider(crashReporter = reporter, config = null) { provider ->
            var proWhenReported: Boolean? = null
            var detailsWhenReported: ProEntitlementDetails? = null
            reporter.onReport = {
                proWhenReported = provider.isPro.value
                detailsWhenReported = provider.proDetails.value
            }

            provider.updateFrom(customerInfo(mapOf("pro" to proEntitlement()), VerificationResult.FAILED))

            assertEquals(1, reporter.reports.size)
            assertEquals(true, proWhenReported, "isPro must already be the new value inside the report")
            assertEquals(
                ProEntitlementDetails(
                    isTrial = true,
                    expiresAt = Instant.fromEpochMilliseconds(EXPIRY),
                    willRenew = true
                ),
                detailsWhenReported,
                "proDetails must already be the new value inside the report"
            )
        }
    }

    @Test
    fun throwing_crash_reporter_does_not_break_the_state_update() {
        val reporter = WiringCrashReporter(throwOnReport = true)
        withProvider(crashReporter = reporter, config = null) { provider ->
            provider.updateFrom(customerInfo(mapOf("pro" to proEntitlement()), VerificationResult.FAILED))

            assertTrue(provider.isPro.value)
            assertEquals(
                ProEntitlementDetails(
                    isTrial = true,
                    expiresAt = Instant.fromEpochMilliseconds(EXPIRY),
                    willRenew = true
                ),
                provider.proDetails.value
            )
        }
    }

    @Test
    fun verified_sends_no_report_and_publishes_the_normal_state() {
        val reporter = WiringCrashReporter()
        withProvider(crashReporter = reporter, config = null) { provider ->
            provider.updateFrom(customerInfo(mapOf("pro" to proEntitlement()), VerificationResult.VERIFIED))

            assertTrue(reporter.reports.isEmpty())
            assertTrue(provider.isPro.value)
        }

        val notProReporter = WiringCrashReporter()
        withProvider(crashReporter = notProReporter, config = null) { provider ->
            provider.updateFrom(customerInfo(emptyMap(), VerificationResult.VERIFIED))

            assertTrue(notProReporter.reports.isEmpty())
            assertFalse(provider.isPro.value)
            assertEquals(ProEntitlementDetails.None, provider.proDetails.value)
        }
    }

    @Test
    fun second_failed_update_changes_state_but_sends_no_second_report() {
        val reporter = WiringCrashReporter()
        withProvider(crashReporter = reporter, config = null) { provider ->
            provider.updateFrom(customerInfo(mapOf("pro" to proEntitlement()), VerificationResult.FAILED))
            assertTrue(provider.isPro.value)

            provider.updateFrom(customerInfo(emptyMap(), VerificationResult.FAILED))

            assertEquals(1, reporter.reports.size)
            assertEquals("true", reporter.reports.single().extras["is_pro"])
            assertFalse(provider.isPro.value)
            assertEquals(ProEntitlementDetails.None, provider.proDetails.value)
        }
    }

    @Test
    fun management_url_lookup_reports_failed_once_and_does_not_change_pro_state() {
        val reporter = WiringCrashReporter()
        withProvider(crashReporter = reporter, config = null) { provider ->
            val failed =
                customerInfo(mapOf("pro" to proEntitlement()), VerificationResult.FAILED, managementUrl = MANAGEMENT_URL)

            assertEquals(MANAGEMENT_URL, provider.managementUrlFrom(failed))
            assertEquals(MANAGEMENT_URL, provider.managementUrlFrom(failed))

            assertEquals(
                mapOf("verification_result" to "FAILED", "entitlement_id" to "pro", "is_pro" to "true"),
                reporter.reports.single().extras
            )
            assertFalse(provider.isPro.value)
            assertEquals(ProEntitlementDetails.None, provider.proDetails.value)
        }
    }

    @Test
    fun custom_pro_entitlement_id_is_used_for_pro_state_and_the_report_extras() {
        val reporter = WiringCrashReporter()
        withProvider(crashReporter = reporter, config = RevenueCatConfig(proEntitlementId = "premium")) { provider ->
            provider.updateFrom(
                customerInfo(mapOf("premium" to proEntitlement(identifier = "premium")), VerificationResult.FAILED)
            )

            assertEquals(
                mapOf("verification_result" to "FAILED", "entitlement_id" to "premium", "is_pro" to "true"),
                reporter.reports.single().extras
            )
            assertTrue(provider.isPro.value)
        }
    }

    /**
     * Builds the provider from [revenueCatModule] the way the host does. [crashReporter] is bound only when
     * given, and [config] overrides the default [RevenueCatConfig] when given.
     */
    private fun <T> withProvider(
        crashReporter: CrashReporter?,
        config: RevenueCatConfig?,
        block: (RevenueCatEntitlementProvider) -> T
    ): T {
        val app =
            koinApplication {
                allowOverride(true)
                modules(
                    revenueCatModule,
                    module {
                        if (crashReporter != null) single<CrashReporter> { crashReporter }
                        if (config != null) single { config }
                    }
                )
            }
        try {
            val provider = app.koin.get<EntitlementProvider>() as RevenueCatEntitlementProvider
            return block(provider)
        } finally {
            app.close()
        }
    }

    private fun customerInfo(
        entitlements: Map<String, EntitlementInfo>,
        verification: VerificationResult,
        managementUrl: String? = null
    ) = CustomerInfo(
        activeSubscriptions = emptySet(),
        allExpirationDateMillis = emptyMap(),
        allPurchaseDateMillis = emptyMap(),
        allPurchasedProductIdentifiers = emptySet(),
        entitlements = EntitlementInfos(all = entitlements, verification = verification),
        firstSeenMillis = 0L,
        latestExpirationDateMillis = null,
        managementUrlString = managementUrl,
        subscriptionsByProductIdentifier = emptyMap(),
        nonSubscriptionTransactions = emptyList(),
        originalAppUserId = "test-user",
        originalApplicationVersion = null,
        originalPurchaseDateMillis = null,
        requestDateMillis = 0L
    )

    private fun proEntitlement(
        identifier: String = "pro",
        isActive: Boolean = true
    ) = EntitlementInfo(
        identifier = identifier,
        isActive = isActive,
        willRenew = true,
        periodType = PeriodType.TRIAL,
        latestPurchaseDateMillis = PURCHASED,
        originalPurchaseDateMillis = PURCHASED,
        expirationDateMillis = EXPIRY,
        store = Store.PLAY_STORE,
        productIdentifier = "yearly",
        productPlanIdentifier = null,
        isSandbox = true,
        unsubscribeDetectedAtMillis = null,
        billingIssueDetectedAtMillis = null,
        ownershipType = OwnershipType.PURCHASED,
        verification = VerificationResult.NOT_REQUESTED
    )

    private companion object {
        const val PURCHASED = 1_700_000_000_000L
        const val MANAGEMENT_URL = "https://example.com/manage"
        const val EXPIRY = 1_800_000_000_000L
    }
}

/**
 * Records every report and can run a probe at report time. Single-threaded: these tests report from the
 * test thread only.
 */
private class WiringCrashReporter(
    private val throwOnReport: Boolean = false
) : CrashReporter {
    val reports = mutableListOf<WiringReport>()
    var onReport: () -> Unit = {}

    override suspend fun identify(id: String): AppResult<Unit, IdentityError> = AppResult.Success(Unit)

    override fun recordException(
        throwable: Throwable,
        extras: Map<String, String>
    ) {
        onReport()
        if (throwOnReport) error("crash reporter is down")
        reports += WiringReport(throwable, extras)
    }

    override fun log(message: String) = Unit
}

private data class WiringReport(
    val throwable: Throwable,
    val extras: Map<String, String>
)