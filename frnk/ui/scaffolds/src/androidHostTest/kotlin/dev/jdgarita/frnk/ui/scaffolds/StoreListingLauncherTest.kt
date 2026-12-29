package dev.jdgarita.frnk.ui.scaffolds

import android.content.ActivityNotFoundException
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import dev.jdgarita.frnk.ui.atoms.RobolectricComposeTest
import dev.jdgarita.frnk.ui.atoms.setFrnkContent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * [rememberStoreListingLauncher] on Android: the callback opens the Google Play listing of the package
 * only when invoked, survives a [UriHandler] that throws, and follows new parameters.
 */
@OptIn(ExperimentalTestApi::class)
class StoreListingLauncherTest : RobolectricComposeTest() {
    @Test
    fun the_android_listing_is_the_google_play_page_of_the_package() {
        assertEquals(
            "https://play.google.com/store/apps/details?id=dev.example.app",
            storeListingUrl(appStoreId = "123456789", androidPackageName = "dev.example.app")
        )
    }

    /** Google Play is keyed by the package alone, so the App Store id does not change the URL. */
    @Test
    fun the_android_listing_ignores_the_app_store_id() {
        assertEquals(
            storeListingUrl(appStoreId = "123456789", androidPackageName = "dev.example.app"),
            storeListingUrl(appStoreId = "id999", androidPackageName = "dev.example.app")
        )
    }

    @Test
    fun the_launcher_opens_the_play_listing_only_when_invoked() =
        runComposeUiTest {
            val uriHandler = RecordingUriHandler()
            var launch: () -> Unit = {}
            setFrnkContent {
                CompositionLocalProvider(LocalUriHandler provides uriHandler) {
                    launch = rememberStoreListingLauncher(appStoreId = "123456789", androidPackageName = "dev.example.app")
                }
            }
            waitForIdle()
            runOnIdle { assertTrue(uriHandler.opened.isEmpty(), "composing must not open the store: ${uriHandler.opened}") }

            runOnIdle { launch() }
            runOnIdle {
                assertEquals(
                    listOf("https://play.google.com/store/apps/details?id=dev.example.app"),
                    uriHandler.opened
                )
            }
        }

    /** A device with no app that can open the URL must not crash the host. */
    @Test
    fun a_uri_handler_that_throws_does_not_crash_the_launcher() =
        runComposeUiTest {
            val uriHandler = RecordingUriHandler(failure = ActivityNotFoundException())
            var launch: () -> Unit = {}
            setFrnkContent {
                CompositionLocalProvider(LocalUriHandler provides uriHandler) {
                    launch = rememberStoreListingLauncher(appStoreId = "123456789", androidPackageName = "dev.example.app")
                }
            }
            waitForIdle()
            runOnIdle { launch() }
            runOnIdle {
                assertEquals(
                    listOf("https://play.google.com/store/apps/details?id=dev.example.app"),
                    uriHandler.opened,
                    "the launcher must still attempt to open the listing"
                )
            }
        }

    @Test
    fun the_launcher_opens_the_new_package_after_the_parameter_changes() =
        runComposeUiTest {
            val uriHandler = RecordingUriHandler()
            var packageName by mutableStateOf("dev.example.app")
            var launch: () -> Unit = {}
            setFrnkContent {
                CompositionLocalProvider(LocalUriHandler provides uriHandler) {
                    launch = rememberStoreListingLauncher(appStoreId = "123456789", androidPackageName = packageName)
                }
            }
            waitForIdle()
            runOnIdle { packageName = "dev.example.other" }
            waitForIdle()
            runOnIdle { launch() }
            runOnIdle {
                assertEquals(
                    listOf("https://play.google.com/store/apps/details?id=dev.example.other"),
                    uriHandler.opened
                )
            }
        }
}

/** Records every URI the launcher asks to open, and optionally fails the way a missing app does. */
private class RecordingUriHandler(
    private val failure: Throwable? = null
) : UriHandler {
    val opened = mutableListOf<String>()

    override fun openUri(uri: String) {
        opened += uri
        failure?.let { throw it }
    }
}