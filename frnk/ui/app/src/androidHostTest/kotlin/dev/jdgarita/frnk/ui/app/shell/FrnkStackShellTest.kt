package dev.jdgarita.frnk.ui.app.shell

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.ComponentDialog
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.AndroidComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runAndroidComposeUiTest
import androidx.compose.ui.test.runEmptyComposeUiTest
import androidx.compose.ui.test.waitUntilDoesNotExist
import androidx.compose.ui.test.waitUntilExactlyOneExists
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.jdgarita.frnk.ui.atoms.RobolectricComposeTest
import dev.jdgarita.frnk.ui.nav.FrnkTabRoute
import dev.jdgarita.frnk.ui.theme.FrnkTheme
import kotlinx.serialization.modules.EmptySerializersModule
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.Robolectric
import org.robolectric.shadows.ShadowDialog
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * [FrnkStackShell]'s host-observable contract: the navigator drives one back stack, sheets present
 * above it and dismiss on back unless they are non-dismissible, back at the root is left to the system,
 * and every presentation of a sheet gets a fresh ViewModel store.
 *
 * The routes are the toolkit's own [FrnkTabRoute]s, which `frnkNestedNavConfig` already registers, so
 * the test declares no `@Serializable` routes of its own.
 */
@OptIn(ExperimentalTestApi::class)
class FrnkStackShellTest : RobolectricComposeTest() {
    class Probe : ViewModel() {
        var cleared = false

        override fun onCleared() {
            cleared = true
        }
    }

    @BeforeTest
    fun startShellKoin() {
        startKoin { modules(frnkShellModule) }
    }

    @AfterTest
    fun stopShellKoin() {
        stopKoin()
    }

    @Test
    fun push_and_back_move_through_the_stack() =
        runAndroidComposeUiTest<ComponentActivity> {
            setShell()
            waitUntilExactlyOneExists(hasTestTag(START_TAG))

            onNodeWithTag(PUSH_TAG).performClick()
            waitUntilExactlyOneExists(hasTestTag(SECOND_TAG))
            waitUntilDoesNotExist(hasTestTag(START_TAG))

            runOnUiThread { activity!!.onBackPressedDispatcher.onBackPressed() }
            waitUntilExactlyOneExists(hasTestTag(START_TAG))
            waitUntilDoesNotExist(hasTestTag(SECOND_TAG))
        }

    @Test
    fun a_presented_sheet_shows_its_content_and_back_dismisses_it() =
        runAndroidComposeUiTest<ComponentActivity> {
            val navigator = setShell()
            waitUntilExactlyOneExists(hasTestTag(START_TAG))

            runOnIdle { navigator().present(SHEET_KEY) }
            waitUntilExactlyOneExists(hasTestTag(SHEET_TAG))

            // The sheet is its own dialog window on Android, so back lands on the dialog's dispatcher.
            val sheetDialog = runOnIdle { ShadowDialog.getLatestDialog() as ComponentDialog }
            runOnUiThread { sheetDialog.onBackPressedDispatcher.onBackPressed() }
            waitUntilDoesNotExist(hasTestTag(SHEET_TAG))
            onNodeWithTag(START_TAG).assertExists()
        }

    @Test
    fun back_at_the_root_with_no_sheet_is_not_claimed() =
        runAndroidComposeUiTest<ComponentActivity> {
            setShell()
            waitUntilExactlyOneExists(hasTestTag(START_TAG))

            runOnIdle {
                assertFalse(
                    activity!!.onBackPressedDispatcher.hasEnabledCallbacks(),
                    "nothing in the shell may claim back at the start route with no sheet up"
                )
            }
        }

    @Test
    fun a_non_dismissible_sheet_survives_back() =
        runAndroidComposeUiTest<ComponentActivity> {
            val navigator = setShell(dismissible = false)
            waitUntilExactlyOneExists(hasTestTag(START_TAG))

            runOnIdle { navigator().present(SHEET_KEY) }
            waitUntilExactlyOneExists(hasTestTag(SHEET_TAG))

            val sheetDialog = runOnIdle { ShadowDialog.getLatestDialog() as ComponentDialog }
            runOnUiThread { sheetDialog.onBackPressedDispatcher.onBackPressed() }
            waitForIdle()
            // Past the ~400ms exit slide a dismissal would have taken.
            mainClock.advanceTimeBy(EXIT_SETTLE_MILLIS)
            waitForIdle()
            onNodeWithTag(SHEET_TAG).assertExists()
            // Nor did back fall through to the host window.
            onNodeWithTag(START_TAG).assertExists()
        }

