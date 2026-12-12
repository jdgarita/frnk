package dev.jdgarita.frnk.ui.nav

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.runEmptyComposeUiTest
import androidx.compose.ui.test.waitUntilDoesNotExist
import androidx.compose.ui.test.waitUntilExactlyOneExists
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import dev.jdgarita.frnk.ui.atoms.RobolectricComposeTest
import dev.jdgarita.frnk.ui.scaffolds.sheet.FrnkModalSheet
import dev.jdgarita.frnk.ui.theme.FrnkTheme
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import org.robolectric.Robolectric
import org.robolectric.android.controller.ActivityController
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * The store contract of [FrnkPresentationViewModelStore]: fresh per presentation, retained across a
 * configuration change, cleared when the content leaves for good, never shared.
 *
 * The configuration-change tests do not use the harness's own Activity, because `setContent` there runs
 * once and a recreated Activity would come back empty. They drive a Robolectric [ActivityController], whose
 * `recreate()` is the framework's own relaunch: save state, retain the non-configuration instance (the
 * Activity's `ViewModelStore`), destroy with `isChangingConfigurations`, then create a new instance.
 */
@OptIn(ExperimentalTestApi::class)
class FrnkPresentationViewModelStoreTest : RobolectricComposeTest() {
    class Probe : ViewModel() {
        var cleared = false

        override fun onCleared() {
            cleared = true
        }
    }

    class SavedStateProbe(
        val handle: SavedStateHandle
    ) : ViewModel()

    /** Runs while the Activity is being destroyed, after the last recomposition. */
    private var onDestroy: () -> Unit = {}

    @Test
    fun each_presentation_gets_a_fresh_view_model_and_the_old_one_is_cleared() =
        runComposeUiTest {
            var presentation by mutableStateOf(1)
            val seen = mutableListOf<Probe>()
            setContent {
                key(presentation) {
                    FrnkPresentationViewModelStore { seen += viewModel { Probe() } }
                }
            }
            waitForIdle()
            presentation = 2
            waitForIdle()
            val first = seen.first()
            val last = seen.last()
            assertNotSame(first, last)
            assertTrue(first.cleared)
        }

    @Test
    fun a_configuration_change_keeps_the_view_model() {
        val seen = mutableListOf<Probe>()
        runRecreatableTest(content = { FrnkPresentationViewModelStore { seen += viewModel { Probe() } } }) { controller ->
            val before = seen.single()

            recreate(controller)

            assertSame(before, seen.last(), "the presentation's ViewModel must survive the configuration change")
            assertFalse(before.cleared, "onCleared must not run on a configuration change")
        }
    }

    @Test
    fun content_that_leaves_for_good_clears_its_view_model() {
        var shown by mutableStateOf(true)
        val seen = mutableListOf<Probe>()
        runRecreatableTest(content = {
            if (shown) FrnkPresentationViewModelStore { seen += viewModel { Probe() } }
        }) {
            runOnIdle { shown = false }
            waitForIdle()

            assertTrue(seen.single().cleared)
        }
    }

    @Test
    fun finishing_the_activity_clears_the_view_model() {
        val seen = mutableListOf<Probe>()
        runRecreatableTest(content = { FrnkPresentationViewModelStore { seen += viewModel { Probe() } } }) { controller ->
            runOnUiThread { controller.close() }

            assertTrue(seen.single().cleared)
        }
    }

    /** The same call site with no `key` between the two: leaving clears, so coming back starts over. */
    @Test
    fun content_that_leaves_and_comes_back_after_a_configuration_change_starts_fresh() {
        var shown by mutableStateOf(true)
        val seen = mutableListOf<Probe>()
        runRecreatableTest(content = {
            if (shown) FrnkPresentationViewModelStore { seen += viewModel { Probe() } }
        }) { controller ->
            recreate(controller)
            val first = seen.first()
            assertSame(first, seen.last())

            runOnIdle { shown = false }
            waitForIdle()
            assertTrue(first.cleared, "leaving after a configuration change must still clear")

            runOnIdle { shown = true }
            waitForIdle()
            assertNotSame(first, seen.last())
            assertFalse(seen.last().cleared)
        }
    }

