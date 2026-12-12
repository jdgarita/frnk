package dev.jdgarita.frnk.ui.molecules

import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import dev.jdgarita.frnk.ui.atoms.FrnkSwitch
import dev.jdgarita.frnk.ui.atoms.FrnkSwitchState
import dev.jdgarita.frnk.ui.atoms.RecordingHaptics
import dev.jdgarita.frnk.ui.atoms.RobolectricComposeTest
import dev.jdgarita.frnk.ui.atoms.setFrnkContent
import dev.jdgarita.frnk.ui.haptics.HapticType
import dev.jdgarita.frnk.ui.haptics.LocalFrnkHaptics
import kotlin.test.Test
import kotlin.test.assertEquals

/** What a screen reader gets from a row, and the two ways its KDoc gives to name a switch in `trailing`. */
@OptIn(ExperimentalTestApi::class)
class FrnkListRowTest : RobolectricComposeTest() {
    private val row = FrnkListRowState.Content(title = "Reminders", subtitle = "Once a day")

    private fun hasRole(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

    @Test
    fun clickableRow_isOneNamedButtonWithOneClickHaptic() =
        runComposeUiTest {
            val haptics = RecordingHaptics()
            var clicks = 0
            setFrnkContent {
                CompositionLocalProvider(LocalFrnkHaptics provides haptics) {
                    FrnkListRow(state = row, onClick = { clicks++ })
                }
            }

            onNode(hasClickAction())
                .assert(hasRole(Role.Button))
                .assertTextEquals("Reminders", "Once a day")
                .performClick()

            runOnIdle {
                assertEquals(1, clicks)
                assertEquals(listOf(HapticType.Click), haptics.performed)
            }
        }

    @Test
    fun rowWithoutOnClickOrSwipe_isNotAControl() =
        runComposeUiTest {
            setFrnkContent { FrnkListRow(state = row) }

            onNode(hasClickAction()).assertDoesNotExist()
            onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions)).assertDoesNotExist()
            onNodeWithText("Reminders").assertTextEquals("Reminders")
        }

    @Test
    fun trailingSwitch_takesItsNameFromTheCaller() =
        runComposeUiTest {
            setFrnkContent {
                FrnkListRow(
                    state = row,
                    onClick = {},
                    trailing = {
                        FrnkSwitch(
                            state = FrnkSwitchState.Content(checked = true),
                            onCheckedChange = {},
                            modifier = Modifier.semantics { contentDescription = "Reminders" }
                        )
                    }
                )
            }

            onNode(isToggleable()).assertContentDescriptionEquals("Reminders").assertIsOn()
            onNode(hasRole(Role.Button)).assertTextEquals("Reminders", "Once a day")
        }

    @Test
    fun toggleableRow_withADisplayOnlySwitch_isOneNamedSwitch() =
        runComposeUiTest {
            var received: Boolean? = null
            setFrnkContent {
                FrnkListRow(
                    state = row,
                    modifier = Modifier.toggleable(value = true, role = Role.Switch) { received = it },
                    trailing = { FrnkSwitch(state = FrnkSwitchState.Content(checked = true), onCheckedChange = null) }
                )
            }

            onNode(hasClickAction())
                .assert(hasRole(Role.Switch))
                .assertIsOn()
                .assertTextEquals("Reminders", "Once a day")
                .performClick()

            runOnIdle { assertEquals(false, received) }
        }
}