    /**
     * The host's own dismiss still lowers a non-dismissible sheet: FrnkModalSheet's `canDismiss` veto
     * (which the shell uses to refuse the swipe) never refuses a programmatic hide.
     */
    @Test
    fun the_navigator_lowers_a_non_dismissible_sheet() =
        runAndroidComposeUiTest<ComponentActivity> {
            val navigator = setShell(dismissible = false)
            waitUntilExactlyOneExists(hasTestTag(START_TAG))

            runOnIdle { navigator().present(SHEET_KEY) }
            waitUntilExactlyOneExists(hasTestTag(SHEET_TAG))

            runOnIdle { navigator().dismiss(SHEET_KEY) }
            waitUntilDoesNotExist(hasTestTag(SHEET_TAG))
        }

    /** nav3's NavDisplay throws on an empty back stack, so back at the start route must be a no-op. */
    @Test
    fun navigator_back_at_the_start_route_is_a_no_op() =
        runAndroidComposeUiTest<ComponentActivity> {
            val navigator = setShell()
            waitUntilExactlyOneExists(hasTestTag(START_TAG))

            runOnIdle { navigator().back() }
            waitForIdle()
            onNodeWithTag(START_TAG).assertExists()
        }

    /**
     * Back that reaches the host window (iOS, and any path that bypasses the sheet's own dialog) while a
     * dismissible sheet is up closes the sheet — the shell's fallback handler — and does not pop the stack.
     */
    @Test
    fun host_window_back_dismisses_a_dismissible_sheet_without_popping() =
        runAndroidComposeUiTest<ComponentActivity> {
            val navigator = setShell()
            waitUntilExactlyOneExists(hasTestTag(START_TAG))
            onNodeWithTag(PUSH_TAG).performClick()
            waitUntilExactlyOneExists(hasTestTag(SECOND_TAG))

            runOnIdle { navigator().present(SHEET_KEY) }
            waitUntilExactlyOneExists(hasTestTag(SHEET_TAG))

            runOnUiThread { activity!!.onBackPressedDispatcher.onBackPressed() }
            waitUntilDoesNotExist(hasTestTag(SHEET_TAG))
            onNodeWithTag(SECOND_TAG).assertExists()
        }

    /**
     * A non-dismissible sheet is a hard gate: back that reaches the host window must be swallowed, not
     * fall through to pop the stack underneath it.
     */
    @Test
    fun host_window_back_is_swallowed_by_a_non_dismissible_sheet() =
        runAndroidComposeUiTest<ComponentActivity> {
            val navigator = setShell(dismissible = false)
            waitUntilExactlyOneExists(hasTestTag(START_TAG))
            onNodeWithTag(PUSH_TAG).performClick()
            waitUntilExactlyOneExists(hasTestTag(SECOND_TAG))

            runOnIdle { navigator().present(SHEET_KEY) }
            waitUntilExactlyOneExists(hasTestTag(SHEET_TAG))

            runOnUiThread { activity!!.onBackPressedDispatcher.onBackPressed() }
            waitForIdle()
            mainClock.advanceTimeBy(EXIT_SETTLE_MILLIS)
            waitForIdle()
            onNodeWithTag(SHEET_TAG).assertExists()
            onNodeWithTag(SECOND_TAG).assertExists()
            onNodeWithTag(START_TAG).assertDoesNotExist()
        }

    @Test
    fun duplicate_sheet_keys_are_rejected() {
        assertFailsWith<IllegalArgumentException> {
            runAndroidComposeUiTest<ComponentActivity> {
                setContent {
                    FrnkTheme {
                        FrnkStackShell(
                            startRoute = FrnkTabRoute.Home,
                            hostRoutes = EmptySerializersModule(),
                            sheets =
                                listOf(
                                    FrnkShellSheet(key = SHEET_KEY) {},
                                    FrnkShellSheet(key = SHEET_KEY) {}
                                )
                        ) {
                            entry<FrnkTabRoute.Home> { BasicText(text = "Start") }
                        }
                    }
                }
            }
        }
    }

