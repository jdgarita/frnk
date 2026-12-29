# Design system contracts, slice 1: tokens, Text, Button

**Status:** approved by the maintainer on 2026-12-28. Implemented on the branch `feat/design-system-contracts`
(steps 1 to 9) on 2026-12-29. Not merged or released.

**Still open:**
- iOS: `make test-ios`, a look at the demo, and whether dialogs and sheets inherit `components` and `appTheme`. No
  simulator runtime was installed.
- V6, the paywall loading cards, has not been seen on a device.
- The owner's decision on the contrast of a disabled High button.
- The [trial in Still](#follow-up-trial-in-still-separate-in-usersjdcodestill).

The rest of the follow-up work is under "Open work" in [DECISIONS.md](../DECISIONS.md#open-work).

## Goal

Give frnk semantic tokens, a Text contract and a Button contract, and let a host replace either composable everywhere frnk draws it.

## Approved decisions

1. Hosts replace components through a registry, `FrnkComponents(button, text)`, passed to `FrnkApp`.
2. The public API may break, one component at a time, with deprecated bridges.
3. Contracts live in a package of `:ui-components`. No new module.
4. frnk's defaults stay neutral. Apps map their own values.
5. 48 dp is a hard minimum touch target.

## Approved answers

1. Add the text roles `Title` (22 sp) and `Footnote` (11 sp).
2. Visual changes V1 to V6 are accepted, including the disabled label fade (V1) and the SemiBold dialog title (V3).
3. The dialog eyebrow uses `SectionTitle` and the sheet eyebrow uses `Eyebrow`. Neither changes visually.
4. The missing press feedback (finding 2, the shadowed ripple) is a separate change, not part of this slice. It must be confirmed on a device first.
5. `FrnkApp` gets an `appTheme` wrapper.

## Findings that shape the design

1. **Disabled labels don't fade.**
   - `FrnkButton.kt:93` sets the content color to 0.4 alpha, but `FrnkText.kt:323` runs `copy(alpha = colorAlpha)` with 1, which resets it. `FrnkIcon` does the same to the leading icon.
   - Only the disabled fill and border fade today.
2. **The theme's ripple is shadowed.**
   - `FrnkTheme.kt:398` provides `LocalIndication` *outside* `FrnkPlatformTheme`. compose-unstyled 2.10.2 then provides its own inside (`Theme.kt:321,342`, `PlatformTheme.kt:127`), so `FrnkThemeConfig.indication` has no effect.
   - `UnstyledButton` also defaults to `indication = null` (`Button.kt:59`), so frnk buttons draw none. Read from source, not run.
3. **Hosts use little of this API.**
   - Still has one `FrnkButton` call. Faint has none.
   - Neither uses `FrnkText`, nor overrides text styles, shapes or spacing.

## Answers to the design questions

### a. Aliases

compose-unstyled can't resolve aliases: `ThemeValues.get` is a plain `values[token]` lookup (`Theme.kt:88`). `FrnkTheme` must compute them when it builds each map:

```kotlin
// :ui-theme, internal and pure
internal fun <T> resolveRoles(
    base: Map<ThemeToken<T>, T>,
    roles: Map<ThemeToken<T>, ThemeToken<T>>,
    overrides: Map<ThemeToken<T>, T>
): Map<ThemeToken<T>, T>
// raw = base + overrides; each role = overrides[role] ?: raw[target]
```

For text styles, `base` already has `config.fontFamily` applied.

| Existing role tokens | What happens |
|---|---|
| `shapeButton`, `shapeCard`, `shapeTextField`, `shapeBottomSheet` | Names stay. They now follow `shapeMedium`, `shapeMedium`, `shapeSmall`, `shapeLarge`. |
| `iconSizeFab`, `iconSizeAppBar`, `iconSizeEmptyState` | Names stay. They follow `md`, `md`, `xxl`. |
| `iconSizeButton` | Now follows `iconSizeSm` (20). It says 24, but the button draws 20 and nothing reads the token. |
| `spacingScreenPadding`, `spacingIconPadding`, `spacingListItemPadding`, `spacingSectionSpacing` | Deprecated `val`s that return the new role token, so old override keys still work. Nothing in frnk or either host reads them. |

### b. Renderer type

Use a `fun interface`.
- **Support:** the Compose compiler plugin 2.4.21 contains `ComposableFunInterfaceLowering` and `FirSamInferenceNode`.
- **Fit:** it gives the contract a name, KDoc and named parameters, and a host can write `object StButtonRenderer : FrnkButtonRenderer`.
- **Recomposition:** the interface is marked `@Stable`. An `object` or top-level `val` keeps one identity, so an unchanged registry causes no recomposition. Hosts must not build renderers inside composition.
- **iOS:** the plugin also contains `AddHiddenFromObjCLowering`. How `DemoKit` exports an interface with a composable method is **[inferred]**; step 3 checks it with `make xcframework`.
- **Limit:** `Render` can't have default arguments, so new inputs go into the state.

### c. Where the registry is installed

```
FrnkApp → FrnkTheme → ProvideFrnkComponents(components) → appTheme { AppScaffold → NavDisplay }
```

- The local lives in `:ui-components`, so `FrnkTheme` can't provide it. Its default is `FrnkComponents.Default`, so previews, tests and hosts that use `FrnkTheme` alone get frnk's drawing. They opt in with `ProvideFrnkComponents`.
- A renderer runs where frnk draws the control and sees the locals there. Dialogs and sheets inherit them on Android: `Modal.android.kt:70,102` passes the parent composition. On iOS this is **[inferred]**.
- `FrnkStackShell` draws its sheets inside the host's destination, so they inherit `StTheme` if the host wraps the shell. With `frnkTabbedRootModule`, the tab scaffold sits outside the host's slots, which is what `appTheme` covers.
- An `appTheme` that sets `LocalIndication`, as `StTheme` and `PoTheme` do, changes press feedback on frnk's own rows too.

### d. Call sites

**Buttons that move**

| Site | New state |
|---|---|
| `FrnkDialog.kt:336` (private button, deleted) | See the mapping below |
| `FrnkEmptyState.kt:82` | High, Accent |
| `FrnkOnboardingScreen.kt:144`, `:156` | Medium, High |
| `PaywallScreen.kt:229`, `:253`, `:271` | Medium, High, Low |

**Dialog fills:** add `Warning` and `Success` to the button tones. They carry meaning only and their color pairs already exist. The dialog then needs no color parameter and looks the same:

| Action | Emphasis and tone |
|---|---|
| Cancel | Medium, Neutral (`colorOnSurface` label, `colorOutline` border) |
| Primary | High, tone from the variant (Neutral is an `onSurface` fill with a `surface` label) |
| Destructive | High, Destructive |

`weight` and `focusRequester` keep working because the caller's modifier comes first in the chain and the renderer must put it on its outermost node.

**Buttons that stay**
- `FrnkHeadlineTopBar.kt:264` badge: a small pill named by a different description. It belongs to Badge.
- `FrnkIconButton`, swipe actions, plan cards and settings rows: later components.
- `PaywallScreen.kt:318` legal links: about 32 dp tall, below the 48 dp rule. Recorded as open work.

**Text that moves:** every frnk call site.

| File | Roles and tones |
|---|---|
| `FrnkButton` | ButtonLabel, Inherit |
| `FrnkDialog` | eyebrow SectionTitle in the variant tone; title Title, Strong; body BodySecondary, Muted |
| `FrnkHeadlineTopBar` | title ScreenTitle, Inherit; placeholder ScreenTitle, Muted; badge Footnote, Inherit |
| `FrnkTopAppBar` | title Title, Inherit; placeholder Body, Muted |
| `FrnkSegmentedControl` | ButtonLabel, Strong or Muted |
| `FrnkEmptyState` | Title, Inherit; Body, Muted |
| `FrnkLabeledValue` | Caption, Muted; Metric, Inherit |
| `FrnkListRow`, settings rows | RowTitle, Inherit; Caption, Muted |
| `FrnkProfileHeader` | Title, Inherit; BodySecondary, Muted |
| `FrnkSectionCard` | SectionTitle, Muted; Footnote, Muted |
| `FrnkSettingsScreen` | status pill Footnote, Inherit; footer Caption, Muted; version Footnote, Muted |
| `FrnkSheetHeader` | Eyebrow, Accent; ModalTitle, Strong; BodySecondary, Muted |
| `OnboardingPageModelExt` | Title; Body |
| `PaywallScreen` | heading ModalTitle; plan CardTitle; price Metric; per-month Caption, Muted; badge and links Footnote, Accent; other fine print Footnote, Muted; features Body; empty message Body, Muted |

Where text sits on a fill or needs `colorOnBackground`, the component wraps it in `ProvideContentColor` and uses `Inherit`. Both search fields must read the same role token as their placeholder (`FrnkHeadlineTopBar.kt:321`, `FrnkTopAppBar.kt:248`).

## API signatures

New vocabulary goes in `dev.jdgarita.frnk.ui.contract`, one public type per file.

```kotlin
enum class FrnkButtonEmphasis { High, Medium, Low }
enum class FrnkButtonTone { Accent, Neutral, Destructive, Warning, Success }
enum class FrnkButtonSize { Regular, Compact }

enum class FrnkTextRole {
    Inherit, Display, HeroTitle, ScreenTitle, ModalTitle, Title, SectionTitle, CardTitle, RowTitle,
    Subtitle, Body, BodySecondary, Caption, Footnote, Eyebrow, ButtonLabel, ButtonLabelCompact, Metric
}
enum class FrnkTextTone { Inherit, Strong, Muted, Accent, Destructive, Warning, Success }

@Stable
fun interface FrnkButtonRenderer {
    @Composable fun Render(state: FrnkButtonState, onClick: () -> Unit, modifier: Modifier)
}

@Stable
fun interface FrnkTextRenderer {
    @Composable fun Render(state: FrnkTextState, modifier: Modifier) // Content or Skeleton only
}

@Immutable
data class FrnkComponents(
    val button: FrnkButtonRenderer = FrnkDefaultButtonRenderer,
    val text: FrnkTextRenderer = FrnkDefaultTextRenderer
) { companion object { val Default = FrnkComponents() } }

@Composable
fun ProvideFrnkComponents(components: FrnkComponents, content: @Composable () -> Unit)
```

In `ui.atoms`:

```kotlin
sealed interface FrnkButtonState {
    data class Content(
        val label: FrnkStringSource,
        val emphasis: FrnkButtonEmphasis = High,
        val tone: FrnkButtonTone = Accent,
        val size: FrnkButtonSize = Regular,
        val enabled: Boolean = true,
        val leadingIcon: FrnkIconSource? = null,
        val trailingIcon: FrnkIconSource? = null
    ) // plus a secondary constructor with `text: String` first and the same other parameters
    data object Skeleton
}

sealed interface FrnkTextState {
    data class Content(
        val content: FrnkStringSource,
        val role: FrnkTextRole,              // required
        val tone: FrnkTextTone = Inherit,
        val textAlign: TextAlign = TextAlign.Unspecified,
        val maxLines: Int = Int.MAX_VALUE,
        val overflow: TextOverflow = TextOverflow.Clip
    ) // plus a `text: String` secondary constructor
    data object Skeleton
    @Deprecated sealed class Legacy(/* today's shared fields */) : FrnkTextState
    // Title, Body, Raw, AppName… stay nested here, deprecated, extending Legacy
}

object FrnkDefaultButtonRenderer : FrnkButtonRenderer
object FrnkDefaultTextRenderer : FrnkTextRenderer
```

`FrnkButton(state, onClick, modifier)` and `FrnkText(state, modifier)` keep their signatures. In `:ui-app`, `FrnkApp` gains two parameters before `onNavigationModule`, so trailing-lambda calls still compile:

```kotlin
components: FrnkComponents = FrnkComponents.Default,
appTheme: @Composable (content: @Composable () -> Unit) -> Unit = { it() },
```

**Design choices**
- **Icons are sources in the state, not slots.** A ViewModel can author them, and no frnk call site needs a slot.
- **`FrnkButton` enforces what it can for any renderer.** It passes a guarded `onClick` (nothing when disabled or Skeleton, otherwise one haptic and then the callback) and adds a 48 × 48 dp minimum after the caller's modifier. A caller that fixes a smaller height still wins; the KDoc says so.
- **Default sizes use `sizeIn`, not `defaultMinSize`.** The second `defaultMinSize` in a chain is ignored, which would shrink the 96 dp skeleton to 48.
- **Compact is a 44 dp visual centered in a 48 dp clickable node.** The clickable comes first, then 2 dp vertical padding, then clip and fill.
- **A custom renderer delegates to `FrnkDefaultButtonRenderer`, never to `FrnkButton`,** which would recurse. The default draws its label with `FrnkText`, so a replaced text renderer reaches button labels.
- **`Raw` becomes explicit roles.** Labels pass `ButtonLabel` with the `Inherit` tone, which takes the button's content color. `FrnkTextRole.Inherit` keeps the ambient style for host slots.
- **`AppName` leaves the contract.** Per-character styling is a look, not meaning. It works until removal; a host then draws its own brand text. Only frnk's demo and a preview build one.

## Token tables

**Text roles** (tokens `textRole*` in the `textStyles` axis, overridden with `textStyleOverrides`)

| Role | sp | Follows | Role | sp | Follows |
|---|---|---|---|---|---|
| Display | 57 | displayLarge | Body | 16 | bodyLarge |
| HeroTitle | 28 | headlineMedium | BodySecondary | 14 | bodyMedium |
| ScreenTitle | 32 | headlineLarge | Caption | 12 | bodySmall |
| ModalTitle | 24 | headlineSmall | Footnote | 11 | labelSmall |
| Title | 22 | titleLarge | Eyebrow | 11 | labelSmall |
| SectionTitle, uppercase | 12 | labelMedium | ButtonLabel | 14 | labelLarge |
| CardTitle, RowTitle | 16 | titleMedium | ButtonLabelCompact | 12 | labelMedium |
| Subtitle | 14 | titleSmall | Metric | 16 | titleMedium |

**Letter case** is a new axis, `letterCases = ThemeProperty<FrnkLetterCase>` (`AsWritten`, `Uppercase`). Hosts set `letterCaseOverrides: Map<ThemeToken<TextStyle>, FrnkLetterCase>`, keyed by role token. `ThemeToken` is a by-name data class, so the theme converts the key by name.

**Spacing roles**

| Role | dp | Follows |
|---|---|---|
| `spacingScreenEdge`, `spacingCardPadding` | 16 | md |
| `spacingModalGutter`, `spacingSectionGap` | 24 | lg |
| `spacingItemGap`, `spacingRowIconGap` | 12 | sm |
| `spacingSectionHeaderGap`, `spacingInlineIconGap` | 8 | xs |
| `spacingTitleDetailGap` | 4 | xxs |

New raw steps: `spacing2`, `spacing6`, `spacing20`.

**New axes**, each with an override map appended to `FrnkThemeConfig`

| Axis | Tokens |
|---|---|
| `sizes` (Dp) | `sizeControlHeight` 48, `sizeControlHeightCompact` 44, `sizeRowMinHeight` 56, `sizeTouchTarget` 48, `sizeBorder` 1 |
| `opacities` (Float) | `opacityDisabled` 0.4 |

The theme clamps `sizeTouchTarget` to at least 48 dp. This slice needs no new shape or motion roles.

## Accepted visual changes

| # | Change | Where it shows |
|---|---|---|
| V1 | A disabled button's label and icon fade to 0.4 | Paywall CTA with no plan or while purchasing; Restore while restoring |
| V2 | Gap between button icon and label goes from 12 to 8 dp | Nowhere in frnk or the two hosts: no call passes an icon |
| V3 | Dialog title goes from Bold to SemiBold | Every `FrnkDialog`, including Still's |
| V4 | A button label that wraps is centered, not start-aligned | Long labels in narrow buttons |
| V5 | A button is at least 48 dp wide | Labels of one or two characters |
| V6 | Paywall loading cards use the generic text skeleton, at 24 dp height | Paywall while loading |

Four more affect only hosts that override tokens (neither host does):
- Roles follow raw overrides.
- A text style's own weight is no longer replaced by the variant's.
- A text color with alpha keeps it. The old drawing forced the alpha to 1.
- A `textAlign` in an overridden text style now applies. The old text states defaulted to `TextAlign.Start`, and the new one leaves the alignment unspecified.

## Deprecation path

| Declaration | Bridge |
|---|---|
| `FrnkButtonVariant` | Deprecated enum. The message maps Filled, Outlined, Ghost to High, Medium, Low. |
| `Content(text, enabled, variant, leadingIcon: ImageVector?)` | Deprecated constructor with **`variant` required**. No `ReplaceWith`: it can't map enum values. |
| `Content(text, enabled, leadingIcon: ImageVector)` | Deprecated constructor with **`leadingIcon` required**. `ReplaceWith("FrnkButtonState.Content(text = text, enabled = enabled, leadingIcon = FrnkIconSource.Vector(leadingIcon))")` |
| `FrnkTextState.Title`, `TitleMedium`, `HeadlineSmall`, `Body`, `BodyMedium`, `BodySmall` | Deprecated, drawn exactly as today. `ReplaceWith` on each constructor names the new role and keeps `textAlign`. |
| `FrnkTextState.Raw`, `AppName`, `FrnkTextDefaultSkeleton` | Deprecated, message only |
| Four `spacing*` role tokens and their `FrnkSpacing` constants | Deprecated, `ReplaceWith` the new role |
| `FrnkDialogDefaults.ActionMinHeight` | Deprecated. The button owns its height. |

**Overloads:** the required parameters matter. If the old constructor kept all its defaults, `Content("Save")` would be ambiguous. This way `Content(text = "Save")` and `Content(text = "Save", enabled = false)` resolve to the new constructor with no warning.

**Can't be bridged**
- Positional `Content("Save", false)`.
- Passing an `ImageVector?` as `leadingIcon` without a `variant`. The bridge takes a non-null `ImageVector`; wrap it instead: `icon?.let { FrnkIconSource.Vector(it) }`.
- Reading `.text` or `.variant`, or `copy(text = …)`, on a button state.
- Reading `.color`, `.style` and similar on the base `FrnkTextState`; they move to `Legacy`.
- An exhaustive `when` over `FrnkTextState`.

I found none of these in Still or Faint.

**Gap during the window:** a replaced text renderer never sees legacy subtypes. frnk itself will no longer create them.

## Steps

Each step is one commit. Gates for every step: `make compile`, `make lint`, `make test`, plus the module task named.

**No release between step 1 and step 6.** The size, opacity and letter case axes have no readers until the components move, so a host's override would do nothing.

**1. Tokens (`:ui-theme`)**
- `tokens/SpacingTokens.kt`, `tokens/IconSizeTokens.kt`; new `tokens/SizeTokens.kt`, `tokens/OpacityTokens.kt`.
- New `theme/FrnkLetterCase.kt`, `theme/FrnkRoleTokens.kt` (tokens and alias maps) and `theme/ResolveRoles.kt`.
- `theme/FrnkTheme.kt` builds each map through `resolveRoles`; `theme/FrnkThemeConfig.kt` gains three maps at the end.
- `build.gradle.kts`: also apply `frnk.kmp.library.hosttest`, as `:ui-app` does. The module has no tests today.
- Gate: `./gradlew :ui-theme:testAndroidHostTest`

**2. Text contract and registry (`:ui-components`)**
- New `contract/` files: `FrnkTextRole`, `FrnkTextTone`, `FrnkTextRenderer`, `FrnkComponents` (text only for now), `ProvideFrnkComponents`, `ext/FrnkTextRoleExt.kt`.
- `atoms/FrnkText.kt`: new state and dispatch. New `atoms/FrnkDefaultTextRenderer.kt` and `atoms/FrnkLegacyText.kt` (today's drawing, moved as is).
- `:ui-scaffolds`: add a `Content` branch to `centered()` in `FrnkOnboardingScreen.kt:208`, or its `when` stops compiling.
- Create the shared contract tests (see Tests) and `FrnkTextPreviews`.
- Gate: `./gradlew :ui-components:testAndroidHostTest :ui-scaffolds:testAndroidHostTest`

**3. Button contract (`:ui-components`)**
- New `contract/` files: `FrnkButtonEmphasis`, `FrnkButtonTone`, `FrnkButtonSize`, `FrnkButtonRenderer`. Add `button` to `FrnkComponents`.
- `atoms/FrnkButton.kt`: state, bridges, facade. New `atoms/FrnkDefaultButtonRenderer.kt`. Update `FrnkButtonPreviews`.
- Gates: `./gradlew :ui-components:testAndroidHostTest` and `make xcframework`, the first check of the Objective-C export.

**4. Move `:ui-components` onto the contracts**
- `FrnkDialog.kt`: delete `FrnkDialogButton`. `ext/FrnkDialogVariantExt.kt`: add `buttonTone()` and `textTone()`, drop `onTintToken()`.
- The atoms, molecules, organisms and previews from section d. `FrnkIconButton`, `FrnkSwitch` and `FrnkSegmentedControl` read `opacityDisabled`.
- Gate: `./gradlew :ui-components:testAndroidHostTest`

**5. Move `:ui-scaffolds`**
- `FrnkSettingsScreen.kt`, `FrnkSheetHeader.kt`, `FrnkOnboardingScreen.kt`, `OnboardingPageModelExt.kt`, previews.
- Gate: `./gradlew :ui-scaffolds:testAndroidHostTest`

**6. Move `:shared-monetization-ui`**
- `PaywallScreen.kt`, `PaywallScreenTest.kt`.
- Gate: `./gradlew :shared-monetization-ui:testAndroidHostTest`

**7. Install the registry (`:ui-app`)**
- `FrnkApp.kt`: `components` and `appTheme`, with KDoc.
- Gate: `./gradlew :ui-app:testAndroidHostTest`

**8. Demo (`:demo-shared`)**
- See Demo. Gates: `./gradlew :demo-android:assembleDebug`, `make xcframework`, `make test-ios`, then run both apps.

**9. Docs.** See Docs.

## Tests

**Shared contract tests (question g).** Put them in `frnk/ui/components/src/contractTest/kotlin`, added to `androidHostTest` with `kotlin.srcDir(...)` in the module's build script. Hosts compile frnk from source, so they can add the same folder to their own `androidHostTest`. This needs no new module and no copies. That AGP's KMP plugin accepts the extra folder is **[inferred]**; if it doesn't, keep the tests in `androidHostTest` and let hosts copy the files.

`FrnkButtonContractTest` and `FrnkTextContractTest` are abstract classes with an abstract `renderer`. A subclass adds the Robolectric runner.

| Button check | Text check |
|---|---|
| `Role.Button`, and the label is its name (ignoring case) | Text is present for every role and tone (ignoring case) |
| At least 48 × 48 dp for every emphasis and size. In a horizontally scrolling row the button is no wider or taller than in a wide parent, and its label has the same line count and is not cut off | A `heading()` modifier lands on the text node |
| Disabled: reported as disabled, no callback, no haptic | Skeleton exposes no text |
| One callback and one `Click` per tap, also with finger drift | |
| Skeleton has no click action | Inside a clickable parent, the text gives that parent its name |
| The caller's `testTag`, `weight` and `focusRequester` work | |

**Other tests**

| Source set | Coverage |
|---|---|
| `:ui-theme` `commonTest` | A role follows its raw override; a role's own override wins; font family reaches roles; every role has a style and a letter case; the touch target can't go below 48 |
| `:ui-components` `androidHostTest` | Both default renderers pass the contract; a replaced button shows in `FrnkDialog` and `FrnkEmptyState`; a delegating renderer doesn't recurse; legacy text still renders; the bridge constructors map correctly. `FrnkDialogTest` and `FrnkDialogModalTest` pass unchanged. |
| `:ui-app` `androidHostTest` | New `FrnkAppComponentsTest`: a destination and a dialog use the replaced button, and the renderer reads a local set by `appTheme` |

These tests check semantics, not pixels, so V1 to V6 need a look on a device.

## Demo

All of it is in `:demo-shared`, so `demo-android` and `iosDemoApp` show it with no platform code.
- **FrnkText page:** every role and tone.
- **FrnkButton page:** emphasis by tone, both sizes, icons, disabled, skeleton.
- **New "Replaced components" page:** a pill-shaped `DemoButtonRenderer` that delegates Low emphasis to the default. `ProvideFrnkComponents` wraps a `FrnkButton`, a `FrnkEmptyState` and a button that opens a `FrnkDialog`, so the replacement shows inside a frnk dialog.
- Move the existing demo calls off the deprecated API.

## Docs

- `docs/HOST_INTEGRATION.md` section 2: the override example uses `spacingMd` and `iconSizeMd`, which now move their roles too. Say so, and show overriding a role on its own. Add the missing maps: `letterCaseOverrides` (text role tokens only), `sizeOverrides` (`sizeTouchTarget` stays at 48 dp or more) and `opacityOverrides` (clamped to 0 to 1).
- `docs/HOST_INTEGRATION.md` section 9: new state shapes, "Replacing a component", and how to reuse the contract tests. `FrnkTextState` moves from Category B to A.
- `docs/HOST_INTEGRATION.md`, where it describes `FrnkApp`: `appTheme` only provides the host's own `CompositionLocal`s. It must never call another compose-unstyled theme (`buildTheme`, `buildPlatformTheme`), which replaces all of frnk's tokens and crashes at the first composition. Token changes belong in `themeConfig`, also the background and the content color, because `AppScaffold` sets both again. The host passes the same `appTheme` lambda for the life of the app.
- `docs/ARCHITECTURE.md` (Design system, App root) and `docs/CONVENTIONS.md` (roles before raw tokens; draw buttons and text only through `FrnkButton` and `FrnkText`).
- `CLAUDE.md` of `frnk/ui/theme`, `components`, `scaffolds` and `app`.
- `CHANGELOG.md`: Added, Changed and Deprecated. The next release must be a minor bump, and must not be cut between step 1 and step 6 (see Steps). Changed lists V1 to V6, two entries for the tokens, one for text colors and one for the button:
  - Roles follow raw overrides: overriding a raw token such as `spacingMd` or `shapeMedium` also moves the roles that follow it.
  - `iconSizeButton` is 20 dp. It was 24.
  - Text keeps the alpha of its color. It was forced to 1, so a host that overrides a text color with a translucent one now sees it translucent.
  - Text follows the `textAlign` of its style. The old text states defaulted to `TextAlign.Start` and the new one leaves the alignment unspecified, so a `textAlign` in an overridden text style now applies.
  - `FrnkButtonState.Content` no longer takes an `ImageVector?` as `leadingIcon` without a `variant`. Pass `icon?.let { FrnkIconSource.Vector(it) }`.
- `docs/DECISIONS.md`, "Components and theme":
  - Contracts hold meaning, renderers hold looks, and the facade owns the haptic, the disabled guard and the touch target.
  - A registry in `:ui-components`, not in `FrnkTheme`, because of the module order.
  - `fun interface` rather than a function type.
  - Role aliases are computed by `FrnkTheme`, because compose-unstyled has none.
  - Button tones include Warning and Success, for dialogs.
  - State types stay in `ui.atoms`, because a typealias can't reach nested classes.
- `docs/DECISIONS.md`, "Open work": paywall legal links below 48 dp, the shadowed ripple, removing the bridges, and the contrast of the button tones:
  - In the default light palette some button labels miss WCAG AA (4.5:1). On `colorSurface`, in Medium and Low emphasis, Warning has 2.8:1, Success 2.28:1 and Destructive 3.76:1.
  - High emphasis fixes only Warning (6.4:1). White on `colorSuccess` is 2.28:1 and white on `colorError` is 3.76:1.
  - The dark palette passes for these three tones. Fixing the light one means changing colors, which is a design decision of its own.
- `docs/DECISIONS.md`, "Open work", from the review of steps 5 to 7:
  - Row titles on `FrnkSectionCard` (settings and list sections) use the ambient content color, on a card that paints its own fill. A host whose `colorOnBackground` does not read on `colorSurface` gets unreadable titles. The paywall plan cards had the same problem and now provide `colorOnSurface`.
  - The sheet header title is not a heading for screen readers.
  - The paywall plan cards announce no role and no selected state.

## Breaking changes for hosts

- The unbridgeable items above.
- `FrnkApp`: code that passes `onNavigationModule` positionally inside the parentheses.
- `shape*` and `iconSize*` roles follow raw overrides, and `iconSizeButton` is 20.

Still and Faint need no code change for these, based on searching their sources. Both must still take the other unreleased frnk changes: Still pins v0.14.1 and Faint v0.13.1.

## Risks

- **Objective-C export** of the renderer interfaces. Checked in step 3.
- **A renderer that drops `modifier`** breaks weight, focus and the touch target. The contract tests catch it; the compiler can't.
- **Mixed heights in a dialog row:** a 56 dp host button beside frnk's 48 dp Cancel. See the Still trial.
- **Deprecation warnings** stay in `FrnkLegacyText` and `centered()` until removal. Suppress them per file.

## Follow-up: trial in Still (separate, in `/Users/jd/code/still`)

1. On a branch, point `mobile/frnk` at the frnk branch, or at a release tag to merge it.
2. New `mobile/shared/src/commonMain/kotlin/dev/jdgarita/still/designsystem/StFrnkComponents.kt`: an `object StButtonRenderer`.
   - High calls `StPrimaryButton`, with `fill` chosen from the tone: accent, ink, destructive, success or `statusUseSoon`.
   - Medium, Low and Skeleton delegate to `FrnkDefaultButtonRenderer`.
   - High + Neutral needs care: `StPrimaryButton` always draws its label in `onAccent`.
3. `StillApp.kt`: pass `components = FrnkComponents(button = StButtonRenderer)`. The dialogs already sit inside `StTheme`, so `appTheme` is optional here.
4. Settle the dialog height. `StPrimaryButton` is 56 dp by default but has a `height` parameter, so pass 48 or draw Medium in Still's style too.
5. Look at the dialogs in `ui/StillDialogHost.kt`: the notification prompt (Cancel plus Primary), a message, and No Subscription Found.
6. Add a contract test in `mobile/shared/src/androidHostTest`. Compose UI test and Robolectric are already set up there.
7. Run `mobile/scripts/verify.sh`, then `--android` and `--ios`.

**Still call sites affected:** only `paywall/StillPaywallDestination.kt:169`, a debug-only button that uses `variant = FrnkButtonVariant.Ghost`. It compiles through the bridge with a warning; replace it with `emphasis = FrnkButtonEmphasis.Low`. The `FrnkDialog` calls don't change.
