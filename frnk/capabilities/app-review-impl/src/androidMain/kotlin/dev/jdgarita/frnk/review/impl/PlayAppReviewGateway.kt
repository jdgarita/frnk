package dev.jdgarita.frnk.review.impl

import com.google.android.gms.tasks.Task
import com.google.android.play.core.review.ReviewException
import com.google.android.play.core.review.ReviewManager
import dev.jdgarita.frnk.review.AppReviewError
import dev.jdgarita.frnk.review.impl.ext.awaitResult
import dev.jdgarita.frnk.utils.AppResult
import dev.jdgarita.frnk.utils.PrintLogger
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

/** Play In-App Review. */
internal class PlayAppReviewGateway(
    private val reviewManager: ReviewManager,
    private val activityTracker: ForegroundActivityTracker
) : AppReviewGateway {
    override suspend fun requestReview(): AppResult<Unit, AppReviewError> =
        try {
            val reviewInfo = withTimeoutOrNull(REQUEST_TIMEOUT) { reviewManager.requestReviewFlow().awaitResult() }
            if (reviewInfo == null) {
                PrintLogger.w(TAG, "Play did not answer the review request within $REQUEST_TIMEOUT")
                return AppResult.Failure(AppReviewError.Unknown)
            }
            // Read only now: the Activity can change while Play prepares the flow.
            val activity = activityTracker.foregroundActivity
            if (activity == null) {
                AppResult.Failure(AppReviewError.NotInForeground)
            } else {
                val resumesBeforeLaunch = activityTracker.resumeCount
                val launch = reviewManager.launchReviewFlow(activity, reviewInfo)
                awaitEnd(launch, resumesBeforeLaunch)
                AppResult.Success(Unit)
            }
        } catch (e: ReviewException) {
            PrintLogger.w(TAG, "Play review failed with error code ${e.errorCode}")
            AppResult.Failure(appReviewErrorFor(e.errorCode))
        }

    /**
     * Waits for the launch task, or for the user to be back on one of the app's screens. Play can drop its
     * callback, for example when a relaunch from the launcher clears its sheet, and the task then never ends.
     */
    private suspend fun awaitEnd(
        launch: Task<Void?>,
        resumesBeforeLaunch: Int
    ) {
        merge(
            flow {
                launch.awaitResult()
                emit(Unit)
            },
            flow { emit(activityTracker.awaitResumeAfter(resumesBeforeLaunch)) }
        ).first()
    }

    private companion object {
        const val TAG = "PlayAppReview"

        /** Limits only the step before the sheet. After the launch, a user may take minutes to write a review. */
        val REQUEST_TIMEOUT = 10.seconds
    }
}