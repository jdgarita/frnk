package dev.jdgarita.frnk.ui.atoms

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composeunstyled.LocalContentColor
import com.composeunstyled.LocalTextStyle
import com.composeunstyled.theme.ThemeToken
import dev.jdgarita.frnk.ui.contract.FrnkTextRole
import dev.jdgarita.frnk.ui.contract.FrnkTextTone
import dev.jdgarita.frnk.ui.theme.FrnkLetterCase
import dev.jdgarita.frnk.ui.theme.FrnkThemeConfig
import dev.jdgarita.frnk.ui.theme.colorError
import dev.jdgarita.frnk.ui.theme.colorOnSurface
import dev.jdgarita.frnk.ui.theme.colorOnSurfaceVariant
import dev.jdgarita.frnk.ui.theme.colorPrimary
import dev.jdgarita.frnk.ui.theme.colorSuccess
import dev.jdgarita.frnk.ui.theme.colorWarning
import dev.jdgarita.frnk.ui.theme.textRoleBody
import dev.jdgarita.frnk.ui.theme.textRoleBodySecondary
import dev.jdgarita.frnk.ui.theme.textRoleButtonLabel
import dev.jdgarita.frnk.ui.theme.textRoleButtonLabelCompact
import dev.jdgarita.frnk.ui.theme.textRoleCaption
import dev.jdgarita.frnk.ui.theme.textRoleCardTitle
import dev.jdgarita.frnk.ui.theme.textRoleDisplay
import dev.jdgarita.frnk.ui.theme.textRoleEyebrow
import dev.jdgarita.frnk.ui.theme.textRoleFootnote
import dev.jdgarita.frnk.ui.theme.textRoleHeroTitle
import dev.jdgarita.frnk.ui.theme.textRoleMetric
import dev.jdgarita.frnk.ui.theme.textRoleModalTitle
import dev.jdgarita.frnk.ui.theme.textRoleRowTitle
import dev.jdgarita.frnk.ui.theme.textRoleScreenTitle
import dev.jdgarita.frnk.ui.theme.textRoleSectionTitle
import dev.jdgarita.frnk.ui.theme.textRoleSubtitle
import dev.jdgarita.frnk.ui.theme.textRoleTitle
import org.robolectric.annotation.GraphicsMode
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** frnk's own drawing of [FrnkTextState.Content]: each role, tone and case rule, read from the layout. */
@OptIn(ExperimentalTestApi::class)
class FrnkDefaultTextRendererTest : RobolectricComposeTest() {
    private val roleTokens: Map<FrnkTextRole, ThemeToken<TextStyle>> =
        mapOf(
            FrnkTextRole.Display to textRoleDisplay,
            FrnkTextRole.HeroTitle to textRoleHeroTitle,
            FrnkTextRole.ScreenTitle to textRoleScreenTitle,
            FrnkTextRole.ModalTitle to textRoleModalTitle,
            FrnkTextRole.Title to textRoleTitle,
            FrnkTextRole.SectionTitle to textRoleSectionTitle,
            FrnkTextRole.CardTitle to textRoleCardTitle,
            FrnkTextRole.RowTitle to textRoleRowTitle,
            FrnkTextRole.Subtitle to textRoleSubtitle,
            FrnkTextRole.Body to textRoleBody,
            FrnkTextRole.BodySecondary to textRoleBodySecondary,
            FrnkTextRole.Caption to textRoleCaption,
            FrnkTextRole.Footnote to textRoleFootnote,
            FrnkTextRole.Eyebrow to textRoleEyebrow,
            FrnkTextRole.ButtonLabel to textRoleButtonLabel,
            FrnkTextRole.ButtonLabelCompact to textRoleButtonLabelCompact,
            FrnkTextRole.Metric to textRoleMetric
        )

    @Test
    fun eachRole_drawsWithItsOwnToken() =
        runComposeUiTest {
            // Every role token gets a different size, so a role that reads another token shows its size.
            val sizes: Map<FrnkTextRole, TextUnit> =
                roleTokens.keys.withIndex().associate { (index, role) -> role to (10 + index).sp }
            val overrides =
                roleTokens.entries.associate { (role, token) -> token to TextStyle(fontSize = sizes.getValue(role)) }

            setThemedContent(FrnkThemeConfig(textStyleOverrides = overrides)) {
                Column {
                    roleTokens.keys.forEach { role ->
                        FrnkText(state = FrnkTextState.Content(text = "Sample ${role.name}", role = role))
                    }
                }
            }

            roleTokens.keys.forEach { role ->
                assertEquals(
                    sizes.getValue(role),
                    textLayoutOf("Sample ${role.name}").layoutInput.style.fontSize,
                    "font size of ${role.name}"
                )
            }
        }

