package dev.jdgarita.frnk.ui.scaffolds.sheet

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import dev.jdgarita.frnk.ui.atoms.RobolectricComposeTest
import dev.jdgarita.frnk.ui.theme.FrnkTheme
import dev.jdgarita.frnk.ui.theme.FrnkThemeConfig
import dev.jdgarita.frnk.ui.theme.iconSizeMd
import dev.jdgarita.frnk.ui.theme.sizeTouchTarget
import dev.jdgarita.frnk.ui.theme.spacingModalGutter
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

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

    /** Draws the sheet surface with a ✕ and measures the sheet, the ✕'s glyph and the ✕'s box. */
    private fun ComposeUiTest.closeLayout(config: FrnkThemeConfig): CloseLayout {
        setContent {
            FrnkTheme(config = config) {
                FrnkModalSheetSurface(
                    modifier = Modifier.testTag(SHEET_TAG),
                    close = FrnkModalSheetClose(contentDescription = CLOSE, onClick = {})
                ) {
                    Box(modifier = Modifier.fillMaxWidth().height(200.dp))
                }
            }
        }
        waitForIdle()
        return CloseLayout(
            sheet = onNodeWithTag(SHEET_TAG).getUnclippedBoundsInRoot(),
            glyph = onNodeWithContentDescription(CLOSE, useUnmergedTree = true).getUnclippedBoundsInRoot(),
            button = onNode(closeButtonMatcher(), useUnmergedTree = true).getUnclippedBoundsInRoot()
        )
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

    @Test
    fun byDefault_theCloseGlyphCentreIs40dpUnderTheSheetTop() =
        runComposeUiTest {
            val layout = closeLayout(FrnkThemeConfig.Default)

            assertDp(48.dp, layout.button.width, "close box width")
            assertDp(40.dp, layout.glyphCentreFromTop, "glyph centre under the sheet top")
        }

    @Test
    fun aTouchTargetOf56dp_keepsTheGlyphOn24dpAnd40dpDown() =
        runComposeUiTest {
            val layout = closeLayout(touchTarget(56.dp))

            assertDp(56.dp, layout.button.width, "close box width")
            assertDp(24.dp, layout.glyphEndInset, "glyph end inset from the sheet end")
            assertDp(40.dp, layout.glyphCentreFromTop, "glyph centre under the sheet top")
        }

    @Test
    fun aTouchTargetOf72dp_keepsTheGlyphOn24dpAnd40dpDown() =
        runComposeUiTest {
            val layout = closeLayout(touchTarget(72.dp))

            assertDp(72.dp, layout.button.width, "close box width")
            assertDp(24.dp, layout.glyphEndInset, "glyph end inset from the sheet end")
            assertDp(40.dp, layout.glyphCentreFromTop, "glyph centre under the sheet top")
        }

    /**
     * The end inset reaches 0 at 72dp and the top inset at 80dp. A bigger box moves the glyph, but the box itself
     * must stay inside the sheet.
     */
    @Test
    fun aTouchTargetOf96dp_keepsTheCloseBoxInsideTheSheetsTopAndEndEdges() =
        runComposeUiTest {
            val layout = closeLayout(touchTarget(96.dp))

            assertDp(96.dp, layout.button.width, "close box width")
            assertTrue(
                layout.button.top.value >= layout.sheet.top.value - TOLERANCE_DP,
                "close box top ${layout.button.top} is above the sheet top ${layout.sheet.top}"
            )
            assertTrue(
                layout.button.right.value <= layout.sheet.right.value + TOLERANCE_DP,
                "close box end ${layout.button.right} is past the sheet end ${layout.sheet.right}"
            )
        }

    @Test
    fun anIconSizeOf32dp_keepsTheGlyphOn24dpAnd40dpDown() =
        runComposeUiTest {
            val layout = closeLayout(FrnkThemeConfig(iconSizeOverrides = mapOf(iconSizeMd to 32.dp)))

            assertDp(32.dp, layout.glyph.width, "glyph width")
            assertDp(24.dp, layout.glyphEndInset, "glyph end inset from the sheet end")
            assertDp(40.dp, layout.glyphCentreFromTop, "glyph centre under the sheet top")
        }

    /**
     * The leading header reserves the ✕'s box at its end, so a title that fills the width ends where the box starts.
     * Checked at the default and at 72dp, where the reserve is widest.
     */
    @Test
    fun aLongLeadingTitle_doesNotRunUnderTheCloseBox_byDefault_andAt72dp() =
        listOf(FrnkThemeConfig.Default, touchTarget(72.dp)).forEach { config ->
            runComposeUiTest {
                setContent {
                    FrnkTheme(config = config) {
                        FrnkModalSheetSurface(
                            modifier = Modifier.testTag(SHEET_TAG),
                            close = FrnkModalSheetClose(contentDescription = CLOSE, onClick = {})
                        ) {
                            FrnkSheetHeader(title = LONG_TITLE)
                        }
                    }
                }
                waitForIdle()

                val title = onNodeWithText(LONG_TITLE).getUnclippedBoundsInRoot()
                val button = onNode(closeButtonMatcher(), useUnmergedTree = true).getUnclippedBoundsInRoot()
                assertTrue(
                    title.top.value < button.bottom.value,
                    "the title ($title) must share the band of the close box ($button), or the test proves nothing"
                )
                assertTrue(
                    title.right.value <= button.left.value + TOLERANCE_DP,
                    "title ends at ${title.right}, past the close box that starts at ${button.left} (config touch target ${config.sizeOverrides})"
                )
                assertDp(button.left, title.right, "title end, or the title is too short to fill the width")
            }
        }

    /** The ✕'s geometry, in dp, with the sheet as the origin for the derived numbers. */
    private class CloseLayout(
        val sheet: DpRect,
        val glyph: DpRect,
        val button: DpRect
    ) {
        /** From the sheet's end edge to the glyph's end. */
        val glyphEndInset: Dp get() = sheet.right - glyph.right

        /** From the sheet's top edge to the glyph's centre. */
        val glyphCentreFromTop: Dp get() = (glyph.top + glyph.bottom) / 2 - sheet.top
    }

    private fun closeButtonMatcher() = hasClickAction() and hasAnyDescendant(hasContentDescription(CLOSE))

    private fun assertDp(
        expected: Dp,
        actual: Dp,
        what: String
    ) {
        assertTrue(abs(actual.value - expected.value) <= TOLERANCE_DP, "$what: expected $expected, was $actual")
    }

    private fun touchTarget(value: Dp) = FrnkThemeConfig(sizeOverrides = mapOf(sizeTouchTarget to value))

    private fun gutter(value: Dp) = FrnkThemeConfig(spacingOverrides = mapOf(spacingModalGutter to value))

    private companion object {
        const val SHEET_TAG = "FrnkModalSheetDefaultsTest.sheet"
        const val CLOSE = "Close sheet"
        const val TOLERANCE_DP = 1f

        /** Robolectric draws a character about 1px wide, so it takes this many to fill the width of the window. */
        val LONG_TITLE = "Review the recovery options for your account before the next sign in. ".repeat(10).trim()
    }
}