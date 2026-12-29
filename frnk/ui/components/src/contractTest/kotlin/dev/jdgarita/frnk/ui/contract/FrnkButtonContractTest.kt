package dev.jdgarita.frnk.ui.contract

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.composeunstyled.theme.ThemeToken
import dev.jdgarita.frnk.ui.atoms.FrnkButton
import dev.jdgarita.frnk.ui.atoms.FrnkButtonState
import dev.jdgarita.frnk.ui.haptics.HapticFeedback
import dev.jdgarita.frnk.ui.haptics.HapticType
import dev.jdgarita.frnk.ui.haptics.LocalFrnkHaptics
import dev.jdgarita.frnk.ui.theme.FrnkStringSource
import dev.jdgarita.frnk.ui.theme.FrnkTheme
import dev.jdgarita.frnk.ui.theme.FrnkThemeConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The checks every [FrnkButtonRenderer] must pass. It is shared: a host adds this folder to its own
 * `androidHostTest` and runs the same checks against its renderer.
 *
 * A host subclasses it and adds the Robolectric runner, as frnk does in `androidHostTest`:
 *
 * ```
 * @RunWith(RobolectricTestRunner::class)
 * @GraphicsMode(GraphicsMode.Mode.LEGACY)
 * @Config(sdk = [34])
 * class MyButtonRendererContractTest : FrnkButtonContractTest() {
 *     override val renderer: FrnkButtonRenderer = MyButtonRenderer
 * }
 * ```
 *
 * Keep `LEGACY` on the subclass. The checks that need real font sizes switch themselves to `NATIVE`, which
 * Robolectric already includes: `LEGACY` lines are so tall that they hide a button that is too short.
 *
 * Override [WrapInTheme] to test under the host's own theme. Its default is [FrnkTheme] with [themeConfig],
 * which must keep the string override that the token check needs.
 *
 * The haptic is recorded here, not in frnk's test helpers, so the class depends on nothing but the public API.
 */
@OptIn(ExperimentalTestApi::class)
abstract class FrnkButtonContractTest {
    /** The renderer under test. Declare it as an `object` or a top-level `val`, as a host does. */
    abstract val renderer: FrnkButtonRenderer

    /** The config of the default theme. Keep [LabelToken] when you override it. */
    open val themeConfig: FrnkThemeConfig
        get() = FrnkThemeConfig(stringOverrides = mapOf(LabelToken to LABEL_FROM_TOKEN))

    /** Wraps the content under test. Override it to put the host's own theme around the checks. */
    @Composable
    open fun WrapInTheme(content: @Composable () -> Unit) {
        FrnkTheme(config = themeConfig, content = content)
    }

    @Test
    fun role_isButton_andTheLabelIsItsName() =
        runComposeUiTest {
            setButtonContent {
                FrnkButton(
                    state = FrnkButtonState.Content(text = LABEL),
                    onClick = {},
                    modifier = Modifier.testTag(TAG)
                )
            }

            onNodeWithTag(TAG)
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
                .assert(hasText(LABEL, ignoreCase = true))
        }

    @Test
    fun everyEmphasisToneAndSize_drawsItsLabel() =
        runComposeUiTest {
            setButtonContent {
                Column {
                    FrnkButtonEmphasis.entries.forEach { emphasis ->
                        FrnkButtonTone.entries.forEach { tone ->
                            FrnkButtonSize.entries.forEach { size ->
                                FrnkButton(
                                    state =
                                        FrnkButtonState.Content(
                                            text = labelOf(emphasis, tone, size),
                                            emphasis = emphasis,
                                            tone = tone,
                                            size = size
                                        ),
                                    onClick = {}
                                )
                            }
                        }
                    }
                }
            }

            FrnkButtonEmphasis.entries.forEach { emphasis ->
                FrnkButtonTone.entries.forEach { tone ->
                    FrnkButtonSize.entries.forEach { size ->
                        onNodeWithText(labelOf(emphasis, tone, size), ignoreCase = true).assertExists()
                    }
                }
            }
        }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun everyEmphasisAndSize_isAtLeast48dpSquare() =
        runComposeUiTest {
            setButtonContent {
                Column {
                    FrnkButtonEmphasis.entries.forEach { emphasis ->
                        FrnkButtonSize.entries.forEach { size ->
                            FrnkButton(
                                state = FrnkButtonState.Content(text = "A", emphasis = emphasis, size = size),
                                onClick = {},
                                modifier = Modifier.testTag(sizeTagOf(emphasis, size))
                            )
                        }
                    }
                }
            }

            FrnkButtonEmphasis.entries.forEach { emphasis ->
                FrnkButtonSize.entries.forEach { size ->
                    onNodeWithTag(sizeTagOf(emphasis, size))
                        .assertWidthIsAtLeast(48.dp)
                        .assertHeightIsAtLeast(48.dp)
                }
            }
        }

