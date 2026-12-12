package dev.jdgarita.frnk.ui.atoms

import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull

/**
 * The node Android hands to TalkBack for [node], or `null` when Compose leaves it out, for example because
 * another control covers it. The semantics tree alone does not show that.
 *
 * While accessibility is off, as in these tests, Compose returns a blank node instead of `null`. A real node
 * always has a class name.
 */
internal fun View.accessibilityNodeFor(node: SemanticsNode): AccessibilityNodeInfo? =
    accessibilityNodeProvider.createAccessibilityNodeInfo(node.id)?.takeIf { it.className != null }

/** One place TalkBack stops: what it reads there, whether it can activate it, and the custom actions. */
internal data class AndroidStop(
    val name: String,
    val clickable: Boolean,
    val actions: List<String>
)

/**
 * The stops under [root], a node of the **unmerged** tree, in tree order. Like TalkBack, this names a stop by
 * its own description or text, or else by the nodes inside it that are not stops and that Android still has.
 */
internal fun View.androidStops(root: SemanticsNode): List<AndroidStop> {
    val info = accessibilityNodeFor(root)
    val stop =
        info?.takeIf { it.isScreenReaderFocusable }?.let {
            AndroidStop(
                name = androidName(root).joinToString(),
                clickable = it.isClickable,
                actions = it.actionList.mapNotNull { action -> action.label?.toString() }
            )
        }
    return listOfNotNull(stop) + root.children.flatMap { androidStops(it) }
}

private fun View.androidName(node: SemanticsNode): List<String> {
    if (accessibilityNodeFor(node) == null) return emptyList()
    val description = node.config.getOrNull(SemanticsProperties.ContentDescription)
    val own = description ?: node.config.getOrNull(SemanticsProperties.Text)?.map { it.text }
    return own ?: node.children
        .filter { accessibilityNodeFor(it)?.isScreenReaderFocusable == false }
        .flatMap { androidName(it) }
}