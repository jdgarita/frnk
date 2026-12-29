# ui-theme

The toolkit's Compose Multiplatform **design-system foundation** — design tokens + the theme engine.
The bottom of the `ui` column
(`haptics ← ui-theme ← ui-components ← ui-scaffolds ← ui-bottom-nav ← ui-app`). Headless and
unopinionated — **not** Material3. Kotlin packages: `dev.jdgarita.frnk.ui.theme` and
`dev.jdgarita.frnk.ui.tokens`.

## Contents

- `ui/tokens/` — the raw default values, as plain Kotlin objects. They do not decide role values: the role
  maps in `FrnkRoleTokens.kt` do, by naming the raw token each role follows.
  - `ColorTokens.kt` — `FrnkPrimitiveColors` (raw scales) and `FrnkColors.Light/Dark` (semantic).
  - `TypographyTokens.kt` — `FrnkTypography` (Material 3 scale, no Material dependency).
  - `SpacingTokens.kt`, `ShapeTokens.kt`, `IconSizeTokens.kt`, `SizeTokens.kt` (`FrnkSize`),
    `OpacityTokens.kt` (`FrnkOpacity`) — Dp, Shape and Float constants.
- `ui/theme/` — the theme engine.
  - `FrnkTheme.kt` — `ThemeProperty<T>` + `ThemeToken<T>` declarations for all axes, `LightPalette`/`DarkPalette` maps, `Appearance` enum + `LocalAppearanceController`, and the public `@Composable fun FrnkTheme(config, appearanceController, content)` built on `buildPlatformTheme`. Installs a **press ripple** as the ambient `LocalIndication` (`config.indication ?: rememberFrnkRipple()`) and **haptics** (`LocalFrnkHaptics`, via `haptics: HapticFeedback = rememberFrnkHaptics()`) so every interactive atom under the theme vibrates with no per-component wiring. From reading the source, the ripple has no effect today: the compose-unstyled theme inside provides its own `LocalIndication` (see "Open work" in `docs/DECISIONS.md`). Bridges the chosen appearance onto the native interface style via `applyNativeInterfaceStyle(...)` (in `shared-utils`) from a `LaunchedEffect` — pins iOS `overrideUserInterfaceStyle` so native UIKit chrome follows the toggle; no-op on Android.
  - `FrnkRoleTokens.kt` — the **role tokens** (`textRole*` and the spacing roles) and, for every axis with roles, the map from role to raw token (`TextStyleRoles`, `SpacingRoles`, `ShapeRoles`, `IconSizeRoles`). `shapeButton`, `iconSizeFab` and the other older roles stay declared in `FrnkTheme.kt`. It also holds the default letter case of each text role. It reads `FrnkTheme.kt` during initialization, so no top-level value in `FrnkTheme.kt` may read it back.
  - `ResolveRoles.kt` — the pure functions that build an axis: `resolveRoles` (a role takes its own override, or else its raw token's value after overrides; compose-unstyled has no aliases), `resolveSizes` (keeps `sizeTouchTarget` at 48 dp or more), `resolveOpacities` (clamps to 0..1 and replaces NaN) and `resolveLetterCases`.
  - `FrnkLetterCase.kt` — `AsWritten` / `Uppercase`, the value type of the `letterCases` axis. Read a role's case with `Theme[letterCases][ThemeToken(role.name)]`.
  - `FrnkRipple.kt` — `rememberFrnkRipple(...)` over `com.composables:ripple-indication` (theme-agnostic, **not** Material3). Hosts pass it to `clickable(indication = …)` or restyle the global default via `FrnkThemeConfig.indication`.
  - `FrnkThemeConfig.kt` — immutable host config: per-axis token override `Map`s (light/dark colors, text styles, letter cases, shapes, spacing, icon sizes, sizes, opacities, shadows, indications, strings, icons), an optional `fontFamily`, and an optional `indication`. Prefer `FrnkThemeConfig.Default` at call sites to avoid per-recomposition allocation.
  - `FrnkStrings.kt` / `FrnkIcons.kt` — default toolkit strings/icons + the `ThemeToken<String>` / `ThemeToken<ImageVector>` constants. Hosts override via `FrnkThemeConfig.stringOverrides` / `iconOverrides`.
  - `FrnkStringSource.kt` / `FrnkIconSource.kt` (+ `ext/` `resolve()` extensions) — **token-in-state refs**: `FrnkStringSource` (`Token`/`Raw`/`Composite`) and `FrnkIconSource` (`Token`/`Vector`). View states hold these (Compose-free authoring); the `@Composable resolve()` extensions map them to `String`/`ImageVector` at the leaf atom (`FrnkText`/`FrnkIcon`), so a host's `stringOverrides`/`iconOverrides`/locale re-resolve automatically. `Composite` is **titles-only** (its `resolve()` allocates per call — not for list/row content).
  - **Token naming**: color tokens use the `color` prefix (`colorPrimary`, …) so they don't shadow `kotlin.error()` or locals; shapes `shape*`, strings `string*`, icons `icon*`; raw text-style tokens stay unprefixed (`bodyLarge`, `titleMedium`) and text roles use `textRole*`; sizes `size*`, opacities `opacity*`.

## Dependencies

- `api(projects.haptics)` — `FrnkTheme` installs `LocalFrnkHaptics`; api so the haptics contract +
  `LocalFrnkHaptics` flow transitively to `:ui-components` (atoms call them).
- `implementation(projects.sharedUtils)` — `applyNativeInterfaceStyle` (iOS appearance plumbing).
- `api(compose-unstyled-theming)` — `ThemeProperty`/`ThemeToken` are part of the public token API.
- `implementation(compose-unstyled-platformtheme)` — `buildPlatformTheme`.
- `implementation(compose-ripple-indication)` — the ripple renderer behind `rememberFrnkRipple`.
- `implementation(icons-lucide)` — default icons in `FrnkIcons.kt`. Hosts can override every icon, so
  consumers don't take a Lucide dependency unless they reference Lucide vectors at call sites.
- `api(compose.runtime / foundation / ui)` via `frnk.kmp.library.compose`.

## Tests

`frnk.kmp.library.hosttest` is applied, so tests go in `commonTest` and run with
`./gradlew :ui-theme:testAndroidHostTest`. They cover the pure functions and the role maps.

The wiring of the `FrnkTheme` block (each `FrnkThemeConfig` map reaching its axis) needs a real composition.
`FrnkThemeRolesTest` in `:ui-components` tests it: `./gradlew :ui-components:testAndroidHostTest`.

## Rules

- **No Material3.** Tokens + theme resolve via `com.composeunstyled.*`; text styles are a plain
  `FrnkTypography` object, not `MaterialTheme.typography`.
- **No upward `ui` deps.** This is the floor of the ui column — it may depend only on `:haptics` and
  `core` modules, never on `:ui-components` / `:ui-scaffolds` / above.
- A new role token needs an entry in its role map, or reading it throws. A new text role gets its letter
  case from that map.
- Host configuration flows through `FrnkThemeConfig` — the single override entry point. Don't expose
  ad-hoc setters or extra composition locals per axis.
