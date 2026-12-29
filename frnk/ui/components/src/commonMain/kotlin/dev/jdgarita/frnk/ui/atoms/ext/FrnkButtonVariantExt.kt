@file:Suppress("DEPRECATION")

package dev.jdgarita.frnk.ui.atoms.ext

import dev.jdgarita.frnk.ui.atoms.FrnkButtonVariant
import dev.jdgarita.frnk.ui.contract.FrnkButtonEmphasis

/** The emphasis that draws what this deprecated variant drew. */
internal fun FrnkButtonVariant.toEmphasis(): FrnkButtonEmphasis =
    when (this) {
        FrnkButtonVariant.Filled -> FrnkButtonEmphasis.High
        FrnkButtonVariant.Outlined -> FrnkButtonEmphasis.Medium
        FrnkButtonVariant.Ghost -> FrnkButtonEmphasis.Low
    }