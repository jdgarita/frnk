package dev.jdgarita.frnk.ui.contract.ext

import androidx.compose.ui.unit.Dp
import com.composeunstyled.theme.ThemeToken
import dev.jdgarita.frnk.ui.contract.FrnkButtonSize
import dev.jdgarita.frnk.ui.contract.FrnkTextRole
import dev.jdgarita.frnk.ui.theme.sizeControlHeight
import dev.jdgarita.frnk.ui.theme.sizeControlHeightCompact

/** The token with the height a button of this size looks. */
internal fun FrnkButtonSize.heightToken(): ThemeToken<Dp> =
    when (this) {
        FrnkButtonSize.Regular -> sizeControlHeight
        FrnkButtonSize.Compact -> sizeControlHeightCompact
    }

/** The role of the label in a button of this size. */
internal fun FrnkButtonSize.labelRole(): FrnkTextRole =
    when (this) {
        FrnkButtonSize.Regular -> FrnkTextRole.ButtonLabel
        FrnkButtonSize.Compact -> FrnkTextRole.ButtonLabelCompact
    }