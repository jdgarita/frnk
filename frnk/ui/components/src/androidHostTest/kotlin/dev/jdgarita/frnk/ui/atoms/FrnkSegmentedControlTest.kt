package dev.jdgarita.frnk.ui.atoms

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import dev.jdgarita.frnk.ui.haptics.HapticType
import dev.jdgarita.frnk.ui.haptics.LocalFrnkHaptics
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalTestApi::class)
class FrnkSegmentedControlTest : RobolectricComposeTest() {
    private val options = listOf("System", "Light", "Dark")

    @Test
    fun rendersEveryOptionLabel() =
        runComposeUiTest {
            setFrnkContent {
                FrnkSegmentedControl(
                    state = FrnkSegmentedControlState.Content(options = options, selectedIndex = 0),
                    onOptionSelected = {}
                )
            }
            options.forEach { onNodeWithText(it).assertIsDisplayed() }
        }

    @Test
    fun onlyTheSelectedOption_isReportedAsSelected() =
        runComposeUiTest {
            setFrnkContent {
                FrnkSegmentedControl(
                    state = FrnkSegmentedControlState.Content(options = options, selectedIndex = 1),
                    onOptionSelected = {}
                )
            }

            onNodeWithText("System").assertIsNotSelected()
            onNodeWithText("Light").assertIsSelected()
            onNodeWithText("Dark").assertIsNotSelected()
            options.forEach {
                onNodeWithText(it).assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
            }
        }

    /** A screen reader counts "1 of 3" from the direct children of the group node. */
    @Test
    fun segments_areTheChildrenOfOneSelectableGroup() =
        runComposeUiTest {
            setFrnkContent {
                FrnkSegmentedControl(
                    state = FrnkSegmentedControlState.Content(options = options, selectedIndex = 0),
                    onOptionSelected = {}
                )
            }

            onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.SelectableGroup))
                .onChildren()
                .assertCountEquals(options.size)
                .also { segments -> options.indices.forEach { segments[it].assert(isSelectable()) } }
        }

    @Test
    fun haptic_firesOnlyWhenTheSelectionChanges() =
        runComposeUiTest {
            val haptics = RecordingHaptics()
            setFrnkContent {
                CompositionLocalProvider(LocalFrnkHaptics provides haptics) {
                    FrnkSegmentedControl(
                        state = FrnkSegmentedControlState.Content(options = options, selectedIndex = 1),
                        onOptionSelected = {}
                    )
                }
            }

            onNodeWithText("Light").performClick()
            runOnIdle { assertEquals(emptyList(), haptics.performed) }

            onNodeWithText("Dark").performClick()
            runOnIdle { assertEquals(listOf(HapticType.Selection), haptics.performed) }
        }

    @Test
    fun tappingAnOption_emitsItsIndex() =
        runComposeUiTest {
            var selected: Int? = null
            setFrnkContent {
                FrnkSegmentedControl(
                    state = FrnkSegmentedControlState.Content(options = options, selectedIndex = 0),
                    onOptionSelected = { selected = it }
                )
            }

            onNodeWithText("Dark").performClick()

            assertEquals(2, selected)
        }

    @Test
    fun tappingTheAlreadySelectedOption_stillEmits() =
        runComposeUiTest {
            var selected: Int? = null
            setFrnkContent {
                FrnkSegmentedControl(
                    state = FrnkSegmentedControlState.Content(options = options, selectedIndex = 1),
                    onOptionSelected = { selected = it }
                )
            }

            // The reducer-free atom reports every tap (only the haptic is gated on an actual change).
            onNodeWithText("Light").performClick()

            assertEquals(1, selected)
        }

    @Test
    fun outOfRangeSelectedIndex_staysInteractive() =
        runComposeUiTest {
            var selected: Int? = null
            setFrnkContent {
                FrnkSegmentedControl(
                    // selectedIndex is coerced into bounds; the control must still render + respond.
                    state = FrnkSegmentedControlState.Content(options = options, selectedIndex = 99),
                    onOptionSelected = { selected = it }
                )
            }

            options.forEach { onNodeWithText(it).assertIsDisplayed() }
            onNodeWithText("System").performClick()
            assertEquals(0, selected)
        }

    @Test
    fun disabled_doesNotEmitOnTap() =
        runComposeUiTest {
            var selected: Int? = null
            setFrnkContent {
                FrnkSegmentedControl(
                    state = FrnkSegmentedControlState.Content(options = options, selectedIndex = 0, enabled = false),
                    onOptionSelected = { selected = it }
                )
            }

            onNodeWithText("System").assertIsSelected().assertIsNotEnabled()
            onNodeWithText("Dark").assertIsNotSelected().assertIsNotEnabled().performClick()

            assertNull(selected)
        }

    @Test
    fun skeleton_doesNotEmitOnTap() =
        runComposeUiTest {
            var selected: Int? = null
            setFrnkContent {
                FrnkSegmentedControl(
                    state = FrnkSegmentedControlState.Skeleton,
                    onOptionSelected = { selected = it }
                )
            }

            // The skeleton state renders no option labels, so there is nothing to tap.
            onNodeWithText("Dark").assertDoesNotExist()
            assertNull(selected)
        }
}