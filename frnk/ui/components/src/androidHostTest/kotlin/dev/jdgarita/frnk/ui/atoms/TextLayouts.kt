package dev.jdgarita.frnk.ui.atoms

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import dev.jdgarita.frnk.ui.theme.FrnkTheme
import dev.jdgarita.frnk.ui.theme.FrnkThemeConfig

/**
 * The layout that Android gives the text node showing [text] (ignoring case), read through the
 * text-layout semantics action. It is the only way to see the resolved font size, color and alignment.
 *
 * It searches the unmerged tree, so it always reads the text's own node. In the merged tree a parent that
 * merges its descendants answers for them: a search field gives its own layout instead of its placeholder's.
 */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.textLayoutOf(text: String): TextLayoutResult {
    val action =
        onNodeWithText(text, ignoreCase = true, useUnmergedTree = true)
            .fetchSemanticsNode()
            .config
            .getOrNull(SemanticsActions.GetTextLayoutResult)
            ?.action
    val getLayout = checkNotNull(action) { "No text layout for \"$text\"" }
    val layouts = mutableListOf<TextLayoutResult>()
    getLayout(layouts)
    return layouts.single()
}

/** Sets [content] inside a real [FrnkTheme] built from [config], then waits for the composition to settle. */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.setThemedContent(
    config: FrnkThemeConfig = FrnkThemeConfig.Default,
    content: @Composable () -> Unit
) {
    setContent { FrnkTheme(config = config) { content() } }
    waitForIdle()
}