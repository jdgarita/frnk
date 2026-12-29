package dev.jdgarita.frnk.review.impl

import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val platformAppReviewModule: Module =
    module {
        single<AppReviewGateway> { StoreKitAppReviewGateway() }
    }