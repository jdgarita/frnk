package dev.jdgarita.frnk.review.impl

import dev.jdgarita.frnk.review.AppReviewError
import dev.jdgarita.frnk.utils.AppResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Virtual time: the gateway call is held open by the test until it answers it. */
@OptIn(ExperimentalCoroutinesApi::class)
class DefaultAppReviewRequesterTest {
    private fun TestScope.requesterFor(gateway: FakeAppReviewGateway) =
        DefaultAppReviewRequester(gateway, this, StandardTestDispatcher(testScheduler))

    @Test
    fun success_passes_through() =
        runTest {
            val gateway = FakeAppReviewGateway()
            val requester = requesterFor(gateway)
            val result = async { requester.requestReview() }
            runCurrent()
            gateway.answer(AppResult.Success(Unit))
            assertEquals(AppResult.Success(Unit), result.await())
        }

    @Test
    fun each_error_passes_through_unchanged() =
        runTest {
            val gateway = FakeAppReviewGateway()
            val requester = requesterFor(gateway)
            AppReviewError.entries.forEach { error ->
                val result = async { requester.requestReview() }
                runCurrent()
                gateway.answer(AppResult.Failure(error))
                assertEquals(AppResult.Failure(error), result.await())
            }
        }

    @Test
    fun concurrent_callers_share_one_gateway_call_and_all_get_its_result() =
        runTest {
            val gateway = FakeAppReviewGateway()
            val requester = requesterFor(gateway)
            val callers = List(3) { async { requester.requestReview() } }
            runCurrent()
            assertEquals(1, gateway.calls)
            gateway.answer(AppResult.Failure(AppReviewError.StoreUnavailable))
            assertEquals(
                List(3) { AppResult.Failure(AppReviewError.StoreUnavailable) },
                callers.map { it.await() }
            )
        }

    @Test
    fun a_call_after_a_success_makes_a_new_gateway_call() =
        runTest {
            val gateway = FakeAppReviewGateway()
            val requester = requesterFor(gateway)
            val first = async { requester.requestReview() }
            runCurrent()
            gateway.answer(AppResult.Success(Unit))
            first.await()

            val second = async { requester.requestReview() }
            runCurrent()
            assertEquals(2, gateway.calls)
            gateway.answer(AppResult.Success(Unit))
            assertEquals(AppResult.Success(Unit), second.await())
        }

    @Test
    fun a_call_after_a_failure_makes_a_new_gateway_call() =
        runTest {
            val gateway = FakeAppReviewGateway()
            val requester = requesterFor(gateway)
            val first = async { requester.requestReview() }
            runCurrent()
            gateway.answer(AppResult.Failure(AppReviewError.Unknown))
            first.await()

            val second = async { requester.requestReview() }
            runCurrent()
            assertEquals(2, gateway.calls)
            gateway.answer(AppResult.Success(Unit))
            assertEquals(AppResult.Success(Unit), second.await())
        }

    @Test
    fun cancelling_the_caller_that_started_the_request_keeps_it_for_the_others() =
        runTest {
            val gateway = FakeAppReviewGateway()
            val requester = requesterFor(gateway)
            val starter = async { requester.requestReview() }
            val joiner = async { requester.requestReview() }
            runCurrent()
            starter.cancel()
            runCurrent()
            assertEquals(0, gateway.cancelledCalls)
            gateway.answer(AppResult.Success(Unit))
            assertEquals(AppResult.Success(Unit), joiner.await())
            assertEquals(1, gateway.calls)
        }

    @Test
    fun cancelling_a_joining_caller_leaves_the_request_and_the_others_alone() =
        runTest {
            val gateway = FakeAppReviewGateway()
            val requester = requesterFor(gateway)
            val starter = async { requester.requestReview() }
            val joiner = async { requester.requestReview() }
            runCurrent()
            joiner.cancel()
            runCurrent()
            assertEquals(0, gateway.cancelledCalls)
            gateway.answer(AppResult.Failure(AppReviewError.NotInForeground))
            assertEquals(AppResult.Failure(AppReviewError.NotInForeground), starter.await())
            assertEquals(1, gateway.calls)
        }

    @Test
    fun a_caller_arriving_after_the_others_cancelled_joins_the_request_still_running() =
        runTest {
            val gateway = FakeAppReviewGateway()
            val requester = requesterFor(gateway)
            val starter = async { requester.requestReview() }
            runCurrent()
            starter.cancel()
            runCurrent()
            val late = async { requester.requestReview() }
            runCurrent()
            assertEquals(1, gateway.calls)
            gateway.answer(AppResult.Success(Unit))
            assertEquals(AppResult.Success(Unit), late.await())
        }

    @Test
    fun a_cancelled_caller_surfaces_as_cancellation_not_as_an_app_review_error() =
        runTest {
            val gateway = FakeAppReviewGateway()
            val requester = requesterFor(gateway)
            val starter = async { requester.requestReview() }
            runCurrent()
            starter.cancel()
            assertFailsWith<CancellationException> { starter.await() }
            gateway.answer(AppResult.Success(Unit))
        }

    @Test
    fun an_unexpected_gateway_exception_becomes_unknown_and_a_later_request_still_works() =
        runTest {
            val gateway = FakeAppReviewGateway()
            val requester = requesterFor(gateway)
            gateway.throwOnNextCall = IllegalStateException("store exploded")
            val failed = async { requester.requestReview() }
            runCurrent()
            assertEquals(AppResult.Failure(AppReviewError.Unknown), failed.await())

            val later = async { requester.requestReview() }
            runCurrent()
            assertEquals(2, gateway.calls)
            gateway.answer(AppResult.Success(Unit))
            assertEquals(AppResult.Success(Unit), later.await())
            assertTrue(gateway.cancelledCalls == 0)
        }

    @Test
    fun a_request_after_the_scope_closed_is_unknown() =
        runTest {
            val scope = CoroutineScope(Job())
            val gateway = FakeAppReviewGateway()
            val requester = DefaultAppReviewRequester(gateway, scope, StandardTestDispatcher(testScheduler))
            scope.cancel()
            assertEquals(AppResult.Failure(AppReviewError.Unknown), requester.requestReview())
            assertEquals(0, gateway.calls)
        }

    @Test
    fun a_scope_closed_during_a_request_is_unknown_for_a_live_caller() =
        runTest {
            val scope = CoroutineScope(Job())
            val requester =
                DefaultAppReviewRequester(FakeAppReviewGateway(), scope, StandardTestDispatcher(testScheduler))
            val result = async { requester.requestReview() }
            runCurrent()
            scope.cancel()
            assertEquals(AppResult.Failure(AppReviewError.Unknown), result.await())
        }

    @Test
    fun a_caller_cancelled_together_with_the_scope_still_sees_its_cancellation() =
        runTest {
            val scope = CoroutineScope(Job())
            val requester =
                DefaultAppReviewRequester(FakeAppReviewGateway(), scope, StandardTestDispatcher(testScheduler))
            var returned = false
            val caller =
                async {
                    requester.requestReview()
                    returned = true
                }
            runCurrent()
            scope.cancel()
            caller.cancel()
            assertFailsWith<CancellationException> { caller.await() }
            assertFalse(returned)
        }
}