package dev.jdgarita.frnk.ui.contract

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.text.style.TextAlign
import dev.jdgarita.frnk.ui.atoms.FrnkHeadlineAction
import dev.jdgarita.frnk.ui.atoms.FrnkHeadlineBadge
import dev.jdgarita.frnk.ui.atoms.FrnkHeadlineTopBar
import dev.jdgarita.frnk.ui.atoms.FrnkHeadlineTopBarState
import dev.jdgarita.frnk.ui.atoms.FrnkHeadlineTrailing
import dev.jdgarita.frnk.ui.atoms.FrnkIconState
import dev.jdgarita.frnk.ui.atoms.FrnkSegmentedControl
import dev.jdgarita.frnk.ui.atoms.FrnkSegmentedControlState
import dev.jdgarita.frnk.ui.atoms.FrnkText
import dev.jdgarita.frnk.ui.atoms.FrnkTextState
import dev.jdgarita.frnk.ui.atoms.FrnkTopAppBar
import dev.jdgarita.frnk.ui.atoms.FrnkTopAppBarState
import dev.jdgarita.frnk.ui.atoms.RobolectricComposeTest
import dev.jdgarita.frnk.ui.molecules.FrnkEmptyState
import dev.jdgarita.frnk.ui.molecules.FrnkEmptyStateState
import dev.jdgarita.frnk.ui.molecules.FrnkLabeledValue
import dev.jdgarita.frnk.ui.molecules.FrnkLabeledValueOrientation
import dev.jdgarita.frnk.ui.molecules.FrnkLabeledValueState
import dev.jdgarita.frnk.ui.molecules.FrnkListRow
import dev.jdgarita.frnk.ui.molecules.FrnkListRowState
import dev.jdgarita.frnk.ui.organisms.FrnkProfileHeader
import dev.jdgarita.frnk.ui.organisms.FrnkProfileHeaderState
import dev.jdgarita.frnk.ui.organisms.FrnkSectionCard
import dev.jdgarita.frnk.ui.theme.FrnkIconSource
import dev.jdgarita.frnk.ui.theme.FrnkStringSource
import dev.jdgarita.frnk.ui.theme.FrnkTheme
import dev.jdgarita.frnk.ui.theme.iconSearch
import kotlin.test.Test

/**
 * The text and button sites of `:ui-components` that the contracts moved: each one hands its text to the
 * replaced renderer with the role and the tone the plan gives it, and with the line limit and alignment it had
 * before the move. The empty state's action goes through the button renderer with High emphasis and Accent tone.
 */
@OptIn(ExperimentalTestApi::class)
class FrnkComponentSitesTest : RobolectricComposeTest() {
    private val pro =
        FrnkHeadlineBadge(
            key = "pro",
            label = FrnkStringSource.Raw("PRO"),
            contentDescription = FrnkStringSource.Raw("Upgrade to Pro")
        )

    @Test
    fun headlineTopBar_titleAndSearchPlaceholderAreScreenTitle_andTheBadgeIsFootnote() =
        runComposeUiTest {
            val text = TextSpy()
            setComponents(FrnkComponents(text = text)) {
                Column {
                    FrnkHeadlineTopBar(state = headline(title = "Headline title", badge = pro), onActionClick = {})
                    FrnkHeadlineTopBar(state = headline(title = "Headline placeholder", searching = true), onActionClick = {})
                }
            }

            text.seen.assertSite("Headline title", FrnkTextRole.ScreenTitle, FrnkTextTone.Inherit, maxLines = 1)
            text.seen.assertSite("Headline placeholder", FrnkTextRole.ScreenTitle, FrnkTextTone.Muted, maxLines = 1)
            text.seen.assertSite("PRO", FrnkTextRole.Footnote, FrnkTextTone.Inherit, maxLines = 1)
        }

