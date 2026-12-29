package dev.jdgarita.frnk.ui.contract.ext

import androidx.compose.ui.graphics.Color
import com.composeunstyled.theme.ThemeToken
import dev.jdgarita.frnk.ui.contract.FrnkTextTone
import dev.jdgarita.frnk.ui.theme.colorError
import dev.jdgarita.frnk.ui.theme.colorOnSurface
import dev.jdgarita.frnk.ui.theme.colorOnSurfaceVariant
import dev.jdgarita.frnk.ui.theme.colorPrimary
import dev.jdgarita.frnk.ui.theme.colorSuccess
import dev.jdgarita.frnk.ui.theme.colorWarning

/** The token that colors this tone, or null for [FrnkTextTone.Inherit]. */
internal fun FrnkTextTone.colorToken(): ThemeToken<Color>? =
    when (this) {
        FrnkTextTone.Inherit -> null
        FrnkTextTone.Strong -> colorOnSurface
        FrnkTextTone.Muted -> colorOnSurfaceVariant
        FrnkTextTone.Accent -> colorPrimary
        FrnkTextTone.Destructive -> colorError
        FrnkTextTone.Warning -> colorWarning
        FrnkTextTone.Success -> colorSuccess
    }