package dev.jdgarita.frnk.ui.atoms.ext

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.composeunstyled.theme.ThemeToken
import dev.jdgarita.frnk.ui.atoms.FrnkDialogVariant
import dev.jdgarita.frnk.ui.contract.FrnkButtonTone
import dev.jdgarita.frnk.ui.contract.FrnkTextTone
import dev.jdgarita.frnk.ui.theme.colorError
import dev.jdgarita.frnk.ui.theme.colorOnSurface
import dev.jdgarita.frnk.ui.theme.colorPrimary
import dev.jdgarita.frnk.ui.theme.colorSuccess
import dev.jdgarita.frnk.ui.theme.colorWarning
import dev.jdgarita.frnk.ui.theme.iconCheck
import dev.jdgarita.frnk.ui.theme.iconDelete
import dev.jdgarita.frnk.ui.theme.iconInfo
import dev.jdgarita.frnk.ui.theme.iconWarning

/** The color token that tints this variant's badge. */
internal fun FrnkDialogVariant.tintToken(): ThemeToken<Color> =
    when (this) {
        FrnkDialogVariant.Accent -> colorPrimary
        FrnkDialogVariant.Destructive -> colorError
        FrnkDialogVariant.Warning -> colorWarning
        FrnkDialogVariant.Success -> colorSuccess
        FrnkDialogVariant.Neutral -> colorOnSurface
    }

/** The tone of this variant's primary action. */
internal fun FrnkDialogVariant.buttonTone(): FrnkButtonTone =
    when (this) {
        FrnkDialogVariant.Accent -> FrnkButtonTone.Accent
        FrnkDialogVariant.Destructive -> FrnkButtonTone.Destructive
        FrnkDialogVariant.Warning -> FrnkButtonTone.Warning
        FrnkDialogVariant.Success -> FrnkButtonTone.Success
        FrnkDialogVariant.Neutral -> FrnkButtonTone.Neutral
    }

/** The tone of this variant's eyebrow. */
internal fun FrnkDialogVariant.textTone(): FrnkTextTone =
    when (this) {
        FrnkDialogVariant.Accent -> FrnkTextTone.Accent
        FrnkDialogVariant.Destructive -> FrnkTextTone.Destructive
        FrnkDialogVariant.Warning -> FrnkTextTone.Warning
        FrnkDialogVariant.Success -> FrnkTextTone.Success
        FrnkDialogVariant.Neutral -> FrnkTextTone.Strong
    }

/** The badge glyph used when the state names none. */
internal fun FrnkDialogVariant.defaultIconToken(): ThemeToken<ImageVector> =
    when (this) {
        FrnkDialogVariant.Accent -> iconInfo
        FrnkDialogVariant.Destructive -> iconDelete
        FrnkDialogVariant.Warning -> iconWarning
        FrnkDialogVariant.Success -> iconCheck
        FrnkDialogVariant.Neutral -> iconInfo
    }