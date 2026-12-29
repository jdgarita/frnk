package dev.jdgarita.frnk.review.impl

import android.app.Activity
import android.app.Application
import com.google.android.play.core.common.PlayCoreDialogWrapperActivity
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ForegroundActivityTrackerTest {
    private val tracker = ForegroundActivityTracker.of(RuntimeEnvironment.getApplication())

    @Test
    fun a_resumed_activity_is_the_foreground_activity() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        assertSame(activity, tracker.foregroundActivity)
    }

    @Test
    fun a_paused_activity_is_no_longer_the_foreground_activity() {
        val controller = Robolectric.buildActivity(Activity::class.java).setup()
        controller.pause()
        assertNull(tracker.foregroundActivity)
    }

    @Test
    fun when_b_resumes_before_a_pauses_b_stays_the_foreground_activity() {
        val a = Robolectric.buildActivity(Activity::class.java).setup()
        val b = Robolectric.buildActivity(Activity::class.java).setup()
        a.pause()
        assertSame(b.get(), tracker.foregroundActivity)
    }

    @Test
    fun when_the_latest_activity_pauses_another_one_still_resumed_takes_over() {
        val a = Robolectric.buildActivity(Activity::class.java).setup()
        val b = Robolectric.buildActivity(Activity::class.java).setup()
        val c = Robolectric.buildActivity(Activity::class.java).setup()
        c.pause()
        assertSame(b.get(), tracker.foregroundActivity)
        b.pause()
        assertSame(a.get(), tracker.foregroundActivity)
        a.pause()
        assertNull(tracker.foregroundActivity)
    }

    @Test
    fun plays_wrapper_activity_is_never_the_foreground_activity() {
        val wrapper = Robolectric.buildActivity(PlayCoreDialogWrapperActivity::class.java)
        val host = Robolectric.buildActivity(Activity::class.java).setup()
        wrapper.create().start().resume()
        assertSame(host.get(), tracker.foregroundActivity)
        host.pause()
        assertNull(tracker.foregroundActivity)
    }

    @Test
    fun each_application_has_one_tracker() {
        assertSame(tracker, ForegroundActivityTracker.of(RuntimeEnvironment.getApplication()))
        assertNotSame(tracker, ForegroundActivityTracker.of(Application()))
    }
}