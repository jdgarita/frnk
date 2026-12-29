@file:Suppress("DEPRECATION")

package dev.jdgarita.frnk.ui.atoms

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import dev.jdgarita.frnk.ui.contract.FrnkButtonEmphasis
import dev.jdgarita.frnk.ui.contract.FrnkButtonSize
import dev.jdgarita.frnk.ui.contract.FrnkButtonTone
import dev.jdgarita.frnk.ui.theme.FrnkIconSource
import dev.jdgarita.frnk.ui.theme.FrnkStringSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The deprecated button bridges map onto the new emphasis, enabled and icon, and new calls keep the new constructor. */
class FrnkButtonBridgeTest : RobolectricComposeTest() {
    @Test
    fun variantConstructor_mapsEachVariantToItsEmphasis() {
        val expected =
            mapOf(
                FrnkButtonVariant.Filled to FrnkButtonEmphasis.High,
                FrnkButtonVariant.Outlined to FrnkButtonEmphasis.Medium,
                FrnkButtonVariant.Ghost to FrnkButtonEmphasis.Low
            )

        expected.forEach { (variant, emphasis) ->
            val content = FrnkButtonState.Content(text = "Save", variant = variant)

            assertEquals(emphasis, content.emphasis, "emphasis of $variant")
            assertEquals(FrnkStringSource.Raw("Save"), content.label)
            assertEquals(true, content.enabled, "enabled defaults to true for $variant")
        }
    }

    @Test
    fun variantConstructor_carriesEnabledAndLeadingIcon() {
        val icon = testIcon()

        val content =
            FrnkButtonState.Content(
                text = "Save",
                enabled = false,
                variant = FrnkButtonVariant.Outlined,
                leadingIcon = icon
            )

        assertEquals(false, content.enabled)
        assertEquals(FrnkIconSource.Vector(icon), content.leadingIcon)
        assertNull(content.trailingIcon)
        assertEquals(FrnkButtonTone.Accent, content.tone)
        assertEquals(FrnkButtonSize.Regular, content.size)
    }

    @Test
    fun imageVectorConstructor_wrapsTheIcon_andCarriesEnabled() {
        val icon = testIcon()

        val content = FrnkButtonState.Content(text = "Save", enabled = false, leadingIcon = icon)

        assertEquals(FrnkButtonEmphasis.High, content.emphasis)
        assertEquals(false, content.enabled)
        assertEquals(FrnkIconSource.Vector(icon), content.leadingIcon)
        assertNull(content.trailingIcon)
    }

    @Test
    fun stringArgument_resolvesToTheNewConstructor() {
        val content = FrnkButtonState.Content("Save")

        assertEquals(FrnkStringSource.Raw("Save"), content.label)
        assertEquals(FrnkButtonEmphasis.High, content.emphasis)
        assertEquals(FrnkButtonTone.Accent, content.tone)
        assertEquals(FrnkButtonSize.Regular, content.size)
        assertEquals(true, content.enabled)
        assertNull(content.leadingIcon)
        assertNull(content.trailingIcon)
    }

    @Test
    fun enabledNamedArgument_resolvesToTheNewConstructor() {
        val content = FrnkButtonState.Content(text = "Save", enabled = false)

        assertEquals(FrnkStringSource.Raw("Save"), content.label)
        assertEquals(FrnkButtonEmphasis.High, content.emphasis)
        assertEquals(false, content.enabled)
        assertNull(content.leadingIcon)
    }

    private fun testIcon(): ImageVector =
        ImageVector
            .Builder(
                name = "bridge-icon",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).build()
}