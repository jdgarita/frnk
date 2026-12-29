package dev.jdgarita.frnk.ui.contract

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import com.composeunstyled.theme.Theme
import dev.jdgarita.frnk.ui.atoms.FrnkButtonState
import dev.jdgarita.frnk.ui.atoms.FrnkDefaultButtonRenderer
import dev.jdgarita.frnk.ui.theme.colorPrimary
import dev.jdgarita.frnk.ui.theme.colors
import dev.jdgarita.frnk.ui.theme.ext.resolve

/**
 * Draws the High emphasis itself, as a plain filled label, and hands every other state to frnk's renderer.
 * It must still pass the shared button contract.
 */
internal object PartlyDelegatingButtonRenderer : FrnkButtonRenderer {
    @Composable
    override fun Render(
        state: FrnkButtonState,
        onClick: () -> Unit,
        modifier: Modifier
    ) {
        when {
            state is FrnkButtonState.Content && state.emphasis == FrnkButtonEmphasis.High ->
                HighButton(state, onClick, modifier)

            else -> FrnkDefaultButtonRenderer.Render(state, onClick, modifier)
        }
    }

    @Composable
    private fun HighButton(
        state: FrnkButtonState.Content,
        onClick: () -> Unit,
        modifier: Modifier
    ) {
        BasicText(
            text = state.label.resolve(),
            modifier =
                modifier
                    .clickable(enabled = state.enabled, role = Role.Button, onClick = onClick)
                    .background(Theme[colors][colorPrimary])
        )
    }
}