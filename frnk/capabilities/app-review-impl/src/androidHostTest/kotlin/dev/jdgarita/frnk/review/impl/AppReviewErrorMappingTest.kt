package dev.jdgarita.frnk.review.impl

import com.google.android.play.core.review.model.ReviewErrorCode
import dev.jdgarita.frnk.review.AppReviewError
import kotlin.test.Test
import kotlin.test.assertEquals

class AppReviewErrorMappingTest {
    @Test
    fun store_not_found_is_store_unavailable() {
        assertEquals(AppReviewError.StoreUnavailable, appReviewErrorFor(ReviewErrorCode.PLAY_STORE_NOT_FOUND))
    }

    @Test
    fun any_other_code_is_unknown() {
        // Any code other than PLAY_STORE_NOT_FOUND.
        assertEquals(AppReviewError.Unknown, appReviewErrorFor(1234))
    }
}