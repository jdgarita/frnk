package dev.jdgarita.frnk.ui.contract

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.jdgarita.frnk.ui.atoms.FrnkButton
import dev.jdgarita.frnk.ui.atoms.FrnkButtonState
import dev.jdgarita.frnk.ui.atoms.FrnkDefaultButtonRenderer
import dev.jdgarita.frnk.ui.atoms.FrnkIconState
import dev.jdgarita.frnk.ui.atoms.FrnkTextState
import dev.jdgarita.frnk.ui.atoms.RecordingHaptics
import dev.jdgarita.frnk.ui.atoms.RobolectricComposeTest
import dev.jdgarita.frnk.ui.haptics.HapticType
import dev.jdgarita.frnk.ui.haptics.LocalFrnkHaptics
import dev.jdgarita.frnk.ui.molecules.FrnkEmptyState
import dev.jdgarita.frnk.ui.molecules.FrnkEmptyStateState
import dev.jdgarita.frnk.ui.theme.FrnkIconSource
import dev.jdgarita.frnk.ui.theme.FrnkTheme
import dev.jdgarita.frnk.ui.theme.ext.resolve
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

private const val TAG = "registry-button"

/** Which renderer draws a button, and which states reach it. */
@OptIn(ExperimentalTestApi::class)
class FrnkButtonRegistryTest : RobolectricComposeTest() {
    @Test
    fun replacedRenderer_receivesContentAndSkeleton() =
        runComposeUiTest {
            val renderer = RecordingButtonRenderer()
            setRegistry(FrnkComponents(button = renderer)) {
                Column {
                    FrnkButton(state = FrnkButtonState.Content(text = "kept"), onClick = {})
                    FrnkButton(state = FrnkButtonState.Skeleton, onClick = {})
                }
            }

            assertTrue(renderer.received.any { it is FrnkButtonState.Content })
            assertTrue(renderer.received.contains(FrnkButtonState.Skeleton))
        }

    @Test
    fun replacedRenderer_drawsTheButton() =
        runComposeUiTest {
            setRegistry(FrnkComponents(button = LabelButtonRenderer("replaced"))) {
                FrnkButton(state = FrnkButtonState.Content(text = "Save"), onClick = {})
            }

            onNodeWithText("replaced Save").assertExists()
        }

