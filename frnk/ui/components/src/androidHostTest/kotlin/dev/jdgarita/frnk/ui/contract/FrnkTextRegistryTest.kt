@file:Suppress("DEPRECATION")

package dev.jdgarita.frnk.ui.contract

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import dev.jdgarita.frnk.ui.atoms.FrnkDefaultTextRenderer
import dev.jdgarita.frnk.ui.atoms.FrnkText
import dev.jdgarita.frnk.ui.atoms.FrnkTextState
import dev.jdgarita.frnk.ui.atoms.RobolectricComposeTest
import dev.jdgarita.frnk.ui.atoms.textLayoutOf
import dev.jdgarita.frnk.ui.theme.FrnkTheme
import dev.jdgarita.frnk.ui.theme.FrnkThemeConfig
import dev.jdgarita.frnk.ui.theme.textRoleBody
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

private const val SKELETON_TAG = "registry-skeleton"

/** Which renderer draws the text, and which states reach it. */
@OptIn(ExperimentalTestApi::class)
class FrnkTextRegistryTest : RobolectricComposeTest() {
    @Test
    fun replacedRenderer_receivesContentAndSkeleton_neverLegacy() =
        runComposeUiTest {
            val renderer = RecordingTextRenderer()
            setRegistry(FrnkComponents(text = renderer)) {
                Column {
                    FrnkText(FrnkTextState.Content(text = "kept", role = FrnkTextRole.Body))
                    FrnkText(FrnkTextState.Skeleton)
                    FrnkText(FrnkTextState.Title(text = "legacy title"))
                    FrnkText(FrnkTextState.Raw(text = "legacy raw"))
                    FrnkText(FrnkTextState.AppName(annotated = AnnotatedString("legacy brand")))
                }
            }

            assertTrue(renderer.received.any { it is FrnkTextState.Content })
            assertTrue(renderer.received.contains(FrnkTextState.Skeleton))
            assertTrue(renderer.received.none { it is FrnkTextState.Legacy })
            // frnk still draws the legacy states itself.
            onNodeWithText("legacy title").assertExists()
            onNodeWithText("legacy brand").assertExists()
        }

    @Test
    fun rendererDelegatingToFrnkDefault_doesNotRecurse() =
        runComposeUiTest {
            setRegistry(FrnkComponents(text = DelegatingTextRenderer)) {
                Column {
                    FrnkText(FrnkTextState.Content(text = "delegated body", role = FrnkTextRole.Body))
                    FrnkText(FrnkTextState.Skeleton, modifier = Modifier.testTag(SKELETON_TAG))
                }
            }

            onNodeWithText("delegated body").assertExists()
            onNodeWithTag(SKELETON_TAG).assertExists()
        }

    @Test
    fun frnkThemeAlone_drawsWithTheDefaultRenderer() =
        runComposeUiTest {
            setContent {
                FrnkTheme(config = FrnkThemeConfig(textStyleOverrides = mapOf(textRoleBody to TextStyle(fontSize = 21.sp)))) {
                    FrnkText(FrnkTextState.Content(text = "alone", role = FrnkTextRole.Body))
                }
            }
            waitForIdle()

            assertSame(FrnkDefaultTextRenderer, FrnkComponents.Default.text)
            assertEquals(21.sp, textLayoutOf("alone").layoutInput.style.fontSize)
        }

    @Test
    fun swappingTheRegistry_atRuntime_takesEffect() =
        runComposeUiTest {
            val components = mutableStateOf(FrnkComponents.Default)
            setContent {
                FrnkTheme {
                    ProvideFrnkComponents(components = components.value) {
                        FrnkText(FrnkTextState.Content(text = "swap me", role = FrnkTextRole.Body))
                    }
                }
            }
            waitForIdle()
            onNodeWithText("swap me").assertExists()

            components.value = FrnkComponents(text = LabelTextRenderer("replaced"))
            waitForIdle()

            onNodeWithText("replaced").assertExists()
            onNodeWithText("swap me").assertDoesNotExist()
        }

    @Test
    fun nestedRegistry_innerWins() =
        runComposeUiTest {
            setRegistry(FrnkComponents(text = LabelTextRenderer("outer"))) {
                Column {
                    FrnkText(FrnkTextState.Content(text = "a", role = FrnkTextRole.Body))
                    ProvideFrnkComponents(components = FrnkComponents(text = LabelTextRenderer("inner"))) {
                        FrnkText(FrnkTextState.Content(text = "b", role = FrnkTextRole.Body))
                    }
                }
            }

            // If the outer registry won, the inner text would also read "outer".
            onAllNodes(hasText("outer")).assertCountEquals(1)
            onAllNodes(hasText("inner")).assertCountEquals(1)
        }

    private fun ComposeUiTest.setRegistry(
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
}

/** Records every state it is given, and draws nothing, so the test sees the states alone. */
private class RecordingTextRenderer : FrnkTextRenderer {
    val received = mutableListOf<FrnkTextState>()

    @Composable
    override fun Render(
        state: FrnkTextState,
        modifier: Modifier
    ) {
        received.add(state)
    }
}

/** Draws a fixed label for every state it is given. */
private class LabelTextRenderer(
    private val label: String
) : FrnkTextRenderer {
    @Composable
    override fun Render(
        state: FrnkTextState,
        modifier: Modifier
    ) {
        BasicText(text = label, modifier = modifier)
    }
}

/** Hands every state to frnk's own renderer, which is what a host's delegating renderer does. */
private object DelegatingTextRenderer : FrnkTextRenderer {
    @Composable
    override fun Render(
        state: FrnkTextState,
        modifier: Modifier
    ) {
        FrnkDefaultTextRenderer.Render(state, modifier)
    }
}