    @Test
    fun each_presentation_gets_a_fresh_view_model() =
        runAndroidComposeUiTest<ComponentActivity> {
            val seen = mutableListOf<Probe>()
            val navigator = setShell(sheetContent = { seen += viewModel { Probe() } })
            waitUntilExactlyOneExists(hasTestTag(START_TAG))

            runOnIdle { navigator().present(SHEET_KEY) }
            waitUntilExactlyOneExists(hasTestTag(SHEET_TAG))

            // Re-present inside the exit window, before the first presentation has unmounted: the
            // case where an unkeyed store would hand back the previous presentation's ViewModel.
            runOnIdle {
                navigator().dismiss(SHEET_KEY)
                navigator().present(SHEET_KEY)
            }
            waitForIdle()
            waitUntilExactlyOneExists(hasTestTag(SHEET_TAG))

            val first = seen.first()
            val last = seen.last()
            assertNotSame(first, last)
            assertTrue(first.cleared, "the previous presentation's ViewModel is cleared")
        }

    /**
     * One run through a sheet's life across a configuration change: open, recreate the Activity, dismiss,
     * and present again inside the exit window. Driven by a Robolectric `ActivityController` because the
     * harness's own Activity sets its content once and would come back empty; `recreate()` is the
     * framework's relaunch, which carries the Activity's `ViewModelStore` over to the new instance.
     */
    @Test
    fun an_open_sheet_keeps_its_view_model_across_a_configuration_change_and_the_next_one_is_fresh() {
        val seen = mutableListOf<Probe>()
        var navigator: FrnkShellNavigator? = null
        RecreatableActivity.content = {
            TestShell(sheetContent = { seen += viewModel { Probe() } }) { navigator = it }
        }
        try {
            runEmptyComposeUiTest {
                val controller = Robolectric.buildActivity(RecreatableActivity::class.java).setup()
                waitUntilExactlyOneExists(hasTestTag(START_TAG))
                runOnIdle { navigator!!.present(SHEET_KEY) }
                waitUntilExactlyOneExists(hasTestTag(SHEET_TAG))
                val first = seen.last()

                val activity = controller.get()
                val composed = seen.size
                runOnUiThread { controller.recreate() }
                waitUntilExactlyOneExists(hasTestTag(SHEET_TAG))
                assertNotSame(activity, controller.get(), "the Activity must really have been recreated")
                assertTrue(seen.size > composed, "the sheet must have been composed again")
                assertSame(first, seen.last(), "the open sheet keeps its ViewModel")
                assertFalse(first.cleared, "onCleared must not run on a configuration change")

                runOnIdle {
                    navigator!!.dismiss(SHEET_KEY)
                    navigator!!.present(SHEET_KEY)
                }
                waitUntilExactlyOneExists(hasTestTag(SHEET_TAG))
                val second = seen.last()
                assertNotSame(first, second)
                assertTrue(first.cleared, "the previous presentation's ViewModel is cleared")
                assertFalse(second.cleared)

                runOnIdle { navigator!!.dismiss(SHEET_KEY) }
                waitUntilDoesNotExist(hasTestTag(SHEET_TAG))
                waitForIdle()
                assertTrue(second.cleared, "a dismissed sheet clears its ViewModel")

                runOnUiThread { controller.close() }
            }
        } finally {
            RecreatableActivity.content = {}
        }
    }

