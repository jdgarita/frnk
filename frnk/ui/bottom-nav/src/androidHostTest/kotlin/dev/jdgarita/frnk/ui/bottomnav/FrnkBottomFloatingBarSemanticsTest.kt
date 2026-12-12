package dev.jdgarita.frnk.ui.bottomnav

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import dev.jdgarita.frnk.ui.theme.FrnkIconSource
import dev.jdgarita.frnk.ui.theme.FrnkStringSource
import dev.jdgarita.frnk.ui.theme.FrnkTheme
import dev.jdgarita.frnk.ui.theme.iconNavHome
import dev.jdgarita.frnk.ui.theme.iconNavSettings
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * What TalkBack gets from the Android bar: one node per tab, with its name, the tab role and its selected
 * state, all direct children of one selectable group.
 *
 * The annotations repeat `RobolectricComposeTest` from `:ui-components`, which is not shared across
 * modules. This is the module's only Compose test, so it does not carry another copy of that base.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.LEGACY)
@Config(sdk = [34])
class FrnkBottomFloatingBarSemanticsTest {
    private val names = listOf("Home", "Library", "Settings")

    private val items =
        names.mapIndexed { index, name ->
            FrnkNavBarItem(
                key = name,
                icon = FrnkIconSource.Token(if (index == 0) iconNavHome else iconNavSettings),
                iosSystemIcon = "circle",
                label = FrnkStringSource.Raw(name)
            )
        }

    private fun ComposeUiTest.setBar(
        selectedIndex: Int,
        onItemSelected: (Int) -> Unit = {}
    ) = setContent {
        FrnkTheme {
            FrnkBottomFloatingBar(items = items, selectedIndex = selectedIndex, onItemSelected = onItemSelected)
        }
    }

    @Test
    fun each_tab_is_one_named_node_in_the_group_and_only_one_is_selected() =
        runComposeUiTest {
            setBar(selectedIndex = 1)

            val tabs = onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.SelectableGroup)).onChildren()

            tabs.assertCountEquals(names.size)
            names.forEachIndexed { index, name ->
                tabs[index]
                    .assertContentDescriptionEquals(name)
                    .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
            }
            tabs[0].assertIsNotSelected()
            tabs[1].assertIsSelected()
            tabs[2].assertIsNotSelected()
        }

    @Test
    fun tapping_a_tab_still_reports_its_index_including_the_selected_one() =
        runComposeUiTest {
            val taps = mutableListOf<Int>()
            setBar(selectedIndex = 1, onItemSelected = { taps += it })

            onNodeWithContentDescription("Settings").performClick()
            onNodeWithContentDescription("Library").performClick()

            runOnIdle { assertEquals(listOf(2, 1), taps) }
        }
}