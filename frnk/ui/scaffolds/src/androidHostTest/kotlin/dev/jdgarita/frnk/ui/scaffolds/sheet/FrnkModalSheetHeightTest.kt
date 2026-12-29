package dev.jdgarita.frnk.ui.scaffolds.sheet

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.waitUntilDoesNotExist
import androidx.compose.ui.test.waitUntilExactlyOneExists
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import dev.jdgarita.frnk.ui.atoms.RobolectricComposeTest
import dev.jdgarita.frnk.ui.atoms.setFrnkContent
import dev.jdgarita.frnk.ui.tokens.FrnkSpacing
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val BODY_TAG = "FrnkModalSheetHeightTest.body"
private const val SHEET_TAG = "FrnkModalSheetHeightTest.sheet"
private const val SURFACE_TAG = "FrnkModalSheetHeightTest.surface"

/** A pixel of rounding, for the detent and for the offset of the sheet. */
private const val PIXEL_TOLERANCE = 1.5f

private val ShortBody = 40.dp
private val TallBody = 2_000.dp

/** The inset before and after the change, growing and shrinking. */
private val InsetChanges = listOf(0.dp to 48.dp, 48.dp to 0.dp)

/**
 * How tall [FrnkModalSheet] draws its surface. A sheet with a `heightFraction` or a `topInset` reaches the bottom
 * edge of the window whatever its content measures, and a sheet with neither is as tall as its content.
 *
 * The surface is measured through a `surfaceBackdrop` that matches its size.
 */
@OptIn(ExperimentalTestApi::class)
class FrnkModalSheetHeightTest : RobolectricComposeTest() {
    @Test
    fun short_content_with_a_height_fraction_reaches_the_bottom_edge() =
        runComposeUiTest {
            setSheet { TestSheet(heightFraction = 0.5f) }

            assertSurface(top = windowHeight() / 2, bottom = windowHeight())
        }

    @Test
    fun short_content_with_a_top_inset_reaches_the_bottom_edge() =
        runComposeUiTest {
            setSheet { TestSheet(topInset = 30.dp) }

            assertSurface(top = px(30.dp), bottom = windowHeight())
        }

    @Test
    fun a_top_inset_that_changes_while_the_sheet_is_up_moves_its_top_edge() =
        runComposeUiTest {
            // Insets report 0 until the window is attached, so the real value can arrive after the sheet has risen.
            var topInset by mutableStateOf(0.dp)
            var body by mutableStateOf(ShortBody)
            setSheet { TestSheet(topInset = topInset, body = body) }

            listOf(ShortBody, TallBody).forEach { eachBody ->
                runOnIdle { body = eachBody }
                listOf(0.dp, 48.dp, 20.dp, 0.dp).forEach { eachInset ->
                    runOnIdle { topInset = eachInset }
                    waitForIdle()

                    assertSurface(top = px(eachInset), bottom = windowHeight(), "$eachBody body, $eachInset inset")
                }
            }
        }

    /** A host may compose the sheet hidden long before it shows it, so the inset can change with nothing measured. */
    @Test
    fun a_top_inset_that_changes_while_the_sheet_is_hidden_applies_when_it_is_shown() =
        runComposeUiTest {
            var shown by mutableStateOf(false)
            var topInset by mutableStateOf(0.dp)
            setFrnkContent { TestSheet(topInset = topInset, visible = shown) }
            waitForIdle()

            listOf(48.dp, 20.dp).forEach { eachInset ->
                runOnIdle { topInset = eachInset }
                waitForIdle()
                runOnIdle { shown = true }
                waitUntilExactlyOneExists(hasTestTag(BODY_TAG))
                waitForIdle()
                assertSurface(top = px(eachInset), bottom = windowHeight(), "$eachInset inset")

                runOnIdle { shown = false }
                waitUntilDoesNotExist(hasTestTag(BODY_TAG))
            }
        }

    @Test
    fun tall_content_stops_at_the_height_fraction() =
        runComposeUiTest {
            setSheet { TestSheet(heightFraction = 0.5f, body = TallBody) }

            assertSurface(top = windowHeight() / 2, bottom = windowHeight())
        }

    @Test
    fun without_a_height_the_sheet_is_as_tall_as_its_content() =
        runComposeUiTest {
            setSheet { TestSheet() }

            val chrome = FrnkSpacing.md + FrnkModalSheetDefaults.IndicatorHeight + FrnkSpacing.xs + FrnkSpacing.md
            assertSurface(top = windowHeight() - px(chrome + ShortBody), bottom = windowHeight())
        }

    @Test
    fun the_shadow_of_an_elevated_sheet_stays_inside_its_height() =
        runComposeUiTest {
            setSheet { TestSheet(heightFraction = 0.5f, elevated = true) }

            val sheet = boundsOf(SHEET_TAG)
            assertEquals(windowHeight() / 2, sheet.top, PIXEL_TOLERANCE, "top of the sheet, shadow included")
            // The shadow takes 28 dp above the surface.
            assertSurface(top = windowHeight() / 2 + px(28.dp), bottom = windowHeight())
        }

