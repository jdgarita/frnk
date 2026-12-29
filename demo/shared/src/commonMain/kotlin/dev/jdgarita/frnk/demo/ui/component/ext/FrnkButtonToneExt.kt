package dev.jdgarita.frnk.demo.ui.component.ext

import androidx.compose.ui.graphics.Color
import com.composeunstyled.theme.ThemeToken
import dev.jdgarita.frnk.ui.contract.FrnkButtonTone
import dev.jdgarita.frnk.ui.theme.colorError
import dev.jdgarita.frnk.ui.theme.colorOnError
import dev.jdgarita.frnk.ui.theme.colorOnPrimary
import dev.jdgarita.frnk.ui.theme.colorOnSuccess
import dev.jdgarita.frnk.ui.theme.colorOnSurface
import dev.jdgarita.frnk.ui.theme.colorOnWarning
import dev.jdgarita.frnk.ui.theme.colorPrimary
import dev.jdgarita.frnk.ui.theme.colorSuccess
import dev.jdgarita.frnk.ui.theme.colorSurface
import dev.jdgarita.frnk.ui.theme.colorWarning

/** The token that fills the demo's High button, and that colors the outline and label of its Medium one. */
internal fun FrnkButtonTone.fillToken(): ThemeToken<Color> =
    when (this) {
        FrnkButtonTone.Accent -> colorPrimary
        FrnkButtonTone.Neutral -> colorOnSurface
        FrnkButtonTone.Destructive -> colorError
        FrnkButtonTone.Warning -> colorWarning
        FrnkButtonTone.Success -> colorSuccess
    }

/** The token that colors the label on a [fillToken] fill. */
internal fun FrnkButtonTone.onFillToken(): ThemeToken<Color> =
    when (this) {
        FrnkButtonTone.Accent -> colorOnPrimary
        FrnkButtonTone.Neutral -> colorSurface
        FrnkButtonTone.Destructive -> colorOnError
        FrnkButtonTone.Warning -> colorOnWarning
        FrnkButtonTone.Success -> colorOnSuccess
    }