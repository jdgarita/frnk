package dev.jdgarita.frnk.review.impl

import android.app.Activity
import com.google.android.gms.tasks.TaskCompletionSource
import com.google.android.gms.tasks.Tasks
import com.google.android.play.core.common.PlayCoreDialogWrapperActivity
import com.google.android.play.core.review.ReviewException
import com.google.android.play.core.review.ReviewInfo
import com.google.android.play.core.review.model.ReviewErrorCode
import dev.jdgarita.frnk.review.AppReviewError
import dev.jdgarita.frnk.utils.AppResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PlayAppReviewGatewayTest {
    private val reviewManager = FakeReviewManager()
    private val tracker = ForegroundActivityTracker.of(RuntimeEnvironment.getApplication())
    private val gateway = PlayAppReviewGateway(reviewManager, tracker)

    @Test
    fun without_a_foreground_activity_it_is_not_in_foreground_and_nothing_is_launched() =
        runTest {
            assertEquals(AppResult.Failure(AppReviewError.NotInForeground), gateway.requestReview())
            assertTrue(reviewManager.launchedFrom.isEmpty())
        }

    @Test
    fun launches_the_activity_resumed_when_the_request_finishes_not_when_it_started() =
        runTest {
            val first = Robolectric.buildActivity(Activity::class.java).setup()
            val second = Robolectric.buildActivity(Activity::class.java)
            val request = TaskCompletionSource<ReviewInfo>()
            reviewManager.requestTask = request.task

            val result = async { gateway.requestReview() }
            runCurrent()
            first.pause()
            second.setup()
            request.setResult(reviewManager.reviewInfo)

            assertEquals(AppResult.Success(Unit), result.await())
            assertEquals(listOf(second.get()), reviewManager.launchedFrom)
        }

    @Test
    fun succeeds_when_both_steps_succeed() =
        runTest {
            val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
            assertEquals(AppResult.Success(Unit), gateway.requestReview())
            assertEquals(listOf(activity), reviewManager.launchedFrom)
        }

    @Test
    fun a_review_exception_from_the_request_step_is_mapped_and_nothing_is_launched() =
        runTest {
            Robolectric.buildActivity(Activity::class.java).setup()
            reviewManager.requestTask = Tasks.forException(ReviewException(ReviewErrorCode.PLAY_STORE_NOT_FOUND))
            assertEquals(AppResult.Failure(AppReviewError.StoreUnavailable), gateway.requestReview())
            assertTrue(reviewManager.launchedFrom.isEmpty())
        }

    @Test
    fun a_review_exception_from_the_launch_step_is_mapped() =
        runTest {
            Robolectric.buildActivity(Activity::class.java).setup()
            reviewManager.launchTask = Tasks.forException(ReviewException(ReviewErrorCode.PLAY_STORE_NOT_FOUND))
            assertEquals(AppResult.Failure(AppReviewError.StoreUnavailable), gateway.requestReview())
        }

    @Test
    fun an_other_review_error_code_is_unknown() =
        runTest {
            Robolectric.buildActivity(Activity::class.java).setup()
            reviewManager.launchTask = Tasks.forException(ReviewException(1234))
            assertEquals(AppResult.Failure(AppReviewError.Unknown), gateway.requestReview())
        }

    @Test
    fun the_play_error_code_is_logged() =
        runTest {
            Robolectric.buildActivity(Activity::class.java).setup()
            reviewManager.launchTask = Tasks.forException(ReviewException(1234))
            assertContains(captureOutput { gateway.requestReview() }, "1234")
        }

    @Test
    fun when_play_never_answers_the_request_ends_once_the_app_resumes() =
        runTest {
            val host = Robolectric.buildActivity(Activity::class.java).setup()
            reviewManager.launchTask = TaskCompletionSource<Void?>().task
            val result = async { gateway.requestReview() }
            runCurrent()
            assertFalse(result.isCompleted, "the Activity resumed before the launch must not end the request")

            host.pause()
            Robolectric
                .buildActivity(PlayCoreDialogWrapperActivity::class.java)
                .create()
                .start()
                .resume()
            runCurrent()
            assertFalse(result.isCompleted, "Play's own Activity must not end the request")

            host.resume()
            runCurrent()
            assertTrue(result.isCompleted)
            assertEquals(AppResult.Success(Unit), result.await())
        }

    @Test
    fun a_rotation_under_the_open_sheet_does_not_end_the_request() =
        runTest {
            val host = Robolectric.buildActivity(Activity::class.java).setup()
            reviewManager.launchTask = TaskCompletionSource<Void?>().task
            val result = async { gateway.requestReview() }
            runCurrent()
            host.pause()

            // Android resumes and pauses the recreated Activity in one main thread message.
            host.stop().destroy()
            val recreated = Robolectric.buildActivity(Activity::class.java).setup()
            recreated.pause()
            runCurrent()
            assertFalse(result.isCompleted)

            recreated.resume()
            assertEquals(AppResult.Success(Unit), result.await())
            assertEquals(1, reviewManager.launchedFrom.size)
        }

    @Test
    fun a_launch_failure_that_arrives_before_the_app_resumes_is_mapped() =
        runTest {
            val host = Robolectric.buildActivity(Activity::class.java).setup()
            val launch = TaskCompletionSource<Void?>()
            reviewManager.launchTask = launch.task
            val result = async { gateway.requestReview() }
            runCurrent()
            host.pause()
            launch.setException(ReviewException(ReviewErrorCode.PLAY_STORE_NOT_FOUND))
            host.resume()
            assertEquals(AppResult.Failure(AppReviewError.StoreUnavailable), result.await())
        }

    @Test
    fun when_play_never_answers_the_request_step_it_is_unknown_after_10_seconds_and_a_later_request_works() =
        runTest {
            val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
            // Through the requester: a request that never ended would be joined by every later caller.
            val requester = DefaultAppReviewRequester(gateway, this, StandardTestDispatcher(testScheduler))
            reviewManager.requestTask = TaskCompletionSource<ReviewInfo>().task
            val output =
                captureOutput {
                    val stuck = async { requester.requestReview() }
                    advanceTimeBy(10.seconds)
                    assertFalse(stuck.isCompleted)
                    advanceTimeBy(1.milliseconds)
                    assertTrue(stuck.isCompleted)
                    assertEquals(AppResult.Failure(AppReviewError.Unknown), stuck.await())
                }
            assertContains(output, "Play did not answer the review request within 10s")
            assertTrue(reviewManager.launchedFrom.isEmpty())

            reviewManager.requestTask = Tasks.forResult(reviewManager.reviewInfo)
            assertEquals(AppResult.Success(Unit), requester.requestReview())
            assertEquals(2, reviewManager.requests)
            assertEquals(listOf(activity), reviewManager.launchedFrom)
        }

    @Test
    fun a_caller_cancelled_during_the_request_step_sees_its_cancellation() =
        runTest {
            reviewManager.requestTask = TaskCompletionSource<ReviewInfo>().task
            var returned = false
            val caller =
                async {
                    gateway.requestReview()
                    returned = true
                }
            runCurrent()
            caller.cancel()
            assertFailsWith<CancellationException> { caller.await() }
            assertFalse(returned)
        }

    @Test
    fun the_launch_step_has_no_timeout() =
        runTest {
            Robolectric.buildActivity(Activity::class.java).setup()
            val launch = TaskCompletionSource<Void?>()
            reviewManager.launchTask = launch.task
            val result = async { gateway.requestReview() }
            advanceTimeBy(1.hours)
            assertFalse(result.isCompleted)
            launch.setResult(null)
            assertEquals(AppResult.Success(Unit), result.await())
        }
}