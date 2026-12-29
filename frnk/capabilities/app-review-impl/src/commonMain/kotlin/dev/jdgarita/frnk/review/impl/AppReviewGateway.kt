package dev.jdgarita.frnk.review.impl

import dev.jdgarita.frnk.review.AppReviewError
import dev.jdgarita.frnk.utils.AppResult

/**
 * The one platform call behind [DefaultAppReviewRequester], which runs it on its own dispatcher (the
 * main thread in production). It may throw: the requester maps an unexpected exception to
 * [AppReviewError.Unknown].
 */
internal interface AppReviewGateway {
    suspend fun requestReview(): AppResult<Unit, AppReviewError>
}