    @Test
    fun topAppBar_titleIsTitleInherit_andTheSearchPlaceholderIsBodyMuted() =
        runComposeUiTest {
            val text = TextSpy()
            setComponents(FrnkComponents(text = text)) {
                Column {
                    FrnkTopAppBar(state = FrnkTopAppBarState(title = FrnkStringSource.Raw("Bar title")))
                    FrnkTopAppBar(
                        state =
                            FrnkTopAppBarState(
                                title = FrnkStringSource.Raw("Bar search"),
                                isSearchActive = true,
                                searchPlaceholder = "Find things"
                            )
                    )
                }
            }

            text.seen.assertSite("Bar title", FrnkTextRole.Title, FrnkTextTone.Inherit, maxLines = 1)
            text.seen.assertSite("Find things", FrnkTextRole.Body, FrnkTextTone.Muted, maxLines = 1)
        }

    @Test
    fun segmentedControl_theSelectedLabelIsStrong_andTheOthersAreMuted() =
        runComposeUiTest {
            val text = TextSpy()
            setComponents(FrnkComponents(text = text)) {
                FrnkSegmentedControl(
                    state = FrnkSegmentedControlState.Content(options = listOf("Light", "Dark"), selectedIndex = 0),
                    onOptionSelected = {}
                )
            }

            text.seen.assertSite("Light", FrnkTextRole.ButtonLabel, FrnkTextTone.Strong, maxLines = 1, textAlign = TextAlign.Center)
            text.seen.assertSite("Dark", FrnkTextRole.ButtonLabel, FrnkTextTone.Muted, maxLines = 1, textAlign = TextAlign.Center)
        }

    @Test
    fun emptyState_titleIsTitleInherit_andTheBodyIsBodyMuted() =
        runComposeUiTest {
            val text = TextSpy()
            setComponents(FrnkComponents(text = text)) {
                FrnkEmptyState(state = emptyState(), onActionClick = {})
            }

            text.seen.assertSite("Empty title", FrnkTextRole.Title, FrnkTextTone.Inherit, textAlign = TextAlign.Center)
            text.seen.assertSite("Empty body", FrnkTextRole.Body, FrnkTextTone.Muted, textAlign = TextAlign.Center)
            // The default button draws its label through the text renderer as well.
            text.seen.assertSite("Empty action", FrnkTextRole.ButtonLabel, FrnkTextTone.Inherit)
        }

    @Test
    fun emptyState_actionIsHighAccent_andIsDrawnByTheReplacedButtonRenderer() =
        runComposeUiTest {
            val buttons = ButtonSpy()
            setComponents(FrnkComponents(button = buttons)) {
                FrnkEmptyState(state = emptyState(), onActionClick = {})
            }

            buttons.seen.assertButton("Empty action", FrnkButtonEmphasis.High, FrnkButtonTone.Accent)
            onNodeWithText("replaced Empty action").assertExists()
        }

    @Test
    fun labeledValue_captionIsMutedAndMetricIsInherit_inBothOrientations() =
        runComposeUiTest {
            val text = TextSpy()
            setComponents(FrnkComponents(text = text)) {
                Column {
                    FrnkLabeledValue(state = FrnkLabeledValueState.Content(label = "Inline label", value = "Inline value"))
                    FrnkLabeledValue(
                        state =
                            FrnkLabeledValueState.Content(
                                label = "Stacked label",
                                value = "Stacked value",
                                orientation = FrnkLabeledValueOrientation.Stacked
                            )
                    )
                }
            }

            text.seen.assertSite("Inline label", FrnkTextRole.Caption, FrnkTextTone.Muted)
            text.seen.assertSite("Inline value", FrnkTextRole.Metric, FrnkTextTone.Inherit, textAlign = TextAlign.End)
            text.seen.assertSite("Stacked label", FrnkTextRole.Caption, FrnkTextTone.Muted)
            text.seen.assertSite("Stacked value", FrnkTextRole.Metric, FrnkTextTone.Inherit)
        }

    @Test
    fun listRow_titleIsRowTitleInherit_andTheSubtitleIsCaptionMuted() =
        runComposeUiTest {
            val text = TextSpy()
            setComponents(FrnkComponents(text = text)) {
                FrnkListRow(state = FrnkListRowState.Content(title = "Row title", subtitle = "Row subtitle"))
            }

            text.seen.assertSite("Row title", FrnkTextRole.RowTitle, FrnkTextTone.Inherit)
            text.seen.assertSite("Row subtitle", FrnkTextRole.Caption, FrnkTextTone.Muted)
        }

