package dev.jdgarita.frnk.review

import dev.jdgarita.frnk.utils.AppResult
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Pins the behaviour the fake offers to host tests. */
class FakeAppReviewRequesterTest {
    @Test
    fun succeeds_by_default_and_counts_calls() =
        runTest {
            val requester = FakeAppReviewRequester()
            assertEquals(AppResult.Success(Unit), requester.requestReview())
            assertEquals(AppResult.Success(Unit), requester.requestReview())
            assertEquals(2, requester.calls)
        }

    @Test
    fun returns_the_result_it_is_set_to() =
        runTest {
            val requester = FakeAppReviewRequester()
            requester.result = AppResult.Failure(AppReviewError.StoreUnavailable)
            assertEquals(AppResult.Failure(AppReviewError.StoreUnavailable), requester.requestReview())
            assertEquals(1, requester.calls)
        }
}