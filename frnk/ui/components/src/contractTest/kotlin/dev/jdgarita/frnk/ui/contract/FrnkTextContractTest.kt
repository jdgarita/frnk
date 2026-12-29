package dev.jdgarita.frnk.ui.contract

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import com.composeunstyled.theme.ThemeToken
import dev.jdgarita.frnk.ui.atoms.FrnkText
import dev.jdgarita.frnk.ui.atoms.FrnkTextState
import dev.jdgarita.frnk.ui.theme.FrnkStringSource
import dev.jdgarita.frnk.ui.theme.FrnkTheme
import dev.jdgarita.frnk.ui.theme.FrnkThemeConfig
import kotlin.test.Test

/**
 * The checks every [FrnkTextRenderer] must pass. It is shared: a host adds this folder to its own
 * `androidHostTest` and runs the same checks against its renderer.
 *
 * A host subclasses it and adds the Robolectric runner, as frnk does in `androidHostTest`:
 *
 * ```
 * @RunWith(RobolectricTestRunner::class)
 * @GraphicsMode(GraphicsMode.Mode.LEGACY)
 * @Config(sdk = [34])
 * class MyTextRendererContractTest : FrnkTextContractTest() {
 *     override val renderer: FrnkTextRenderer = MyTextRenderer
 * }
 * ```
 *
 * Override [WrapInTheme] to test under the host's own theme. Its default is [FrnkTheme] with [themeConfig],
 * which must keep the string override that the token check needs.
 */
@OptIn(ExperimentalTestApi::class)
abstract class FrnkTextContractTest {
    /** The renderer under test. Declare it as an `object` or a top-level `val`, as a host does. */
    abstract val renderer: FrnkTextRenderer

    /** The config of the default theme. Keep [GreetingToken] when you override it. */
    open val themeConfig: FrnkThemeConfig
        get() = FrnkThemeConfig(stringOverrides = mapOf(GreetingToken to GREETING))

    /** Wraps the content under test. Override it to put the host's own theme around the checks. */
    @Composable
    open fun WrapInTheme(content: @Composable () -> Unit) {
        FrnkTheme(config = themeConfig, content = content)
    }

    @Test
    fun everyRole_drawsItsText() =
        runComposeUiTest {
            setTextContent {
                Column {
                    FrnkTextRole.entries.forEach { role ->
                        FrnkText(state = FrnkTextState.Content(text = "Sample ${role.name}", role = role))
                    }
                }
            }

            FrnkTextRole.entries.forEach { role ->
                onNodeWithText("Sample ${role.name}", ignoreCase = true).assertExists()
            }
        }

    @Test
    fun everyTone_drawsItsText() =
        runComposeUiTest {
            setTextContent {
                Column {
                    FrnkTextTone.entries.forEach { tone ->
                        FrnkText(
                            state = FrnkTextState.Content(text = "Tone ${tone.name}", role = FrnkTextRole.Body, tone = tone)
                        )
                    }
                }
            }

            FrnkTextTone.entries.forEach { tone ->
                onNodeWithText("Tone ${tone.name}", ignoreCase = true).assertExists()
            }
        }

    @Test
    fun callerTestTag_landsOnTheTextNode() =
        runComposeUiTest {
            setTextContent {
                FrnkText(
                    state = FrnkTextState.Content(text = "Tagged body", role = FrnkTextRole.Body),
                    modifier = Modifier.testTag(TAG)
                )
            }

            onNodeWithTag(TAG).assert(hasOnlyText("Tagged body"))
        }

    @Test
    fun callerHeading_landsOnTheTextNode() =
        runComposeUiTest {
            setTextContent {
                FrnkText(
                    state = FrnkTextState.Content(text = "Heading body", role = FrnkTextRole.Body),
                    modifier = Modifier.semantics { heading() }.testTag(TAG)
                )
            }

            onNodeWithTag(TAG)
                .assert(hasOnlyText("Heading body"))
                .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        }

    /** A renderer whose node merges its descendants fails here: that node does not join the clickable parent. */
    @Test
    fun textInsideAClickableParent_givesTheParentItsName() =
        runComposeUiTest {
            setTextContent {
                Box(modifier = Modifier.testTag(PARENT_TAG).clickable(role = Role.Button, onClick = {})) {
                    FrnkText(state = FrnkTextState.Content(text = "Parent name", role = FrnkTextRole.RowTitle))
                }
            }

            onNodeWithTag(PARENT_TAG)
                .assertHasClickAction()
                .assert(hasOnlyText("Parent name"))
        }

    @Test
    fun skeleton_exposesNoText() =
        runComposeUiTest {
            setTextContent {
                FrnkText(state = FrnkTextState.Skeleton, modifier = Modifier.testTag(TAG))
            }

            onNodeWithTag(TAG).assertExists()
            onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true)
                .assertCountEquals(0)
        }

    @Test
    fun stringSourceToken_resolvesBeforeItIsDrawn() =
        runComposeUiTest {
            setTextContent {
                FrnkText(
                    state = FrnkTextState.Content(content = FrnkStringSource.Token(GreetingToken), role = FrnkTextRole.Body)
                )
            }

            onNodeWithText(GREETING, ignoreCase = true).assertExists()
        }

    /** The node shows [text] and no other text. The case is ignored, because the theme sets it for each role. */
    private fun hasOnlyText(text: String): SemanticsMatcher =
        SemanticsMatcher("has only the text '$text' (ignoring case)") { node ->
            val texts = node.config.getOrNull(SemanticsProperties.Text).orEmpty()
            texts.size == 1 && texts.single().text.equals(text, ignoreCase = true)
        }

    private fun ComposeUiTest.setTextContent(content: @Composable () -> Unit) {
        setContent {
            WrapInTheme {
                ProvideFrnkComponents(components = FrnkComponents(text = renderer), content = content)
            }
        }
    }

    companion object {
        /** A string token the default [themeConfig] overrides, so a resolved token has a known text. */
        val GreetingToken = ThemeToken<String>("contract_greeting")
        const val GREETING = "Contract greeting"
        private const val TAG = "contract-text"
        private const val PARENT_TAG = "contract-text-parent"
    }
}