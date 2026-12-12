# ui-bottom-nav

The toolkit's **platform-adaptive bottom navigation** module: a Material3 *Expressive*
`HorizontalFloatingToolbar` (floating pill) on Android and a native glassy `UITabBar` (iOS 26+) / Material3
bar (older) on iOS, plus the MVI-backed tabbed scaffold (`FrnkNestedNavScaffold`) that wires it up. Depends
on `:ui-scaffolds` (tokens, theme, `FrnkScreen`, `FrnkNavDisplay`).

## The adaptive bar (`FrnkBottomFloatingBar`)

`FrnkBottomFloatingBar` is an **`expect`/`actual` composable** — each platform renders with its own engine:
- **Android** (`androidMain/FrnkBottomFloatingBar.android.kt`) — a Material3 *Expressive*
  `HorizontalFloatingToolbar` floating pill, drawing each item's `ImageVector` directly via `IconButton` +
  `Icon`. Renders the items only — no FAB.
- **iOS** (`iosMain/FrnkBottomFloatingBar.ios.kt`) — the toolkit's **vendored** `AdaptiveNavigationBar`
  (under `ui.bottomnav.vendor`, adapted from narendraanjana09's
  [adaptive-nav-bar](https://github.com/narendraanjana09/adaptive-navigation-bar)): a native glassy `UITabBar`
  (iOS 26+) / Material3 Compose bar (older iOS), driven by each item's **SF-Symbol** `iosSystemIcon`. Renders
  the items only — no FAB. Vendored so the toolkit owns the bar's `UIKitView` update block (the upstream
  artifact exposed no Compose-driven hook), which re-applies theme changes in place instead of recreating.

**Accessibility.** The bar is icon-only, so each item's `label` is its screen-reader name.
- **Android:** each item is one node with `Role.Tab` and `selected`, inside a `selectableGroup()`. The group
  is on a `Row` inside the toolbar, not on the toolbar (see `docs/DECISIONS.md`).
- **iOS 26+:** the `UIKitView` sets `isNativeAccessibilityEnabled = true`. Without it Compose hides the whole
  `UITabBar` from VoiceOver. `accessibilityLabel` is set on each `UITabBarItem`, and `UITabBar` reports
  selection itself. The cost: the view hides what is behind it from VoiceOver. A row whose text is completely
  covered has no name until it is scrolled clear, and fixed content that is completely covered cannot be
  reached. So the `UIKitView` is only as tall as the bar (68 pt), its 20 pt margins are Compose padding, and
  `reservedHeight` is at least 88 dp. Keep all three when you change the bar (see `docs/DECISIONS.md`).
- **Older iOS:** the name is on the `NavigationBarItem`, not on its icon.

The bar renders a **fixed three-tab** shape — `Home · <custom> · Settings` — where **Home and Settings are
toolkit-fixed** and the **middle tab is host-provided** (via `FrnkCustomTab`, below). Both fixed tabs + the
custom one are assembled inside `FrnkNestedNavScaffold` (below), with no FAB. Each tab is a **real navigable
tab** with its **own back stack** (selection highlight, re-tap-to-root). The old dynamic primary-action / FAB /
Mode-B mechanism (`FrnkNavPrimaryAction`,
`FrnkPrimaryActionRegistry`, `FrnkPrimaryActionHandler`, `onPrimaryAction`) was removed — see
"Bottom navigation" in [`docs/DECISIONS.md`](../../../docs/DECISIONS.md).

> **History.** Originally one of *two* engines: [Calf](https://github.com/MohamedRejeb/Calf) and
> adaptive-nav-bar, A/B-selectable via `FrnkAdaptiveNavEngine`. Calf was removed when adaptive-nav-bar became
> the default; then the **Android** engine was swapped from adaptive-nav-bar's Material3 `NavigationBar` to a
> Material3 Expressive `HorizontalFloatingToolbar` and the common API moved from `DrawableResource` to
> `ImageVector` (adaptive-nav-bar kept on iOS only, then **vendored** into `ui.bottomnav.vendor`); the FAB was
> retired for a centered bar item (Mode B), and the dynamic primary-action mechanism was later dropped
> entirely for the fixed three-tab `Home · feature · Settings` bar. The decisions still in force are in
> [`docs/DECISIONS.md`](../../../docs/DECISIONS.md).

## Icons: `ImageVector` (Android) + SF-Symbol (iOS)

The common bar item carries **two** icon forms because the engines consume different things. The item is
`FrnkNavBarItem` (`key`, `icon: FrnkIconSource`, `iosSystemIcon`, `label: FrnkStringSource`);
`FrnkNestedNavViewModel.onAttached` builds the two fixed items with theme icon tokens (`FrnkIconSource.Token(iconNavHome)` for Home,
`FrnkIconSource.Token(iconNavSettings)` for Settings) and uses the host's `FrnkCustomTab` (icon + SF-Symbol)
for the middle tab:
- `icon: FrnkIconSource` — resolved to a Compose `ImageVector` on Android (via `.resolve()`), rendered
  directly by the Android floating toolbar. **No `DrawableResource` anywhere on Android** — so there is
  **no host-side asset-packaging step** (the old AGP-9 wart is gone). The custom tab may pass a
  `FrnkIconSource.Vector` for a fully host-owned icon.
- `iosSystemIcon: String` — an SF-Symbol name. The native iOS 26+ `UITabBar` renders a UIKit symbol, not a
  Compose vector, so this identifier stays explicit. The two fixed SF-Symbols (`"house"` / `"gearshape"`) are
  defined in `FrnkNestedNavViewModel.onAttached`; the middle tab's comes from `FrnkCustomTab.iosSystemIcon`.

The vendored bar's `NavigationItem.icon` is a non-null `DrawableResource` (used only on the older-iOS Compose
fallback bar), but the API no longer carries one — so the **iOS** actual feeds the
vendored bar a single bundled placeholder, `commonMain/composeResources/drawable/frnk_nav_placeholder.xml` (in
commonMain because the Compose-resources plugin generates the `Res` accessor there regardless; only the iOS
actual references it). On iOS 26+ it is never shown (the glass bar uses `systemIcon`). On older iOS every tab shows that same glyph. `compose.components.resources`
is a commonMain dependency for that generated accessor; no Material3 rides on it. The library adds no native
cinterop, so the XCFrameworks still link under `dynamic_lookup`.

## Why this is its own module

It is the **one place in the toolkit that intentionally takes a Material3 dependency.** The Android bar is a
Material3 Expressive `HorizontalFloatingToolbar`, and the **vendored** iOS bar's older-iOS fallback
(`ComposeNavigationBar`) needs `compose.material3`. Isolating both here keeps Material3 to a single, named module
rather than smeared across the design-system modules `:ui-theme`/`:ui-components`/`:ui-scaffolds` (which stay
Material-free, `compose-unstyled` only). The dependency is **split by source set** — `compose.material3`
(pinned to `1.10.0-alpha05` for `HorizontalFloatingToolbar`) in `androidMain`, `compose.material3` (for the
vendored fallback) in `iosMain` — but it's all in this one module's `build.gradle.kts`, so the
quarantine holds. `:ui-app` `api`-depends on this module, so **Material3 reaches every consumer of the nav
layer** — a deliberate, host-approved trade.

> **Why `1.10.0-alpha05`?** The `compose.material3` version that Compose Multiplatform resolves on its own
> ships only `FloatingToolbarTokens` — the `HorizontalFloatingToolbar` composable (`@ExperimentalMaterial3ExpressiveApi`)
> first appears in `1.10.0-alpha05`. The catalog pins it as `compose-material3-expressive`, and the comment there
> (`gradle/libs.versions.toml`) says when to bump it. Drop the override once CMP's bundled material3 catches up.

adaptive-nav-bar is pure Kotlin/Compose (no extra native cinterop / SPM package), so the XCFramework still
links under the consumer's existing `-undefined dynamic_lookup`.

## Contents (`ui/bottomnav/`)

- `FrnkNestedNavScaffold.kt` — **the fixed three-tab tabbed scaffold** (replaced the removed `FrnkTabbedNavScaffold`);
  the public composable a host calls to get a **multiple-back-stack** tabbed surface.
  `FrnkNestedNavScaffold(customTab: FrnkCustomTab, modifier, onNestedNavigationModule: (backStack: NavBackStack<NavKey>) -> Module)`.
  Home + Settings are toolkit-fixed; the host supplies only the middle `customTab` and the nested-nav module
  behind the three routes. It resolves the VM with `koinViewModel()` and drives it through `FrnkScreen`
  (`handleBackPressed = false`), which `attach`es the host's `customTab` via `FrnkNestedNavArguments` and
  collects state; inside it renders `FrnkNavDisplay(viewModel.backStack)` + the persistent
  `FrnkBottomFloatingBar` overlay, provides `LocalFrnkBottomBarInset`, and installs a **conditional**
  `BackHandler` (enabled only at a single-entry tab stack on a non-Home tab — within-tab pops are left to
  `FrnkNavDisplay`/`NavDisplay`'s own back; tab-root screens that use `FrnkScreen` auto-defer their own back
  via `LocalFrnkBackHandledByHost`, so they don't swallow the tab-root → Home press). It is backed
  by the MVI `FrnkNestedNavViewModel` (below), which **owns the bar's view state** (`items` + `selectedIndex`)
  **and the per-tab back stacks**. A tap → `FrnkNestedNavIntent.Tap(index)` → the VM switches the active tab
  (re-tap pops to root); system/predictive back at a tab root from a non-Home tab → `FrnkNestedNavIntent.Back`
  → returns to Home. **Per-tab back stacks** are in-memory (survive recomposition + config change, not full
  process death). It does **not** yet implement full-screen bar hiding (`hideBarFor`).
- `FrnkCustomTab.kt` — the public **host-provided middle-tab descriptor**: `FrnkCustomTab(route: NavKey,
  icon: FrnkIconSource, iosSystemIcon: String, label: FrnkStringSource, key: String = "custom")`, plus a
  constructor that takes a raw `label: String` and uses it as the `key`. The `key` must differ from `"Home"` and
  `"Settings"`. Home/Settings stay toolkit-fixed; the host
  supplies this one tab (and registers the destination behind `route` via `onNestedNavigationModule`).
- `FrnkNestedNavViewModel.kt` — the `MviViewModel` backing the scaffold. Owns the bar's `items` +
  `selectedIndex` **and the per-tab navigation**: a single live `backStack: NavBackStack<NavKey>` (rendered by
  the scaffold + handed to the host module, seeded with `FrnkTabRoute.Home`) plus `savedStacks` snapshots per tab
  (held in the model state);
  on tab switch it snapshots the active stack and swaps in the target tab's (canonical nav3 multiple-back-stack
  pattern). `NavBackStack` is constructed outside composition via its public `NavBackStack(vararg)` ctor.
  It has no constructor parameters: the host's `FrnkCustomTab` arrives in `onAttached` as
  `FrnkNestedNavArguments`, where the three items, roots and stacks are seeded. Registered by
  `frnkNestedNavModule`.
- `FrnkNestedNavMviContract.kt` — the MVI contract: `FrnkNestedNavArguments(customTab)`,
  `FrnkNestedNavModelState(items, roots, savedStacks, selectedIndex)`,
  `FrnkNestedNavScreenState(items, selectedIndex)`, `FrnkNestedNavIntent.Tap(index)` + `FrnkNestedNavIntent.Back`,
  the empty `FrnkNestedNavEffect` (navigation is VM-internal now — no `Navigate` effect), the bar item model
  `FrnkNavBarItemModel(key, icon: FrnkIconSource, iosSystemIcon, label, route: NavKey)`, and
  `FrnkNestedNavModelStateFactory` (an `object` that returns the empty initial model).
- `FrnkNestedNavModule.kt` — `frnkNestedNavModule`, the Koin module binding
  `viewModel { FrnkNestedNavViewModel() }` (included in `:ui-app`'s `frnkUiModules()`).

- `FrnkBottomFloatingBar.kt` (common) — the `expect fun FrnkBottomFloatingBar(items, selectedIndex,
  onItemSelected, modifier)` + `FrnkNavBarItem` (`key`, `icon: FrnkIconSource`, `iosSystemIcon`,
  `label`) + the shared `FrnkNavBarDefaults` (`reservedHeight`, read by `FrnkNestedNavScaffold` to inset
  content behind the overlaid bar). The bar renders items only — no FAB. The two actuals:
  - `FrnkBottomFloatingBar.android.kt` — a Material3 Expressive `HorizontalFloatingToolbar` (floating pill),
    centered at the bottom; each item is an `IconButton` over its `ImageVector` (selected = `colorPrimary`,
    idle = `colorOnSurfaceVariant`). Colors come from
    `FloatingToolbarDefaults.standardFloatingToolbarColors(...)` themed with `FrnkTheme` tokens, not
    `MaterialTheme`. Never touches `DrawableResource`. **Shadow parity:** the plain (no-FAB) overload defaults
    to `ContainerExpandedElevation` (`Level0` = 0.dp, no shadow); it pins `expandedShadowElevation` to
    `ContainerExpandedElevationWithFab` (`Level1`) so the pill still casts the standard floating-toolbar shadow.
  - `FrnkBottomFloatingBar.ios.kt` — the **vendored** `AdaptiveNavigationBar` (`ui.bottomnav.vendor`), themed
    from `FrnkTheme` tokens via `AdaptiveNavigationBarDefaults.colors(...)` (selected = `colorPrimary`,
    unselected = `colorOnSurfaceVariant`, indicator = `colorPrimaryContainer`, surface = `colorSurface`).
    Items render from `iosSystemIcon` + the bundled placeholder drawable. The vendored bar splits its
    `UIKitView` factory/update so selection + theme changes re-apply in place (no recreate/snap) — that
    in-place control is exactly why it was vendored. The bar is full-width and static.
  Most hosts use `FrnkNestedNavScaffold`; call the bar directly only when wiring your own selected-tab state /
  navigation. This is the toolkit's sole bottom-nav bar.

## Override model

The tab shape is **fixed at three** — `Home · <custom> · Settings` — with Home and Settings toolkit-owned. The
host customizes the **middle tab** via `customTab: FrnkCustomTab` (route + icon + SF-Symbol + label) and the
destinations behind the three routes via the nested-nav Koin module (`onNestedNavigationModule`, handed the
live back stack — register destinations there). The fixed icon tokens are overridable via
`FrnkThemeConfig.iconOverrides` (Android only; the iOS SF Symbols are fixed). frnk owns the `FrnkNavDisplay` + persistent bar + selection state + the
per-tab back stacks (all in `FrnkNestedNavViewModel`) + bar-inset. The reference integration is `:demo-shared`'s
`FrnkDemoApp`, which passes `FrnkCustomTab(route = FrnkTabRoute.Custom("Components"), …)` to `:ui-app`'s
`frnkTabbedRootModule`. That helper mounts `FrnkNestedNavScaffold` at the `FrnkRootRoute.Tab` destination, under
`FrnkApp`'s root.

## Dependencies

- `api(projects.uiScaffolds)` — tokens, theme, `FrnkScreen`, `LocalFrnkBottomBarInset`,
  `FrnkNavDisplay`.
- `api(compose.runtime / foundation / ui)`.
- `commonMain`: `implementation(compose.components.resources)` — runtime for the generated `Res` accessor
  (the iOS placeholder drawable). Not Material3.
- `androidMain`: `implementation(libs.compose.material3.expressive)` (material3 `1.10.0-alpha05`) — the
  `HorizontalFloatingToolbar`. **The sole Material3 dependency in the toolkit.** Don't add Material3 to any
  other shared module.
- `iosMain`: `implementation(libs.compose.material3.expressive)` — Material3 for the **vendored** bar's
  older-iOS `ComposeNavigationBar` fallback (previously transitive from the dropped `adaptive-nav-bar`
  artifact). The bar engine itself is vendored under `ui.bottomnav.vendor` — no external bar dependency.

## Tests

- `commonTest`: `FrnkNestedNavViewModelTest`, and `ReservedBarHeightTest` for the height behind `reservedHeight`.
- `androidHostTest`: `FrnkBottomFloatingBarSemanticsTest`, a Robolectric Compose test of what TalkBack gets
  from the Android bar.

**The iOS bars have no automated test.** After a change to the iOS 26+ bar, check it by hand:

1. Run `make xcframework`, then run `iosDemoApp` from Xcode on an iOS 26+ simulator with a home indicator, and
   again on an iPhone SE.
2. Open Xcode > Open Developer Tool > Accessibility Inspector and choose the simulator as the target.
3. Inspect the bar. Each of the three tabs has its label, and only the current one is selected. Tap each tab.
4. Open Settings and scroll slowly. A row whose text shows above or below the bar has its name. A row whose
   text is completely behind the bar has none. That is the known cost, and no row clear of the bar may lose
   its name.
5. Scroll Home, Components and Settings to the end. The last item is above the bar and has its name.
6. Hold a tab and drag across the bar, in light and dark. The glass, its shadow and the moving selection are
   not clipped.

The module applies `frnk.kmp.library.composehosttest`.

## Rules

- Material3 lives **here only**. Other modules (especially `:ui-theme`/`:ui-components`/`:ui-scaffolds`) stay `compose-unstyled`.
- New adaptive-nav surface goes in `ui/bottomnav/` with the same conventions as atoms/scaffolds (`@Immutable`
  state where applicable, callbacks before `modifier`, tokens-only styling).
