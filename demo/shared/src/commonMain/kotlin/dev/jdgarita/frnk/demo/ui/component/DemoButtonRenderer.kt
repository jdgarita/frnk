package dev.jdgarita.frnk.demo.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.composeunstyled.ProvideContentColor
import com.composeunstyled.theme.Theme
import dev.jdgarita.frnk.demo.ui.component.ext.fillToken
import dev.jdgarita.frnk.demo.ui.component.ext.onFillToken
import dev.jdgarita.frnk.ui.atoms.FrnkButtonState
import dev.jdgarita.frnk.ui.atoms.FrnkDefaultButtonRenderer
import dev.jdgarita.frnk.ui.atoms.FrnkIcon
import dev.jdgarita.frnk.ui.atoms.FrnkIconState
import dev.jdgarita.frnk.ui.atoms.FrnkText
import dev.jdgarita.frnk.ui.atoms.FrnkTextState
import dev.jdgarita.frnk.ui.contract.FrnkButtonEmphasis
import dev.jdgarita.frnk.ui.contract.FrnkButtonRenderer
import dev.jdgarita.frnk.ui.contract.FrnkButtonSize
import dev.jdgarita.frnk.ui.contract.FrnkTextRole
import dev.jdgarita.frnk.ui.theme.colors
import dev.jdgarita.frnk.ui.theme.iconSizeButton
import dev.jdgarita.frnk.ui.theme.iconSizes
import dev.jdgarita.frnk.ui.theme.opacities
import dev.jdgarita.frnk.ui.theme.opacityDisabled
import dev.jdgarita.frnk.ui.theme.shapeFull
import dev.jdgarita.frnk.ui.theme.shapes
import dev.jdgarita.frnk.ui.theme.sizeBorder
import dev.jdgarita.frnk.ui.theme.sizes
import dev.jdgarita.frnk.ui.theme.spacing
import dev.jdgarita.frnk.ui.theme.spacingInlineIconGap
import dev.jdgarita.frnk.ui.theme.spacingLg
import dev.jdgarita.frnk.ui.theme.spacingSm

/**
 * What a host's own button looks like: a pill for High and Medium. Low emphasis and the skeleton keep frnk's
 * drawing, so they go to [FrnkDefaultButtonRenderer].
 *
 * It does not set a height: `FrnkButton` puts the minimum touch target in the modifier it passes.
 */
internal object DemoButtonRenderer : FrnkButtonRenderer {
    @Composable
    override fun Render(
        state: FrnkButtonState,
        onClick: () -> Unit,
        modifier: Modifier
    ) {
        if (state is FrnkButtonState.Content && state.emphasis != FrnkButtonEmphasis.Low) {
            DemoPillButton(state, onClick, modifier)
        } else {
            FrnkDefaultButtonRenderer.Render(state, onClick, modifier)
        }
    }
}

@Composable
private fun DemoPillButton(
    state: FrnkButtonState.Content,
    onClick: () -> Unit,
    modifier: Modifier
) {
    val shape = Theme[shapes][shapeFull]
    val fill = Theme[colors][state.tone.fillToken()]
    val filled = state.emphasis == FrnkButtonEmphasis.High
    val surface = if (filled) Modifier.background(fill) else Modifier.border(Theme[sizes][sizeBorder], fill, shape)

    Box(
        modifier =
            modifier
                .clip(shape)
                .clickable(enabled = state.enabled, role = Role.Button, onClick = onClick)
                .alpha(if (state.enabled) 1f else Theme[opacities][opacityDisabled])
                .then(surface)
                .padding(horizontal = Theme[spacing][spacingLg], vertical = Theme[spacing][spacingSm]),
        contentAlignment = Alignment.Center
    ) {
        ProvideContentColor(if (filled) Theme[colors][state.tone.onFillToken()] else fill) {
            DemoPillContent(state)
        }
    }
}

/** The icons sit in the label's padding, so a long label wraps between them and never pushes one out. */
@Composable
private fun DemoPillContent(state: FrnkButtonState.Content) {
    val iconSize = Theme[iconSizes][iconSizeButton]
    val iconSpace = iconSize + Theme[spacing][spacingInlineIconGap]
    val role =
        when (state.size) {
            FrnkButtonSize.Regular -> FrnkTextRole.ButtonLabel
            FrnkButtonSize.Compact -> FrnkTextRole.ButtonLabelCompact
        }
    Box(contentAlignment = Alignment.Center) {
        state.leadingIcon?.let {
            FrnkIcon(
                state = FrnkIconState.Content(icon = it, contentDescription = null, size = iconSize),
                modifier = Modifier.align(Alignment.CenterStart)
            )
        }
        FrnkText(
            state = FrnkTextState.Content(content = state.label, role = role, textAlign = TextAlign.Center),
            modifier =
                Modifier.padding(
                    start = if (state.leadingIcon == null) 0.dp else iconSpace,
                    end = if (state.trailingIcon == null) 0.dp else iconSpace
                )
        )
        state.trailingIcon?.let {
            FrnkIcon(
                state = FrnkIconState.Content(icon = it, contentDescription = null, size = iconSize),
                modifier = Modifier.align(Alignment.CenterEnd)
            )
        }
    }
}