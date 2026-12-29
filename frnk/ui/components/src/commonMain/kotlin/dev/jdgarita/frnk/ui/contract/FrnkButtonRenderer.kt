package dev.jdgarita.frnk.ui.contract

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import dev.jdgarita.frnk.ui.atoms.FrnkButtonState

/**
 * Draws every state given to [FrnkButton][dev.jdgarita.frnk.ui.atoms.FrnkButton]. Register a renderer with
 * [FrnkComponents].
 *
 * Declare it as an `object` or a top-level `val`. One built inside a composition is a new renderer each
 * time, and every button recomposes.
 *
 * To keep frnk's drawing for some states, call
 * [FrnkDefaultButtonRenderer][dev.jdgarita.frnk.ui.atoms.FrnkDefaultButtonRenderer]. Never call `FrnkButton`
 * with the state you received: it calls this renderer again without end.
 */
@Stable
fun interface FrnkButtonRenderer {
    /**
     * Draws [state].
     *
     * For [FrnkButtonState.Content], make the button one clickable node with `Role.Button` that is named by
     * its label, and pass `enabled` on, so screen readers announce a disabled button.
     * [FrnkButtonState.Skeleton] has no click action.
     *
     * Call [onClick] once for each tap. `FrnkButton` already ignores it when the button is disabled or a
     * skeleton, and already fires the haptic, so a renderer adds neither.
     *
     * Put [modifier] on the outermost node, first in its chain, and make that node the clickable one. It
     * carries the caller's layout, focus, semantics and test tag, and the minimum touch target.
     */
    @Composable
    fun Render(
        state: FrnkButtonState,
        onClick: () -> Unit,
        modifier: Modifier
    )
}