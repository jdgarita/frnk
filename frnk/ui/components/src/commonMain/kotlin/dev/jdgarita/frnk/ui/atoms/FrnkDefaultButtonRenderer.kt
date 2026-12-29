package dev.jdgarita.frnk.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import com.composeunstyled.LocalContentColor
import com.composeunstyled.ProvideContentColor
import com.composeunstyled.theme.Theme
import dev.jdgarita.frnk.ui.contract.FrnkButtonEmphasis
import dev.jdgarita.frnk.ui.contract.FrnkButtonRenderer
import dev.jdgarita.frnk.ui.contract.ext.colorToken
import dev.jdgarita.frnk.ui.contract.ext.heightToken
import dev.jdgarita.frnk.ui.contract.ext.labelRole
import dev.jdgarita.frnk.ui.contract.ext.onColorToken
import dev.jdgarita.frnk.ui.contract.ext.outlineToken
import dev.jdgarita.frnk.ui.theme.FrnkIconSource
import dev.jdgarita.frnk.ui.theme.colors
import dev.jdgarita.frnk.ui.theme.iconSizeButton
import dev.jdgarita.frnk.ui.theme.iconSizes
import dev.jdgarita.frnk.ui.theme.opacities
import dev.jdgarita.frnk.ui.theme.opacityDisabled
import dev.jdgarita.frnk.ui.theme.shapeButton
import dev.jdgarita.frnk.ui.theme.shapes
import dev.jdgarita.frnk.ui.theme.sizeBorder
import dev.jdgarita.frnk.ui.theme.sizeControlHeight
import dev.jdgarita.frnk.ui.theme.sizeTouchTarget
import dev.jdgarita.frnk.ui.theme.sizes
import dev.jdgarita.frnk.ui.theme.spacing
import dev.jdgarita.frnk.ui.theme.spacingInlineIconGap
import dev.jdgarita.frnk.ui.theme.spacingMd
import dev.jdgarita.frnk.ui.theme.spacingSm

private val SkeletonMinWidth = 96.dp
private const val LABEL_LAYOUT_ID = "label"

/**
 * frnk's own drawing of a button: the emphasis picks a fill, an outline or a bare label, and the tone picks
 * the colors. It draws the label with [FrnkText], so a replaced text renderer also reaches buttons. A disabled
 * button fades as one layer, whatever draws its label.
 *
 * A custom [FrnkButtonRenderer] calls [Render] for the states it does not draw itself. It must not call
 * [FrnkButton] for them, because that calls the custom renderer again without end.
 *
 * [Render] fires no haptic and does not guard the click: [FrnkButton] does both.
 */
object FrnkDefaultButtonRenderer : FrnkButtonRenderer {
    @Composable
    override fun Render(
        state: FrnkButtonState,
        onClick: () -> Unit,
        modifier: Modifier
    ) {
        when (state) {
            is FrnkButtonState.Content -> FrnkContentButton(state, onClick, modifier)

            FrnkButtonState.Skeleton ->
                FrnkSkeletonBox(
                    modifier.sizeIn(minWidth = SkeletonMinWidth, minHeight = Theme[sizes][sizeControlHeight]),
                    shape = shapeButton
                )
        }
    }
}

@Composable
private fun FrnkContentButton(
    state: FrnkButtonState.Content,
    onClick: () -> Unit,
    modifier: Modifier
) {
    val shape = Theme[shapes][shapeButton]
    val toneColor = Theme[colors][state.tone.colorToken()]
    val contentColor =
        when (state.emphasis) {
            FrnkButtonEmphasis.High -> Theme[colors][state.tone.onColorToken()]
            FrnkButtonEmphasis.Medium,
            FrnkButtonEmphasis.Low -> toneColor
        }
    val surface =
        when (state.emphasis) {
            FrnkButtonEmphasis.High -> Modifier.background(toneColor)
            FrnkButtonEmphasis.Medium ->
                Modifier.border(
                    width = Theme[sizes][sizeBorder],
                    color = Theme[colors][state.tone.outlineToken()],
                    shape = shape
                )
            FrnkButtonEmphasis.Low -> Modifier
        }
    val height = Theme[sizes][state.size.heightToken()]
    // A button that looks shorter than the touch target keeps the rest as clickable space above and below.
    val inset = ((Theme[sizes][sizeTouchTarget] - height) / 2).coerceAtLeast(0.dp)

    // Not UnstyledButton: it puts its click area after the modifier, so the inset could not be clickable.
    FrnkButtonContentLayout(
        modifier =
            modifier
                .sizeIn(minHeight = height + inset * 2)
                .clickable(
                    interactionSource = null,
                    indication = null,
                    enabled = state.enabled,
                    role = Role.Button,
                    onClick = onClick
                ).padding(vertical = inset)
                // One layer: fading the parts separately would blend the label with the faded fill.
                .alpha(if (state.enabled) 1f else Theme[opacities][opacityDisabled])
                .clip(shape)
                .then(surface)
                .padding(horizontal = Theme[spacing][spacingMd], vertical = Theme[spacing][spacingSm])
    ) {
        ProvideContentColor(contentColor) {
            state.leadingIcon?.let { FrnkButtonIcon(it) }
            // The box keeps the label one node, whatever a replaced text renderer draws.
            Box(modifier = Modifier.layoutId(LABEL_LAYOUT_ID)) {
                FrnkText(
                    state =
                        FrnkTextState.Content(
                            content = state.label,
                            role = state.size.labelRole(),
                            textAlign = TextAlign.Center
                        )
                )
            }
            state.trailingIcon?.let { FrnkButtonIcon(it) }
        }
    }
}

/**
 * Puts the icons and the label side by side, centered. The label gets the width the icons leave, so a long
 * one wraps instead of pushing the trailing icon out.
 *
 * Not a `Row` with a weighted label: in a parent without a maximum width, such as a scrolling row, a weight
 * shares out the minimum width and the label collapses.
 */
@Composable
private fun FrnkButtonContentLayout(
    modifier: Modifier,
    content: @Composable () -> Unit
) {
    val iconSize = Theme[iconSizes][iconSizeButton]
    val gap = Theme[spacing][spacingInlineIconGap]
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val iconPx = iconSize.roundToPx()
        val gapPx = gap.roundToPx()
        // Fixed, so a button that is too small never squeezes its icons.
        val iconConstraints = Constraints.fixed(iconPx, iconPx)
        val labelConstraints =
            constraints
                .copy(minWidth = 0, minHeight = 0)
                .offset(horizontal = -(measurables.size - 1) * (iconPx + gapPx))
        val placeables =
            measurables.map {
                it.measure(if (it.layoutId == LABEL_LAYOUT_ID) labelConstraints else iconConstraints)
            }
        val contentWidth = placeables.sumOf { it.width } + gapPx * (placeables.size - 1)
        val width = constraints.constrainWidth(contentWidth)
        val height = constraints.constrainHeight(placeables.maxOf { it.height })

        layout(width, height) {
            var x = (width - contentWidth) / 2
            placeables.forEach {
                it.placeRelative(x, (height - it.height) / 2)
                x += it.width + gapPx
            }
        }
    }
}

@Composable
private fun FrnkButtonIcon(icon: FrnkIconSource) {
    FrnkIcon(
        state =
            FrnkIconState.Content(
                icon = icon,
                contentDescription = null,
                size = Theme[iconSizes][iconSizeButton],
                // FrnkIcon replaces the alpha of the ambient color, so pass on that of a translucent color override.
                tintAlpha = LocalContentColor.current.alpha
            )
    )
}