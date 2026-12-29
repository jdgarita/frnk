package dev.jdgarita.frnk.review.impl

import android.app.Activity
import android.app.Application
import android.os.Bundle
import com.google.android.play.core.common.PlayCoreDialogWrapperActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import java.lang.ref.WeakReference
import java.util.WeakHashMap

/**
 * Knows the app's resumed Activities, one of which Play needs to show its review flow. Play's own
 * transparent wrapper Activity is never one of them. Main thread only.
 *
 * It lives as long as the process, not the Koin graph: a graph that starts again while an Activity is
 * already resumed would otherwise not see it. Get it with [of].
 */
internal class ForegroundActivityTracker private constructor() : Application.ActivityLifecycleCallbacks {
    private class ResumedActivity(
        activity: Activity,
        val resumeNumber: Int
    ) {
        val reference = WeakReference(activity)
    }

    /** Oldest resume first. Split screen can hold several. */
    private val resumed = mutableListOf<ResumedActivity>()
    private val resumeCounter = MutableStateFlow(0)

    /** The Activity that resumed last, among those still resumed. */
    val foregroundActivity: Activity?
        get() = resumed.asReversed().firstNotNullOfOrNull { it.reference.get() }

    /** How many resumes have been seen. Pass it to [awaitResumeAfter]. */
    val resumeCount: Int get() = resumeCounter.value

    /**
     * Suspends until an Activity that resumed after [count] is in the foreground.
     *
     * Rotating the screen under Play's sheet recreates the paused Activity below it, and Android resumes
     * and pauses that one within a single main thread message. The caller's dispatcher must queue
     * (`Dispatchers.Main`, not `Main.immediate`), so this looks only after that message and ignores it.
     */
    suspend fun awaitResumeAfter(count: Int) {
        resumeCounter.first { resumed.any { it.resumeNumber > count && it.reference.get() != null } }
    }

    override fun onActivityResumed(activity: Activity) {
        if (activity is PlayCoreDialogWrapperActivity) return
        forget(activity)
        resumed += ResumedActivity(activity, resumeNumber = resumeCount + 1)
        resumeCounter.value++
    }

    override fun onActivityPaused(activity: Activity) = forget(activity)

    private fun forget(activity: Activity) {
        resumed.removeAll { it.reference.get().let { known -> known == null || known === activity } }
    }

    override fun onActivityCreated(
        activity: Activity,
        savedInstanceState: Bundle?
    ) = Unit

    override fun onActivityStarted(activity: Activity) = Unit

    override fun onActivityStopped(activity: Activity) = Unit

    override fun onActivitySaveInstanceState(
        activity: Activity,
        outState: Bundle
    ) = Unit

    override fun onActivityDestroyed(activity: Activity) = Unit

    companion object {
        private val trackers = WeakHashMap<Application, ForegroundActivityTracker>()

        /** The tracker of [application], registered on the first call. */
        fun of(application: Application): ForegroundActivityTracker =
            trackers.getOrPut(application) {
                ForegroundActivityTracker().also { application.registerActivityLifecycleCallbacks(it) }
            }
    }
}