    /**
     * A scrolling row has no maximum width, where a weighted label collapses. A button that fills a wide parent
     * may be narrower here, so this compares how the label is laid out, not the width of the button.
     */
    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun horizontallyScrollingParent_doesNotCollapseTheLabel() =
        runComposeUiTest {
            setButtonContent {
                Column {
                    Box(modifier = Modifier.requiredWidth(600.dp)) {
                        FrnkButton(
                            state = FrnkButtonState.Content(text = SCROLL_LABEL),
                            onClick = {},
                            modifier = Modifier.testTag(WIDE_TAG)
                        )
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        FrnkButton(
                            state = FrnkButtonState.Content(text = SCROLL_LABEL),
                            onClick = {},
                            modifier = Modifier.testTag(SCROLL_TAG)
                        )
                    }
                }
            }

            val wide = onNodeWithTag(WIDE_TAG).getUnclippedBoundsInRoot()
            val scrolling = onNodeWithTag(SCROLL_TAG).getUnclippedBoundsInRoot()
            assertTrue(
                scrolling.width <= wide.width + 1.dp,
                "width in a scrolling row: ${scrolling.width}, in a wide parent: ${wide.width}"
            )
            val scrollingLabels = labelLayoutsIn(SCROLL_TAG)
            assertEquals(
                labelLayoutsIn(WIDE_TAG).map { it.lineCount },
                scrollingLabels.map { it.lineCount },
                "lines of the label in a scrolling row, compared with a wide parent"
            )
            // A single-line label collapses without growing taller, so only its overflow shows it.
            assertFalse(scrollingLabels.any { it.isCutOff() }, "the label is cut off in a scrolling row")
            assertTrue(
                scrolling.height <= wide.height + 1.dp,
                "height in a scrolling row: ${scrolling.height}, in a wide parent: ${wide.height}"
            )
        }

    @Test
    fun enabledTap_callsBackOnce_andFiresOneClickHaptic() =
        runComposeUiTest {
            val haptics = ButtonHapticRecorder()
            var calls = 0
            setButtonContent(haptics) {
                FrnkButton(
                    state = FrnkButtonState.Content(text = LABEL),
                    onClick = { calls++ },
                    modifier = Modifier.testTag(TAG)
                )
            }

            onNodeWithTag(TAG).performClick()

            runOnIdle {
                assertEquals(1, calls)
                assertEquals(listOf(HapticType.Click), haptics.performed)
            }
        }

    @Test
    fun disabled_callsNothing_firesNoHaptic_andIsAnnouncedDisabled() =
        runComposeUiTest {
            val haptics = ButtonHapticRecorder()
            var calls = 0
            setButtonContent(haptics) {
                FrnkButton(
                    state = FrnkButtonState.Content(text = LABEL, enabled = false),
                    onClick = { calls++ },
                    modifier = Modifier.testTag(TAG)
                )
            }

            onNodeWithTag(TAG).assertIsNotEnabled().performClick()

            runOnIdle {
                assertEquals(0, calls)
                assertEquals(emptyList(), haptics.performed)
            }
        }

    @Test
    fun tapWithSmallFingerDrift_stillClicks_once() =
        runComposeUiTest {
            val haptics = ButtonHapticRecorder()
            var calls = 0
            setButtonContent(haptics) {
                FrnkButton(
                    state = FrnkButtonState.Content(text = LABEL),
                    onClick = { calls++ },
                    modifier = Modifier.testTag(TAG)
                )
            }

            onNodeWithTag(TAG).performTouchInput {
                down(center)
                moveBy(Offset(4f, 4f))
                up()
            }

            runOnIdle {
                assertEquals(1, calls)
                assertEquals(listOf(HapticType.Click), haptics.performed)
            }
        }

