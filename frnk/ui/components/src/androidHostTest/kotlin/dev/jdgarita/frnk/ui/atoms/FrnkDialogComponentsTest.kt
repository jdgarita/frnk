package dev.jdgarita.frnk.ui.atoms

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runAndroidComposeUiTest
import androidx.compose.ui.text.style.TextAlign
import dev.jdgarita.frnk.ui.contract.ButtonSpy
import dev.jdgarita.frnk.ui.contract.FrnkButtonEmphasis
import dev.jdgarita.frnk.ui.contract.FrnkButtonTone
import dev.jdgarita.frnk.ui.contract.FrnkComponents
import dev.jdgarita.frnk.ui.contract.FrnkTextRole
import dev.jdgarita.frnk.ui.contract.FrnkTextTone
import dev.jdgarita.frnk.ui.contract.ProvideFrnkComponents
import dev.jdgarita.frnk.ui.contract.TextSpy
import dev.jdgarita.frnk.ui.contract.assertButton
import dev.jdgarita.frnk.ui.contract.assertSite
import dev.jdgarita.frnk.ui.haptics.HapticType
import dev.jdgarita.frnk.ui.haptics.LocalFrnkHaptics
import dev.jdgarita.frnk.ui.theme.FrnkStringSource
import dev.jdgarita.frnk.ui.theme.FrnkTheme
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * [FrnkDialog] draws its buttons and its texts through the registry. It opens in its own window, so a replaced
 * renderer must reach it, and each action keeps its emphasis, tone and one haptic per tap.
 */
@OptIn(ExperimentalTestApi::class)
@Config(qualifiers = "w390dp-h844dp")
class FrnkDialogComponentsTest : RobolectricComposeTest() {
    private val cancel = FrnkDialogAction(key = "cancel", label = FrnkStringSource.Raw("Cancel"), kind = FrnkDialogActionKind.Cancel)
    private val confirm = FrnkDialogAction(key = "confirm", label = FrnkStringSource.Raw("Confirm"), kind = FrnkDialogActionKind.Primary)
    private val delete = FrnkDialogAction(key = "delete", label = FrnkStringSource.Raw("Delete"), kind = FrnkDialogActionKind.Destructive)

    /** The plan's table: the primary action takes the variant's tone. */
    private val primaryTones =
        mapOf(
            FrnkDialogVariant.Accent to FrnkButtonTone.Accent,
            FrnkDialogVariant.Destructive to FrnkButtonTone.Destructive,
            FrnkDialogVariant.Warning to FrnkButtonTone.Warning,
            FrnkDialogVariant.Success to FrnkButtonTone.Success,
            FrnkDialogVariant.Neutral to FrnkButtonTone.Neutral
        )

    /** The eyebrow takes the variant's tone. The plan names no tone for Neutral, so Strong is what the code uses. */
    private val eyebrowTones =
        mapOf(
            FrnkDialogVariant.Accent to FrnkTextTone.Accent,
            FrnkDialogVariant.Destructive to FrnkTextTone.Destructive,
            FrnkDialogVariant.Warning to FrnkTextTone.Warning,
            FrnkDialogVariant.Success to FrnkTextTone.Success,
            FrnkDialogVariant.Neutral to FrnkTextTone.Strong
        )

    private fun dialog(
        variant: FrnkDialogVariant,
        actions: List<FrnkDialogAction> = listOf(cancel, confirm, delete)
    ) = FrnkDialogState(
        title = FrnkStringSource.Raw("Dialog title"),
        actions = actions,
        variant = variant,
        eyebrow = FrnkStringSource.Raw("Archive"),
        body = FrnkStringSource.Raw("Dialog body")
    )

    @Test
    fun every_action_kind_gets_its_emphasis_and_tone_in_every_variant() =
        runAndroidComposeUiTest<ComponentActivity> {
            val buttons = ButtonSpy()
            val variant = mutableStateOf(FrnkDialogVariant.Accent)
            setContent {
                FrnkTheme {
                    ProvideFrnkComponents(components = FrnkComponents(button = buttons)) {
                        FrnkDialog(state = dialog(variant.value), onAction = {})
                    }
                }
            }
            waitForIdle()

            FrnkDialogVariant.entries.forEach { each ->
                runOnIdle { variant.value = each }
                waitForIdle()

                buttons.seen.assertButton("Cancel", FrnkButtonEmphasis.Medium, FrnkButtonTone.Neutral, "in $each")
                buttons.seen.assertButton("Confirm", FrnkButtonEmphasis.High, checkNotNull(primaryTones[each]), "in $each")
                buttons.seen.assertButton("Delete", FrnkButtonEmphasis.High, FrnkButtonTone.Destructive, "in $each")
            }
        }

