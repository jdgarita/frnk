package dev.jdgarita.frnk.ui.scaffolds

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalUriHandler

/**
 * Returns a callback that opens the app's store listing: Google Play on Android, and the App Store's
 * "write a review" page on iOS. Wire it to
 * [SettingsAction.RateApp][dev.jdgarita.frnk.ui.scaffolds.settings.SettingsAction.RateApp] in the
 * `onEffect` of the [FrnkScreen][dev.jdgarita.frnk.ui.mvi.FrnkScreen] that hosts
 * [FrnkSettingsScreen][dev.jdgarita.frnk.ui.scaffolds.settings.FrnkSettingsScreen], as `SendFeedback` is
 * wired to [rememberFeedbackEmailLauncher].
 *
 * This is what a button uses, not [FrnkAppReviewPrompt]: the store may ignore a request for the in-app
 * prompt, so a button could appear broken. If nothing on the device can open the URL, the callback does
 * nothing.
 *
 * Both values are explicit because a debug build's own package name may not be the published one.
 *
 * @param appStoreId the app's numeric App Store id, with or without the leading `id`.
 * @param androidPackageName the package name published on Google Play.
 */
@Composable
fun rememberStoreListingLauncher(
    appStoreId: String,
    androidPackageName: String
): () -> Unit {
    val uriHandler = LocalUriHandler.current
    return remember(appStoreId, androidPackageName, uriHandler) {
        {
            // openUri throws if no app can open the URL. A missing browser or store must not crash the host.
            runCatching { uriHandler.openUri(storeListingUrl(appStoreId, androidPackageName)) }
        }
    }
}