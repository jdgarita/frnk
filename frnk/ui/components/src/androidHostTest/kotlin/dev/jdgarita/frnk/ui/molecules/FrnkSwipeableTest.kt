package dev.jdgarita.frnk.ui.molecules

import android.view.View
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.House
import com.composables.icons.lucide.Lucide
import dev.jdgarita.frnk.ui.atoms.FrnkIconState
import dev.jdgarita.frnk.ui.atoms.FrnkText
import dev.jdgarita.frnk.ui.atoms.FrnkTextState
import dev.jdgarita.frnk.ui.atoms.RecordingHaptics
import dev.jdgarita.frnk.ui.atoms.RobolectricComposeTest
import dev.jdgarita.frnk.ui.atoms.accessibilityNodeFor
import dev.jdgarita.frnk.ui.atoms.setFrnkContent
import dev.jdgarita.frnk.ui.haptics.HapticType
import dev.jdgarita.frnk.ui.haptics.LocalFrnkHaptics
import dev.jdgarita.frnk.ui.molecules.ext.frnkSwipeActionTarget
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val CONTENT_TAG = "content"

private val hasCustomActions = SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions)
private val isMergingNode =
    SemanticsMatcher("merges its descendants") { it.config.isMergingSemanticsOfDescendants }

/**
 * What a screen reader gets from a swipeable: its actions on the element that takes the focus, with no extra
 * stop around it, and named controls while a panel is open.
 */
@OptIn(ExperimentalTestApi::class)
class FrnkSwipeableTest : RobolectricComposeTest() {
    private val haptics = RecordingHaptics()
    private val performed = mutableListOf<String>()
    private var rowClicks = 0
    private lateinit var view: View
    private lateinit var controller: FrnkSwipeController

    private fun action(
        label: String?,
        iconDescription: String? = null,
        autoClose: Boolean = true,
        key: String = label ?: iconDescription.orEmpty()
    ) = FrnkSwipeAction(
        icon = FrnkIconState.Content(Lucide.House, contentDescription = iconDescription),
        label = label,
        autoClose = autoClose,
        key = key
    )

    private val archive = action("Archive")
    private val delete = action("Delete")
    private val pin = action("Pin")

    private fun ComposeUiTest.setSwipeable(
        state: FrnkSwipeableState,
        revealed: FrnkSwipeDirection? = null,
        content: @Composable BoxScope.() -> Unit = {
            FrnkListRow(
                state = FrnkListRowState.Content(title = "Apollo", subtitle = "Launch notes"),
                onClick = { rowClicks++ }
            )
        }
    ) = setFrnkContent {
        view = LocalView.current
        controller = rememberFrnkSwipeController(initialRevealed = revealed)
        CompositionLocalProvider(LocalFrnkHaptics provides haptics) {
            FrnkSwipeable(
                state = state,
                onAction = { performed += it.key },
                controller = controller,
                content = content
            )
        }
    }

    private fun ComposeUiTest.setListRow(
        swipe: FrnkSwipeableState,
        state: FrnkListRowState = FrnkListRowState.Content(title = "Apollo", subtitle = "Launch notes"),
        onClick: (() -> Unit)? = { rowClicks++ }
    ) = setFrnkContent {
        CompositionLocalProvider(LocalFrnkHaptics provides haptics) {
            FrnkListRow(state = state, onClick = onClick, swipe = swipe, onSwipeAction = { performed += it.key })
        }
    }

    private fun SemanticsNodeInteraction.actionLabels(): List<String> =
        fetchSemanticsNode()
            .config
            .getOrNull(SemanticsActions.CustomActions)
            .orEmpty()
            .map { it.label }

    private fun ComposeUiTest.runAction(label: String) {
        val node = onNode(hasCustomActions).fetchSemanticsNode()
        val action = node.config[SemanticsActions.CustomActions].single { it.label == label }
        runOnIdle { assertTrue(action.action()) }
    }

    private fun ComposeUiTest.assertNoActions() {
        onNode(hasCustomActions, useUnmergedTree = true).assertDoesNotExist()
    }

    // region Where the actions sit

