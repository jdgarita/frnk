package dev.jdgarita.frnk.ui.scaffolds.sheet

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.jdgarita.frnk.ui.atoms.RobolectricComposeTest
import dev.jdgarita.frnk.ui.theme.FrnkTheme
import dev.jdgarita.frnk.ui.theme.FrnkThemeConfig
import dev.jdgarita.frnk.ui.theme.spacingModalGutter
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The sheet's ✕ follows [FrnkModalSheetDefaults.Gutter]: its glyph ends on the same edge as the sheet's content,
 * also when a host overrides only `spacingModalGutter`.
 */
@OptIn(ExperimentalTestApi::class)
class FrnkModalSheetDefaultsTest : RobolectricComposeTest() {
    /** Draws the sheet surface with a ✕ and returns how far the glyph ends from the sheet's end edge. */
    private fun ComposeUiTest.glyphEndInset(config: FrnkThemeConfig): Dp {
        setContent {
            FrnkTheme(config = config) {
                FrnkModalSheetSurface(
                    modifier = Modifier.testTag(SHEET_TAG),
                    close = FrnkModalSheetClose(contentDescription = "Close sheet", onClick = {})
                ) {
                    Box(modifier = Modifier.fillMaxWidth().height(200.dp))
                }
            }
        }
        waitForIdle()
        val sheet = onNodeWithTag(SHEET_TAG).getUnclippedBoundsInRoot()
        val glyph = onNodeWithContentDescription("Close sheet", useUnmergedTree = true).getUnclippedBoundsInRoot()
        return sheet.right - glyph.right
    }

    @Test
    fun byDefault_theCloseGlyphEndsOnThe24dpGutter() =
        runComposeUiTest {
            assertEquals(24.dp, glyphEndInset(FrnkThemeConfig.Default))
        }

    @Test
    fun aWiderGutter_movesTheCloseGlyphWithIt() =
        runComposeUiTest {
            assertEquals(40.dp, glyphEndInset(gutter(40.dp)))
        }

    @Test
    fun aGutterNarrowerThanTheGlyphInset_keepsTheCloseButtonInsideTheSheet() =
        runComposeUiTest {
            // The button sits on the sheet's edge, so only its own 12dp around the glyph is left.
            assertEquals(12.dp, glyphEndInset(gutter(4.dp)))
        }

    private fun gutter(value: Dp) = FrnkThemeConfig(spacingOverrides = mapOf(spacingModalGutter to value))

    private companion object {
        const val SHEET_TAG = "FrnkModalSheetDefaultsTest.sheet"
    }
}