package dev.jdgarita.frnk.ui.molecules.ext

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import dev.jdgarita.frnk.ui.molecules.LocalFrnkSwipeActions

/**
 * Offers the enclosing [FrnkSwipeable][dev.jdgarita.frnk.ui.molecules.FrnkSwipeable]'s actions to screen
 * readers on this element.
 *
 * A screen reader offers an action only on the element it focuses, so put this on the main control of the
 * content, on the same element as its `clickable`. On content without a control of its own, put it on the
 * root. Mark one element. A [FrnkListRow][dev.jdgarita.frnk.ui.molecules.FrnkListRow] inside your own
 * swipeable takes it as its `modifier`. `FrnkListRow(swipe = …)` offers its actions by itself.
 *
 * The element becomes one stop for screen readers, named by the text inside it. A control inside it stays a
 * stop of its own and does not add to that name. Outside a swipeable, or when there is no action to offer,
 * this does nothing. Dialogs and sheets opened from the content still count as inside, so do not mark
 * anything in them.
 *
 * The swipe actions do not combine with `customActions` set on the same element. The modifier that comes
 * first in the chain wins: `Modifier.frnkSwipeActionTarget().semantics { customActions = … }` offers the
 * swipe actions, and the reverse order offers only the element's own.
 */
@Composable
fun Modifier.frnkSwipeActionTarget(): Modifier = frnkSwipeActions(LocalFrnkSwipeActions.current)

/**
 * Makes this element one stop that offers [actions], or does nothing when there are none.
 *
 * @param name names the element instead of the text inside it, while its value is not `null`.
 */
internal fun Modifier.frnkSwipeActions(
    actions: List<CustomAccessibilityAction>,
    name: State<String?>? = null
): Modifier =
    if (actions.isEmpty()) {
        this
    } else {
        semantics(mergeDescendants = true) {
            customActions = actions
            name?.value?.let { contentDescription = it }
        }
    }