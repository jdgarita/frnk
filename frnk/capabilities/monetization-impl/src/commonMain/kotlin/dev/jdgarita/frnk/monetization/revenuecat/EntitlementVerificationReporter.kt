package dev.jdgarita.frnk.monetization.revenuecat

import com.revenuecat.purchases.kmp.models.VerificationResult
import dev.jdgarita.frnk.backend.CrashReporter
import dev.jdgarita.frnk.utils.PrintLogger
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Sends one handled error when RevenueCat reports that entitlement verification
 * [FAILED][VerificationResult.FAILED]. It only reports: who is Pro is decided elsewhere and does not
 * depend on it.
 *
 * At most one report per instance, even when updates arrive concurrently. The provider that owns it is a
 * Koin `single`, so that is one per app launch. Without a [crashReporter] it does nothing.
 */
internal class EntitlementVerificationReporter(
    private val crashReporter: CrashReporter?
) {
    private val reported = MutableStateFlow(false)

    fun onVerification(
        result: VerificationResult,
        proEntitlementId: String,
        isPro: Boolean
    ) {
        if (result != VerificationResult.FAILED) return
        val reporter = crashReporter ?: return
        if (!reported.compareAndSet(expect = false, update = true)) return
        // Never add anything that identifies the customer or the purchase to the extras.
        runCatching {
            reporter.recordException(
                throwable = EntitlementVerificationFailedException(),
                extras =
                    mapOf(
                        "verification_result" to result.name,
                        "entitlement_id" to proEntitlementId,
                        "is_pro" to isPro.toString()
                    )
            )
        }.onFailure { PrintLogger.w(TAG, "verification report skipped: ${it.message}") }
    }

    private companion object {
        const val TAG = "EntitlementVerification"
    }
}

/** The message is constant: the details travel as extras. */
internal class EntitlementVerificationFailedException : Exception("RevenueCat entitlement verification failed")