package dev.jdgarita.frnk.ui.contract.ext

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
import kotlin.test.Test
import kotlin.test.assertEquals

/** The color tokens each [FrnkButtonTone] maps to. */
class FrnkButtonToneExtTest {
    @Test
    fun colorToken_ofEveryTone() =
        assertEquals(
            mapOf(
                FrnkButtonTone.Accent to colorPrimary,
                FrnkButtonTone.Neutral to colorOnSurface,
                FrnkButtonTone.Destructive to colorError,
                FrnkButtonTone.Warning to colorWarning,
                FrnkButtonTone.Success to colorSuccess
            ),
            FrnkButtonTone.entries.associateWith { it.colorToken() }
        )

    @Test
    fun onColorToken_ofEveryTone() =
        assertEquals(
            mapOf(
                FrnkButtonTone.Accent to colorOnPrimary,
                FrnkButtonTone.Neutral to colorSurface,
                FrnkButtonTone.Destructive to colorOnError,
                FrnkButtonTone.Warning to colorOnWarning,
                FrnkButtonTone.Success to colorOnSuccess
            ),
            FrnkButtonTone.entries.associateWith { it.onColorToken() }
        )

    @Test
    fun outlineToken_ofEveryTone() =
        assertEquals(
            mapOf(
                FrnkButtonTone.Accent to colorPrimary,
                FrnkButtonTone.Neutral to colorOutline,
                FrnkButtonTone.Destructive to colorError,
                FrnkButtonTone.Warning to colorWarning,
                FrnkButtonTone.Success to colorSuccess
            ),
            FrnkButtonTone.entries.associateWith { it.outlineToken() }
        )
}