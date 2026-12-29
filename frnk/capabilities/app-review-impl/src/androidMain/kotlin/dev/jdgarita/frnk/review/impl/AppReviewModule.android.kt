package dev.jdgarita.frnk.review.impl

import android.app.Application
import com.google.android.play.core.review.ReviewManagerFactory
import dev.jdgarita.frnk.di.DatabaseContext
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val platformAppReviewModule: Module =
    module {
        // Created at start: a tracker registered after the first Activity resumed would not see it.
        // It outlives the graph on purpose, so there is no onClose.
        single(createdAtStart = true) {
            ForegroundActivityTracker.of(DatabaseContext.application.applicationContext as Application)
        }
        single<AppReviewGateway> {
            PlayAppReviewGateway(
                reviewManager = ReviewManagerFactory.create(DatabaseContext.application),
                activityTracker = get()
            )
        }
    }