    @Test
    fun clickableRow_carriesTheActionsOnItsOwnNodeAndIsTheOnlyStop() =
        runComposeUiTest {
            setListRow(FrnkSwipeableState(rightActions = listOf(archive, delete)))

            onAllNodes(isMergingNode).assertCountEquals(1)
            onAllNodes(hasCustomActions, useUnmergedTree = true).assertCountEquals(1)
            onNode(hasCustomActions)
                .assert(hasClickAction())
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
                .assertTextEquals("Apollo", "Launch notes")
            assertEquals(listOf("Archive", "Delete"), onNode(hasCustomActions).actionLabels())
        }

    @Test
    fun nonClickableRow_isOneStopNamedByItsTextWithTheActions() =
        runComposeUiTest {
            setListRow(FrnkSwipeableState(rightActions = listOf(delete)), onClick = null)

            onAllNodes(isMergingNode).assertCountEquals(1)
            onAllNodes(hasCustomActions, useUnmergedTree = true).assertCountEquals(1)
            onNode(hasCustomActions).assertTextEquals("Apollo", "Launch notes")
            onNode(hasClickAction()).assertDoesNotExist()
        }

    @Test
    fun plainContent_isOneStopNamedByItsTextWithTheActions() =
        runComposeUiTest {
            setSwipeable(FrnkSwipeableState(rightActions = listOf(delete))) {
                Column {
                    FrnkText(FrnkTextState.Body(text = "Card"))
                    FrnkText(FrnkTextState.Body(text = "Details"))
                }
            }

            onAllNodes(isMergingNode).assertCountEquals(1)
            onNode(hasCustomActions).assertTextEquals("Card", "Details")
        }

    @Test
    fun contentWithItsOwnControl_carriesTheActionsThroughTheTargetModifier() =
        runComposeUiTest {
            setSwipeable(FrnkSwipeableState(rightActions = listOf(delete))) {
                Box(Modifier.testTag(CONTENT_TAG).clickable { rowClicks++ }.frnkSwipeActionTarget()) {
                    FrnkText(FrnkTextState.Body(text = "Card"))
                }
            }

            onAllNodes(isMergingNode).assertCountEquals(1)
            onAllNodes(hasCustomActions, useUnmergedTree = true).assertCountEquals(1)
            onNodeWithTag(CONTENT_TAG).assert(hasCustomActions).assert(hasClickAction()).assertTextEquals("Card")
        }

    @Test
    fun listRowInsideASwipeable_carriesTheActionsItself() =
        runComposeUiTest {
            setSwipeable(FrnkSwipeableState(rightActions = listOf(delete)))

            onAllNodes(isMergingNode).assertCountEquals(1)
            onNode(hasCustomActions).assert(hasClickAction()).assertTextEquals("Apollo", "Launch notes")
        }

    // endregion

    // region Which actions are offered

    @Test
    fun reveal_offersEveryActionOfBothSides() =
        runComposeUiTest {
            setListRow(FrnkSwipeableState(leftActions = listOf(pin), rightActions = listOf(archive, delete)))

            assertEquals(listOf("Pin", "Archive", "Delete"), onNode(hasCustomActions).actionLabels())
        }

    @Test
    fun dismiss_offersOnlyTheFirstActionOfEachSide() =
        runComposeUiTest {
            setListRow(
                FrnkSwipeableState(
                    behavior = FrnkSwipeBehavior.Dismiss,
                    leftActions = listOf(pin, archive),
                    rightActions = listOf(delete, archive)
                )
            )

            assertEquals(listOf("Pin", "Delete"), onNode(hasCustomActions).actionLabels())
        }

    @Test
    fun theSameActionOnBothSides_isOfferedOnce() =
        runComposeUiTest {
            setListRow(FrnkSwipeableState(leftActions = listOf(delete), rightActions = listOf(delete)))

            assertEquals(listOf("Delete"), onNode(hasCustomActions).actionLabels())
        }

