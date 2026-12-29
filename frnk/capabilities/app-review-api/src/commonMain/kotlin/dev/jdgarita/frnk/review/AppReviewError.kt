package dev.jdgarita.frnk.review

import dev.jdgarita.frnk.utils.AppError

/** Typed [AppReviewRequester] failures — never thrown, always returned in an `AppResult.Failure`. */
enum class AppReviewError(
    override val message: String
) : AppError {
    /** The app has no foreground screen to show the prompt on. */
    NotInForeground("The app is not in the foreground"),

    /** The store app is not installed on this device. */
    StoreUnavailable("The app store is not available"),

    /**
     * The store rejected the request or did not answer it in time, an unexpected exception occurred, or the
     * Koin graph is closed.
     */
    Unknown("Couldn't request a review")
}