    @Test
    fun the_eyebrow_is_a_section_title_in_the_variant_tone_and_arrives_untransformed() =
        runAndroidComposeUiTest<ComponentActivity> {
            val text = TextSpy()
            val variant = mutableStateOf(FrnkDialogVariant.Accent)
            setContent {
                FrnkTheme {
                    ProvideFrnkComponents(components = FrnkComponents(text = text)) {
                        FrnkDialog(state = dialog(variant.value), onAction = {})
                    }
                }
            }
            waitForIdle()

            FrnkDialogVariant.entries.forEach { each ->
                runOnIdle { variant.value = each }
                waitForIdle()

                // The key is the text as the renderer received it, so "ARCHIVE" would not match.
                text.seen.assertSite(
                    text = "Archive",
                    role = FrnkTextRole.SectionTitle,
                    tone = checkNotNull(eyebrowTones[each]),
                    where = "in $each",
                    textAlign = TextAlign.Center
                )
            }
        }

    @Test
    fun a_replaced_button_renderer_draws_each_action_of_a_presented_dialog() =
        runAndroidComposeUiTest<ComponentActivity> {
            setContent {
                FrnkTheme {
                    ProvideFrnkComponents(components = FrnkComponents(button = ButtonSpy())) {
                        FrnkDialog(state = dialog(FrnkDialogVariant.Accent), onAction = {})
                    }
                }
            }
            waitForIdle()

            // hasAnyAncestor(isDialog()) proves the button is in the dialog's own window, not the screen beneath.
            onNode(hasText("replaced Cancel") and hasAnyAncestor(isDialog())).assertExists()
            onNode(hasText("replaced Confirm") and hasAnyAncestor(isDialog())).assertExists()
            onNode(hasText("replaced Delete") and hasAnyAncestor(isDialog())).assertExists()
        }

    @Test
    fun a_tap_on_a_dialog_action_calls_back_once_and_fires_one_haptic() =
        runAndroidComposeUiTest<ComponentActivity> {
            val haptics = RecordingHaptics()
            val fired = mutableListOf<String>()
            setContent {
                FrnkTheme {
                    CompositionLocalProvider(LocalFrnkHaptics provides haptics) {
                        ProvideFrnkComponents(components = FrnkComponents(button = ButtonSpy())) {
                            FrnkDialog(state = dialog(FrnkDialogVariant.Accent), onAction = { fired += it.key })
                        }
                    }
                }
            }
            waitForIdle()

            onNode(hasText("replaced Confirm") and hasAnyAncestor(isDialog())).performClick()

            runOnIdle {
                assertEquals(listOf("confirm"), fired)
                assertEquals(listOf(HapticType.Click), haptics.performed)
            }
        }

    @Test
    fun the_dialog_texts_reach_the_replaced_text_renderer_with_their_role_and_tone() =
        runAndroidComposeUiTest<ComponentActivity> {
            val text = TextSpy()
            setContent {
                FrnkTheme {
                    ProvideFrnkComponents(components = FrnkComponents(text = text)) {
                        FrnkDialog(state = dialog(FrnkDialogVariant.Accent, listOf(cancel, confirm)), onAction = {})
                    }
                }
            }
            waitForIdle()

            text.seen.assertSite("Archive", FrnkTextRole.SectionTitle, FrnkTextTone.Accent, textAlign = TextAlign.Center)
            text.seen.assertSite("Dialog title", FrnkTextRole.Title, FrnkTextTone.Strong, textAlign = TextAlign.Center)
            text.seen.assertSite("Dialog body", FrnkTextRole.BodySecondary, FrnkTextTone.Muted, textAlign = TextAlign.Center)
            // The default button draws its label through the text renderer as well.
            text.seen.assertSite("Cancel", FrnkTextRole.ButtonLabel, FrnkTextTone.Inherit, textAlign = TextAlign.Center)
            text.seen.assertSite("Confirm", FrnkTextRole.ButtonLabel, FrnkTextTone.Inherit, textAlign = TextAlign.Center)
        }

    @Test
    fun the_dialog_title_is_a_heading_when_a_replaced_text_renderer_draws_it() =
        runAndroidComposeUiTest<ComponentActivity> {
            setContent {
                FrnkTheme {
                    ProvideFrnkComponents(components = FrnkComponents(text = TextSpy())) {
                        FrnkDialog(state = dialog(FrnkDialogVariant.Accent), onAction = {})
                    }
                }
            }
            waitForIdle()

            onNode(hasText("Dialog title") and isHeading()).assertExists()
        }
}