    @Test
    fun leftDirection_offersOnlyTheLeftActions() =
        runComposeUiTest {
            setListRow(
                FrnkSwipeableState(
                    direction = FrnkSwipeDirection.Left,
                    leftActions = listOf(pin),
                    rightActions = listOf(delete)
                )
            )

            assertEquals(listOf("Pin"), onNode(hasCustomActions).actionLabels())
        }

    @Test
    fun rightDirection_withOnlyLeftActions_offersNone() =
        runComposeUiTest {
            setListRow(FrnkSwipeableState(direction = FrnkSwipeDirection.Right, leftActions = listOf(pin)))

            assertNoActions()
        }

    @Test
    fun disabled_offersNone() =
        runComposeUiTest {
            setListRow(FrnkSwipeableState(rightActions = listOf(delete), enabled = false))

            assertNoActions()
        }

    @Test
    fun skeletonRow_offersNone_andIsNoStop() =
        runComposeUiTest {
            setListRow(FrnkSwipeableState(rightActions = listOf(delete)), state = FrnkListRowState.Skeleton)

            assertNoActions()
            onNode(isMergingNode).assertDoesNotExist()
        }

    @Test
    fun skeletonRowInsideASwipeable_offersNone_andIsNoStop() =
        runComposeUiTest {
            setSwipeable(FrnkSwipeableState(rightActions = listOf(delete))) {
                FrnkListRow(state = FrnkListRowState.Skeleton)
            }

            assertNoActions()
            onNode(isMergingNode).assertDoesNotExist()
        }

    @Test
    fun name_isTheLabelThenTheIconDescription_andUnnamedActionsAreSkipped() =
        runComposeUiTest {
            setListRow(
                FrnkSwipeableState(
                    rightActions =
                        listOf(
                            action(label = "Archive", iconDescription = "Box"),
                            action(label = null, iconDescription = "Trash"),
                            action(label = null, iconDescription = null, key = "unnamed")
                        )
                )
            )

            assertEquals(listOf("Archive", "Trash"), onNode(hasCustomActions).actionLabels())
        }

    // endregion

    // region Running an action

    @Test
    fun revealAction_firesOnceWithTheTapHaptic_andNotTheRowClick() =
        runComposeUiTest {
            setListRow(FrnkSwipeableState(rightActions = listOf(archive, delete)))

            runAction("Delete")

            runOnIdle {
                assertEquals(listOf("Delete"), performed)
                assertEquals(listOf(HapticType.Click), haptics.performed)
                assertEquals(0, rowClicks)
            }
        }

    @Test
    fun dismissAction_firesOnceWithTheCommitHaptic() =
        runComposeUiTest {
            setListRow(FrnkSwipeableState(behavior = FrnkSwipeBehavior.Dismiss, rightActions = listOf(delete)))

            runAction("Delete")

            runOnIdle {
                assertEquals(listOf("Delete"), performed)
                assertEquals(listOf(HapticType.Success), haptics.performed)
            }
        }

    @Test
    fun action_closesAnOpenPanel() =
        runComposeUiTest {
            setSwipeable(FrnkSwipeableState(rightActions = listOf(delete)), revealed = FrnkSwipeDirection.Right)

            runAction("Delete")

            runOnIdle {
                assertNull(controller.revealedSide)
                assertEquals(0f, controller.offsetX.value)
            }
        }

    @Test
    fun actionWithoutAutoClose_leavesThePanelOpen() =
        runComposeUiTest {
            setSwipeable(
                FrnkSwipeableState(rightActions = listOf(action("Pin", autoClose = false))),
                revealed = FrnkSwipeDirection.Right
            )

            runAction("Pin")

            runOnIdle {
                assertEquals(listOf("Pin"), performed)
                assertEquals(FrnkSwipeDirection.Right, controller.revealedSide)
            }
        }

    // endregion

    // region An open panel

    @Test
    fun revealedButtons_areButtonsWithOneName() =
        runComposeUiTest {
            setSwipeable(
                FrnkSwipeableState(
                    rightActions =
                        listOf(
                            action(label = "Archive"),
                            action(label = "Delete", iconDescription = "Delete")
                        )
                ),
                revealed = FrnkSwipeDirection.Right
            )

            listOf("Archive", "Delete").forEach { name ->
                onNode(hasContentDescription(name) and hasClickAction())
                    .assertContentDescriptionEquals(name)
                    .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            }
            onNodeWithContentDescription("Archive").performClick()
            runOnIdle { assertEquals(listOf("Archive"), performed) }
        }

