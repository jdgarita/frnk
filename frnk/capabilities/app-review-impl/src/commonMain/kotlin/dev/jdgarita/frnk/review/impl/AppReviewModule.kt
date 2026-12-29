package dev.jdgarita.frnk.review.impl

import dev.jdgarita.frnk.review.AppReviewRequester
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.koin.core.module.Module
import org.koin.core.module.dsl.onClose
import org.koin.core.module.dsl.withOptions
import org.koin.core.qualifier.named
import org.koin.dsl.module

internal val APP_REVIEW_SCOPE = named("frnkAppReviewScope")

/**
 * Binds [AppReviewRequester] to the platform store: Play In-App Review on Android, StoreKit on iOS.
 *
 * Android needs `DatabaseContext.application` set before Koin starts — `initializeFrnk(context, …)`
 * does it. Start Koin in `Application.onCreate`, so the module sees the first Activity.
 */
val appReviewModule: Module =
    module {
        includes(platformAppReviewModule)
        single<CoroutineScope>(APP_REVIEW_SCOPE) {
            CoroutineScope(SupervisorJob() + Dispatchers.Main)
        } withOptions {
            onClose { scope -> scope?.cancel() }
        }
        single<AppReviewRequester> {
            DefaultAppReviewRequester(
                gateway = get(),
                scope = get(APP_REVIEW_SCOPE),
                dispatcher = Dispatchers.Main
            )
        }
    }

/** Binds [AppReviewGateway] and whatever the platform needs to serve it. */
internal expect val platformAppReviewModule: Module