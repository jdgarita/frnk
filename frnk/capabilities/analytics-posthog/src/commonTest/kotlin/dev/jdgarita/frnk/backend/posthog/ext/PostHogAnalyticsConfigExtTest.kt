package dev.jdgarita.frnk.backend.posthog.ext

import com.posthog.kmp.PersonProfiles
import dev.jdgarita.frnk.backend.posthog.PostHogAnalyticsConfig
import dev.jdgarita.frnk.backend.posthog.platformBeforeSend
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PostHogAnalyticsConfigExtTest {
    @Test
    fun `the values a host sets pass through`() {
        val config =
            PostHogAnalyticsConfig(
                environment = "debug",
                apiKey = "phc_test",
                host = "https://proxy.example.com",
                debug = true,
                optOut = true,
                captureApplicationLifecycleEvents = false
            ).toPostHogConfig()

        assertEquals("phc_test", config.projectToken)
        assertEquals("https://proxy.example.com", config.host)
        assertTrue(config.debug)
        assertTrue(config.optOut)
        assertFalse(config.captureApplicationLifecycleEvents)
    }

    @Test
    fun `the defaults keep capture on and debug off`() {
        val config = PostHogAnalyticsConfig(environment = "release", apiKey = "phc_test").toPostHogConfig()

        assertEquals(PostHogAnalyticsConfig.DEFAULT_HOST, config.host)
        assertFalse(config.debug)
        assertFalse(config.optOut)
        assertTrue(config.captureApplicationLifecycleEvents)
    }

    @Test
    fun `the SDK features frnk does not use are off`() {
        val config = PostHogAnalyticsConfig(environment = "release", apiKey = "phc_test").toPostHogConfig()

        assertFalse(config.captureScreenViews)
        assertFalse(config.captureDeepLinks)
        assertFalse(config.surveys)
        assertFalse(config.preloadFeatureFlags)
        assertEquals(PersonProfiles.IDENTIFIED_ONLY, config.personProfiles)
        assertEquals(platformBeforeSend, config.beforeSend)
    }
}