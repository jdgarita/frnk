package dev.jdgarita.frnk.review.impl

import dev.jdgarita.frnk.review.AppReviewError
import dev.jdgarita.frnk.review.AppReviewRequester
import dev.jdgarita.frnk.utils.AppResult
import dev.jdgarita.frnk.utils.PrintLogger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/**
 * Concurrent callers join the request in flight, so the store gets one request and every caller gets
 * its result. The request runs in [scope], so cancelling a caller stops only that caller's wait. Once
 * [scope] is closed, a request is [AppReviewError.Unknown].
 *
 * @param dispatcher must run one task at a time: it is what guards [inFlight].
 */
internal class DefaultAppReviewRequester(
    private val gateway: AppReviewGateway,
    private val scope: CoroutineScope,
    private val dispatcher: CoroutineDispatcher
) : AppReviewRequester {
    private var inFlight: Deferred<AppResult<Unit, AppReviewError>>? = null

    override suspend fun requestReview(): AppResult<Unit, AppReviewError> =
        withContext(dispatcher) {
            val request =
                inFlight?.takeIf { it.isActive }
                    ?: scope.async(dispatcher) { callGateway() }.also { inFlight = it }
            try {
                request.await()
            } catch (e: CancellationException) {
                // Rethrows when this caller was cancelled. Otherwise only the shared request was.
                currentCoroutineContext().ensureActive()
                PrintLogger.w(TAG, "review request cancelled: $e")
                AppResult.Failure(AppReviewError.Unknown)
            }
        }

    private suspend fun callGateway(): AppResult<Unit, AppReviewError> =
        try {
            gateway.requestReview()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            PrintLogger.w(TAG, "review request failed: $e")
            AppResult.Failure(AppReviewError.Unknown)
        }

    private companion object {
        const val TAG = "AppReviewRequester"
    }
}