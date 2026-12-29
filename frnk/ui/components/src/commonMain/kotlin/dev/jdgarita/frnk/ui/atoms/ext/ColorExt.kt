package dev.jdgarita.frnk.ui.atoms.ext

import androidx.compose.ui.graphics.Color

/** This color with its own alpha multiplied by [opacity]. */
internal fun Color.faded(opacity: Float): Color = copy(alpha = alpha * opacity)