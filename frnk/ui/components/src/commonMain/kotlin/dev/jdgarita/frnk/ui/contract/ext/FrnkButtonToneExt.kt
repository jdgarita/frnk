package dev.jdgarita.frnk.ui.contract.ext

import androidx.compose.ui.graphics.Color
import com.composeunstyled.theme.ThemeToken
import dev.jdgarita.frnk.ui.contract.FrnkButtonTone
import dev.jdgarita.frnk.ui.theme.colorError
import dev.jdgarita.frnk.ui.theme.colorOnError
import dev.jdgarita.frnk.ui.theme.colorOnPrimary
import dev.jdgarita.frnk.ui.theme.colorOnSuccess
import dev.jdgarita.frnk.ui.theme.colorOnSurface
import dev.jdgarita.frnk.ui.theme.colorOnWarning
import dev.jdgarita.frnk.ui.theme.colorOutline
import dev.jdgarita.frnk.ui.theme.colorPrimary
import dev.jdgarita.frnk.ui.theme.colorSuccess
import dev.jdgarita.frnk.ui.theme.colorSurface
import dev.jdgarita.frnk.ui.theme.colorWarning

/** The token that fills a high-emphasis button, and that colors the label of the other two. */
internal fun FrnkButtonTone.colorToken(): ThemeToken<Color> =
    when (this) {
        FrnkButtonTone.Accent -> colorPrimary
        FrnkButtonTone.Neutral -> colorOnSurface
        FrnkButtonTone.Destructive -> colorError
        FrnkButtonTone.Warning -> colorWarning
        FrnkButtonTone.Success -> colorSuccess
    }

/** The token that colors the label on a [colorToken] fill. */
internal fun FrnkButtonTone.onColorToken(): ThemeToken<Color> =
    when (this) {
        FrnkButtonTone.Accent -> colorOnPrimary
        FrnkButtonTone.Neutral -> colorSurface
        FrnkButtonTone.Destructive -> colorOnError
        FrnkButtonTone.Warning -> colorOnWarning
        FrnkButtonTone.Success -> colorOnSuccess
    }

/** The token that colors the outline of a medium-emphasis button. */
internal fun FrnkButtonTone.outlineToken(): ThemeToken<Color> = if (this == FrnkButtonTone.Neutral) colorOutline else colorToken()