    /** The old presentation is still composed, as during an exit animation, when the new one enters. */
    @Test
    fun a_new_presentation_is_fresh_while_the_old_one_is_still_composed() {
        var presentations by mutableStateOf(listOf(1))
        val seen = mutableMapOf<Int, Probe>()
        runRecreatableTest(content = {
            presentations.forEach { presentation ->
                key(presentation) {
                    FrnkPresentationViewModelStore { seen[presentation] = viewModel { Probe() } }
                }
            }
        }) { controller ->
            recreate(controller)
            val old = seen.getValue(1)

            runOnIdle { presentations = listOf(1, 2) }
            waitForIdle()
            assertNotSame(old, seen.getValue(2))
            assertFalse(old.cleared, "still composed, so still in use")

            runOnIdle { presentations = listOf(2) }
            waitForIdle()
            assertTrue(old.cleared)
            assertFalse(seen.getValue(2).cleared)
        }
    }

    /**
     * Compose folds only `hashCode()` of a `key` into the position hash, and `key(0, 31)` and `key(1, 0)`
     * hash alike, so this also covers keys that differ but collide.
     */
    @Test
    fun presentations_composed_together_never_share_a_store() {
        val keys = listOf(1 to 1, 1 to 2, 0 to 31, 1 to 0)
        val seen = mutableMapOf<Any, Probe>()
        runRecreatableTest(content = {
            keys.forEach { (sheet, presentation) ->
                key(sheet, presentation) {
                    FrnkPresentationViewModelStore { seen[sheet to presentation] = viewModel { Probe() } }
                }
            }
            FrnkPresentationViewModelStore { seen["another call site"] = viewModel { Probe() } }
        }) { controller ->
            val before = seen.toMap()
            assertEquals(keys.size + 1, before.values.toSet().size, "every presentation owns its ViewModel")

            seen.clear()
            recreate(controller)

            assertEquals(before, seen, "each presentation gets its own ViewModel back")
        }
    }

    /**
     * The library's limit: nothing composes the content again, so nothing can tell that it left. The
     * ViewModel stays until the Activity finishes, but no later presentation ever receives it.
     */
    @Test
    fun content_dismissed_during_a_configuration_change_is_cleared_with_the_activity() {
        var presentation by mutableStateOf<Int?>(1)
        val seen = mutableListOf<Probe>()
        runRecreatableTest(content = {
            presentation?.let { key(it) { FrnkPresentationViewModelStore { seen += viewModel { Probe() } } } }
        }) { controller ->
            val orphan = seen.single()
            onDestroy = { presentation = null }
            recreate(controller)
            onDestroy = {}
            assertFalse(orphan.cleared)

            runOnIdle { presentation = 2 }
            waitForIdle()
            assertNotSame(orphan, seen.last())

            runOnUiThread { controller.close() }
            assertTrue(orphan.cleared)
            assertTrue(seen.last().cleared)
        }
    }

    /** The default factory and creation extras come from the host's owner, as in a nav3 entry. */
    @Test
    fun a_saved_state_handle_resolves_and_survives_a_configuration_change() {
        val seen = mutableListOf<SavedStateProbe>()
        runRecreatableTest(content = { FrnkPresentationViewModelStore { seen += viewModel<SavedStateProbe>() } }) { controller ->
            runOnIdle { seen.last().handle["draft"] = "typed" }

            recreate(controller)

            assertSame(seen.first(), seen.last())
            assertEquals("typed", seen.last().handle["draft"])
        }
    }