    @Test
    fun eachTone_drawsItsColor() =
        runComposeUiTest {
            // The same palette for light and dark, so the test does not depend on the device appearance.
            val palette =
                mapOf(
                    colorOnSurface to Color.Red,
                    colorOnSurfaceVariant to Color.Green,
                    colorPrimary to Color.Blue,
                    colorError to Color.Yellow,
                    colorWarning to Color.Cyan,
                    colorSuccess to Color.Magenta
                )
            val expected =
                mapOf(
                    FrnkTextTone.Strong to Color.Red,
                    FrnkTextTone.Muted to Color.Green,
                    FrnkTextTone.Accent to Color.Blue,
                    FrnkTextTone.Destructive to Color.Yellow,
                    FrnkTextTone.Warning to Color.Cyan,
                    FrnkTextTone.Success to Color.Magenta
                )

            setThemedContent(FrnkThemeConfig(lightColorOverrides = palette, darkColorOverrides = palette)) {
                Column {
                    expected.keys.forEach { tone ->
                        FrnkText(state = FrnkTextState.Content(text = "Tone ${tone.name}", role = FrnkTextRole.Body, tone = tone))
                    }
                }
            }

            expected.forEach { (tone, color) ->
                assertEquals(color, textLayoutOf("Tone ${tone.name}").layoutInput.style.color, "color of ${tone.name}")
            }
        }

    @Test
    fun inheritTone_keepsTheAmbientAlpha() =
        runComposeUiTest {
            setThemedContent {
                CompositionLocalProvider(LocalContentColor provides Color.Blue.copy(alpha = 0.4f)) {
                    FrnkText(state = FrnkTextState.Content(text = "Faded label", role = FrnkTextRole.Body))
                }
            }

            assertEquals(Color.Blue.copy(alpha = 0.4f), textLayoutOf("Faded label").layoutInput.style.color)
        }

    @Test
    fun sectionTitle_isUppercase_andTheOthersAreAsWritten() =
        runComposeUiTest {
            setThemedContent {
                Column {
                    FrnkText(state = FrnkTextState.Content(text = "Section name", role = FrnkTextRole.SectionTitle))
                    FrnkText(state = FrnkTextState.Content(text = "Title name", role = FrnkTextRole.Title))
                    FrnkText(state = FrnkTextState.Content(text = "Body name", role = FrnkTextRole.Body))
                }
            }

            onNodeWithText("SECTION NAME").assertExists()
            onNodeWithText("Title name").assertExists()
            onNodeWithText("Body name").assertExists()
        }

    @Test
    fun letterCaseOverride_setsTheCaseOfARole() =
        runComposeUiTest {
            setThemedContent(
                FrnkThemeConfig(
                    letterCaseOverrides =
                        mapOf(
                            textRoleBody to FrnkLetterCase.Uppercase,
                            textRoleSectionTitle to FrnkLetterCase.AsWritten
                        )
                )
            ) {
                Column {
                    FrnkText(state = FrnkTextState.Content(text = "quiet body", role = FrnkTextRole.Body))
                    FrnkText(state = FrnkTextState.Content(text = "Mixed Section", role = FrnkTextRole.SectionTitle))
                }
            }

            onNodeWithText("QUIET BODY").assertExists()
            onNodeWithText("Mixed Section").assertExists()
        }

    @Test
    fun uppercase_doesNotDependOnTheDeviceLocale() =
        runComposeUiTest {
            val original = Locale.getDefault()
            Locale.setDefault(Locale.forLanguageTag("tr-TR"))
            try {
                setThemedContent {
                    FrnkText(state = FrnkTextState.Content(text = "istanbul", role = FrnkTextRole.SectionTitle))
                }

                onNodeWithText("ISTANBUL").assertExists()
            } finally {
                Locale.setDefault(original)
            }
        }

    @Test
    fun inheritRole_keepsTheAmbientStyleAndCase() =
        runComposeUiTest {
            setThemedContent {
                CompositionLocalProvider(LocalTextStyle provides TextStyle(fontSize = 27.sp)) {
                    FrnkText(state = FrnkTextState.Content(text = "ambient text", role = FrnkTextRole.Inherit))
                }
            }

            assertEquals(27.sp, textLayoutOf("ambient text").layoutInput.style.fontSize)
            onNodeWithText("ambient text").assertExists()
        }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun textAlign_maxLines_andOverflow_areApplied() =
        runComposeUiTest {
            val limited = "Wrapping sample text that needs several short lines to fit in here"
            val unlimited = "Unlimited sample text that wraps onto more lines than the limit allows"
            setThemedContent {
                Column(modifier = Modifier.width(80.dp)) {
                    FrnkText(
                        state =
                            FrnkTextState.Content(
                                text = limited,
                                role = FrnkTextRole.Body,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                    )
                    FrnkText(state = FrnkTextState.Content(text = unlimited, role = FrnkTextRole.Body))
                }
            }

            val capped = textLayoutOf(limited)
            assertEquals(TextAlign.Center, capped.layoutInput.style.textAlign)
            assertEquals(2, capped.lineCount)
            assertTrue(capped.hasVisualOverflow)
            assertTrue(textLayoutOf(unlimited).lineCount > 2)
        }
}