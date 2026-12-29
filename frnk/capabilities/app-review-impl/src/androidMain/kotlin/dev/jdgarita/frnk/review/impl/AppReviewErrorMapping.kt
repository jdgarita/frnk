package dev.jdgarita.frnk.review.impl

import com.google.android.play.core.review.model.ReviewErrorCode
import dev.jdgarita.frnk.review.AppReviewError

/** Maps a Play [ReviewErrorCode] to the toolkit's error. */
internal fun appReviewErrorFor(
    @ReviewErrorCode errorCode: Int
): AppReviewError =
    when (errorCode) {
        ReviewErrorCode.PLAY_STORE_NOT_FOUND -> AppReviewError.StoreUnavailable
        else -> AppReviewError.Unknown
    }