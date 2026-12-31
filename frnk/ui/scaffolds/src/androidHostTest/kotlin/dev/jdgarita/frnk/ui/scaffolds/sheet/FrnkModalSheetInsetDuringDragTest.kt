package dev.jdgarita.frnk.ui.scaffolds.sheet

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.waitUntilDoesNotExist
import androidx.compose.ui.test.waitUntilExactlyOneExists
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.jdgarita.frnk.ui.atoms.RobolectricComposeTest
import dev.jdgarita.frnk.ui.atoms.setFrnkContent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val BODY_TAG = "FrnkModalSheetInsetDuringDragTest.body"
private const val SHEET_TAG = "FrnkModalSheetInsetDuringDragTest.sheet"

/** A pixel of rounding, for the detent and for the offset of the sheet. */
private const val PIXEL_TOLERANCE = 1.5f

/** Longer than the window a release velocity is measured over, so the release is a drop and not a flick. */
private const val HOLD_MILLIS = 400L

private const val DRAG_STEPS = 10

/** Where the finger goes down, from the top of the sheet: over the grabber, or over the body that scrolls. */
private val Handle = 14.dp
private val Body = 100.dp

/** The inset before and during the drag: it grows, and it shrinks. */
private val InsetChanges = listOf(0.dp to 48.dp, 48.dp to 0.dp)

/**
 * A `topInset` that changes while a finger holds a [FrnkModalSheet]. The release then settles the sheet at its
 * detent with the new inset, or lets it leave and tells the host. The change by itself never makes it leave.
 */
@OptIn(ExperimentalTestApi::class)
class FrnkModalSheetInsetDuringDragTest : RobolectricComposeTest() {
    @Test
    fun a_short_drag_by_the_handle_settles_back_with_the_new_inset() =
        eachInsetChange { sheet ->
            drag(from = Handle, fraction = 0.1f)
            changeInset(sheet)
            release()

            assertSettledWithTheNewInset(sheet)
        }

    @Test
    fun a_long_drag_by_the_handle_dismisses_once_and_the_sheet_presents_again() =
        // Past the middle, near the bottom, and on the Hidden anchor itself.
        listOf(0.6f, 0.9f, 1.2f).forEach { eachFraction ->
            eachInsetChange { sheet ->
                drag(from = Handle, fraction = eachFraction)
                changeInset(sheet)
                release()

                assertDismissedOnceAndPresentsAgain(sheet)
            }
        }

    @Test
    fun a_vetoed_drag_by_the_handle_settles_back_with_the_new_inset() =
        eachInsetChange(canDismiss = false) { sheet ->
            drag(from = Handle, fraction = 0.6f)
            changeInset(sheet)
            release()

            assertSettledWithTheNewInset(sheet)
        }

    /** A pull on the body moves the sheet through nested scroll, which does not hold the sheet's drag lock. */
    @Test
    fun a_long_pull_on_the_body_dismisses_only_on_release() =
        eachInsetChange { sheet ->
            drag(from = Body, fraction = 0.6f)
            changeInset(sheet)
            assertEquals(0, sheet.dismissals, "dismissals with the finger still down")
            onNodeWithTag(SHEET_TAG).assertExists("the sheet must stay under the finger")
            release()

            assertDismissedOnceAndPresentsAgain(sheet)
        }

    @Test
    fun a_vetoed_pull_on_the_body_settles_back_with_the_new_inset() =
        eachInsetChange(canDismiss = false) { sheet ->
            drag(from = Body, fraction = 0.6f)
            changeInset(sheet)
            assertEquals(0, sheet.dismissals, "dismissals with the finger still down")
            release()

            assertSettledWithTheNewInset(sheet)
        }

    /** The sheet is still closer to its detent than to Hidden, but past the distance that dismisses on release. */
    @Test
    fun a_short_pull_on_the_body_stays_under_the_finger_and_dismisses_on_release() =
        eachInsetChange { sheet ->
            drag(from = Body, fraction = 0.3f)
            assertStaysUnderTheFinger(sheet) { changeInset(sheet) }
            release()

            assertDismissedOnceAndPresentsAgain(sheet)
        }

    @Test
    fun a_vetoed_short_pull_on_the_body_settles_back_with_the_new_inset() =
        eachInsetChange(canDismiss = false) { sheet ->
            drag(from = Body, fraction = 0.3f)
            assertStaysUnderTheFinger(sheet) { changeInset(sheet) }
            release()

            assertSettledWithTheNewInset(sheet)
        }

    @Test
    fun a_long_pull_on_the_body_moved_back_above_the_middle_stays_under_the_finger() =
        eachInsetChange { sheet ->
            drag(from = Body, fraction = 0.6f)
            changeInset(sheet)
            val back = -sheetHeight() * 0.3f
            assertStaysUnderTheFinger(sheet, moved = back) { move(back) }
            release()

            assertDismissedOnceAndPresentsAgain(sheet)
        }

    @Test
    fun two_inset_changes_during_a_vetoed_pull_settle_back_with_the_last_one() =
        eachInsetChange(canDismiss = false) { sheet ->
            drag(from = Body, fraction = 0.3f)
            assertStaysUnderTheFinger(sheet) {
                runOnIdle { sheet.topInset = 20.dp }
                waitForIdle()
                changeInset(sheet)
            }
            release()

            assertSettledWithTheNewInset(sheet)
        }

