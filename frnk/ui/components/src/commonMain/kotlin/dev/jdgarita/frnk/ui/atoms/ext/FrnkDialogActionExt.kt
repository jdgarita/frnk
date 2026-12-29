package dev.jdgarita.frnk.ui.atoms.ext

import dev.jdgarita.frnk.ui.atoms.FrnkButtonState
import dev.jdgarita.frnk.ui.atoms.FrnkDialogAction
import dev.jdgarita.frnk.ui.atoms.FrnkDialogActionKind
import dev.jdgarita.frnk.ui.atoms.FrnkDialogVariant
import dev.jdgarita.frnk.ui.contract.FrnkButtonEmphasis
import dev.jdgarita.frnk.ui.contract.FrnkButtonTone

/** The button for this action: outlined for [FrnkDialogActionKind.Cancel], filled for the other two kinds. */
internal fun FrnkDialogAction.buttonState(variant: FrnkDialogVariant): FrnkButtonState =
    FrnkButtonState.Content(
        label = label,
        emphasis = if (kind == FrnkDialogActionKind.Cancel) FrnkButtonEmphasis.Medium else FrnkButtonEmphasis.High,
        tone =
            when (kind) {
                FrnkDialogActionKind.Cancel -> FrnkButtonTone.Neutral
                FrnkDialogActionKind.Primary -> variant.buttonTone()
                FrnkDialogActionKind.Destructive -> FrnkButtonTone.Destructive
            }
    )