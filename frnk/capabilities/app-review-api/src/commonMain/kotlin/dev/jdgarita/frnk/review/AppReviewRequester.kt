package dev.jdgarita.frnk.review

import dev.jdgarita.frnk.utils.AppResult

/**
 * Asks the platform store (Google Play or the App Store) to show its in-app review prompt. Bound by
 * `appReviewModule` (`:app-review-impl`).
 *
 * Call it after a moment that went well for the user. Do **not** call it from a button: the store may
 * show nothing, and Apple's guidance forbids it. A "Rate the App" button opens the store listing instead.
 */
interface AppReviewRequester {
    /**
     * Hand a review request to the store.
     *
     * [AppResult.Success] means only that the store received the request. It never means that the
     * prompt was shown or that the user left a review: the stores limit how often the prompt appears
     * and do not report either fact.
     *
     * On Android the call returns when Play's review flow ends or the app resumes. On iOS it returns
     * immediately, possibly with the prompt still visible.
     *
     * Continue the app's normal flow on success and on failure.
     */
    suspend fun requestReview(): AppResult<Unit, AppReviewError>
}