package dev.jdgarita.frnk.ui.contract

import androidx.compose.runtime.Immutable
import dev.jdgarita.frnk.ui.atoms.FrnkDefaultButtonRenderer
import dev.jdgarita.frnk.ui.atoms.FrnkDefaultTextRenderer

/**
 * The renderers that draw frnk's components. A host replaces one to change that component everywhere frnk
 * draws it, and installs the registry with [ProvideFrnkComponents].
 *
 * @property button draws every state of [FrnkButton][dev.jdgarita.frnk.ui.atoms.FrnkButton].
 * @property text draws the `Content` and `Skeleton` states of [FrnkText][dev.jdgarita.frnk.ui.atoms.FrnkText].
 * frnk always draws the deprecated `Legacy` states itself.
 */
@Immutable
data class FrnkComponents(
    val button: FrnkButtonRenderer = FrnkDefaultButtonRenderer,
    val text: FrnkTextRenderer = FrnkDefaultTextRenderer
) {
    companion object {
        /** frnk's own drawing for every component. */
        val Default = FrnkComponents()
    }
}