    /**
     * The recreated Activity never composes the exiting sheet again, so the first presentation's saved store
     * id is left unclaimed. The next presentation must not pick it up.
     */
    @Test
    fun a_sheet_presented_after_a_configuration_change_cut_its_exit_short_gets_a_fresh_view_model() {
        val seen = mutableListOf<Probe>()
        var navigator: FrnkShellNavigator? = null
        RecreatableActivity.content = {
            TestShell(sheetContent = { seen += viewModel { Probe() } }) { navigator = it }
        }
        try {
            runEmptyComposeUiTest {
                val controller = Robolectric.buildActivity(RecreatableActivity::class.java).setup()
                waitUntilExactlyOneExists(hasTestTag(START_TAG))
                runOnIdle { navigator!!.present(SHEET_KEY) }
                waitUntilExactlyOneExists(hasTestTag(SHEET_TAG))
                waitForIdle()
                val first = seen.last()

                // Hold the clock a few frames into the ~400ms exit slide.
                mainClock.autoAdvance = false
                runOnIdle { navigator!!.dismiss(SHEET_KEY) }
                waitForIdle()
                mainClock.advanceTimeBy(EXIT_PROBE_MILLIS)
                waitForIdle()
                onNodeWithTag(SHEET_TAG).assertExists()
                assertFalse(first.cleared, "still sliding out")

                val activity = controller.get()
                val composed = seen.size
                runOnUiThread { controller.recreate() }
                mainClock.autoAdvance = true
                waitUntilExactlyOneExists(hasTestTag(START_TAG))
                waitForIdle()
                assertNotSame(activity, controller.get(), "the Activity must really have been recreated")
                onNodeWithTag(SHEET_TAG).assertDoesNotExist()
                assertEquals(composed, seen.size, "the exiting sheet must not be composed again")
                assertFalse(first.cleared, "cut short, so it stays until the Activity finishes")

                // Asserts on what was composed, not on the sheet staying up: FrnkModalSheet restores its
                // half-finished exit, so this first presentation may close again by itself.
                runOnIdle { navigator!!.present(SHEET_KEY) }
                waitForIdle()
                assertTrue(seen.size > composed, "the new presentation must have been composed")
                assertFalse(first in seen.drop(composed), "the new presentation must not get the earlier ViewModel")

                runOnUiThread { controller.close() }
                assertTrue(first.cleared)
            }
        } finally {
            RecreatableActivity.content = {}
        }
    }

    /**
     * Composes a shell whose start route ([FrnkTabRoute.Home]) has a button pushing [FrnkTabRoute.Settings],
     * with one sheet under [SHEET_KEY]. Returns a getter for the navigator the shell handed its entries.
     */
    private fun AndroidComposeUiTest<ComponentActivity>.setShell(
        dismissible: Boolean = true,
        sheetContent: @Composable () -> Unit = {}
    ): () -> FrnkShellNavigator {
        var captured: FrnkShellNavigator? = null
        setContent { TestShell(dismissible, sheetContent) { captured = it } }
        return { checkNotNull(captured) { "the shell never handed its entries a navigator" } }
    }

    @Composable
    private fun TestShell(
        dismissible: Boolean = true,
        sheetContent: @Composable () -> Unit = {},
        onNavigator: (FrnkShellNavigator) -> Unit
    ) {
        FrnkTheme {
            FrnkStackShell(
                startRoute = FrnkTabRoute.Home,
                hostRoutes = EmptySerializersModule(),
                sheets =
                    listOf(
                        FrnkShellSheet(key = SHEET_KEY, dismissible = dismissible) {
                            Box(modifier = Modifier.fillMaxWidth().height(320.dp).testTag(SHEET_TAG)) {
                                sheetContent()
                            }
                        }
                    )
            ) { navigator ->
                onNavigator(navigator)
                entry<FrnkTabRoute.Home> {
                    Box(modifier = Modifier.testTag(START_TAG)) {
                        BasicText(
                            text = "Push",
                            modifier = Modifier.testTag(PUSH_TAG).clickable { navigator.push(FrnkTabRoute.Settings) }
                        )
                    }
                }
                entry<FrnkTabRoute.Settings> {
                    BasicText(text = "Second", modifier = Modifier.testTag(SECOND_TAG))
                }
            }
        }
    }

    /** Sets its content in `onCreate`, as a host does, so a recreated instance composes it again. */
    class RecreatableActivity : ComponentActivity() {
        override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)
            setContent { content() }
        }

        companion object {
            var content: @Composable () -> Unit = {}
        }
    }

    private companion object {
        const val SHEET_KEY = "sheet"
        const val START_TAG = "FrnkStackShellTest.start"
        const val PUSH_TAG = "FrnkStackShellTest.push"
        const val SECOND_TAG = "FrnkStackShellTest.second"
        const val SHEET_TAG = "FrnkStackShellTest.sheet"
        const val EXIT_PROBE_MILLIS = 64L
        const val EXIT_SETTLE_MILLIS = 1_000L
    }
}