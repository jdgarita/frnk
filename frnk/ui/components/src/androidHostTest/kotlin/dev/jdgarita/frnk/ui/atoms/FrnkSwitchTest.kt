package dev.jdgarita.frnk.ui.atoms

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import dev.jdgarita.frnk.ui.haptics.HapticType
import dev.jdgarita.frnk.ui.haptics.LocalFrnkHaptics
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private const val SWITCH_TAG = "switch"

@OptIn(ExperimentalTestApi::class)
class FrnkSwitchTest : RobolectricComposeTest() {
    @Test
    fun checkedState_reportsOn() =
        runComposeUiTest {
            setFrnkContent { FrnkSwitch(state = FrnkSwitchState.Content(checked = true), onCheckedChange = {}) }
            onNode(isToggleable()).assertIsOn()
        }

    @Test
    fun uncheckedState_reportsOff() =
        runComposeUiTest {
            setFrnkContent { FrnkSwitch(state = FrnkSwitchState.Content(checked = false), onCheckedChange = {}) }
            onNode(isToggleable()).assertIsOff()
        }

    @Test
    fun toggling_emitsTheFlippedValue() =
        runComposeUiTest {
            var received: Boolean? = null
            setFrnkContent {
                FrnkSwitch(state = FrnkSwitchState.Content(checked = false), onCheckedChange = { received = it })
            }

            onNode(isToggleable()).performClick()

            assertEquals(true, received)
        }

    @Test
    fun interactive_isASwitchAndFiresOneSelectionHaptic() =
        runComposeUiTest {
            val haptics = RecordingHaptics()
            setFrnkContent {
                CompositionLocalProvider(LocalFrnkHaptics provides haptics) {
                    FrnkSwitch(state = FrnkSwitchState.Content(checked = false), onCheckedChange = {})
                }
            }

            onNode(isToggleable())
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
                .performClick()

            runOnIdle { assertEquals(listOf(HapticType.Selection), haptics.performed) }
        }

    /** `onCheckedChange = null`: the parent is the control, so the switch must add nothing of its own. */
    @Test
    fun displayOnly_hasNoToggleActionSemanticsOrHaptic() =
        runComposeUiTest {
            val haptics = RecordingHaptics()
            setFrnkContent {
                CompositionLocalProvider(LocalFrnkHaptics provides haptics) {
                    FrnkSwitch(
                        state = FrnkSwitchState.Content(checked = true),
                        onCheckedChange = null,
                        modifier = Modifier.testTag(SWITCH_TAG)
                    )
                }
            }

            onNode(isToggleable()).assertDoesNotExist()
            onNode(hasClickAction()).assertDoesNotExist()
            onNodeWithTag(SWITCH_TAG)
                .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Role))
                .performClick()

            runOnIdle { assertEquals(emptyList(), haptics.performed) }
        }

    @Test
    fun disabled_isNotInteractiveAndNeverEmits() =
        runComposeUiTest {
            var received: Boolean? = null
            setFrnkContent {
                FrnkSwitch(
                    state = FrnkSwitchState.Content(checked = false, enabled = false),
                    onCheckedChange = { received = it }
                )
            }

            onNode(isToggleable()).assertIsNotEnabled().performClick()
            // The tap is injected but the disabled toggleable swallows it — no emission.
            // (`toggling_emitsTheFlippedValue` is the positive control proving this harness *does* emit.)
            assertNull(received)
        }

    @Test
    fun skeleton_suppressesInteraction() =
        runComposeUiTest {
            var received: Boolean? = null
            setFrnkContent {
                FrnkSwitch(
                    state = FrnkSwitchState.Skeleton,
                    onCheckedChange = { received = it }
                )
            }

            // The skeleton state renders an inert placeholder — no toggleable node exists to tap.
            onNode(isToggleable()).assertDoesNotExist()
            assertNull(received)
        }
}