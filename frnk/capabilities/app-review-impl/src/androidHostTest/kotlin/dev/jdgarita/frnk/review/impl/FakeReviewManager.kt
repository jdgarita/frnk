package dev.jdgarita.frnk.review.impl

import android.app.Activity
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.android.play.core.review.ReviewInfo
import com.google.android.play.core.review.ReviewManager
import org.robolectric.RuntimeEnvironment
import com.google.android.play.core.review.testing.FakeReviewManager as PlayFakeReviewManager

/**
 * Hand-written [ReviewManager]. Both steps return the task the test sets; requests are counted, and
 * the launch step records the Activity it was given. Play's own fake supplies [reviewInfo], because [ReviewInfo] has no public factory.
 */
internal class FakeReviewManager : ReviewManager {
    val reviewInfo: ReviewInfo = PlayFakeReviewManager(RuntimeEnvironment.getApplication()).requestReviewFlow().result
    var requestTask: Task<ReviewInfo> = Tasks.forResult(reviewInfo)
    var launchTask: Task<Void?> = Tasks.forResult(null)
    var requests = 0
        private set
    val launchedFrom = mutableListOf<Activity>()

    override fun requestReviewFlow(): Task<ReviewInfo> {
        requests++
        return requestTask
    }

    override fun launchReviewFlow(
        activity: Activity,
        reviewInfo: ReviewInfo
    ): Task<Void?> {
        launchedFrom += activity
        return launchTask
    }
}