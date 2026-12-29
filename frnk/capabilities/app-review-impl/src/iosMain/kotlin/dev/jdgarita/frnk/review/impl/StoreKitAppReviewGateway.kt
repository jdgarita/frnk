package dev.jdgarita.frnk.review.impl

import dev.jdgarita.frnk.review.AppReviewError
import dev.jdgarita.frnk.review.impl.ext.preferring
import dev.jdgarita.frnk.utils.AppResult
import platform.StoreKit.SKStoreReviewController
import platform.UIKit.UIApplication
import platform.UIKit.UISceneActivationStateForegroundActive
import platform.UIKit.UIWindowScene

/**
 * StoreKit's review prompt. `SKStoreReviewController` is deprecated since iOS 18, but its replacement
 * (`AppStore.requestReview(in:)`) is Swift-only, so Kotlin cannot call it.
 */
internal class StoreKitAppReviewGateway : AppReviewGateway {
    override suspend fun requestReview(): AppResult<Unit, AppReviewError> {
        val scene =
            UIApplication.sharedApplication.connectedScenes
                .mapNotNull { it as? UIWindowScene }
                .filter { it.activationState == UISceneActivationStateForegroundActive }
                .preferring { it.keyWindow != null }
                ?: return AppResult.Failure(AppReviewError.NotInForeground)
        SKStoreReviewController.requestReviewInScene(scene)
        return AppResult.Success(Unit)
    }
}