    /** A new process restores saved state but has no retained store: `rememberSaveable` returns, the handle does not. */
    @Test
    fun a_saved_state_handle_is_not_restored_after_process_death() {
        val seen = mutableListOf<SavedStateProbe>()
        val saved = mutableListOf<String>()
        runRecreatableTest(content = {
            saved += rememberSaveable { "saved ${saved.size}" }
            FrnkPresentationViewModelStore { seen += viewModel<SavedStateProbe>() }
        }) { controller ->
            runOnIdle { seen.last().handle["draft"] = "typed" }
            val bundle = Bundle()
            runOnUiThread { controller.pause().stop().saveInstanceState(bundle) }
            val composed = seen.size

            val relaunched = Robolectric.buildActivity(RecreatableActivity::class.java).setup(bundle)
            waitForIdle()

            assertTrue(seen.size > composed)
            assertEquals(saved.first(), saved.last(), "the saved state must really have been restored")
            assertNotSame(seen.first(), seen.last())
            assertNull(seen.last().handle["draft"])
            runOnUiThread { relaunched.close() }
        }
    }

    /**
     * Composed directly in a nav3 destination, the store follows the destination's own ViewModels: kept
     * while another destination covers it, cleared when it is popped.
     */
    @Test
    fun a_presentation_inside_a_destination_is_cleared_when_the_destination_is_popped() {
        val seen = mutableListOf<Probe>()
        lateinit var backStack: NavBackStack<NavKey>
        runRecreatableTest(content = {
            backStack = rememberFrnkNavBackStack(frnkNestedNavConfig(), FrnkTabRoute.Home)
            FrnkNavDisplay(
                backStack = backStack,
                entryProvider =
                    entryProvider {
                        entry<FrnkTabRoute.Home> {}
                        entry<FrnkTabRoute.Settings> {
                            FrnkPresentationViewModelStore { seen += viewModel { Probe() } }
                        }
                    }
            )
        }) { controller ->
            runOnIdle { backStack.navigateTo(FrnkTabRoute.Settings) }
            waitForIdle()
            val first = seen.last()
            recreate(controller)
            assertSame(first, seen.last())

            runOnIdle { backStack.navigateTo(FrnkTabRoute.Home) }
            waitForIdle()
            assertFalse(first.cleared, "covered, not popped")

            runOnIdle { backStack.back() }
            waitForIdle()
            assertSame(first, seen.last())

            runOnIdle { backStack.back() }
            waitForIdle()
            assertTrue(first.cleared)
        }
    }

    /**
     * Inside a sheet the same destination behaves differently: the sheet's dialog follows the Activity's
     * lifecycle, which stays resumed, so leaving composition reads as leaving for good.
     */
    @Test
    fun a_sheet_inside_a_destination_is_cleared_when_the_destination_is_covered() {
        val seen = mutableListOf<Probe>()
        lateinit var backStack: NavBackStack<NavKey>
        runRecreatableTest(content = {
            backStack = rememberFrnkNavBackStack(frnkNestedNavConfig(), FrnkTabRoute.Home)
            FrnkTheme {
                FrnkNavDisplay(
                    backStack = backStack,
                    entryProvider =
                        entryProvider {
                            entry<FrnkTabRoute.Home> {
                                FrnkModalSheet(visible = true, onDismiss = {}) {
                                    FrnkPresentationViewModelStore {
                                        seen += viewModel { Probe() }
                                        SheetBody()
                                    }
                                }
                            }
                            entry<FrnkTabRoute.Settings> {}
                        }
                )
            }
        }) { controller ->
            waitUntilExactlyOneExists(hasTestTag(SHEET_TAG))
            val first = seen.last()
            recreate(controller)
            waitUntilExactlyOneExists(hasTestTag(SHEET_TAG))
            assertSame(first, seen.last())
            assertFalse(first.cleared)

            runOnIdle { backStack.navigateTo(FrnkTabRoute.Settings) }
            waitUntilDoesNotExist(hasTestTag(SHEET_TAG))
            waitForIdle()
            assertTrue(first.cleared, "covering the destination disposes its sheet")

            runOnIdle { backStack.back() }
            waitUntilExactlyOneExists(hasTestTag(SHEET_TAG))
            assertNotSame(first, seen.last())
        }
    }

