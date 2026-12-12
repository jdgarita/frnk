package dev.jdgarita.frnk.ui.molecules

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.semantics.CustomAccessibilityAction
import dev.jdgarita.frnk.ui.haptics.HapticFeedback
import dev.jdgarita.frnk.ui.haptics.HapticType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * What a [FrnkSwipeable] offers a screen reader: its swipe [actions], and how many elements inside its
 * content carry them ([targetCount]). While that count is 0 the swipeable carries them itself.
 */
@Stable
internal class FrnkSwipeAccessibility(
    val actions: List<CustomAccessibilityAction>,
    val targetCount: MutableIntState
)

/** The enclosing [FrnkSwipeable], or `null` outside one. */
internal val LocalFrnkSwipeAccessibility = compositionLocalOf<FrnkSwipeAccessibility?> { null }

@Composable
internal fun rememberFrnkSwipeAccessibility(
    state: FrnkSwipeableState,
    controller: FrnkSwipeController,
    haptics: HapticFeedback,
    scope: CoroutineScope,
    onAction: (FrnkSwipeAction) -> Unit
): FrnkSwipeAccessibility {
    val currentOnAction by rememberUpdatedState(onAction)
    val targetCount = remember { mutableIntStateOf(0) }
    return remember(state, controller, haptics, scope) {
        val actions =
            offeredSwipeActions(state).map { (name, action) ->
                CustomAccessibilityAction(name) {
                    // The same haptic, callback and settling as the touch path.
                    val dismiss = state.behavior == FrnkSwipeBehavior.Dismiss
                    haptics.perform(if (dismiss) HapticType.Success else HapticType.Click)
                    currentOnAction(action)
                    if (controller.isRevealed && (dismiss || action.autoClose)) {
                        scope.launch { controller.settleClosed() }
                    }
                    true
                }
            }
        FrnkSwipeAccessibility(actions, targetCount)
    }
}

/**
 * The actions a swipe can reach, each with its name. An action without a name is left out. The same
 * action on both sides is offered once.
 */
private fun offeredSwipeActions(state: FrnkSwipeableState): List<Pair<String, FrnkSwipeAction>> {
    if (!state.enabled) return emptyList()
    val sides =
        listOf(
            if (state.direction == FrnkSwipeDirection.Right) emptyList() else state.leftActions,
            if (state.direction == FrnkSwipeDirection.Left) emptyList() else state.rightActions
        )
    return sides
        .flatMap { if (state.behavior == FrnkSwipeBehavior.Dismiss) it.take(1) else it }
        .mapNotNull { action -> swipeActionName(action)?.let { it to action } }
        .distinctBy { (name, action) -> name to action.key }
}

private fun swipeActionName(action: FrnkSwipeAction): String? = (action.label ?: action.icon.contentDescription)?.takeIf { it.isNotBlank() }