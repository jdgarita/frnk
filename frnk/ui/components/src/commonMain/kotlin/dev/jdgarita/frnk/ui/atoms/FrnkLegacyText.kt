@file:Suppress("DEPRECATION")

package dev.jdgarita.frnk.ui.atoms

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.TextUnit
import com.composeunstyled.LocalContentColor
import com.composeunstyled.LocalTextStyle
import com.composeunstyled.Text
import com.composeunstyled.theme.Theme
import dev.jdgarita.frnk.ui.theme.colors
import dev.jdgarita.frnk.ui.theme.ext.resolve
import dev.jdgarita.frnk.ui.theme.shapeSmall
import dev.jdgarita.frnk.ui.theme.textStyles

/**
 * Draws the deprecated [FrnkTextState.Legacy] states as they were drawn before the text contract. It goes
 * away with them. A replaced text renderer never sees these states.
 */
@Composable
internal fun FrnkLegacyText(
    state: FrnkTextState.Legacy,
    modifier: Modifier
) {
    when (state) {
        is FrnkTextState.AppName ->
            FrnkStyledText(state = state, text = state.annotated, modifier = modifier)

        is FrnkTextState.Resolvable ->
            FrnkStyledText(state = state, text = AnnotatedString(state.content.resolve()), modifier = modifier)
    }
}

/** Resolves the shared style/color/weight from [state]'s tokens and draws [text]. */
@Composable
private fun FrnkStyledText(
    state: FrnkTextState.Legacy,
    text: AnnotatedString,
    modifier: Modifier
) {
    val styleToken = state.style
    val colorToken = state.color
    val resolvedStyle =
        if (styleToken == null) LocalTextStyle.current else Theme[textStyles][styleToken]
    val resolvedFontSize =
        if (state.fontSize == TextUnit.Unspecified) resolvedStyle.fontSize else state.fontSize
    val resolvedColor =
        if (colorToken == null) LocalContentColor.current else Theme[colors][colorToken]
    val resolvedFontWeight =
        if (state.fontWeight == null) resolvedStyle.fontWeight else state.fontWeight

    Text(
        modifier = modifier.frnkSkeleton(state.skeleton, shape = shapeSmall),
        text = text,
        color = resolvedColor.copy(alpha = state.colorAlpha),
        style = resolvedStyle,
        fontSize = resolvedFontSize,
        textAlign = state.textAlign,
        singleLine = state.singleLine,
        fontWeight = resolvedFontWeight
    )
}