    @Test
    fun a_swipe_down_below_short_content_dismisses() =
        runComposeUiTest {
            var shown by mutableStateOf(true)
            var dismissals = 0
            setSheet {
                TestSheet(
                    heightFraction = 0.5f,
                    visible = shown,
                    onDismiss = {
                        dismissals += 1
                        shown = false
                    }
                )
            }

            onNodeWithTag(SHEET_TAG).performTouchInput { swipeDown(startY = height * 0.6f) }
            waitUntilDoesNotExist(hasTestTag(BODY_TAG))

            runOnIdle { assertEquals(1, dismissals) }
        }

    /**
     * The strip between short content and the bottom edge belongs to the sheet, also when the surface is
     * transparent, so only a tap above the sheet is outside it.
     */
    @Test
    fun a_tap_above_the_sheet_dismisses_and_a_tap_below_short_content_does_not() =
        runComposeUiTest {
            var shown by mutableStateOf(true)
            setSheet {
                TestSheet(
                    heightFraction = 0.5f,
                    visible = shown,
                    onDismiss = { shown = false }
                )
            }

            onNodeWithTag(SHEET_TAG).performTouchInput { click(Offset(centerX, height * 0.9f)) }
            waitForIdle()
            runOnIdle { assertTrue(shown, "a tap below the content must not dismiss") }

            onNodeWithTag(SHEET_TAG).performTouchInput { click(Offset(centerX, -height * 0.5f)) }
            waitUntilDoesNotExist(hasTestTag(BODY_TAG))
            runOnIdle { assertFalse(shown, "a tap above the sheet must dismiss") }
        }

    /**
     * An inset that lands while the sheet is still rising. The clock is held, so the rise is stopped midway, and
     * the sheet must then reach the new inset once it settles, without dismissing.
     */
    @Test
    fun an_inset_that_changes_while_the_sheet_rises_is_applied_once_it_settles() =
        listOf(ShortBody, TallBody).forEach { eachBody ->
            InsetChanges.forEach { (startInset, newInset) ->
                runComposeUiTest {
                    mainClock.autoAdvance = false
                    var topInset by mutableStateOf(startInset)
                    var dismissals = 0
                    setFrnkContent {
                        TestSheet(topInset = topInset, body = eachBody, onDismiss = { dismissals += 1 })
                    }
                    // The modal takes a few frames to attach, so the clock runs until the sheet is above the bottom edge.
                    mainClock.advanceTimeUntil {
                        onAllNodesWithTag(SURFACE_TAG).fetchSemanticsNodes().isNotEmpty() &&
                            boundsOf(SURFACE_TAG).top < windowHeight() * 0.9f
                    }

                    val bottom = windowHeight()
                    val midRise = boundsOf(SURFACE_TAG).top
                    assertTrue(
                        midRise > px(startInset) + PIXEL_TOLERANCE,
                        "$eachBody body, $startInset to $newInset: not rising any more, top at $midRise"
                    )
                    assertTrue(
                        midRise < bottom - PIXEL_TOLERANCE,
                        "$eachBody body, $startInset to $newInset: not yet rising, top at $midRise"
                    )

                    runOnIdle { topInset = newInset }
                    waitForIdle()
                    mainClock.autoAdvance = true
                    waitForIdle()

                    assertSurface(top = px(newInset), bottom = bottom, "$eachBody body, $startInset to $newInset")
                    assertEquals(0, dismissals, "dismissals")
                }
            }
        }

    @Composable
    private fun TestSheet(
        heightFraction: Float = 1f,
        topInset: Dp = Dp.Unspecified,
        body: Dp = ShortBody,
        elevated: Boolean = false,
        visible: Boolean = true,
        onDismiss: () -> Unit = {}
    ) {
        FrnkModalSheet(
            visible = visible,
            onDismiss = onDismiss,
            modifier = Modifier.testTag(SHEET_TAG),
            dismissOnClickOutside = true,
            heightFraction = heightFraction,
            topInset = topInset,
            surfaceBackdrop = { Box(modifier = Modifier.matchParentSize().testTag(SURFACE_TAG)) },
            elevated = elevated
        ) {
            Box(modifier = Modifier.fillMaxWidth().height(body).testTag(BODY_TAG))
        }
    }

    private fun ComposeUiTest.setSheet(sheet: @Composable () -> Unit) {
        setFrnkContent { sheet() }
        waitUntilExactlyOneExists(hasTestTag(BODY_TAG))
        waitForIdle()
    }

    private fun ComposeUiTest.assertSurface(
        top: Float,
        bottom: Float,
        what: String = "surface"
    ) {
        assertTrue(bottom > 0f)
        val surface = boundsOf(SURFACE_TAG)
        assertEquals(bottom, surface.bottom, PIXEL_TOLERANCE, "$what: bottom edge")
        assertEquals(top, surface.top, PIXEL_TOLERANCE, "$what: top edge")
    }

    /** The bounds of the node itself. `boundsInRoot` would cut off what lies past the edge of the window. */
    private fun ComposeUiTest.boundsOf(tag: String): Rect {
        val node = onNodeWithTag(tag).fetchSemanticsNode()
        return Rect(node.positionInRoot, node.size.toSize())
    }

    private fun ComposeUiTest.windowHeight(): Float =
        onNodeWithTag(SHEET_TAG)
            .fetchSemanticsNode()
            .layoutInfo
            .coordinates
            .findRootCoordinates()
            .size
            .height
            .toFloat()

    private fun ComposeUiTest.px(value: Dp): Float = with(density) { value.toPx() }
}