package dev.jdgarita.frnk.ui.scaffolds

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalInspectionMode
import dev.jdgarita.frnk.review.AppReviewError
import dev.jdgarita.frnk.review.AppReviewRequester
import dev.jdgarita.frnk.utils.AppResult
import org.koin.compose.koinInject

/**
 * Asks the store (Google Play or the App Store) for its in-app review prompt, once per presentation.
 * It draws nothing itself: the OS owns the prompt and decides whether to show it.
 *
 * Drive it like a [FrnkDialog][dev.jdgarita.frnk.ui.atoms.FrnkDialog]: compose it from ViewModel state
 * after a moment that went well for the user, and drop it from the composition in [onFinished].
 *
 * ```
 * if (state.isReviewPromptVisible) {
 *     FrnkAppReviewPrompt(onFinished = { viewModel.send(MyIntent.ReviewPromptFinished) })
 * }
 * ```
 *
 * Dropping it does not close a prompt that is already on screen. If it leaves the composition before the
 * request ends, [onFinished] is not called. A flag left on asks again when the prompt is composed again.
 *
 * Never show it from a button: the store may show nothing. A "Rate the App" button uses
 * [rememberStoreListingLauncher].
 *
 * Needs `appReviewModule` (`:app-review-impl`) in the Koin graph, and fails with Koin's error without it.
 * In a preview it does nothing.
 *
 * @param onFinished called when the request ends. [AppResult.Success] means only that the store received
 *   the request, never that the prompt was shown or a review was left. Continue the normal flow on both
 *   results.
 */
@Composable
fun FrnkAppReviewPrompt(onFinished: (AppResult<Unit, AppReviewError>) -> Unit) {
    if (LocalInspectionMode.current) return
    FrnkAppReviewPrompt(requester = koinInject(), onFinished = onFinished)
}

/** The prompt over an explicit [requester], so a test can pass a fake. */
@Composable
internal fun FrnkAppReviewPrompt(
    requester: AppReviewRequester,
    onFinished: (AppResult<Unit, AppReviewError>) -> Unit
) {
    val currentOnFinished by rememberUpdatedState(onFinished)
    // Keyed on nothing: a recomposition never asks the store again.
    LaunchedEffect(Unit) {
        // Suspend first, then read currentOnFinished: in one expression it would be read before the request.
        val result = requester.requestReview()
        currentOnFinished(result)
    }
}