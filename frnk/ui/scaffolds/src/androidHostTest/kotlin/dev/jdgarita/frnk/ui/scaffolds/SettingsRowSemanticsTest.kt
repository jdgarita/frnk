package dev.jdgarita.frnk.ui.scaffolds

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.jdgarita.frnk.ui.atoms.FrnkTopAppBarState
import dev.jdgarita.frnk.ui.atoms.RobolectricComposeTest
import dev.jdgarita.frnk.ui.atoms.setFrnkContent
import dev.jdgarita.frnk.ui.haptics.HapticFeedback
import dev.jdgarita.frnk.ui.haptics.HapticType
import dev.jdgarita.frnk.ui.haptics.LocalFrnkHaptics
import dev.jdgarita.frnk.ui.scaffolds.settings.SettingsAction
import dev.jdgarita.frnk.ui.scaffolds.settings.SettingsClickableRowState
import dev.jdgarita.frnk.ui.scaffolds.settings.SettingsFooter
import dev.jdgarita.frnk.ui.scaffolds.settings.SettingsFooterState
import dev.jdgarita.frnk.ui.scaffolds.settings.SettingsIntent
import dev.jdgarita.frnk.ui.scaffolds.settings.SettingsRowState
import dev.jdgarita.frnk.ui.scaffolds.settings.SettingsScreenContent
import dev.jdgarita.frnk.ui.scaffolds.settings.SettingsScreenState
import dev.jdgarita.frnk.ui.scaffolds.settings.SettingsSectionState
import dev.jdgarita.frnk.ui.scaffolds.settings.SettingsThemeRowState
import dev.jdgarita.frnk.ui.scaffolds.settings.SettingsToggleRowState
import dev.jdgarita.frnk.ui.theme.Appearance
import dev.jdgarita.frnk.ui.theme.FrnkIconSource
import dev.jdgarita.frnk.ui.theme.FrnkStringSource
import dev.jdgarita.frnk.ui.theme.iconNotifications
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * What a screen reader and a tap get from each Settings row. A toggle row is one control: the row is the
 * switch, named by its own text, and the drawn `FrnkSwitch` adds no second node.
 */
@OptIn(ExperimentalTestApi::class)
class SettingsRowSemanticsTest : RobolectricComposeTest() {
    private class RecordingHaptics : HapticFeedback {
        val performed = mutableListOf<HapticType>()

        override val isEnabled = MutableStateFlow(true)

        override fun setEnabled(enabled: Boolean) {
            isEnabled.value = enabled
        }

        override fun perform(type: HapticType) {
            performed += type
        }
    }

    private val haptics = RecordingHaptics()
    private val intents = mutableListOf<SettingsIntent>()

    private fun toggleRow(
        checked: Boolean,
        subtitle: FrnkStringSource? = null
    ) = SettingsToggleRowState(
        id = "reminders",
        icon = FrnkIconSource.Token(iconNotifications),
        title = FrnkStringSource.Raw("Reminders"),
        subtitle = subtitle,
        checked = checked
    )

    private fun ComposeUiTest.setRow(row: SettingsRowState) =
        setFrnkContent {
            CompositionLocalProvider(LocalFrnkHaptics provides haptics) {
                SettingsScreenContent(
                    modifier = Modifier,
                    state =
                        SettingsScreenState(
                            topBar = FrnkTopAppBarState(title = FrnkStringSource.Raw("")),
                            sections = listOf(SettingsSectionState(rows = listOf(row)))
                        ),
                    onIntent = { intents += it }
                )
            }
        }

    @Test
    fun a_toggle_row_is_one_switch_named_by_its_title_and_subtitle() =
        runComposeUiTest {
            setRow(toggleRow(checked = true, subtitle = FrnkStringSource.Raw("Once a day")))

            // `onNode` fails unless exactly one node matches.
            onNode(hasClickAction())
                .assert(isToggleable())
                .assertIsOn()
                .assertTextEquals("Reminders", "Once a day")
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
        }

    @Test
    fun tapping_the_title_toggles_once_with_one_haptic() =
        runComposeUiTest {
            setRow(toggleRow(checked = false))

            onNodeWithText("Reminders", useUnmergedTree = true).performTouchInput { click() }

            runOnIdle {
                assertEquals(listOf<SettingsIntent>(SettingsIntent.ToggleChanged("reminders", true)), intents)
                assertEquals(listOf(HapticType.Selection), haptics.performed)
            }
        }

    @Test
    fun tapping_the_drawn_switch_toggles_once_with_one_haptic() =
        runComposeUiTest {
            setRow(toggleRow(checked = true))

            // The switch is the last thing in the row: 44dp wide, inside the row's end padding.
            onNode(isToggleable()).performTouchInput { click(centerRight.copy(x = width - 36.dp.toPx())) }

            runOnIdle {
                assertEquals(listOf<SettingsIntent>(SettingsIntent.ToggleChanged("reminders", false)), intents)
                assertEquals(listOf(HapticType.Selection), haptics.performed)
            }
        }

    @Test
    fun an_unchecked_toggle_row_reports_off() =
        runComposeUiTest {
            setRow(toggleRow(checked = false))

            onNodeWithText("Reminders").assertIsOff()
        }

    @Test
    fun a_clickable_row_is_one_named_button() =
        runComposeUiTest {
            setRow(
                SettingsClickableRowState(
                    id = "about",
                    icon = FrnkIconSource.Token(iconNotifications),
                    title = FrnkStringSource.Raw("About"),
                    action = SettingsAction.Custom("about")
                )
            )

            onNode(isToggleable()).assertDoesNotExist()
            onNode(hasClickAction())
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
                .assertTextEquals("About")
                .performClick()

            runOnIdle {
                assertEquals(
                    listOf<SettingsIntent>(SettingsIntent.RowClicked(SettingsAction.Custom("about"))),
                    intents
                )
                assertEquals(emptyList(), haptics.performed)
            }
        }

    @Test
    fun the_theme_row_title_is_a_heading() =
        runComposeUiTest {
            setRow(
                SettingsThemeRowState(
                    title = FrnkStringSource.Raw("Appearance"),
                    selected = Appearance.System,
                    optionLabels = listOf("System", "Light", "Dark").map { FrnkStringSource.Raw(it) }
                )
            )

            onNode(isHeading()).assertTextEquals("Appearance")
        }

    /** A hidden gesture, so it gets no button role, but a screen reader can still reach it. */
    @Test
    fun the_footer_version_is_a_click_without_a_role() =
        runComposeUiTest {
            var taps = 0
            setFrnkContent {
                SettingsFooter(
                    footer =
                        SettingsFooterState(
                            text = FrnkStringSource.Raw("Made with care"),
                            version = FrnkStringSource.Raw("1.0")
                        ),
                    onVersionTap = { taps++ }
                )
            }

            onNodeWithText("1.0")
                .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Role))
                .performClick()

            runOnIdle { assertEquals(1, taps) }
        }
}