    @Test
    fun skeleton_hasNoClickAction_noText_andNeverCalls() =
        runComposeUiTest {
            val haptics = ButtonHapticRecorder()
            var calls = 0
            setButtonContent(haptics) {
                FrnkButton(
                    state = FrnkButtonState.Skeleton,
                    onClick = { calls++ },
                    modifier = Modifier.testTag(TAG)
                )
            }

            onNodeWithTag(TAG)
                .assertExists()
                .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
                .performTouchInput { click() }

            onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true)
                .assertCountEquals(0)
            runOnIdle {
                assertEquals(0, calls)
                assertEquals(emptyList(), haptics.performed)
            }
        }

    @Test
    fun stringSourceToken_resolvesBeforeItIsDrawn() =
        runComposeUiTest {
            setButtonContent {
                FrnkButton(
                    state = FrnkButtonState.Content(label = FrnkStringSource.Token(LabelToken)),
                    onClick = {}
                )
            }

            onNodeWithText(LABEL_FROM_TOKEN, ignoreCase = true).assertExists()
        }

    @Test
    fun callerWeight_isHonored() =
        runComposeUiTest {
            setButtonContent {
                Row(modifier = Modifier.width(300.dp)) {
                    FrnkButton(
                        state = FrnkButtonState.Content(text = "Left"),
                        onClick = {},
                        modifier = Modifier.weight(1f).testTag(LEFT_TAG)
                    )
                    FrnkButton(
                        state = FrnkButtonState.Content(text = "Right"),
                        onClick = {},
                        modifier = Modifier.weight(1f).testTag(RIGHT_TAG)
                    )
                }
            }

            onNodeWithTag(LEFT_TAG).assertWidthIsEqualTo(150.dp)
            onNodeWithTag(RIGHT_TAG).assertWidthIsEqualTo(150.dp)
        }

    @Test
    fun callerFocusRequester_focusesTheButton() =
        runComposeUiTest {
            val requester = FocusRequester()
            setButtonContent {
                FrnkButton(
                    state = FrnkButtonState.Content(text = LABEL),
                    onClick = {},
                    modifier = Modifier.focusRequester(requester).testTag(TAG)
                )
            }

            runOnIdle { requester.requestFocus() }

            onNodeWithTag(TAG).assertIsFocused()
        }

    /**
     * The layout of each text node that shows [SCROLL_LABEL] in the button tagged [tag]. It reads the unmerged
     * tree, because the label may be the button's own node or a node inside it.
     *
     * It fails when there is none. A pass without a layout would hide a collapsed single-line label.
     */
    private fun ComposeUiTest.labelLayoutsIn(tag: String): List<TextLayoutResult> {
        val inButton = hasTestTag(tag) or hasAnyAncestor(hasTestTag(tag))
        val layouts =
            onAllNodes(hasText(SCROLL_LABEL, ignoreCase = true) and inButton, useUnmergedTree = true)
                .fetchSemanticsNodes()
                .flatMap { node ->
                    buildList<TextLayoutResult> {
                        node.config
                            .getOrNull(SemanticsActions.GetTextLayoutResult)
                            ?.action
                            ?.invoke(this)
                    }
                }
        assertTrue(
            layouts.isNotEmpty(),
            "The label in \"$tag\" exposes no GetTextLayoutResult semantics action, so this check cannot tell " +
                "whether it collapses. Draw it with FrnkText or BasicText, and do not clear its semantics."
        )
        return layouts
    }

    /**
     * Not `hasVisualOverflow`: this layout is as wide as the parent allows, so its `didOverflowWidth` is also
     * true for a label that fits. A single line is cut off when it gets less than the width of its text.
     */
    private fun TextLayoutResult.isCutOff(): Boolean =
        didOverflowHeight || (lineCount == 1 && size.width + 1 < multiParagraph.maxIntrinsicWidth)

    private fun ComposeUiTest.setButtonContent(
        haptics: ButtonHapticRecorder = ButtonHapticRecorder(),
        content: @Composable () -> Unit
    ) {
        setContent {
            WrapInTheme {
                ProvideFrnkComponents(components = FrnkComponents(button = renderer)) {
                    CompositionLocalProvider(LocalFrnkHaptics provides haptics, content = content)
                }
            }
        }
    }

    companion object {
        /** A string token the default [themeConfig] overrides, so a resolved token has a known label. */
        val LabelToken = ThemeToken<String>("contract_button_label")
        const val LABEL_FROM_TOKEN = "Contract token label"
        const val LABEL = "Contract label"
        private const val TAG = "contract-button"
        private const val LEFT_TAG = "contract-button-left"
        private const val RIGHT_TAG = "contract-button-right"
        private const val WIDE_TAG = "contract-button-wide"
        private const val SCROLL_TAG = "contract-button-scroll"
        private const val SCROLL_LABEL = "Continue to payment"

        private fun labelOf(
            emphasis: FrnkButtonEmphasis,
            tone: FrnkButtonTone,
            size: FrnkButtonSize
        ): String = "Label ${emphasis.name} ${tone.name} ${size.name}"

        private fun sizeTagOf(
            emphasis: FrnkButtonEmphasis,
            size: FrnkButtonSize
        ): String = "contract-button-${emphasis.name}-${size.name}"
    }
}

/** Records every haptic it is asked to perform, so a test can count the clicks. */
private class ButtonHapticRecorder : HapticFeedback {
    val performed = mutableListOf<HapticType>()

    override val isEnabled: StateFlow<Boolean> = MutableStateFlow(true)

    override fun setEnabled(enabled: Boolean) = Unit

    override fun perform(type: HapticType) {
        performed += type
    }
}