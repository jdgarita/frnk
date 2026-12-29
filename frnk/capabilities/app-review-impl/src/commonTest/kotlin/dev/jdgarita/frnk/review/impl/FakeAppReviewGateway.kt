package dev.jdgarita.frnk.review.impl

import dev.jdgarita.frnk.review.AppReviewError
import dev.jdgarita.frnk.utils.AppResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred

/**
 * In-memory [AppReviewGateway] for host tests. Each call waits until the test calls [answer], so a test
 * can hold the platform call open while callers join, cancel or arrive.
 */
class FakeAppReviewGateway : AppReviewGateway {
    var calls = 0
        private set

    /** Calls whose wait was cancelled. A correct requester never cancels the platform call. */
    var cancelledCalls = 0
        private set

    /** When set, the next call throws this instead of waiting for an answer. */
    var throwOnNextCall: Throwable? = null

    private var pending = CompletableDeferred<AppResult<Unit, AppReviewError>>()

    override suspend fun requestReview(): AppResult<Unit, AppReviewError> {
        calls++
        throwOnNextCall?.let {
            throwOnNextCall = null
            throw it
        }
        return try {
            pending.await()
        } catch (e: CancellationException) {
            cancelledCalls++
            throw e
        }
    }

    /** Answers the call that is waiting, or the next call if none is waiting yet. */
    fun answer(result: AppResult<Unit, AppReviewError>) {
        pending.complete(result)
        pending = CompletableDeferred()
    }
}