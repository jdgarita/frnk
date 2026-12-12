package dev.jdgarita.frnk.ui.bottomnav

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.jdgarita.frnk.ui.atoms.frnkBottomSystemBarInset

/**
 * The toolkit's **platform-adaptive** bottom bar. The engine is `expect`/`actual` so each platform
 * renders with what it does best:
 *  - **Android** — a Material3 *Expressive* `HorizontalFloatingToolbar` (a floating pill), drawing each
 *    item's [FrnkNavBarItem.icon] `ImageVector` directly.
 *  - **iOS** — the vendored `AdaptiveNavigationBar`: a native glassy `UITabBar` driven by each item's
 *    [FrnkNavBarItem.iosSystemIcon] SF-Symbol on iOS 26+, a Material3 Compose bar before that.
 *
 * [onItemSelected] receives the tapped index. The bar renders the items only (no FAB slot). Both actuals
 * theme from `FrnkTheme` tokens, not the platform/Material defaults.
 *
 * This is the toolkit's sole bottom-bar engine. Most hosts reach it through [FrnkNestedNavScaffold]
 * rather than calling it directly.
 */
@Composable
expect fun FrnkBottomFloatingBar(
    items: List<FrnkNavBarItem>,
    selectedIndex: Int,
    onItemSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
)

/**
 * The least space content must leave at the bottom of the screen on this platform, system inset included.
 * `0.dp` where [FrnkNavBarDefaults.BarHeight] plus the system inset is always enough.
 */
internal expect val MinReservedBarHeight: Dp

/** [FrnkNavBarDefaults.reservedHeight] without the composition, so that it can be tested. */
internal fun reservedBarHeight(
    bottomSystemInset: Dp,
    minReservedHeight: Dp
): Dp = maxOf(FrnkNavBarDefaults.BarHeight + bottomSystemInset, minReservedHeight)

/** Shared layout metrics for the toolkit's adaptive bottom bar ([FrnkBottomFloatingBar]). */
object FrnkNavBarDefaults {
    /**
     * Space kept for the bar above the bottom system inset, shared by all engines. It is not the height of
     * the bar. The native iOS 26+ bar is 68 pt high and sits 20 pt above the bottom of the screen, whatever
     * the system inset is. Its top is therefore at 88 pt, which this value alone does not clear, so
     * [MinReservedBarHeight] covers a device without a home indicator. Internal because hosts should reserve
     * [reservedHeight] when padding scrollable content.
     */
    internal val BarHeight: Dp = 80.dp

    /**
     * The bar's **full** reserved height = [BarHeight] + the bottom system-bar inset the bar floats above.
     * On iOS 26 and later it is at least 88 dp, the top of the native bar, also without a home indicator.
     * Hosts that overlay the bar over scrollable content (as `FrnkNestedNavScaffold` does) reserve this much
     * as the content's bottom inset so the last item clears the bar.
     */
    val reservedHeight: Dp
        @Composable
        get() = reservedBarHeight(frnkBottomSystemBarInset(), MinReservedBarHeight)
}