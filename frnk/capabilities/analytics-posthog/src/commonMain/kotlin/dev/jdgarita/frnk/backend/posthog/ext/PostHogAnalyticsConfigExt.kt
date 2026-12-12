package dev.jdgarita.frnk.backend.posthog.ext

import com.posthog.kmp.PersonProfiles
import com.posthog.kmp.PostHogConfig
import dev.jdgarita.frnk.backend.posthog.PostHogAnalyticsConfig
import dev.jdgarita.frnk.backend.posthog.platformBeforeSend

/** The SDK setup for this config: the host's values, plus the SDK choices frnk makes for every app. */
internal fun PostHogAnalyticsConfig.toPostHogConfig(): PostHogConfig {
    val config = this
    return PostHogConfig(config.apiKey) {
        // The builder's properties have the same names as frnk's, so always read from `config`.
        host = config.host
        debug = config.debug
        optOut = config.optOut
        captureApplicationLifecycleEvents = config.captureApplicationLifecycleEvents
        // Screens come through AnalyticsTracker.screen; the SDK's Activity-based capture
        // sees one Activity in a Compose app and would report nothing useful.
        captureScreenViews = false
        // Off: posthog-android's default records every opened deep link as a
        // `Deep Link Opened` event carrying the full URL and its query parameters —
        // a web-purchase redemption link's one-time token among them — and screens
        // and the host's own events are all the toolkit reports. Android-only in the SDK.
        captureDeepLinks = false
        // Anonymous events create no person until identify(); the toolkit identifies
        // with the app's anonymous id at bootstrap, which merges them in.
        personProfiles = PersonProfiles.IDENTIFIED_ONLY
        // Off: a survey is UI that PostHog shows over the host's screens, and frnk offers none.
        surveys = false
        // Off: frnk reads no feature flags, so loading them at every launch is a wasted request.
        preloadFeatureFlags = false
        beforeSend = platformBeforeSend
    }
}