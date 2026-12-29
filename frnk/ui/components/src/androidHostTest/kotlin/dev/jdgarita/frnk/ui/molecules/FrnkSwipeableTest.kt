package dev.jdgarita.frnk.ui.molecules

import android.view.View
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.AccessibilityAction
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.House
import com.composables.icons.lucide.Lucide
import dev.jdgarita.frnk.ui.atoms.AndroidStop
import dev.jdgarita.frnk.ui.atoms.FrnkIconState
import dev.jdgarita.frnk.ui.atoms.FrnkSwitch
import dev.jdgarita.frnk.ui.atoms.FrnkSwitchState
import dev.jdgarita.frnk.ui.atoms.FrnkText
import dev.jdgarita.frnk.ui.atoms.FrnkTextState
import dev.jdgarita.frnk.ui.atoms.RecordingHaptics
import dev.jdgarita.frnk.ui.atoms.RobolectricComposeTest
import dev.jdgarita.frnk.ui.atoms.androidStops
import dev.jdgarita.frnk.ui.atoms.setFrnkContent
import dev.jdgarita.frnk.ui.contract.FrnkTextRole
import dev.jdgarita.frnk.ui.haptics.HapticType
import dev.jdgarita.frnk.ui.haptics.LocalFrnkHaptics
import dev.jdgarita.frnk.ui.molecules.ext.frnkSwipeActionTarget
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val CONTENT_TAG = "content"
private const val ROW_TAG = "row"

/** What Compose on Android adds to a merging node's id for the child node that holds its description. */
private const val DESCRIPTION_NODE_OFFSET = 2_000_000_000

private val hasNoDescription = SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription)
private val hasCustomActions = SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions)
private val isMergingNode =
    SemanticsMatcher("merges its descendants") { it.config.isMergingSemanticsOfDescendants }