    @Test
    fun withoutAProvider_theDefaultButtonIsDrawn() =
        runComposeUiTest {
            assertSame(FrnkDefaultButtonRenderer, FrnkComponents.Default.button)

            setContent {
                FrnkTheme {
                    FrnkButton(state = FrnkButtonState.Content(text = "Plain"), onClick = {})
                }
            }
            waitForIdle()

            onNodeWithText("Plain", ignoreCase = true).assertExists()
            onNode(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)).assertExists()
        }

    @Test
    fun rendererDelegatingToFrnkDefault_doesNotRecurse_andFiresOneHaptic() =
        runComposeUiTest {
            val haptics = RecordingHaptics()
            var calls = 0
            setRegistry(FrnkComponents(button = DelegatingButtonRenderer)) {
                CompositionLocalProvider(LocalFrnkHaptics provides haptics) {
                    FrnkButton(
                        state = FrnkButtonState.Content(text = "Delegated"),
                        onClick = { calls++ },
                        modifier = Modifier.testTag(TAG)
                    )
                }
            }

            onNodeWithTag(TAG).performClick()

            runOnIdle {
                assertEquals(1, calls)
                assertEquals(listOf(HapticType.Click), haptics.performed)
            }
        }

    @Test
    fun replacedTextRenderer_reachesTheButtonLabel() =
        runComposeUiTest {
            setRegistry(FrnkComponents(text = FixedLabelTextRenderer("replaced text"))) {
                FrnkButton(state = FrnkButtonState.Content(text = "Save"), onClick = {})
            }

            onNodeWithText("replaced text").assertExists()
        }

    @Test
    fun rendererKeepingItsFirstCallback_callsTheLatestWhileEnabled_andNothingWhenDisabledOrSkeleton() =
        runComposeUiTest {
            val haptics = RecordingHaptics()
            val calls = mutableListOf<String>()
            val first: () -> Unit = { calls.add("first") }
            val second: () -> Unit = { calls.add("second") }
            val state = mutableStateOf<FrnkButtonState>(FrnkButtonState.Content(text = "Go"))
            val useSecond = mutableStateOf(false)
            setRegistry(FrnkComponents(button = KeepsFirstCallbackRenderer)) {
                CompositionLocalProvider(LocalFrnkHaptics provides haptics) {
                    FrnkButton(
                        state = state.value,
                        onClick = if (useSecond.value) second else first,
                        modifier = Modifier.testTag(TAG)
                    )
                }
            }

            onNodeWithTag(TAG).performClick()
            assertEquals(listOf("first"), calls)

            runOnIdle { useSecond.value = true }
            waitForIdle()
            onNodeWithTag(TAG).performClick()
            assertEquals(listOf("first", "second"), calls)

            runOnIdle { state.value = FrnkButtonState.Content(text = "Go", enabled = false) }
            waitForIdle()
            onNodeWithTag(TAG).performClick()

            runOnIdle { state.value = FrnkButtonState.Skeleton }
            waitForIdle()
            onNodeWithTag(TAG).performClick()
            assertEquals(listOf("first", "second"), calls)
            assertEquals(2, haptics.performed.size)

            runOnIdle { state.value = FrnkButtonState.Content(text = "Go") }
            waitForIdle()
            onNodeWithTag(TAG).performClick()
            assertEquals(listOf("first", "second", "second"), calls)
            assertEquals(3, haptics.performed.size)
        }

    @Test
    fun rendererKeepingItsFirstCallback_firesTheLatestHaptics() =
        runComposeUiTest {
            val first = RecordingHaptics()
            val second = RecordingHaptics()
            val current = mutableStateOf(first)
            setRegistry(FrnkComponents(button = KeepsFirstCallbackRenderer)) {
                CompositionLocalProvider(LocalFrnkHaptics provides current.value) {
                    FrnkButton(
                        state = FrnkButtonState.Content(text = "Go"),
                        onClick = {},
                        modifier = Modifier.testTag(TAG)
                    )
                }
            }

            onNodeWithTag(TAG).performClick()
            runOnIdle { current.value = second }
            waitForIdle()
            onNodeWithTag(TAG).performClick()

            runOnIdle {
                assertEquals(listOf(HapticType.Click), first.performed)
                assertEquals(listOf(HapticType.Click), second.performed)
            }
        }

    @Test
    fun replacedRenderer_showsInsideFrnkEmptyState() =
        runComposeUiTest {
            setRegistry(FrnkComponents(button = LabelButtonRenderer("replaced"))) {
                FrnkEmptyState(
                    state =
                        FrnkEmptyStateState(
                            icon = FrnkIconState.Content(icon = FrnkIconSource.Vector(testIcon()), contentDescription = null),
                            title = "Nothing here",
                            actionLabel = "Add item"
                        ),
                    onActionClick = {}
                )
            }

            onNodeWithText("replaced Add item").assertExists()
        }

    // FrnkDialog is not checked here: it draws its own buttons until the step that moves it onto the contracts.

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

    private fun testIcon(): ImageVector =
        ImageVector
            .Builder(
                name = "registry-icon",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).build()
}

/** Records every state it is given, and draws nothing, so the test sees the states alone. */
private class RecordingButtonRenderer : FrnkButtonRenderer {
    val received = mutableListOf<FrnkButtonState>()

    @Composable
    override fun Render(
        state: FrnkButtonState,
        onClick: () -> Unit,
        modifier: Modifier
    ) {
        received.add(state)
    }
}

/** Draws a fixed prefix before the label of a content state, and hands skeletons an empty block. */
private class LabelButtonRenderer(
    private val prefix: String
) : FrnkButtonRenderer {
    @Composable
    override fun Render(
        state: FrnkButtonState,
        onClick: () -> Unit,
        modifier: Modifier
    ) {
        when (state) {
            is FrnkButtonState.Content ->
                BasicText(
                    text = "$prefix ${state.label.resolve()}",
                    modifier = modifier.clickable(enabled = state.enabled, role = Role.Button, onClick = onClick)
                )

            FrnkButtonState.Skeleton -> Box(modifier = modifier) {}
        }
    }
}

/** Hands every state to frnk's own renderer, which is what a host's delegating renderer does. */
private object DelegatingButtonRenderer : FrnkButtonRenderer {
    @Composable
    override fun Render(
        state: FrnkButtonState,
        onClick: () -> Unit,
        modifier: Modifier
    ) {
        FrnkDefaultButtonRenderer.Render(state, onClick, modifier)
    }
}

/**
 * Keeps the first `onClick` it was given, and calls it on every click, even when disabled or a skeleton.
 * `FrnkButton` must still stop the call, and must send the latest callback while the button is enabled.
 */
private object KeepsFirstCallbackRenderer : FrnkButtonRenderer {
    @Composable
    override fun Render(
        state: FrnkButtonState,
        onClick: () -> Unit,
        modifier: Modifier
    ) {
        val kept = remember { onClick }
        Box(modifier = modifier.clickable(role = Role.Button, onClick = kept)) {}
    }
}

/** Draws a fixed label for every text state it is given. */
private class FixedLabelTextRenderer(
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