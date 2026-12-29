package dev.jdgarita.frnk.ui.contract

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import dev.jdgarita.frnk.ui.atoms.FrnkTextState

/**
 * Draws the [FrnkTextState.Content] and [FrnkTextState.Skeleton] states given to
 * [FrnkText][dev.jdgarita.frnk.ui.atoms.FrnkText]. The deprecated [FrnkTextState.Legacy] states never reach
 * it: frnk draws them itself. Register a renderer with [FrnkComponents].
 *
 * Declare it as an `object` or a top-level `val`. One built inside a composition is a new renderer each
 * time, and every text recomposes.
 *
 * To keep frnk's drawing for some states, call
 * [FrnkDefaultTextRenderer][dev.jdgarita.frnk.ui.atoms.FrnkDefaultTextRenderer]. Never call `FrnkText`
 * with the state you received: it calls this renderer again without end.
 */
@Stable
fun interface FrnkTextRenderer {
    /**
     * Draws [state], which is a [FrnkTextState.Content] or [FrnkTextState.Skeleton]. `FrnkText` never
     * sends the deprecated states here.
     *
     * Put [modifier] on the outermost node, first in its chain. It carries the caller's layout, semantics
     * and test tag. For [FrnkTextState.Content], that node must also expose the text itself, because a
     * `heading()` from the caller must land on the text. A `Box(modifier)` around a separate text node does
     * not. The node must not merge its descendants either: a merging node does not join a merging parent, so
     * a clickable row or a button around the text would have no name for screen readers.
     */
    @Composable
    fun Render(
        state: FrnkTextState,
        modifier: Modifier
    )
}