package dev.jdgarita.frnk.review

import dev.jdgarita.frnk.utils.AppResult

/**
 * In-memory [AppReviewRequester] for host tests (the `FakeLocalNotificationScheduler` pattern): returns
 * [result] on every call and records how many calls were made.
 */
class FakeAppReviewRequester(
    var result: AppResult<Unit, AppReviewError> = AppResult.Success(Unit)
) : AppReviewRequester {
    var calls = 0
        private set

    override suspend fun requestReview(): AppResult<Unit, AppReviewError> {
        calls++
        return result
    }
}