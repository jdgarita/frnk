package dev.jdgarita.frnk.ui.scaffolds.settings

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.runComposeUiTest
import com.composeunstyled.ProvideContentColor
import com.composeunstyled.theme.Theme
import dev.jdgarita.frnk.ui.atoms.FrnkTopAppBarState
import dev.jdgarita.frnk.ui.atoms.RobolectricComposeTest
import dev.jdgarita.frnk.ui.atoms.setFrnkContent
import dev.jdgarita.frnk.ui.contract.FrnkComponents
import dev.jdgarita.frnk.ui.contract.FrnkTextRole
import dev.jdgarita.frnk.ui.contract.FrnkTextTone
import dev.jdgarita.frnk.ui.contract.ProvideFrnkComponents
import dev.jdgarita.frnk.ui.contract.TextSpy
import dev.jdgarita.frnk.ui.contract.assertSite
import dev.jdgarita.frnk.ui.theme.Appearance
import dev.jdgarita.frnk.ui.theme.FrnkIconSource
import dev.jdgarita.frnk.ui.theme.FrnkStringSource
import dev.jdgarita.frnk.ui.theme.colorOnPrimaryContainer
import dev.jdgarita.frnk.ui.theme.colors
import dev.jdgarita.frnk.ui.theme.iconNotifications
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull

/**
 * The text sites of the Settings scaffold that the contracts moved: each row title, subtitle, status pill, footer
 * line and version reaches a replaced text renderer with the role and tone the plan gives it. The clickable row
 * keeps its name and its button role while the renderer draws its text.
 */
@OptIn(ExperimentalTestApi::class)
class FrnkSettingsContractTest : RobolectricComposeTest() {
    private fun settingsWith(vararg rows: SettingsRowState) =
        SettingsScreenState(
            topBar = FrnkTopAppBarState(title = FrnkStringSource.Raw("")),
            sections = listOf(SettingsSectionState(rows = rows.toList()))
        )

    private val clickable =
        SettingsClickableRowState(
            id = "about",
            icon = FrnkIconSource.Token(iconNotifications),
            title = FrnkStringSource.Raw("About"),
            subtitle = FrnkStringSource.Raw("About sub"),
            action = SettingsAction.Custom("about")
        )

    @Test
    fun rowTitles_areRowTitleInherit_andSubtitles_areCaptionMuted() =
        runComposeUiTest {
            val text = TextSpy()
            setFrnkContent {
                ProvideFrnkComponents(components = FrnkComponents(text = text)) {
                    SettingsScreenContent(
                        modifier = Modifier,
                        state =
                            settingsWith(
                                SettingsThemeRowState(
                                    title = FrnkStringSource.Raw("Appearance"),
                                    selected = Appearance.System,
                                    optionLabels = listOf("System", "Light", "Dark").map { FrnkStringSource.Raw(it) }
                                ),
                                clickable,
                                SettingsToggleRowState(
                                    id = "reminders",
                                    icon = FrnkIconSource.Token(iconNotifications),
                                    title = FrnkStringSource.Raw("Reminders"),
                                    subtitle = FrnkStringSource.Raw("Reminders sub"),
                                    checked = true
                                )
                            ),
                        onIntent = {}
                    )
                }
            }
            waitForIdle()

            text.seen.assertSite("Appearance", FrnkTextRole.RowTitle, FrnkTextTone.Inherit)
            text.seen.assertSite("About", FrnkTextRole.RowTitle, FrnkTextTone.Inherit)
            text.seen.assertSite("About sub", FrnkTextRole.Caption, FrnkTextTone.Muted)
            text.seen.assertSite("Reminders", FrnkTextRole.RowTitle, FrnkTextTone.Inherit)
            text.seen.assertSite("Reminders sub", FrnkTextRole.Caption, FrnkTextTone.Muted)
        }

    @Test
    fun statusPill_isFootnoteInherit_andKeepsItsPrimaryContainerColor_underAnotherContentColor() =
        runComposeUiTest {
            val text = TextSpy()
            var expectedPillColor: Color? = null
            setFrnkContent {
                ProvideContentColor(Color.Red) {
                    expectedPillColor = Theme[colors][colorOnPrimaryContainer]
                    ProvideFrnkComponents(components = FrnkComponents(text = text)) {
                        SettingsScreenContent(
                            modifier = Modifier,
                            state =
                                settingsWith(
                                    SettingsStatusRowState(
                                        id = "plan",
                                        icon = FrnkIconSource.Token(iconNotifications),
                                        title = FrnkStringSource.Raw("Plan"),
                                        badge = FrnkStringSource.Raw("PRO")
                                    )
                                ),
                            onIntent = {}
                        )
                    }
                }
            }
            waitForIdle()

            text.seen.assertSite("PRO", FrnkTextRole.Footnote, FrnkTextTone.Inherit)
            val drawn = assertNotNull(text.contentColors["PRO"])
            assertEquals(expectedPillColor, drawn, "the pill keeps colorOnPrimaryContainer")
            assertNotEquals(Color.Red, drawn, "the pill ignores the ambient content color")
        }

    @Test
    fun footer_textIsCaptionMuted_andVersionIsFootnoteMuted() =
        runComposeUiTest {
            val text = TextSpy()
            setFrnkContent {
                ProvideFrnkComponents(components = FrnkComponents(text = text)) {
                    SettingsFooter(
                        footer =
                            SettingsFooterState(
                                text = FrnkStringSource.Raw("Footer text"),
                                version = FrnkStringSource.Raw("1.2.3")
                            ),
                        onVersionTap = {}
                    )
                }
            }
            waitForIdle()

            text.seen.assertSite("Footer text", FrnkTextRole.Caption, FrnkTextTone.Muted)
            text.seen.assertSite("1.2.3", FrnkTextRole.Footnote, FrnkTextTone.Muted)
        }

    @Test
    fun clickableRow_keepsItsNameAndButtonRole_withAReplacedTextRenderer() =
        runComposeUiTest {
            setFrnkContent {
                ProvideFrnkComponents(components = FrnkComponents(text = TextSpy())) {
                    SettingsScreenContent(
                        modifier = Modifier,
                        state = settingsWith(clickable),
                        onIntent = {}
                    )
                }
            }
            waitForIdle()

            onNode(hasClickAction())
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
                .assertTextEquals("About", "About sub")
        }
}