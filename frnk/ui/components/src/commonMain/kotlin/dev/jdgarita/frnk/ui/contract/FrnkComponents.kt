package dev.jdgarita.frnk.ui.contract

import androidx.compose.runtime.Immutable
import dev.jdgarita.frnk.ui.atoms.FrnkDefaultTextRenderer

/**
 * The renderers that draw frnk's components. A host replaces one to change that component everywhere frnk
 * draws it, and installs the registry with [ProvideFrnkComponents].
 *
 * @property text draws the `Content` and `Skeleton` states of [FrnkText][dev.jdgarita.frnk.ui.atoms.FrnkText].
 * frnk always draws the deprecated `Legacy` states itself.
 */
@Immutable
data class FrnkComponents(
    val text: FrnkTextRenderer = FrnkDefaultTextRenderer
) {
    companion object {
        /** frnk's own drawing for every component. */
        val Default = FrnkComponents()
    }
}