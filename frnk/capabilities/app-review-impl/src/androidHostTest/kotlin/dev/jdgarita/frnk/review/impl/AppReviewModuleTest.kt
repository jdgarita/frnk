package dev.jdgarita.frnk.review.impl

import android.app.Activity
import dev.jdgarita.frnk.di.DatabaseContext
import dev.jdgarita.frnk.review.AppReviewError
import dev.jdgarita.frnk.review.AppReviewRequester
import dev.jdgarita.frnk.utils.AppResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.coroutines.ContinuationInterceptor
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AppReviewModuleTest {
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        DatabaseContext.application = RuntimeEnvironment.getApplication()
    }

    @AfterTest
    fun tearDown() {
        stopKoin()
        Dispatchers.resetMain()
    }

    @Test
    fun resolves_one_requester_once_started() {
        val koin = startKoin { modules(appReviewModule) }.koin
        val requester = koin.get<AppReviewRequester>()
        assertNotNull(requester)
        assertSame(requester, koin.get<AppReviewRequester>())
    }

    @Test
    fun an_activity_resumed_before_the_first_resolve_is_seen() {
        val koin = startKoin { modules(appReviewModule) }.koin
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        koin.get<AppReviewRequester>()
        assertSame(activity, koin.get<ForegroundActivityTracker>().foregroundActivity)
    }

    @Test
    fun an_activity_resumed_before_koin_restarts_is_still_seen() {
        startKoin { modules(appReviewModule) }
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        stopKoin()
        val koin = startKoin { modules(appReviewModule) }.koin
        assertSame(activity, koin.get<ForegroundActivityTracker>().foregroundActivity)
    }

    @Test
    fun a_request_reaches_the_gateway_and_its_result_comes_back() =
        runTest {
            val gateway = FakeAppReviewGateway()
            val requester = startWith(gateway)
            val result = async { requester.requestReview() }
            runCurrent()
            assertEquals(1, gateway.calls)
            gateway.answer(AppResult.Failure(AppReviewError.StoreUnavailable))
            assertEquals(AppResult.Failure(AppReviewError.StoreUnavailable), result.await())
        }

    @Test
    fun requests_run_on_the_main_dispatcher() =
        runTest {
            val gateway = DispatcherRecordingGateway()
            startWith(gateway).requestReview()
            assertSame(Dispatchers.Main, gateway.interceptor)
        }

    @Test
    fun an_unexpected_exception_is_logged() =
        runTest {
            val gateway = FakeAppReviewGateway().apply { throwOnNextCall = IllegalStateException("store exploded") }
            val requester = startWith(gateway)
            assertContains(captureOutput { requester.requestReview() }, "IllegalStateException: store exploded")
        }

    @Test
    fun the_module_scope_is_cancelled_when_koin_stops() {
        val application = startKoin { modules(appReviewModule) }
        val scope = application.koin.get<CoroutineScope>(APP_REVIEW_SCOPE)
        assertTrue(scope.isActive)
        application.close()
        assertFalse(scope.isActive)
    }

    private fun startWith(gateway: AppReviewGateway): AppReviewRequester =
        startKoin { modules(appReviewModule, module { single<AppReviewGateway> { gateway } }) }.koin.get()
}

private class DispatcherRecordingGateway : AppReviewGateway {
    var interceptor: ContinuationInterceptor? = null

    override suspend fun requestReview(): AppResult<Unit, AppReviewError> {
        interceptor = currentCoroutineContext()[ContinuationInterceptor]
        return AppResult.Success(Unit)
    }
}