    @Test
    fun openPanel_hasANamedCloseButtonThatClosesIt() =
        runComposeUiTest {
            setSwipeable(FrnkSwipeableState(rightActions = listOf(delete)), revealed = FrnkSwipeDirection.Right)

            onNodeWithContentDescription("Close")
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
                .performSemanticsAction(SemanticsActions.OnClick)

            runOnIdle { assertNull(controller.revealedSide) }
            onNodeWithContentDescription("Close").assertDoesNotExist()
        }

    @Test
    fun openPanel_hasNoUnnamedControl() =
        runComposeUiTest {
            setSwipeable(FrnkSwipeableState(rightActions = listOf(delete)), revealed = FrnkSwipeDirection.Right)

            val unnamedClickable =
                SemanticsMatcher("is a clickable without a name") {
                    SemanticsActions.OnClick in it.config &&
                        SemanticsProperties.Text !in it.config &&
                        SemanticsProperties.ContentDescription !in it.config
                }
            onNode(unnamedClickable).assertDoesNotExist()
        }

    /**
     * The open panel moves the start of the row off the screen, where Android drops its title. The row must
     * therefore not stay behind as a button without a name. Needs real `Region` maths, so native graphics.
     */
    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun openPanel_replacesTheRowWithTheCloseButton_onAndroid() =
        runComposeUiTest {
            setSwipeable(FrnkSwipeableState(rightActions = listOf(delete)), revealed = FrnkSwipeDirection.Right)

            val row = onNodeWithText("Apollo").fetchSemanticsNode()
            val close = onNodeWithContentDescription("Close").fetchSemanticsNode()
            runOnIdle {
                assertNull(view.accessibilityNodeFor(row))
                assertEquals("Close", assertNotNull(view.accessibilityNodeFor(close)).contentDescription)
            }

            onNodeWithContentDescription("Close").performClick()

            val closedRow = onNodeWithText("Apollo").fetchSemanticsNode()
            runOnIdle {
                val actions = assertNotNull(view.accessibilityNodeFor(closedRow)).actionList
                assertEquals(1, actions.count { it.label == "Delete" })
            }
        }

    @Test
    fun openPanel_overPlainContent_leavesNoEmptyStop() =
        runComposeUiTest {
            setSwipeable(FrnkSwipeableState(rightActions = listOf(delete)), revealed = FrnkSwipeDirection.Right) {
                FrnkText(FrnkTextState.Body(text = "Card"))
            }

            // Only the Close and Delete buttons.
            onAllNodes(isMergingNode).assertCountEquals(2)
            assertNoActions()

            onNodeWithContentDescription("Close").performClick()

            onNode(hasCustomActions).assertTextEquals("Card")
        }

    @Test
    fun touchingTheContentOfAnOpenPanel_closesItWithoutClickingTheRow() =
        runComposeUiTest {
            setSwipeable(FrnkSwipeableState(rightActions = listOf(delete)), revealed = FrnkSwipeDirection.Right)

            onNodeWithText("Apollo").performTouchInput { click(centerRight.copy(x = right - 8.dp.toPx())) }

            runOnIdle {
                assertNull(controller.revealedSide)
                assertEquals(0, rowClicks)
                assertEquals(emptyList(), haptics.performed)
            }
        }

    @Test
    fun draggingStillOpensThePanel() =
        runComposeUiTest {
            setSwipeable(FrnkSwipeableState(rightActions = listOf(delete))) {
                Box(Modifier.testTag(CONTENT_TAG).fillMaxWidth().height(56.dp))
            }

            onNodeWithTag(CONTENT_TAG, useUnmergedTree = true).performTouchInput { swipeLeft() }

            runOnIdle {
                assertEquals(FrnkSwipeDirection.Right, controller.revealedSide)
                assertEquals(emptyList(), performed)
            }
        }

    // endregion
}