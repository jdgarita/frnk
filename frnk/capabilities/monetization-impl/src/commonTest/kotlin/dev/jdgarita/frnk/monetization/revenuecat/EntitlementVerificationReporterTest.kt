package dev.jdgarita.frnk.monetization.revenuecat

import com.revenuecat.purchases.kmp.models.VerificationResult
import dev.jdgarita.frnk.backend.CrashReporter
import dev.jdgarita.frnk.identity.IdentityError
import dev.jdgarita.frnk.utils.AppResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * [EntitlementVerificationReporter]: only a FAILED verification is reported, once per instance, with
 * constant extras, and a reporter problem never escapes it.
 */
class EntitlementVerificationReporterTest {
    @Test
    fun failed_sends_one_report_with_dedicated_exception_and_only_the_three_extras_for_pro() {
        val crashReporter = RecordingCrashReporter()

        EntitlementVerificationReporter(crashReporter).onVerification(VerificationResult.FAILED, "pro", isPro = true)

        val report = crashReporter.recorded.single()
        assertIs<EntitlementVerificationFailedException>(report.throwable)
        assertEquals(
            mapOf("verification_result" to "FAILED", "entitlement_id" to "pro", "is_pro" to "true"),
            report.extras
        )
    }

    @Test
    fun failed_report_carries_is_pro_false_when_not_pro() {
        val crashReporter = RecordingCrashReporter()

        EntitlementVerificationReporter(crashReporter).onVerification(VerificationResult.FAILED, "premium", isPro = false)

        val report = crashReporter.recorded.single()
        assertEquals(
            mapOf("verification_result" to "FAILED", "entitlement_id" to "premium", "is_pro" to "false"),
            report.extras
        )
    }

    @Test
    fun repeated_failed_on_same_instance_sends_no_second_report() {
        val crashReporter = RecordingCrashReporter()
        val reporter = EntitlementVerificationReporter(crashReporter)

        reporter.onVerification(VerificationResult.FAILED, "pro", isPro = true)
        reporter.onVerification(VerificationResult.FAILED, "pro", isPro = true)
        reporter.onVerification(VerificationResult.FAILED, "pro", isPro = false)

        assertEquals(1, crashReporter.recorded.size)
    }

    @Test
    fun new_instance_can_report_again() {
        val crashReporter = RecordingCrashReporter()

        EntitlementVerificationReporter(crashReporter).onVerification(VerificationResult.FAILED, "pro", isPro = true)
        EntitlementVerificationReporter(crashReporter).onVerification(VerificationResult.FAILED, "pro", isPro = true)

        assertEquals(2, crashReporter.recorded.size)
    }

    @Test
    fun every_non_failed_result_sends_nothing_and_does_not_use_up_the_report() {
        val others = VerificationResult.entries.filter { it != VerificationResult.FAILED }
        assertTrue(others.isNotEmpty())

        others.forEach { result ->
            val crashReporter = RecordingCrashReporter()
            val reporter = EntitlementVerificationReporter(crashReporter)

            reporter.onVerification(result, "pro", isPro = true)
            reporter.onVerification(result, "pro", isPro = false)
            assertTrue(crashReporter.recorded.isEmpty(), "no report expected for $result")

            reporter.onVerification(VerificationResult.FAILED, "pro", isPro = true)
            assertEquals(1, crashReporter.recorded.size, "a later FAILED must still be reported after $result")
        }
    }

    @Test
    fun concurrent_failed_calls_send_exactly_one_report() =
        runTest {
            val crashReporter = RecordingCrashReporter()
            val reporter = EntitlementVerificationReporter(crashReporter)

            coroutineScope {
                repeat(CONCURRENT_CALLS) {
                    launch(Dispatchers.Default) {
                        reporter.onVerification(VerificationResult.FAILED, "pro", isPro = it % 2 == 0)
                    }
                }
            }

            assertEquals(1, crashReporter.recorded.size)
        }

    @Test
    fun null_crash_reporter_does_nothing_and_does_not_throw() {
        val reporter = EntitlementVerificationReporter(null)

        reporter.onVerification(VerificationResult.FAILED, "pro", isPro = true)
        reporter.onVerification(VerificationResult.FAILED, "pro", isPro = false)
    }

    @Test
    fun crash_reporter_that_throws_does_not_propagate() {
        val reporter = EntitlementVerificationReporter(ThrowingCrashReporter())

        reporter.onVerification(VerificationResult.FAILED, "pro", isPro = true)
    }

    private companion object {
        const val CONCURRENT_CALLS = 200
    }
}

/** Records every report. Thread-safe: `update` is an atomic compare-and-set on the flow's value. */
private class RecordingCrashReporter : CrashReporter {
    private val reports = MutableStateFlow<List<RecordedReport>>(emptyList())

    val recorded: List<RecordedReport>
        get() = reports.value

    override suspend fun identify(id: String): AppResult<Unit, IdentityError> = AppResult.Success(Unit)

    override fun recordException(
        throwable: Throwable,
        extras: Map<String, String>
    ) {
        reports.update { it + RecordedReport(throwable, extras) }
    }

    override fun log(message: String) = Unit
}

private data class RecordedReport(
    val throwable: Throwable,
    val extras: Map<String, String>
)

private class ThrowingCrashReporter : CrashReporter {
    override suspend fun identify(id: String): AppResult<Unit, IdentityError> = AppResult.Success(Unit)

    override fun recordException(
        throwable: Throwable,
        extras: Map<String, String>
    ) {
        error("crash reporter is down")
    }

    override fun log(message: String) = Unit
}