package dev.jdgarita.frnk.ui.atoms

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.composeunstyled.LocalContentColor
import com.composeunstyled.LocalTextStyle
import com.composeunstyled.Text
import com.composeunstyled.theme.Theme
import com.composeunstyled.theme.ThemeToken
import dev.jdgarita.frnk.ui.contract.FrnkTextRenderer
import dev.jdgarita.frnk.ui.contract.ext.colorToken
import dev.jdgarita.frnk.ui.contract.ext.styleToken
import dev.jdgarita.frnk.ui.theme.FrnkLetterCase
import dev.jdgarita.frnk.ui.theme.colors
import dev.jdgarita.frnk.ui.theme.ext.resolve
import dev.jdgarita.frnk.ui.theme.letterCases
import dev.jdgarita.frnk.ui.theme.shapeSmall
import dev.jdgarita.frnk.ui.theme.textStyles

/**
 * frnk's own drawing of text: the role gives the style and the letter case, and the tone gives the color.
 *
 * A custom [FrnkTextRenderer] calls [Render] for the states it does not draw itself. It must not call
 * [FrnkText] for them, because that calls the custom renderer again without end.
 */
object FrnkDefaultTextRenderer : FrnkTextRenderer {
    @Suppress("DEPRECATION")
    @Composable
    override fun Render(
        state: FrnkTextState,
        modifier: Modifier
    ) {
        when (state) {
            is FrnkTextState.Content -> FrnkContentText(state, modifier)

            FrnkTextState.Skeleton ->
                FrnkSkeletonBox(modifier.width(120.dp).height(16.dp), shape = shapeSmall)

            // FrnkText never sends these here. A direct call still draws them.
            is FrnkTextState.Legacy -> FrnkLegacyText(state, modifier)
        }
    }
}

@Composable
private fun FrnkContentText(
    state: FrnkTextState.Content,
    modifier: Modifier
) {
    val styleToken = state.role.styleToken()
    val colorToken = state.tone.colorToken()
    val letterCase =
        if (styleToken == null) FrnkLetterCase.AsWritten else Theme[letterCases][ThemeToken(styleToken.name)]
    val text = state.content.resolve()

    Text(
        // uppercase() does not depend on the device language.
        text =
            when (letterCase) {
                FrnkLetterCase.AsWritten -> text
                FrnkLetterCase.Uppercase -> text.uppercase()
            },
        modifier = modifier,
        style = if (styleToken == null) LocalTextStyle.current else Theme[textStyles][styleToken],
        // The ambient color keeps its alpha, so a translucent content color stays translucent.
        color = if (colorToken == null) LocalContentColor.current else Theme[colors][colorToken],
        textAlign = state.textAlign,
        maxLines = state.maxLines,
        overflow = state.overflow
    )
}