/**
 * What a screen reader gets from a swipeable: content left as it is unless `frnkSwipeActionTarget` marks it,
 * the actions on the marked element or on a `FrnkListRow(swipe = …)`, and named controls while a panel is open.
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
                onClick = { rowClicks++ },
                modifier = Modifier.frnkSwipeActionTarget()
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
        onClick: (() -> Unit)? = { rowClicks++ },
        modifier: Modifier = Modifier,
        trailing: (@Composable () -> Unit)? = null
    ) = setFrnkContent {
        view = LocalView.current
        CompositionLocalProvider(LocalFrnkHaptics provides haptics) {
            FrnkListRow(
                state = state,
                onClick = onClick,
                modifier = modifier.testTag(ROW_TAG),
                trailing = trailing,
                swipe = swipe,
                onSwipeAction = { performed += it.key }
            )
        }
    }

    private fun ComposeUiTest.dragRowOpen() {
        onNodeWithTag(ROW_TAG).performTouchInput { swipeLeft() }
        waitForIdle()
    }

    /** Drags the row without letting go, less than it takes to open the panel. */
    private fun ComposeUiTest.dragRowPartly() {
        onNodeWithTag(ROW_TAG).performTouchInput {
            down(centerRight)
            moveBy(Offset(-viewConfiguration.touchSlop - 1f, 0f))
            moveBy(Offset(-24.dp.toPx(), 0f))
        }
        waitForIdle()
    }

    /** Needs real `Region` maths, so native graphics. */
    private fun ComposeUiTest.androidStops(): List<AndroidStop> {
        waitForIdle()
        val root = onRoot(useUnmergedTree = true).fetchSemanticsNode()
        return runOnIdle { view.androidStops(root) }
    }

    /** Every node of the merged or unmerged tree with what it says, without ids and positions. */
    private fun ComposeUiTest.semanticsTree(unmerged: Boolean): String {
        fun describe(node: SemanticsNode): String {
            val config = node.config
            val entries =
                config
                    .map { (key, value) -> if (value is AccessibilityAction<*>) key.name else "${key.name}=$value" }
                    .sorted()
            return "(${config.isMergingSemanticsOfDescendants} $entries ${node.children.map(::describe)})"
        }
        return describe(onRoot(useUnmergedTree = unmerged).fetchSemanticsNode())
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
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun rowWithItsOwnControlInTheModifier_isOneNamedStopWithTheActions() =
        runComposeUiTest {
            setListRow(
                FrnkSwipeableState(rightActions = listOf(delete)),
                onClick = null,
                modifier = Modifier.combinedClickable(onLongClick = {}) { rowClicks++ }
            )

            onAllNodes(isMergingNode).assertCountEquals(1)
            onNode(hasClickAction())
                .assert(hasCustomActions)
                .assert(SemanticsMatcher.keyIsDefined(SemanticsActions.OnLongClick))
                .assertTextEquals("Apollo", "Launch notes")
            assertEquals(listOf(AndroidStop("Apollo, Launch notes", true, listOf("Delete"))), androidStops())

            onNode(hasClickAction()).performClick()
            runOnIdle { assertEquals(1, rowClicks) }
        }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun bothListRowForms_areOneStopOnAndroid() {
        listOf<Pair<(() -> Unit)?, Boolean>>(
            {
                rowClicks++
                Unit
            } to true,
            null to false
        ).forEach { (onClick, clickable) ->
            runComposeUiTest {
                setListRow(FrnkSwipeableState(rightActions = listOf(delete)), onClick = onClick)

                assertEquals(
                    listOf(AndroidStop("Apollo, Launch notes", clickable, listOf("Delete"))),
                    androidStops()
                )
            }
        }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun toggleableRow_isOneNamedSwitchWithTheActions_andSwipingDoesNotToggleIt() =
        runComposeUiTest {
            val toggles = mutableListOf<Boolean>()
            setListRow(
                FrnkSwipeableState(rightActions = listOf(delete)),
                onClick = null,
                modifier = Modifier.toggleable(value = true, role = Role.Switch) { toggles += it },
                trailing = { FrnkSwitch(state = FrnkSwitchState.Content(checked = true), onCheckedChange = null) }
            )

            onAllNodes(isMergingNode).assertCountEquals(1)
            onNode(isToggleable())
                .assert(hasCustomActions)
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
                .assertIsOn()
                .assertTextEquals("Apollo", "Launch notes")
            val row = AndroidStop("Apollo, Launch notes", true, listOf("Delete"))
            assertEquals(listOf(row), androidStops())

            onNodeWithTag(ROW_TAG).performClick()
            runOnIdle { assertEquals(listOf(false), toggles) }

            dragRowOpen()
            assertEquals(
                listOf(row, AndroidStop("Delete", true, emptyList()), AndroidStop("Close", true, emptyList())),
                androidStops()
            )
            onNodeWithContentDescription("Delete").performClick()
            dragRowOpen()
            onNodeWithContentDescription("Close").performClick()
            runAction("Delete")

            runOnIdle {
                assertEquals(listOf("Delete", "Delete"), performed)
                assertEquals(listOf(false), toggles)
            }
        }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun switchInTrailing_staysAStopOfItsOwnNextToTheRow() {
        listOf<Pair<(() -> Unit)?, Boolean>>({} to true, null to false).forEach { (onClick, clickable) ->
            runComposeUiTest {
                var received: Boolean? = null
                setListRow(
                    FrnkSwipeableState(rightActions = listOf(delete)),
                    onClick = onClick,
                    trailing = {
                        FrnkSwitch(
                            state = FrnkSwitchState.Content(checked = true),
                            onCheckedChange = { received = it },
                            modifier = Modifier.semantics { contentDescription = "Pinned" }
                        )
                    }
                )

                assertEquals(
                    listOf(
                        AndroidStop("Apollo, Launch notes", clickable, listOf("Delete")),
                        AndroidStop("Pinned", true, emptyList())
                    ),
                    androidStops()
                )
                onNode(isToggleable()).performClick()
                runOnIdle { assertEquals(false, received) }
            }
        }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun rowWithoutOnClickThatOffersNoAction_isReadTextByText() {
        val unnamed = action(label = " ", iconDescription = null, key = "unnamed")
        val swipes =
            listOf(
                FrnkSwipeableState(rightActions = listOf(delete), enabled = false),
                FrnkSwipeableState(rightActions = listOf(unnamed))
            )
        swipes.forEach { swipe ->
            runComposeUiTest {
                setListRow(swipe, onClick = null)

                assertNoActions()
                onNode(isMergingNode).assertDoesNotExist()
                assertEquals(
                    listOf(
                        AndroidStop("Apollo", false, emptyList()),
                        AndroidStop("Launch notes", false, emptyList())
                    ),
                    androidStops()
                )
            }
        }
    }

    @Test
    fun unmarkedContent_hasTheSameNodesAsWithoutASwipeable() {
        val contents =
            listOf<@Composable () -> Unit>(
                { Box(Modifier.clickable {}) { FrnkText(FrnkTextState.Content(text = "Card", role = FrnkTextRole.Body)) } },
                {
                    Column {
                        FrnkText(FrnkTextState.Content(text = "Card", role = FrnkTextRole.Body))
                        FrnkText(FrnkTextState.Content(text = "Details", role = FrnkTextRole.Body))
                    }
                },
                { FrnkListRow(state = FrnkListRowState.Content(title = "Apollo"), onClick = {}) },
                { FrnkListRow(state = FrnkListRowState.Content(title = "Apollo", subtitle = "Launch notes")) },
                { FrnkListRow(state = FrnkListRowState.Skeleton) }
            )
        contents.forEach { content ->
            val expected = mutableListOf<String>()
            runComposeUiTest {
                setFrnkContent { content() }
                expected += listOf(semanticsTree(unmerged = false), semanticsTree(unmerged = true))
            }
            runComposeUiTest {
                setSwipeable(FrnkSwipeableState(rightActions = listOf(delete))) { content() }
                assertEquals(expected, listOf(semanticsTree(unmerged = false), semanticsTree(unmerged = true)))
            }
        }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun unmarkedClickableCard_isOneStopWithoutActionsOnAndroid() =
        runComposeUiTest {
            setSwipeable(FrnkSwipeableState(rightActions = listOf(delete))) {
                Box(Modifier.clickable {}) { FrnkText(FrnkTextState.Content(text = "Card", role = FrnkTextRole.Body)) }
            }

            assertEquals(listOf(AndroidStop("Card", true, emptyList())), androidStops())
        }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun markedPlainContent_isOneStopNamedByItsTextWithTheActions() =
        runComposeUiTest {
            setSwipeable(FrnkSwipeableState(rightActions = listOf(delete))) {
                Column(Modifier.frnkSwipeActionTarget()) {
                    FrnkText(FrnkTextState.Content(text = "Card", role = FrnkTextRole.Body))
                    FrnkText(FrnkTextState.Content(text = "Details", role = FrnkTextRole.Body))
                }
            }

            onAllNodes(isMergingNode).assertCountEquals(1)
            onNode(hasCustomActions).assertTextEquals("Card", "Details")
            assertEquals(listOf(AndroidStop("Card, Details", false, listOf("Delete"))), androidStops())
        }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun markedClickableCard_isOneStopWithTheActions() =
        runComposeUiTest {
            setSwipeable(FrnkSwipeableState(rightActions = listOf(delete))) {
                Box(Modifier.testTag(CONTENT_TAG).clickable { rowClicks++ }.frnkSwipeActionTarget()) {
                    FrnkText(FrnkTextState.Content(text = "Card", role = FrnkTextRole.Body))
                }
            }

            onAllNodes(isMergingNode).assertCountEquals(1)
            onAllNodes(hasCustomActions, useUnmergedTree = true).assertCountEquals(1)
            onNodeWithTag(CONTENT_TAG).assert(hasCustomActions).assert(hasClickAction()).assertTextEquals("Card")
            assertEquals(listOf(AndroidStop("Card", true, listOf("Delete"))), androidStops())
        }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun markedCardAroundAListRow_isNamedByTheRow() =
        runComposeUiTest {
            setSwipeable(FrnkSwipeableState(rightActions = listOf(delete))) {
                Box(Modifier.clickable { rowClicks++ }.frnkSwipeActionTarget()) {
                    FrnkListRow(state = FrnkListRowState.Content(title = "Apollo", subtitle = "Launch notes"))
                }
            }

            onAllNodes(isMergingNode).assertCountEquals(1)
            onAllNodes(hasCustomActions, useUnmergedTree = true).assertCountEquals(1)
            onNode(hasClickAction()).assert(hasCustomActions).assertTextEquals("Apollo", "Launch notes")
            assertEquals(listOf(AndroidStop("Apollo, Launch notes", true, listOf("Delete"))), androidStops())
        }

    @Test
    fun markedListRow_isOneStopWithTheActions() =
        runComposeUiTest {
            setSwipeable(FrnkSwipeableState(rightActions = listOf(delete)))

            onAllNodes(isMergingNode).assertCountEquals(1)
            onNode(hasCustomActions).assert(hasClickAction()).assertTextEquals("Apollo", "Launch notes")
        }

    @Test
    fun targetModifier_doesNothingOutsideASwipeable() =
        runComposeUiTest {
            setFrnkContent {
                Box(Modifier.frnkSwipeActionTarget()) { FrnkText(FrnkTextState.Content(text = "Card", role = FrnkTextRole.Body)) }
            }

            assertNoActions()
            onNode(isMergingNode).assertDoesNotExist()
        }

    @Test
    fun ownCustomActionsAndSwipeActions_doNotCombine_theFirstModifierWins() =
        runComposeUiTest {
            val own = Modifier.semantics { customActions = listOf(CustomAccessibilityAction("Own") { true }) }
            setSwipeable(FrnkSwipeableState(rightActions = listOf(delete))) {
                Column {
                    Box(Modifier.testTag("swipe first").frnkSwipeActionTarget().then(own))
                    Box(Modifier.testTag("own first").then(own).frnkSwipeActionTarget())
                }
            }

            assertEquals(listOf("Delete"), onNodeWithTag("swipe first").actionLabels())
            assertEquals(listOf("Own"), onNodeWithTag("own first").actionLabels())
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
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun twoActionsWithOneName_offerOnlyTheFirst() =
        runComposeUiTest {
            setListRow(
                FrnkSwipeableState(
                    rightActions = listOf(action("Remove", key = "from list"), action("Remove", key = "for ever"))
                )
            )

            assertEquals(listOf("Remove"), onNode(hasCustomActions).actionLabels())
            assertEquals(listOf("Remove"), androidStops().single().actions)

            runAction("Remove")
            runOnIdle { assertEquals(listOf("from list"), performed) }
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
    fun disabled_leavesMarkedContentAsItIs() =
        runComposeUiTest {
            setSwipeable(FrnkSwipeableState(rightActions = listOf(delete), enabled = false)) {
                Box(Modifier.frnkSwipeActionTarget()) { FrnkText(FrnkTextState.Content(text = "Card", role = FrnkTextRole.Body)) }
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
                            action(label = " ", iconDescription = "Pin"),
                            action(label = null, iconDescription = null, key = "unnamed"),
                            action(label = "", iconDescription = " ", key = "blank")
                        )
                )
            )

            assertEquals(listOf("Archive", "Trash", "Pin"), onNode(hasCustomActions).actionLabels())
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
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun revealedButton_isReadOnceByTheNameOfItsAction() {
        listOf("Archive" to "Archive", " " to "Box", null to "Box").forEach { (label, name) ->
            runComposeUiTest {
                setListRow(
                    FrnkSwipeableState(rightActions = listOf(action(label = label, iconDescription = "Box"))),
                    onClick = null
                )

                assertEquals(listOf(name), onNode(hasCustomActions).actionLabels())

                dragRowOpen()

                assertEquals(
                    listOf(
                        AndroidStop("Apollo, Launch notes", false, listOf(name)),
                        AndroidStop(name, true, emptyList()),
                        AndroidStop("Close", true, emptyList())
                    ),
                    androidStops()
                )
            }
        }
    }

    @Test
    fun dismissIcon_hasTheNameOfItsActionDuringADrag() =
        runComposeUiTest {
            setListRow(
                FrnkSwipeableState(
                    behavior = FrnkSwipeBehavior.Dismiss,
                    rightActions = listOf(action(label = "Archive", iconDescription = "Box"))
                )
            )

            dragRowPartly()

            onNodeWithContentDescription("Archive").assertExists()
            onNodeWithContentDescription("Box").assertDoesNotExist()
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

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun openPanel_replacesMarkedContentWithTheCloseButton_onAndroid() =
        runComposeUiTest {
            setSwipeable(FrnkSwipeableState(rightActions = listOf(delete)), revealed = FrnkSwipeDirection.Right)

            assertEquals(
                listOf(AndroidStop("Delete", true, emptyList()), AndroidStop("Close", true, emptyList())),
                androidStops()
            )

            onNodeWithContentDescription("Close").performClick()

            assertEquals(listOf(AndroidStop("Apollo, Launch notes", true, listOf("Delete"))), androidStops())
        }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun openPanel_replacesAClickableRowWithTheCloseButton_onAndroid() =
        runComposeUiTest {
            setListRow(FrnkSwipeableState(rightActions = listOf(delete)))
            onNode(hasCustomActions).assert(hasNoDescription)

            dragRowOpen()

            assertEquals(
                listOf(AndroidStop("Delete", true, emptyList()), AndroidStop("Close", true, emptyList())),
                androidStops()
            )
            // A platform that still reaches the covered row gets its name. Android reaches neither the row nor
            // the child node that Compose adds for the name.
            onNode(hasCustomActions).assertContentDescriptionEquals("Apollo, Launch notes")
            val rowId = onNode(hasCustomActions).fetchSemanticsNode().id
            runOnIdle {
                val name = view.accessibilityNodeProvider.createAccessibilityNodeInfo(rowId + DESCRIPTION_NODE_OFFSET)
                assertNull(name?.contentDescription)
            }

            onNodeWithContentDescription("Close").performClick()

            onNode(hasCustomActions).assert(hasNoDescription)
        }

    /** The text is off the screen or covered, so Android drops it. The row must still not lose its name. */
    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun openPanel_keepsARowWithoutOnClickNamedNextToTheCloseButton_onAndroid() {
        listOf(Modifier to false, Modifier.combinedClickable(onLongClick = {}) {} to true).forEach { (modifier, clickable) ->
            runComposeUiTest {
                setListRow(FrnkSwipeableState(rightActions = listOf(delete)), onClick = null, modifier = modifier)

                dragRowOpen()

                val row = AndroidStop("Apollo, Launch notes", clickable, listOf("Delete"))
                assertEquals(
                    listOf(row, AndroidStop("Delete", true, emptyList()), AndroidStop("Close", true, emptyList())),
                    androidStops()
                )
                // The name reaches Android as a child node that Compose adds for it.
                val rowId = onNodeWithTag(ROW_TAG).fetchSemanticsNode().id
                runOnIdle {
                    val name = view.accessibilityNodeProvider.createAccessibilityNodeInfo(rowId + DESCRIPTION_NODE_OFFSET)
                    assertEquals("Apollo, Launch notes", name?.contentDescription)
                }

                onNodeWithContentDescription("Close").performClick()

                assertEquals(listOf(row), androidStops())
                onNodeWithTag(ROW_TAG).assert(hasNoDescription)
            }
        }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun draggingARowWithoutOnClick_keepsItNamedByItsTextAlone() =
        runComposeUiTest {
            setListRow(FrnkSwipeableState(rightActions = listOf(delete)), onClick = null)

            dragRowPartly()

            onNodeWithContentDescription("Delete").assertDoesNotExist()
            onNodeWithTag(ROW_TAG).assert(hasNoDescription).assertTextEquals("Apollo", "Launch notes")
            assertEquals(listOf(AndroidStop("Apollo, Launch notes", false, listOf("Delete"))), androidStops())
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
    fun draggingAClickableRow_opensThePanelWithoutClickingIt() =
        runComposeUiTest {
            setListRow(FrnkSwipeableState(rightActions = listOf(delete)))

            dragRowOpen()

            onNodeWithContentDescription("Close").assertExists()
            onNodeWithContentDescription("Delete").performClick()
            runOnIdle {
                assertEquals(listOf("Delete"), performed)
                assertEquals(0, rowClicks)
            }
            onNodeWithContentDescription("Close").assertDoesNotExist()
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