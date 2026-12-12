package dev.jdgarita.frnk.ui.atoms

import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.ui.semantics.SemanticsNode

/**
 * The node Android hands to TalkBack for [node], or `null` when Compose leaves it out, for example because
 * another control covers it. The semantics tree alone does not show that.
 *
 * While accessibility is off, as in these tests, Compose returns a blank node instead of `null`. A real node
 * always has a class name.
 */
internal fun View.accessibilityNodeFor(node: SemanticsNode): AccessibilityNodeInfo? =
    accessibilityNodeProvider.createAccessibilityNodeInfo(node.id)?.takeIf { it.className != null }