    /**
     * A host that derives its key from `visible`, as `docs/HOST_INTEGRATION.md` shows. The second opening
     * matters: a count that restarts would happen to match again on the first one.
     */
    @Test
    fun a_host_that_saves_its_count_and_the_last_seen_visibility_keeps_an_open_sheets_view_model() {
        var visible by mutableStateOf(false)
        val seen = mutableListOf<Probe>()
        runRecreatableTest(content = {
            FrnkTheme {
                HostSheet(visible = visible, onDismiss = { visible = false }) {
                    seen += viewModel { Probe() }
                    SheetBody()
                }
            }
        }) { controller ->
            fun open(): Probe {
                runOnIdle { visible = true }
                waitUntilExactlyOneExists(hasTestTag(SHEET_TAG))
                return seen.last()
            }

            fun close() {
                runOnIdle { visible = false }
                waitUntilDoesNotExist(hasTestTag(SHEET_TAG))
                waitForIdle()
            }

            val first = open()
            close()
            assertTrue(first.cleared)
            val second = open()
            assertNotSame(first, second)

            val composed = seen.size
            recreate(controller)
            waitUntilExactlyOneExists(hasTestTag(SHEET_TAG))
            assertTrue(seen.size > composed, "the sheet must have been composed again")
            assertSame(second, seen.last(), "the open sheet keeps its ViewModel")
            assertFalse(second.cleared)

            close()
            assertTrue(second.cleared)
            assertNotSame(second, open())
            assertFalse(seen.last().cleared)
        }
    }

    @Test
    fun koin_view_model_resolves_in_the_presentation_store() {
        val seen = mutableListOf<Probe>()
        val hostOwned = mutableListOf<Probe>()
        startKoin { modules(module { viewModel { Probe() } }) }
        try {
            runRecreatableTest(content = {
                hostOwned += koinViewModel<Probe>()
                FrnkPresentationViewModelStore { seen += koinViewModel<Probe>() }
            }) { controller ->
                recreate(controller)

                assertSame(seen.first(), seen.last())
                assertNotSame(hostOwned.last(), seen.last())
            }
        } finally {
            stopKoin()
        }
    }

    /** A host's own sheet wrapper: a new presentation starts whenever `visible` turns true. */
    @Composable
    private fun HostSheet(
        visible: Boolean,
        onDismiss: () -> Unit,
        content: @Composable () -> Unit
    ) {
        var presentation by rememberSaveable { mutableIntStateOf(0) }
        var raised by rememberSaveable { mutableStateOf(false) }
        if (visible != raised) {
            raised = visible
            if (visible) presentation++
        }
        FrnkModalSheet(visible = visible, onDismiss = onDismiss) {
            key(presentation) { FrnkPresentationViewModelStore(content) }
        }
    }

    @Composable
    private fun SheetBody() {
        Box(modifier = Modifier.fillMaxWidth().height(320.dp).testTag(SHEET_TAG))
    }

    private fun runRecreatableTest(
        content: @Composable () -> Unit,
        block: ComposeUiTest.(ActivityController<RecreatableActivity>) -> Unit
    ) {
        RecreatableActivity.content = content
        RecreatableActivity.onDestroyed = { onDestroy() }
        try {
            runEmptyComposeUiTest {
                val controller = Robolectric.buildActivity(RecreatableActivity::class.java).setup()
                waitForIdle()
                block(controller)
                if (!controller.get().isDestroyed) runOnUiThread { controller.close() }
            }
        } finally {
            RecreatableActivity.content = {}
            RecreatableActivity.onDestroyed = {}
        }
    }

    private fun ComposeUiTest.recreate(controller: ActivityController<RecreatableActivity>) {
        val before = controller.get()
        runOnUiThread { controller.recreate() }
        waitForIdle()
        assertNotSame(before, controller.get(), "the Activity must really have been recreated")
    }

    /** Sets its content in `onCreate`, as a host does, so a recreated instance composes it again. */
    class RecreatableActivity : ComponentActivity() {
        override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)
            setContent { content() }
        }

        override fun onDestroy() {
            super.onDestroy()
            onDestroyed()
        }

        companion object {
            var content: @Composable () -> Unit = {}
            var onDestroyed: () -> Unit = {}
        }
    }

    private companion object {
        const val SHEET_TAG = "FrnkPresentationViewModelStoreTest.sheet"
    }
}