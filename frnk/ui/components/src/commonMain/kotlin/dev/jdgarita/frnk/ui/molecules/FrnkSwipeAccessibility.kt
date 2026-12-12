package dev.jdgarita.frnk.ui.molecules

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.semantics.CustomAccessibilityAction
import dev.jdgarita.frnk.ui.haptics.HapticType
import dev.jdgarita.frnk.ui.haptics.LocalFrnkHaptics
import kotlinx.coroutines.launch

/** The actions of the enclosing [FrnkSwipeable], empty outside one. Only `frnkSwipeActionTarget` reads it. */
internal val LocalFrnkSwipeActions = compositionLocalOf<List<CustomAccessibilityAction>> { emptyList() }

/** The swipe actions of [state] as custom accessibility actions, which behave like the touch path. */
@Composable
internal fun rememberFrnkSwipeActions(
    state: FrnkSwipeableState,
    controller: FrnkSwipeController,
    onAction: (FrnkSwipeAction) -> Unit
): List<CustomAccessibilityAction> {
    val haptics = LocalFrnkHaptics.current
    val scope = rememberCoroutineScope()
    val currentOnAction by rememberUpdatedState(onAction)
    return remember(state, controller, haptics, scope) {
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
    }
}

/**
 * The actions a swipe can reach, each with its name. An action without a name is left out. One action is
 * offered per name: Android runs the first action whose name matches, so a second one would run the wrong
 * action.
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
        .distinctBy { (name, _) -> name }
}

/** What a screen reader calls [action] everywhere: its label, else its icon's description. A blank one counts as missing. */
internal fun swipeActionName(action: FrnkSwipeAction): String? =
    action.label?.takeIf { it.isNotBlank() } ?: action.icon.contentDescription?.takeIf { it.isNotBlank() }