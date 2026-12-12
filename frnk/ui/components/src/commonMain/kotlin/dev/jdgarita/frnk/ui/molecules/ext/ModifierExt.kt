package dev.jdgarita.frnk.ui.molecules.ext

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import dev.jdgarita.frnk.ui.molecules.LocalFrnkSwipeAccessibility

/**
 * Marks the element that carries the enclosing [FrnkSwipeable][dev.jdgarita.frnk.ui.molecules.FrnkSwipeable]'s
 * actions for screen readers.
 *
 * Put it on the main control of the content, on the same element as its `clickable`. A screen reader
 * reads an action only from the element it focuses, and a control inside the content takes the focus for
 * itself. Content without a control of its own does not need this, and
 * [FrnkListRow][dev.jdgarita.frnk.ui.molecules.FrnkListRow] already has it.
 *
 * The element becomes one stop for screen readers, named by the text inside it. Outside a swipeable, or
 * when there is no action to offer, this does nothing.
 */
@Composable
fun Modifier.frnkSwipeActionTarget(): Modifier {
    val accessibility = LocalFrnkSwipeAccessibility.current ?: return this
    val targetCount = accessibility.targetCount
    DisposableEffect(targetCount) {
        targetCount.intValue++
        onDispose { targetCount.intValue-- }
    }
    if (accessibility.actions.isEmpty()) return this
    return semantics(mergeDescendants = true) { customActions = accessibility.actions }
}