    /** The host hides the sheet, the inset changes mid-slide, and the sheet comes back during that exit or after it. */
    @Test
    fun an_inset_that_changes_while_the_sheet_leaves_applies_when_it_is_presented_again() =
        listOf(true, false).forEach { duringTheExit ->
            eachInsetChange { sheet ->
                mainClock.autoAdvance = false
                val shownTop = sheetTop()
                runOnIdle { sheet.visible = false }
                mainClock.advanceTimeUntil { sheetTop() > shownTop + sheetHeight() * 0.1f }
                assertTrue(sheetTop() < shownTop + sheetHeight() - PIXEL_TOLERANCE, "the sheet must not be gone yet")
                runOnIdle { sheet.topInset = sheet.newInset }
                repeat(2) { mainClock.advanceTimeByFrame() }

                if (!duringTheExit) {
                    mainClock.autoAdvance = true
                    waitUntilDoesNotExist(hasTestTag(BODY_TAG))
                }
                runOnIdle { sheet.visible = true }
                mainClock.autoAdvance = true
                waitUntilExactlyOneExists(hasTestTag(BODY_TAG))
                waitForIdle()

                assertEquals(px(sheet.newInset), sheetTop(), PIXEL_TOLERANCE, "top, back during the exit: $duringTheExit")
            }
        }

    /** The host of one sheet: what it passes in, and what it heard back. */
    private class SheetHost(
        startInset: Dp,
        val newInset: Dp
    ) {
        var visible by mutableStateOf(true)
        var topInset by mutableStateOf(startInset)
        var dismissals = 0
    }

    /** Runs [block] on a fresh, risen sheet for each of [InsetChanges]. */
    private fun eachInsetChange(
        canDismiss: Boolean = true,
        block: ComposeUiTest.(SheetHost) -> Unit
    ) = InsetChanges.forEach { (startInset, newInset) ->
        runComposeUiTest {
            val host = SheetHost(startInset, newInset)
            setFrnkContent {
                FrnkModalSheet(
                    visible = host.visible,
                    onDismiss = {
                        host.dismissals += 1
                        host.visible = false
                    },
                    modifier = Modifier.testTag(SHEET_TAG),
                    topInset = host.topInset,
                    canDismiss = { canDismiss }
                ) {
                    Box(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                        Box(modifier = Modifier.fillMaxWidth().height(2_000.dp).testTag(BODY_TAG))
                    }
                }
            }
            waitUntilExactlyOneExists(hasTestTag(BODY_TAG))
            waitForIdle()
            assertEquals(px(startInset), sheetTop(), PIXEL_TOLERANCE, "top of the sheet before the drag")

            block(host)
        }
    }

    /** Puts a finger down [from] the top of the sheet and pulls the sheet down by [fraction] of its height. */
    private fun ComposeUiTest.drag(
        from: Dp,
        fraction: Float
    ) {
        val distance = sheetHeight() * fraction
        onNodeWithTag(SHEET_TAG).performTouchInput {
            down(Offset(centerX, from.toPx()))
            moveBy(Offset(0f, viewConfiguration.touchSlop + 1f))
        }
        move(distance)
    }

    /** Moves the finger that is down by [distance] pixels. */
    private fun ComposeUiTest.move(distance: Float) {
        // One call per step: the sheet moves under the finger, and touch positions are relative to it.
        repeat(DRAG_STEPS) {
            onNodeWithTag(SHEET_TAG).performTouchInput { moveBy(Offset(0f, distance / DRAG_STEPS)) }
        }
        waitForIdle()
    }

    private fun ComposeUiTest.changeInset(host: SheetHost) {
        runOnIdle { host.topInset = host.newInset }
        waitForIdle()
    }

    private fun ComposeUiTest.release() {
        onNodeWithTag(SHEET_TAG).performTouchInput {
            advanceEventTime(HOLD_MILLIS)
            up()
        }
        waitForIdle()
    }

    /** Runs [action] with the finger down: the sheet must move by [moved] pixels, and must not be dismissed. */
    private fun ComposeUiTest.assertStaysUnderTheFinger(
        host: SheetHost,
        moved: Float = 0f,
        action: ComposeUiTest.() -> Unit
    ) {
        val expected = sheetTop() + moved
        action()
        assertEquals(expected, sheetTop(), PIXEL_TOLERANCE, "top of the sheet with the finger still down")
        assertEquals(0, host.dismissals, "dismissals with the finger still down")
    }

    private fun ComposeUiTest.assertSettledWithTheNewInset(host: SheetHost) {
        assertEquals(px(host.newInset), sheetTop(), PIXEL_TOLERANCE, "top of the sheet after the release")
        assertEquals(0, host.dismissals, "dismissals")
    }

    private fun ComposeUiTest.assertDismissedOnceAndPresentsAgain(host: SheetHost) {
        waitUntilDoesNotExist(hasTestTag(BODY_TAG))
        assertEquals(1, host.dismissals, "dismissals")

        runOnIdle { host.visible = true }
        waitUntilExactlyOneExists(hasTestTag(BODY_TAG))
        waitForIdle()
        assertEquals(px(host.newInset), sheetTop(), PIXEL_TOLERANCE, "top of the sheet presented again")
    }

    private fun ComposeUiTest.sheetHeight(): Int = onNodeWithTag(SHEET_TAG).fetchSemanticsNode().size.height

    private fun ComposeUiTest.sheetTop(): Float =
        onNodeWithTag(SHEET_TAG)
            .fetchSemanticsNode()
            .positionInRoot
            .y

    private fun ComposeUiTest.px(value: Dp): Float = with(density) { value.toPx() }
}