    @Test
    fun profileHeader_nameIsTitleInherit_subtitleIsBodySecondaryMuted_andStatsKeepTheirRoles() =
        runComposeUiTest {
            val text = TextSpy()
            setComponents(FrnkComponents(text = text)) {
                FrnkProfileHeader(
                    state =
                        FrnkProfileHeaderState.Content(
                            name = "Profile name",
                            avatar = FrnkIconState.Content(icon = FrnkIconSource.Token(iconSearch), contentDescription = null),
                            subtitle = "Profile subtitle",
                            stats = listOf(FrnkLabeledValueState.Content(label = "Stat label", value = "Stat value"))
                        )
                )
            }

            text.seen.assertSite("Profile name", FrnkTextRole.Title, FrnkTextTone.Inherit)
            text.seen.assertSite("Profile subtitle", FrnkTextRole.BodySecondary, FrnkTextTone.Muted)
            text.seen.assertSite("Stat label", FrnkTextRole.Caption, FrnkTextTone.Muted)
            text.seen.assertSite("Stat value", FrnkTextRole.Metric, FrnkTextTone.Inherit)
        }

    @Test
    fun sectionCard_titleIsSectionTitleMuted_andFootnoteIsFootnoteMuted_andBothArriveUntransformed() =
        runComposeUiTest {
            val text = TextSpy()
            setComponents(FrnkComponents(text = text)) {
                FrnkSectionCard(rows = listOf("Row one"), title = "Section name", footnote = "Section note") { _, item ->
                    FrnkText(state = FrnkTextState.Content(text = item, role = FrnkTextRole.Body))
                }
            }

            // The key is the text as the renderer received it, so an uppercased title would not match.
            text.seen.assertSite("Section name", FrnkTextRole.SectionTitle, FrnkTextTone.Muted)
            text.seen.assertSite("Section note", FrnkTextRole.Footnote, FrnkTextTone.Muted)
        }

    @Test
    fun sectionCard_titleIsAHeading_whenAReplacedRendererDrawsIt() =
        runComposeUiTest {
            setComponents(FrnkComponents(text = TextSpy())) {
                FrnkSectionCard(rows = listOf("Row one"), title = "Section name") { _, item ->
                    FrnkText(state = FrnkTextState.Content(text = item, role = FrnkTextRole.Body))
                }
            }

            onNodeWithText("Section name").assertExists()
            onNode(hasText("Section name") and isHeading()).assertExists()
        }

    @Test
    fun sectionTitle_isUppercase_inTheDefaultRenderer() =
        runComposeUiTest {
            setComponents(FrnkComponents.Default) {
                FrnkSectionCard(rows = listOf("Row one"), title = "Section name") { _, item ->
                    FrnkText(state = FrnkTextState.Content(text = item, role = FrnkTextRole.Body))
                }
            }

            onNodeWithText("SECTION NAME").assertExists()
        }

    private fun ComposeUiTest.setComponents(
        components: FrnkComponents,
        content: @Composable () -> Unit
    ) {
        setContent {
            FrnkTheme {
                ProvideFrnkComponents(components = components, content = content)
            }
        }
        waitForIdle()
    }

    private fun headline(
        title: String,
        badge: FrnkHeadlineBadge? = null,
        searching: Boolean = false
    ) = FrnkHeadlineTopBarState(
        title = FrnkStringSource.Raw(title),
        leading =
            FrnkHeadlineAction(
                key = "menu",
                icon = FrnkIconSource.Token(iconSearch),
                contentDescription = FrnkStringSource.Raw("Menu")
            ),
        badge = badge,
        trailing =
            FrnkHeadlineTrailing.Search(
                isActive = searching,
                query = "",
                openContentDescription = FrnkStringSource.Raw("Search"),
                closeContentDescription = FrnkStringSource.Raw("Close search")
            )
    )

    private fun emptyState() =
        FrnkEmptyStateState(
            icon = FrnkIconState.Content(icon = FrnkIconSource.Token(iconSearch), contentDescription = null),
            title = "Empty title",
            subtitle = "Empty body",
            actionLabel = "Empty action"
        )
}