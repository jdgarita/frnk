package dev.jdgarita.frnk.ui.bottomnav

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarColors
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.composeunstyled.theme.Theme
import dev.jdgarita.frnk.ui.atoms.frnkBottomSystemBarInset
import dev.jdgarita.frnk.ui.theme.colorOnSurfaceVariant
import dev.jdgarita.frnk.ui.theme.colorPrimary
import dev.jdgarita.frnk.ui.theme.colorSurface
import dev.jdgarita.frnk.ui.theme.colors
import dev.jdgarita.frnk.ui.theme.ext.resolve

internal actual val MinReservedBarHeight: Dp = 0.dp

// Gap between the floating pill and the system navigation bar it hovers above.
private val PillBottomMargin = 12.dp

/**
 * **Android** [FrnkBottomFloatingBar] — a Material3 *Expressive* [HorizontalFloatingToolbar] rendered as a
 * floating pill, centered at the bottom. Each [FrnkNavBarItem] becomes an [IconButton] over the item's
 * [FrnkNavBarItem.icon] `ImageVector` (icon-only); the selected item tints to `colorPrimary`, idle items to
 * `colorOnSurfaceVariant`.
 *
 * **No FAB.** The bar always uses the **plain** toolbar overload (no `floatingActionButton` slot). This
 * matters: the `floatingActionButton`-slot overload reserves the docked-FAB gap on the right *even when
 * the slot is empty*, which would shift the pill left-of-centre. The plain overload keeps the pill
 * horizontally centred.
 *
 * **Accessibility.** The items form a selectable group. Each item is one node named by its
 * [FrnkNavBarItem.label], with [Role.Tab] and its selected state.
 *
 * Colors come from `FrnkTheme` tokens, not `MaterialTheme`: the toolkit installs none, so the
 * toolbar is themed explicitly. This actual never touches `DrawableResource`.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
actual fun FrnkBottomFloatingBar(
    items: List<FrnkNavBarItem>,
    selectedIndex: Int,
    onItemSelected: (Int) -> Unit,
    modifier: Modifier
) {
    val toolbarColors: FloatingToolbarColors =
        FloatingToolbarDefaults.standardFloatingToolbarColors(
            toolbarContainerColor = Theme[colors][colorSurface],
            toolbarContentColor = Theme[colors][colorOnSurfaceVariant]
        )

    // contentAlignment on the Box (below) handles centering; this only lifts the pill off the system nav.
    // NB: no `animateContentSize()` here — it clips its content to the animated bounds, which cut off the
    // pill's bottom-edge shadow (the shadow spreads beyond the toolbar's measured size).
    val toolbarModifier = Modifier.padding(bottom = frnkBottomSystemBarInset() + PillBottomMargin)

    // contentAlignment keeps the pill centered no matter how wide the incoming [modifier] is (the scaffold
    // passes a fillMaxWidth() overlay modifier).
    Box(modifier = modifier, contentAlignment = Alignment.BottomCenter) {
        HorizontalFloatingToolbar(
            expanded = true,
            colors = toolbarColors,
            modifier = toolbarModifier,
            // The no-FAB overload defaults to Level0 (0.dp) — no shadow — while the WithFab overload
            // defaults to Level1. Pin it to the WithFab elevation so the pill casts the standard shadow.
            expandedShadowElevation = FloatingToolbarDefaults.ContainerExpandedElevationWithFab
        ) {
            // TalkBack counts "1 of 3" from the group's direct semantics children. The toolbar wraps its
            // content in a semantics node of its own, so the group has to sit inside it, around the items.
            Row(modifier = Modifier.selectableGroup()) {
                NavBarItems(items, selectedIndex, onItemSelected)
            }
        }
    }
}

@Composable
private fun NavBarItems(
    items: List<FrnkNavBarItem>,
    selectedIndex: Int,
    onItemSelected: (Int) -> Unit
) {
    items.forEachIndexed { index, item ->
        val isSelected = index == selectedIndex
        IconButton(
            onClick = { onItemSelected(index) },
            // IconButton sets Role.Button on this same node. The outer modifier wins, so it reads as a tab.
            modifier =
                Modifier.semantics {
                    role = Role.Tab
                    selected = isSelected
                }
        ) {
            Icon(
                imageVector = item.icon.resolve(),
                contentDescription = item.label.resolve(),
                tint = Theme[colors][if (isSelected) colorPrimary else colorOnSurfaceVariant]
            )
        }
    }
}