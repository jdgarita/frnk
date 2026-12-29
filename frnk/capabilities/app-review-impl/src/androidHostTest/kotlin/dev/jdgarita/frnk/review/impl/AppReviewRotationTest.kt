package dev.jdgarita.frnk.review.impl

import android.app.Activity
import android.os.Handler
import android.os.Looper
import com.google.android.gms.tasks.TaskCompletionSource
import dev.jdgarita.frnk.di.DatabaseContext
import dev.jdgarita.frnk.review.AppReviewRequester
import dev.jdgarita.frnk.utils.AppResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Guards the choice of `Dispatchers.Main` over `Main.immediate` in [appReviewModule]. It runs on the real
 * main looper: under `setMain` with a test dispatcher, both are the same object.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AppReviewRotationTest {
    private val mainLooper = Looper.getMainLooper()
    private val callerScope = CoroutineScope(Job() + Dispatchers.Main)
    private val reviewManager = FakeReviewManager()

    @BeforeTest
    fun setUp() {
        DatabaseContext.application = RuntimeEnvironment.getApplication()
    }

    @AfterTest
    fun tearDown() {
        callerScope.cancel()
        stopKoin()
    }

    @Test
    fun a_rotation_under_the_open_sheet_does_not_end_the_request_but_a_lasting_resume_does() {
        val fakePlay = module { single<AppReviewGateway> { PlayAppReviewGateway(reviewManager, get()) } }
        val koin = startKoin { modules(appReviewModule, fakePlay) }.koin
        val tracker = koin.get<ForegroundActivityTracker>()
        val requester = koin.get<AppReviewRequester>()
        val host = Robolectric.buildActivity(Activity::class.java).setup()
        reviewManager.launchTask = TaskCompletionSource<Void?>().task

        val result = callerScope.async { requester.requestReview() }
        shadowOf(mainLooper).idle()
        assertEquals(listOf(host.get()), reviewManager.launchedFrom)
        host.pause()
        shadowOf(mainLooper).idle()

        val resumesBeforeRotation = tracker.resumeCount
        val recreated = Robolectric.buildActivity(Activity::class.java)
        // One message, as Android does it. Not setup(), which runs the looper in between.
        Handler(mainLooper).post {
            host.stop().destroy()
            recreated.create().start().resume()
            recreated.pause()
        }
        shadowOf(mainLooper).idle()
        assertEquals(resumesBeforeRotation + 1, tracker.resumeCount)
        assertFalse(result.isCompleted, "a rotation under the sheet must not end the request")

        recreated.resume()
        shadowOf(mainLooper).idle()
        assertTrue(result.isCompleted, "a resume that lasts must end the request")
        assertEquals(AppResult.Success(Unit), result.getCompleted())
        assertEquals(1, reviewManager.launchedFrom.size)
    }
}