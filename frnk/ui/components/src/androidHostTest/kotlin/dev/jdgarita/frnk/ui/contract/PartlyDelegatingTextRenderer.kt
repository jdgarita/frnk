package dev.jdgarita.frnk.ui.contract

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.jdgarita.frnk.ui.atoms.FrnkDefaultTextRenderer
import dev.jdgarita.frnk.ui.atoms.FrnkTextState
import dev.jdgarita.frnk.ui.theme.ext.resolve

/** Draws [FrnkTextState.Content] itself, and hands every other state to frnk's renderer. */
internal object PartlyDelegatingTextRenderer : FrnkTextRenderer {
    @Composable
    override fun Render(
        state: FrnkTextState,
        modifier: Modifier
    ) {
        when (state) {
            is FrnkTextState.Content -> BasicText(text = state.content.resolve(), modifier = modifier)
            else -> FrnkDefaultTextRenderer.Render(state, modifier)
        }
    }
}