# Changelog

All notable changes to **frnk** are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## Pre-1.0 policy

While the public API is in `0.x`:

- `MINOR` (`0.x.0`) may include breaking API changes. Read the release notes before bumping.
- `PATCH` (`0.x.y`) is additive and bug-fix only — safe to take without inspection.

Once a `1.0.0` ships, normal SemVer applies: breaking changes are `MAJOR`-only.

## [Unreleased]

### Added

- **In-app review** (`:app-review-api`, `:app-review-impl`, `:ui-scaffolds`). `AppReviewRequester` asks Google
  Play or the App Store for its review prompt. `FrnkAppReviewPrompt(onFinished)` does the same from ViewModel
  state. `rememberStoreListingLauncher(appStoreId, androidPackageName)` opens the store listing, for
  `SettingsAction.RateApp`.
  **What hosts see:** nothing changes until you use it. The prompt needs the optional `appReviewModule`. The
  store listing launcher does not. See "Asking for a store review" in `docs/HOST_INTEGRATION.md` §6.
- **A failed RevenueCat entitlement verification is reported to Sentry** (`:monetization-impl`). When the
  SDK returns `VerificationResult.FAILED`, frnk sends one handled error,
  `EntitlementVerificationFailedException`, through `CrashReporter`. Its extras are the verification
  result, the Pro entitlement id and whether the user is Pro. They add nothing else about the customer or
  the purchase, but the event carries the usual Sentry user id (set when the app identifies the user) and
  breadcrumbs. `isPro` and the result of a purchase or restore do not change.
  **What hosts see:**
  - At most one report per app launch, and nothing to set up. It counts the session as errored in Sentry,
    on iOS too since sentry-cocoa 9.35.0 (see the Sentry entry below). A graph without a `CrashReporter`
    sends nothing.
  - The SDK keeps the result with its cached customer info, so one failure can be reported again on later
    launches until a fresh response replaces the cache. The Sentry event count is not the number of failed
    checks.
  - With `verificationMode` set to `DISABLED` the SDK verifies nothing new, but an earlier failure can
    still be reported from the cache until customer info is refreshed.
  - Only customer info that reaches frnk is checked. A host that set its own `PurchasesDelegate` gets no
    reports for background updates, only for frnk's own calls such as `refresh()`.
- **`Modifier.frnkSwipeActionTarget()`** (`:ui-components`). Marks the element inside your own `FrnkSwipeable`
  that offers the swipe actions to screen readers: a clickable card, the root of plain content, or a
  `FrnkListRow` through its `modifier`. Outside a `FrnkSwipeable` it does nothing.
- **`stringOnboardingPage`** (`:ui-theme`). What a screen reader says for the onboarding page dots: "Page
  {current} of {total}" (EN + ES). A host that overrides it, or that ships another language, keeps both
  placeholders.
- **A host can replace how frnk draws its buttons and text** (`:ui-components`, `:ui-app`). Write a
  `FrnkButtonRenderer` or a `FrnkTextRenderer` and pass it to `FrnkApp(components = FrnkComponents(button = …))`.
  It then draws every `FrnkButton` or `FrnkText`, in frnk's settings, onboarding, paywall, dialogs and sheets
  too. `FrnkDefaultButtonRenderer` and `FrnkDefaultTextRenderer` are frnk's own drawing, for the states you do
  not draw yourself. A host without `FrnkApp` uses `ProvideFrnkComponents`. See
  `docs/HOST_INTEGRATION.md` §9.2.
- **`FrnkApp(appTheme = …)`** (`:ui-app`). Provides your own `CompositionLocal`s to everything frnk draws, so a
  renderer can read them. It must never call another compose-unstyled theme. The rules are in
  `docs/HOST_INTEGRATION.md` §8.
- **Text and button states that say what they mean** (`:ui-components`). `FrnkTextState.Content` takes a
  `FrnkTextRole` and a `FrnkTextTone`. `FrnkButtonState.Content` takes a `FrnkButtonEmphasis`, a
  `FrnkButtonTone` and a `FrnkButtonSize`, a label that can be a `FrnkStringSource`, and a leading and a trailing
  `FrnkIconSource`.
- **Role tokens** (`:ui-theme`). `textRole*` and nine new `spacing*` tokens name a use, such as `textRoleTitle`
  or `spacingCardPadding`, and follow a raw token. Override the role to move only that one. New raw spacing
  steps: `spacing2`, `spacing6` and `spacing20`.
- **Three theme axes** (`:ui-theme`), each with a map at the end of `FrnkThemeConfig`: `letterCaseOverrides` (the
  letter case of a text role), `sizeOverrides` (control heights, touch target, border, loading row) and
  `opacityOverrides` (`opacityDisabled`, the fade of a disabled button, icon button, switch and segmented
  control). The touch target cannot go below 48 dp.
- **Contract tests for your own renderers.** Add `frnk/ui/components/src/contractTest/kotlin` to your
  `androidHostTest` and subclass `FrnkButtonContractTest` or `FrnkTextContractTest`. See
  `docs/HOST_INTEGRATION.md` §9.3.

### Changed

- **Buttons, dialogs and the paywall look slightly different** (`:ui-components`, `:shared-monetization-ui`):
  - A disabled button now fades to 0.4 as one layer, with its label and icon. Before, only its fill and border
    faded. You see it on the paywall's main button while there is no plan or a purchase runs, and on Restore
    while it restores.
  - The gap between a button's icon and its label is 8 dp. It was 12.
  - The title of a `FrnkDialog` is SemiBold. It was Bold.
  - A button label that wraps is centered. It was aligned to the start.
  - A button is at least 48 dp wide, which shows only on labels of one or two characters.
  - The paywall's loading cards use the generic text placeholder, 24 dp high.
- **Role tokens follow the raw token you override** (`:ui-theme`). Overriding `shapeMedium` now also moves
  `shapeButton` and `shapeCard`, `shapeSmall` moves `shapeTextField`, `shapeLarge` moves `shapeBottomSheet`, and
  `iconSizeMd` moves `iconSizeFab` and `iconSizeAppBar`. The new roles do the same: `spacingMd` moves
  `spacingCardPadding`, for example. To keep a role where it was, override the role too.
- **`iconSizeButton` is 20 dp** (`:ui-theme`), and so is `FrnkIconSize.button`. They said 24, but buttons already
  drew 20 and nothing read them. Buttons read the token now, so overriding it works.
- **frnk's texts keep more of your overridden styles and colors.** This matters only if you override text tokens:
  - Text keeps the alpha of its color. It was forced to 1, so a translucent color override now looks translucent.
  - Text follows the `textAlign` of its style. Most of the old text states set `TextAlign.Start`.
  - Text keeps the font weight of its style. Most of the old text states set their own.
- **`FrnkButtonState.Content` and `FrnkTextState` have a new shape** (`:ui-components`). Most old calls compile
  with a deprecation warning. **These need a change:**
  - `FrnkButtonState.Content` no longer takes an `ImageVector?` as `leadingIcon` without a `variant`. Pass
    `icon?.let { FrnkIconSource.Vector(it) }`.
  - `FrnkButtonState.Content("Save", false)`: name the argument, `enabled = false`.
  - `.text`, `.variant` and `copy(text = …)` on a button state: use `label` and `emphasis`.
  - `.color`, `.style` and the other look fields on a plain `FrnkTextState`: they moved to
    `FrnkTextState.Legacy`.
  - An exhaustive `when` over `FrnkTextState` needs a `Content` branch.
- **`FrnkApp` has two new parameters before `onNavigationModule`** (`:ui-app`). Calls that name it or pass it as
  the trailing lambda compile unchanged. A call that passes it by position inside the parentheses must name it.

- **The docs are consolidated.** `docs/ARCHITECTURE.md` is the only architecture document,
  `docs/CONVENTIONS.md` holds the coding rules (it was at the repo root), and the new
  `docs/DECISIONS.md` records why things are the way they are.
- **Build and test CI is restored** in `.github/workflows/ci.yml`.
- **The Settings top bar a host supplies now shows** (`:ui-scaffolds`). `SettingsViewModel` ignored the
  `topBar` sent through `SettingsIntent.ConfigChanged` and always showed "Frnk"; it now adopts the whole
  bar (title, navigation icon and actions). `defaultSettingsState(title = …)`, which had no effect, sets
  the title. **What hosts see:** a host that sends `defaultSettingsState(...)` without a title now sees
  its `stringAppName`, which is "frnk" unless overridden. A host that sends nothing still sees "Frnk".
  A host that already sends a navigation icon or actions now sees them. Taps on them do nothing unless it
  passes `onNavigationClick` / `onActionClick` to `FrnkSettingsScreen`.
  A hand-built `SettingsScreenState.topBar` now shows too, including a placeholder title.
  `SettingsModelState` gains a last `topBar` parameter, and its default `title` is now "Frnk". Swift code
  that constructs `SettingsModelState` directly must pass the new `topBar` argument.
- **Tapping anywhere on a Settings toggle row now toggles it** (`:ui-scaffolds`). Only the switch reacted
  before. The row sends one `SettingsIntent.ToggleChanged` and fires one Selection haptic per tap, as the
  switch did. **What hosts see:** a UI test that looks for a separate switch node must target the row.
- **`FrnkSwitch` can be display-only** (`:ui-components`). `onCheckedChange` is now nullable. `null` draws
  the same switch with no tap target, haptic or semantics, for a row that handles the toggle itself.
  Existing calls compile unchanged. A standalone `FrnkSwitch` still needs a name from its caller, for
  example `Modifier.semantics { contentDescription = … }`.
- **The space reserved for the tab bar is at least 88 dp on iOS 26 and later** (`:ui-bottom-nav`).
  `FrnkNavBarDefaults.reservedHeight` and `LocalFrnkBottomBarInset` now always clear the native bar.
  **What hosts see:** on iOS 26 and later, on a device without a home indicator, such as the iPhone SE or an
  iPad with a Home button, they grow from 80 to 88 dp, so scrolled content ends 8 dp higher. With a home
  indicator the values were already above 88 dp and do not change. Older iOS and Android do not change either.
- **Sentry is upgraded: sentry-kmp 0.30.0**, which bundles sentry-android 8.64.0 and is built against
  sentry-cocoa 9.35.0. **iOS hosts must move their `sentry-cocoa` Swift package to 9.35.x** ("Up to Next
  Minor" from 9.35.0), to match sentry-kmp.
  **What iOS hosts see:** since sentry-cocoa 9.35.0 (getsentry/sentry-cocoa #9597), an error-level event
  adds to the session's error count. A session with a handled error sent through
  `CrashReporter.recordException` was counted healthy before and is now counted errored, so errored-session
  numbers, and alerts on them, can rise.
  **If you cannot upgrade frnk yet:** the prebuilt binary of sentry-cocoa 9.30.2, the version frnk asked
  for before, was signed with a certificate revoked on 2026-11-13. Xcode reports that the signature of
  "Sentry.xcframework" cannot be validated (`CSSMERR_TP_CERT_REVOKED`, see
  https://github.com/getsentry/sentry-cocoa/issues/9645). Take 9.30.3, the same release re-signed, which
  your existing "Up to Next Minor" from 9.30.2 rule already allows.
  Android hosts change nothing, with one exception: since 8.64.0, a host that adds its own newer
  `io.sentry:*` artifact raises every Sentry module to that version through Sentry's BOM. Do not add one
  newer than 8.64.0. The Sentry Android Gradle plugin that `frnk.android.sentry` applies is now 6.29.0.
- **RevenueCat is upgraded: purchases-kmp 4.4.0**, which brings purchases-android 11.7.0 and bundles
  purchases-ios 5.107.0. **iOS hosts still must not link `purchases-ios`**: two copies crash at launch
  (purchases-kmp #882, still open).
  **What hosts see:**
  - The SDK's `Store` enum has two new values, `ROKU` and `PAYPAL`. A host with an exhaustive `when` on it
    must handle them to compile. frnk's own API does not expose `Store`.
  - RevenueCat now checks the signature of entitlement responses by default: `verificationMode` is
    `INFORMATIONAL`, it was `DISABLED`. A failed check is reported in the SDK's `VerificationResult` and
    blocks nothing. frnk reports it to Sentry (see Added) but does not act on it, so `isPro` is decided as
    before. To keep the old behaviour, set `verificationMode` to `DISABLED` in `Purchases.configure`. The
    first launch after the upgrade clears RevenueCat's cached HTTP responses. From reading the SDK source,
    the stored customer info is kept, although the SDK's docs say that cache is cleared; this was not
    tested on a device.
  - Promotional entitlements now end at their expiry date by the device clock, with no offline grace period.
    Before, cached customer info fetched less than 3 days earlier kept them active. Store subscriptions keep
    their grace period.
  - When a promotional entitlement expires while the app runs, the SDK now notifies its delegate, so `isPro`
    can turn off without a refresh. A host that set its own `PurchasesDelegate` gets that call instead.
  - Android: Play Billing stays at 9.1.0. purchases-android fixes billing requests that hung while
    connecting or retried without limit, and reconnects to the billing service automatically.
- **PostHog is upgraded: posthog-kmp 1.3.1** (was 0.10.0), which brings posthog-android 4.2.0 and is built
  against posthog-ios 4.2.0. frnk's own API does not change.
  **What hosts must do:**
  - iOS: move the `posthog-ios` Swift package to 4.2.0 ("Up to Next Major") and build with Xcode 26 or later.
  - Only if you send events through a reverse proxy (`PostHogAnalyticsConfig.host` or `POSTHOG_HOST`): events
    now go to `/i/v1/analytics/events`, and a proxy that does not pass the `Authorization` header loses them.
    Check yours against
    [the proxy requirements](docs/HOST_INTEGRATION.md#42-sending-posthog-events-through-a-reverse-proxy).
    PostHog Cloud needs no change.
  - Code that calls posthog-kmp, posthog-android or posthog-ios directly must follow PostHog's own
    migration guides.

  **What dashboards see:**
  - iOS: `Application Installed`, `Application Updated` and `Application Opened` no longer have `version`
    and `build`. Use `$app_version` and `$app_build`, which every event has.
  - `$locale` is now the device's preferred language with its region. On iOS it was the language only, so
    `de` becomes `de-CH`. On Android it keeps the script, such as `zh-Hant-TW`, the old codes `iw`, `in` and
    `ji` become `he`, `id` and `yi`, and it is absent when the device reports no language.
  - New properties on every event: `$app_language` (iOS, and Android 13+ when the app declares its languages
    or the user picks one), `$is_sideloaded` on Android, and on iOS `$recording_status` and, on devices that
    report one, `$hinge_status`.
  - iOS: `Application Installed` and `Application Updated` gain `$app_build_xcode` and `$app_build_sdk`.
  - `$process_person_profile` is no longer an event property, so insights cannot filter on it.
  - PostHog drops an event whose name or distinct id is longer than 200 bytes.
  - A super property now overrides an SDK property with the same name.

  **What else changes:**
  - Surveys are off. On iOS they were on by default, so a survey set up in PostHog could show in the app.
  - Feature flags are not loaded at launch any more. frnk does not use them. A host that reads flags through
    the PostHog SDK must call `reloadFeatureFlags()` itself.
  - Events still carry the cached flag values, refreshed only when `identify` changes the user, on a reset, on a
    manual reload or when the app calls the SDK's own group and flag-property functions. If the PostHog
    project has no flags, they carry none. frnk's shared project has none (confirmed 2026-12-11). Before using
    flags there, turn loading back on in frnk.
  - iOS, opted-out users: `identify` now saves the new id and sends a `/flags` request with the user's ids.
    Before, it did nothing while opted out. Android already did this. Events are still not captured.
  - iOS push tokens: when the app registers for remote notifications, posthog-ios now sends the push token to
    PostHog. After `optIn()` from an opted-out state, the SDK registers by itself. A push app list in PostHog's
    remote config that does not name the app, or is empty, blocks the token. frnk cannot turn this off.
  - iOS push hooks: unless the user is opted out, the SDK swizzles the app delegate's remote-notification
    registration callbacks and the notification-center delegate. Check this if you use another push SDK.
  - iOS push opens: posthog-ios now captures `$push_notification_opened` when a user opens a remote push, as
    Android already did. frnk does not filter it. This matters only to a host with remote push.

  From reading the SDK sources and PostHog's migration guides, the stored identity is kept and events still
  queued on the device are sent to the new path after the update. This was not tested on a device.
- **frnk's own Gradle wrapper is 9.9.4** (was 9.6.0), which includes Gradle security fixes. It is used only
  when frnk is built on its own. A host builds with its own wrapper, so this does not upgrade it.
- **Other updates:** AGP 9.5.3, KSP 2.3.15 and navigation3-runtime 1.2.2. Hosts that read frnk's version
  catalog get them with it. Robolectric, used only in tests, goes from 4.17 to 4.18.1, a minor update that
  drops SDK 23. That matters only to hosts that take Robolectric from frnk's catalog.
- **kotlinx-serialization is 1.13.0** (was 1.12.0). It undoes a breaking change in 1.12.0: `Json` no longer
  wraps almost every exception thrown by a serializer in a `JsonException`. frnk uses only
  `kotlinx-serialization-core`, so its own behaviour does not change.
  **What hosts must check:** only a host that uses `Json`. Code written for 1.12.0 that catches `JsonException`
  to handle an exception from a custom serializer or a `@Serializable` class constructor must catch the
  original exception again. Invalid arrays such as `[1]2]`, which `parseToJsonElement` accepted, are now
  rejected.

### Deprecated

The replacements are in the migration table in `docs/HOST_INTEGRATION.md` §9.4. No removal date is set.

- **`FrnkButtonVariant`** and the `FrnkButtonState.Content` constructors that take a `variant` or an `ImageVector`
  (`:ui-components`). `Filled`, `Outlined` and `Ghost` are now the emphasis `High`, `Medium` and `Low`.
- **`FrnkTextState.Title`, `TitleMedium`, `HeadlineSmall`, `Body`, `BodyMedium`, `BodySmall`, `Raw` and `AppName`**,
  and `FrnkTextDefaultSkeleton` (`:ui-components`). Use `FrnkTextState.Content` with a role. They are drawn as
  before, always by frnk, so a replaced text renderer does not change them.
- **`spacingScreenPadding`, `spacingIconPadding`, `spacingListItemPadding` and `spacingSectionSpacing`**, and their
  `FrnkSpacing` constants (`:ui-theme`). The four tokens are other names for `spacingScreenEdge`,
  `spacingInlineIconGap`, `spacingCardPadding` and `spacingSectionGap`, so an override that uses one still works.
- **`FrnkDialogDefaults.ActionMinHeight`** (`:ui-components`). The dialog no longer reads it. Override
  `sizeControlHeight` instead.

### Fixed

- **The names and prices on the paywall's plan cards use `colorOnSurface`** (`:shared-monetization-ui`), the color
  that goes with the card's fill. They used `colorOnBackground`, so a host whose two colors differ could get
  unreadable text.
- **A `FrnkModalSheet` with a `heightFraction` or a `topInset` reaches the bottom edge** (`:ui-scaffolds`). With
  short content its surface ended under the content and the scrim showed below it. Taps in that strip did not
  dismiss the sheet before and still do not. A `topInset` that changes while the sheet is up now also moves a
  sheet whose content fills it. If it changes while the user is dragging the sheet, the sheet stays under the
  finger, the release still decides whether it closes, and `canDismiss` can still refuse. The new inset applies once
  the sheet is back at rest or has closed.
- **The close button of a `FrnkModalSheet` stays lined up with the sheet's content** when a host overrides
  `spacingSm`, `spacingLg` or `spacingModalGutter`, raises `sizeTouchTarget` or changes `iconSizeMd`
  (`:ui-scaffolds`). A long `FrnkSheetHeader` title stays clear of a bigger button too. With a very large touch
  target the button stops at the sheet's edges, so its icon can still move.
- **Tabs, Settings toggles and segments are readable by TalkBack and VoiceOver.** They look the same.
  Settings toggles and segments need no host code. The tab bar needs a check on iOS 26 and later, below.
  - **Tab bar** (`:ui-bottom-nav`): on iOS 26 and later, VoiceOver could not reach the tabs at all. Each one is
    now a control named by its label that reports whether it is selected. Before iOS 26, the selected tab had
    lost its name and has it back. On Android, each item is now a tab that reports whether it is selected. It
    was a plain button.
    TalkBack does not offer to activate a tab that is already selected, so use back to return to its root.
    A normal re-tap still works.
    **What hosts must check on iOS 26 and later:** VoiceOver does not get what is behind the bar's area, which
    is 68 pt high, the full width of the screen, and 20 pt above its bottom edge. A line of text completely
    behind it is missing from its row's spoken name until you scroll the line into view. If that is all the
    row's text, the row has no name, even while part of the row shows. Content that does not scroll and is
    completely behind it cannot be reached. `FrnkScreenScaffold` includes the space in the padding it passes
    to its content, and your content must apply that padding. On your own screens, add
    `LocalFrnkBottomBarInset` to the bottom padding.
    A UI test that looks up a tab's name may now find the tab as well as a title with the same text.
  - **Settings toggle row** (`:ui-scaffolds`): the row is one switch named by its title and subtitle. The
    switch had no name.
  - **`FrnkSegmentedControl`** (`:ui-components`): each segment is a radio button that reports whether it
    is selected. Selection was shown only by color. TalkBack does not offer to activate a segment that is
    already selected. A touch on it still calls `onOptionSelected`.
- **Swipe actions, rows, headings, search and onboarding are readable too.** There is no visual change, and
  touch works as before.
  - **`FrnkListRow(swipe = …)`** (`:ui-components`): each enabled action is also a custom accessibility action
    on the row, so TalkBack and VoiceOver users can run it without dragging. These rows need nothing from the
    host. A row that offers actions is one stop, and a control in `trailing` stays a stop of its own. Do not
    wrap the row in a clickable parent: pass `onClick`, or put the `combinedClickable` or `toggleable` in its
    `modifier`.
  - **Content in your own `FrnkSwipeable`**, including a `FrnkListRow`, offers the actions only when you add
    `Modifier.frnkSwipeActionTarget()` to it. Without the modifier, screen readers read the content as before.
  - **An open panel** in both: revealed buttons have a button role and a name, and the control that closes the
    panel is a button named "Close".
  - **What hosts must check:** an action is named by its `label`, or by its icon's `contentDescription` when
    the label is missing or blank. One with neither is not offered to screen readers. Give each action a
    different name: of two with the same name, only the first is offered.
  - **A swipe button whose `label` and icon `contentDescription` differ is now read by its `label`.** It was
    read by the icon's description. The icon shown while dragging a `Dismiss` swipe follows the same rule.
  - **Clickable rows** (`FrnkListRow` and Settings) have a button role.
  - **Section titles** (`FrnkSectionCard`, so `FrnkListSection` and Settings) and the Settings "Appearance"
    title are headings.
  - **The `FrnkTopAppBar` search field** keeps its placeholder as its name after text is typed.
  - **The onboarding page dots** are one node, "Page 2 of 3". They had no semantics.
  - **What host UI tests may see:** a `FrnkListRow` with `swipe` and no `onClick` is now one merged node, so
    `assertTextEquals` on it must list every text. While a panel is open there is also a node named "Close",
    and a `FrnkListRow` with `swipe` has its title and subtitle as its content description.
    `onNodeWithContentDescription` finds a swipe button by its `label` first. It now finds the search field by
    its placeholder when it has text.
- **ViewModels inside a sheet survive Android configuration changes** (`:ui-scaffolds`, `:ui-app`): rotation,
  dark mode, locale and font scale. `FrnkPresentationViewModelStore`, and so every `FrnkStackShell` sheet,
  rebuilt them before. Each new presentation still starts fresh, and the old one's ViewModels are cleared.
  **What hosts see:**
  - Nothing to change with `FrnkStackShell`.
  - **Required when upgrading, if you call `FrnkPresentationViewModelStore` yourself:** if the presentation
    key, **or any state that decides when the key changes**, is in plain `remember`, move it to a ViewModel or
    `rememberSaveable`. Before, every configuration change cleared the old ViewModels. Now, if the key changes
    with it, they stay in memory, with their `viewModelScope` work running, until the enclosing owner (normally
    the Activity) is cleared, so each configuration change can leave one more live ViewModel behind.
    If only the key is saved, every configuration change looks like a new presentation and the ViewModels are
    always lost. If the key is a count in plain `remember`, it restarts: after a second or later opening a
    change gives new ViewModels, and a change during the exit animation can hand the next opening the earlier
    ones. `docs/HOST_INTEGRATION.md` §8 has a correct example.
  - `remember` state in a sheet is still lost on a configuration change, and ViewModel state still does not
    survive process death.
  - ViewModels in a sheet now get the host owner's default factory and creation extras, so an
    `AndroidViewModel` or a `SavedStateHandle` resolves there. The handle's values are not restored after
    process death.
  - A `FrnkPresentationViewModelStore` composed directly in a nav3 destination keeps its ViewModels while
    another destination covers it, and clears them when the destination is popped. Before, covering it cleared
    them. Inside a `FrnkModalSheet` in a destination, covering still clears them, as before.
  - A sheet dismissed while the configuration change is under way, or whose exit animation it cuts short,
    keeps its ViewModels in memory until the enclosing owner (normally the Activity) is cleared. Their
    `viewModelScope` work keeps running until then.
- **Android: a possible main-thread hang or ANR in Sentry** (`:crash-sentry`), at startup or on return to
  the foreground, when Android is slow to register network callbacks. It affects sentry-android 8.60.0 to
  8.63.0 (frnk shipped 8.61.0) and is fixed in 8.64.0.
- **`scripts/doctor.sh` (`make doctor`) checks what the build and demos need today.** It fails when
  `POSTHOG_API_KEY` is missing, blank or does not start with `phc_`, and notes a missing `SENTRY_DSN`
  for either demo or a missing `Secrets.xcconfig`. It also accepts a key set as a Gradle
  property, in `ORG_GRADLE_PROJECT_POSTHOG_API_KEY` or `gradle.properties`, but cannot see `-P`. The
  two checks for retired Firebase files are gone, and the Android SDK line prints the value of
  `ANDROID_HOME`.
- **`validateFrnkBootstrap()` names both scaffolds that need monetization** (`:ui-app`). The message
  for a missing monetization stack said only the Settings scaffold needs it; it now says the Home
  and Settings scaffolds do.
- **One Xcode build of the iOS demo contains the current Kotlin code.** The script that builds
  `DemoKit.xcframework` ran after Xcode had already copied the framework, so the first build after a Kotlin
  change linked the previous one. It now runs in an aggregate target, `BuildDemoKit`, that declares the
  framework as its output. Release builds of the demo also linked the debug framework; they now link the
  release one. **iOS hosts that followed `docs/HOST_INTEGRATION.md` have the first problem and must change
  their Xcode project:** move the script from the app target to an aggregate target, declare the XCFramework
  as its output, and make the app depend on that target. Turn User Script Sandboxing off on the new target,
  and check that the app's XCFramework path is not fixed to `debug`. **CI and release jobs that build or
  archive Release from a clean checkout must first run the `assemble<Name>ReleaseXCFramework` task**
  (`:demo-shared:assembleDemoKitReleaseXCFramework` for the demo). Building only the debug framework first is
  no longer enough. The steps are in "Xcode build phases".

## [0.14.1] - 2026-11-20

### Fixed

- **ktlint passes again** (`standard:property-naming`). `FrnkStepFlowDefaults.TurnMillis`,
  `ReducedFadeMillis` and `SlideDivisor` are plain `val`s instead of `const val`s, with the same
  names and values, matching the other `*Defaults` objects; only a caller that used them as
  compile-time constants (an annotation argument) would notice. The demo's private step count is
  `DEMO_STEP_COUNT`.

## [0.14.0] - 2026-11-19

### Added

- **`frnkReducedMotion()` + `LocalFrnkReducedMotion`** (`:ui-theme`). Whether the OS asks for less
  motion: Android's animator duration scale of 0 ("Remove animations"), iOS's Reduce Motion. A test
  or preview pins it through the composition local. Upstreamed from Faint's `PoReducedMotion`.
- **`FrnkStepFlow` + `FrnkStepMeter`** (`:ui-scaffolds`, package `…ui.scaffolds.steps`). A short run
  of pages that turn in place (a quarter-width slide plus fade, 380 ms on `cubic-bezier(.2,.8,.2,1)`,
  direction from the step index and mirrored right-to-left; a 150 ms crossfade with no size
  animation under reduced motion), an optional back handler
  for turning back, and the 22×4 dp segment meter read as one node. `frnkStepTransition` and
  `FrnkStepFlowDefaults` for hosts that drive their own `AnimatedContent`. Upstreamed from Faint's
  three-page paywall; Still's paywall is the second user.
- **`yearlySavingsPercent()`** (`:monetization-api`). The yearly plan's saving over twelve monthly
  payments, as a whole percent, from the two store prices (`null` for a missing price, mixed
  currencies or no saving), plus the `List<ProProduct>` form for an offering.
- **`localizedDateTime(instant, skeleton)`** (`:shared-utils`). An instant in the device's locale
  and time zone from a CLDR skeleton (`EEEMMMd`, `jmm`), with the platform choosing order,
  separators and the 12/24-hour clock. Upstreamed from Faint's trial dates.
- **`FrnkModalSheet(draggable = …)`**, default `true`. `false` takes the drag away entirely, for a
  sheet only its own buttons close: `canDismiss` alone cannot hold one, because a drag pulled all
  the way down reaches the Hidden anchor before there is a release to veto. The demo's locked sheet
  uses it.

## [0.13.1] - 2026-11-17

### Fixed

- **`LocalNotificationWorker.EXTRA_NOTIFICATION_ID` is reachable from hosts.** 0.13.0 declared
  `LocalNotificationWorker` `internal`, which hid its companion constant, so a host could not read
  the tapped notification's id off the launch intent as `docs/HOST_INTEGRATION.md` describes. The
  class is now public with an `internal` constructor (WorkManager still instantiates it
  reflectively; hosts cannot), and the constant's value is unchanged.

## [0.13.0] - 2026-11-17

### Added

- **Trial / expiry / renewal on `EntitlementStatus`.** `EntitlementStatus` gains `isTrial`,
  `expiresAt: kotlin.time.Instant?` (`null` for lifetime) and `willRenew`, all defaulted (`false` /
  `null` / `false`), so existing constructor calls and `copy` call sites keep compiling. They are
  populated only for a purchased Pro entitlement; Free and god mode report no trial, no expiration
  and no renewal. Providers feed them through the new `EntitlementProvider.proDetails:
  StateFlow<ProEntitlementDetails>`, which has a default implementation (constant `None`), so
  existing providers and fakes compile unchanged.
- **RevenueCat mapping.** `revenueCatModule` maps the `proEntitlementId` entitlement's
  `periodType == TRIAL`, `expirationDate` and `willRenew` into those fields, on the same
  CustomerInfo path `isPro` refreshes on (refresh, purchase, restore, sync, login, web redemption,
  delegate updates).
- **`:local-notifications-api` + `:local-notifications-impl`** (new modules). `LocalNotificationScheduler`
  provides `schedule(id, at, title, body)` / `cancel(id)` / `permissionStatus()` /
  `requestPermission()`, bound by `localNotificationsModule`. On Android it uses WorkManager
  (inexact, persisted across reboots, no exact-alarm permission), a notification channel
  (`LocalNotificationsConfig`), and `POST_NOTIFICATIONS` merged from the impl's manifest, with the
  prompt shown in a built-in translucent activity. On iOS it uses `UNUserNotificationCenter`. There is
  no push and no Firebase. `FakeLocalNotificationScheduler` (`commonTest`) is the host-test fake. See
  `docs/HOST_INTEGRATION.md` "Reminding users before a free trial ends".

### Changed

- **`EntitlementStatus` is a wider data class.** It is source-compatible but **not
  binary-compatible** (the constructor and `copy` signatures changed), which only matters to
  prebuilt consumers; composite-build hosts recompile. `DefaultEntitlementManager.status` now emits
  when the expiry or renewal changes, not only on Pro or source flips.

### Fixed

- **iOS hosts link again: sentry-cocoa 9.30.x.** 0.12.0 bumped sentry-kmp to 0.29.0, which is built
  against sentry-cocoa **9.30.2** (sentry-kmp moved to Cocoa 9 in 0.28.0). The demo's Xcode project,
  and the docs, still pointed hosts at 8.58.x, so every iOS app on 0.12.x failed to link with undefined
  `SentryId` / `SentryAttribute` / `SentryDependencyContainer` symbols. `iosDemoApp` now requires
  sentry-cocoa 9.30.2 ("Up to Next Minor"); **iOS hosts must bump their own `sentry-cocoa` SPM
  requirement the same way.** Cocoa 9 needs iOS 15+. Android is unaffected.
- **iOS launch crash in `Purchases.init`: stop linking purchases-ios.** purchases-kmp 4.x (0.12.0
  bumped it to 4.1.0) bundles purchases-ios 5.99.0 inside its klib, so it already ships inside the
  umbrella framework. The demo, and the docs, still had the app link the `RevenueCat` Swift package as
  well. With two copies loaded, the app crashed at launch with `EXC_BAD_ACCESS` (purchases-kmp #882).
  `iosDemoApp` no longer links the package. **iOS hosts must remove the purchases-ios package too** and
  configure RevenueCat from Kotlin (purchases-kmp's `Purchases.configure`), not the Swift API.
- **Demo Home labels now update.** `DemoHomeViewModel`'s mapper ignored the model, so "Pro = … via …",
  god mode and the gallery widgets showed their initial values forever. Demo-only.

## [0.12.2] - 2026-11-10

### Fixed

- **multihaptic held at 0.3.2.** multihaptic 0.4.0 (taken in 0.12.0) declares a minimum compileSdk of
  **37.2** in its AAR metadata, so every host that includes `:haptics` failed `checkAarMetadata` on
  compileSdk 37. The catalog pins 0.3.2 again and `MultiHapticEngine` is back on the 0.3.x DSL (the
  0.12.1 imports are removed). No source or API change for hosts; 0.12.0 and 0.12.1 should be skipped.

## [0.12.1] - 2026-11-10

### Fixed

- **`:haptics` compiles against multihaptic 0.4.0.** The 0.12.0 bump to multihaptic 0.4.0 (#93) left
  `MultiHapticEngine` on the 0.3.x DSL, so `:haptics` failed `compileCommonMainKotlinMetadata` with
  unresolved `click` / `tick` / `thud` / `quickRise` (and the `delay` / `delayType` inside them). 0.4.0
  moved those primitives from members of `HapticEffect.Builder` to top-level extensions on
  `HapticEffectDsl`, so they now need explicit imports; the compositions themselves are unchanged.
  0.12.0 does not build for any host that includes `:haptics` — take 0.12.1 instead.

## [0.12.0] - 2026-11-10

### Changed

- **Breaking (build): toolchain and SDK refresh** (`gradle/libs.versions.toml`, #93). The catalog is shared
  with composite-build hosts, so these versions flow into every host that inherits it. No frnk source or
  public API changed in this release.
  - Toolchain: AGP 9.4.0 → 9.5.1, Kotlin 2.4.10 → 2.4.21. JDK 17, Gradle 9.6.0 and the SDK levels
    (`minSdk` 26 / `compileSdk` 37 / `targetSdk` 36) are unchanged.
  - Compose: Compose Multiplatform 1.12.0 → 1.12.2 (pinned `androidx-compose-ui` 1.12.0 → 1.12.1),
    compose-unstyled 2.9.2 → 2.10.2, ripple-indication 1.1.0 → 1.1.1.
  - Navigation3: runtime 1.1.7 → 1.2.1, CMP `navigation3-ui` 1.1.1 → 1.2.0.
  - Data: kotlinx-serialization 1.11.0 → 1.12.0, Room 2.8.4 → 2.8.5, SQLite 2.7.0 → 2.7.1.
  - **RevenueCat purchases-kmp 3.7.0 → 4.1.0 (major).** iOS hosts must move their RevenueCat Swift
    package to the version purchases-kmp 4.1.0 expects; the symbols resolve at the host's link step
    (`-undefined dynamic_lookup`), so a stale pin fails there, not in the frnk build.
  - PostHog KMP 0.5.1 → 0.10.0 and Sentry KMP 0.27.0 → 0.29.0 (Sentry Android Gradle plugin
    6.22.0 → 6.26.0). iOS hosts re-align their `PostHog` and `Sentry` Swift packages to match.
  - multihaptic 0.3.2 → 0.4.0, Robolectric 4.16.1 → 4.17 (test-only).

## [0.11.0] - 2026-09-30

### Changed

- **Breaking (source): `PaywallIntent` gains `Retry`.** Hosts that match `PaywallIntent` with an
  exhaustive `when` must add a `Retry` branch. Everything else in this release is additive and keeps
  today's behaviour by default (`dismissible = true`, no legal URLs, no disclosure slot).

### Added

- **Hard paywall** (`:shared-monetization-ui`): `dismissible: Boolean = true` on `PaywallScreen`,
  `FrnkPaywallDestination`, `frnkPaywallNavigation` and `PaywallArguments`. When `false` the paywall has no
  close button, swallows system back and the iOS back swipe (also under a `FrnkNavDisplay`), and
  `PaywallViewModel` ignores `PaywallIntent.Close` (no `Dismiss`, no `paywall_dismissed`). It closes only on
  Pro: a purchase that activated it, a restore, the silent receipt sync, or — through the new optional
  `ObserveProStatusUseCase` dependency of `PaywallViewModel` (resolved with `getOrNull()` in
  `paywallScaffoldModule`) — Pro arriving any other way (an approved pending purchase, a late sync, another
  device), with at most one `Dismiss`. A pending purchase keeps a hard paywall up with the new
  `stringPaywallPurchasePending` message (EN + ES); a dismissible paywall still closes on it, as before. A
  hard presentation gets its own ViewModel key.
- **Paywall legal links** (`:shared-monetization-ui`): `PaywallLegalLinks(termsUrl, privacyUrl)` +
  `PaywallLegalLink { Terms, Privacy }`. Passed as `legalLinks`, they make the "Terms · Privacy" footer
  tappable, opened through `LocalUriHandler`, with `onLegalLinkClick` for analytics. Without them the footer
  is the same plain text as before.
- **`PaywallIntent.Retry`** (`:shared-monetization-ui`): reloads the offerings in the same ViewModel. The
  stock paywall now shows a **Retry** button (`stringRetry`) under its empty-offerings copy, in every mode.
  Note: a host that matches `PaywallIntent` with an exhaustive `when` must add a `Retry` branch.
- **Plan disclosure slot** (`:shared-monetization-ui`): `planDisclosure: (@Composable (ProProduct) -> Unit)?`
  on the same entry points and `PaywallScreenContent`, rendered under the CTA for the selected plan.
- **Free-trial length** (`:monetization-api`): `ProProduct.freeTrialPeriod: ProPeriod?`, with `ProPeriod(value,
  unit)`, `ProPeriodUnit { Day, Week, Month, Year }` and `ProPeriod.approximateDays`. `:monetization-impl` fills
  it from RevenueCat: the free pricing phase of the Play subscription option the SDK buys (Android), or a
  `FREE_TRIAL` introductory discount (iOS) the customer is eligible for (below).
- `FrnkFullScreenScaffold(showCloseButton = true)` (`:ui-scaffolds`): `false` renders no close button and
  reserves no space for it.
- Theme token `stringPaywallPurchasePending` (EN + ES).

### Fixed

- `ProProduct.hasFreeTrial` is now true for an Android product with a free trial. purchases-kmp never
  reports an Android `introductoryDiscount`, so it was always false there. **Visible on Android:** the stock
  paywall's plan card gains the "Free trial" badge and its CTA reads "Start free trial" instead of
  "Continue" for such a plan, and hosts that report `hasFreeTrial` in analytics (e.g. `trial = true` with a
  zero value on a trial purchase) start doing so for Android trial purchases, which moves their revenue
  numbers.
- iOS trials are reported only to eligible customers: `:monetization-impl` checks RevenueCat's
  `checkTrialOrIntroPriceEligibility` (3 s timeout) and reports `hasFreeTrial` / `freeTrialPeriod` for an
  introductory offer only when the status is `ELIGIBLE`. A lapsed subscriber, an `UNKNOWN` status or a failed
  check now shows the regular price (`hasFreeTrial = false`) instead of a trial they would not get.

## [0.10.1] - 2026-09-30

### Added

- **Persisted haptics switch** (`:haptics`): `HapticsPreference` (the durable on/off switch),
  `KeyValueHapticsPreference` (stored in the host's `KeyValueStore` under a host-supplied key, on by
  default), `PersistentHapticFeedback` (a `HapticFeedback` whose enabled flag is the preference),
  `hapticsPreferenceModule(key, default = true)` and a `rememberFrnkHaptics(preference)` overload. `FrnkApp`
  builds the ambient `LocalFrnkHaptics` over a bound `HapticsPreference`, and `SettingsViewModel` takes
  it as an optional dependency (`getOrNull()` in `settingsScaffoldModule`): the Settings "Haptic
  feedback" row starts at the stored value and follows it. The switch is written by the host's
  `SettingsEffect.ToggleChanged` handler calling `LocalFrnkHaptics.current.setEnabled` (as
  `rememberFrnkSettingsHandler` already does), so it survives relaunch once the host adds
  `hapticsPreferenceModule(key)` and `prefsModule`. `:haptics` now depends on `:data-prefs-api` and
  `koin-core`.
- **`FrnkDialog`** (`:ui-components`): the alert dialog (`FrnkDialogState`, `FrnkDialogAction`,
  `FrnkDialogActionKind` Cancel / Primary / Destructive, `FrnkDialogActionLayout` Row / Stacked,
  `FrnkDialogVariant` Accent / Destructive / Warning / Success / Neutral, `FrnkDialogDefaults`), presented
  through compose-unstyled `Modal` (its own dialog window, so the screen beneath is out of reach of
  screen readers and keyboard focus; focus starts on the first action), with an optional `extra` slot and
  `onDismissRequest`: the dialog always consumes system back while shown and calls it when non-null.
  `:ui-components` now depends on `compose-unstyled-modal` and `compose-ui-backhandler`.
- **`NoSubscriptionFoundDialog`** (`:shared-monetization-ui`): the empty-restore dialog, worded for the
  store the build ships through (`FrnkAppStore`, `frnkAppStore`: Google Play on Android, the App Store on
  iOS), with an `onShown` hook for host analytics.
- Theme tokens: `iconInfo`, `iconDelete`, `iconWarning`, `iconReceipt`; `stringNoSubscriptionFoundTitle`,
  `stringNoSubscriptionFoundBodyAppStore`, `stringNoSubscriptionFoundBodyGooglePlay` (with a `{product}`
  placeholder), `stringNoSubscriptionFoundConfirm` (EN + ES).

## [0.10.0] - 2026-09-29

### Added

- **`FrnkModalSheet`** (`:ui-scaffolds`, `dev.jdgarita.frnk.ui.scaffolds.sheet`): a themed modal bottom
  sheet with a `canDismiss` veto, `FrnkSheetDismissSwipe` (`Default` / `Heavy`) dismiss thresholds,
  `FrnkSheetHeader`, and `FrnkModalSheetCloseHandler` to declare the sheet's own close control.
- **`FrnkPresentationViewModelStore`** (`:ui-scaffolds`): composes content under its own ViewModel store,
  so a `koinViewModel()` inside a presentation starts fresh each time.
- **`FrnkHeadlineTopBar`** (`:ui-components`): a large-headline top bar with a leading action, an optional
  badge, actions, and a search-or-action trailing slot (`FrnkHeadlineTopBarState`, `FrnkHeadlineAction`,
  `FrnkHeadlineBadge`, `FrnkHeadlineTrailing`).
- **`FrnkStackShell`** (`:ui-app`, `dev.jdgarita.frnk.ui.app.shell`): a single-stack app shell with modal
  sheets held above the stack, driven by `FrnkShellNavigator` (`push` / `back` / `present` /
  `dismiss`) and declared with `FrnkShellSheet`. `frnkShellModule` is now part of `frnkUiModules()`.
  `FrnkShellNavigator.back()` is a no-op at the start route; a non-dismissible sheet swallows back (on the
  sheet's own window and on the host window alike) so it never reaches the stack underneath; sheet keys
  must be unique.
- **`Modifier.sheetBodyScroll()`** (`:ui-scaffolds`): for the scroller inside a sheet's body, so a
  scroll-to-top flick's leftover velocity never counts as a dismiss flick (a deliberate pull still drags).
- **`LocalFrnkModalSheetSettled`** (`:ui-scaffolds`): true once the sheet has come to rest at its detent,
  for content that starts motion of its own only after the entrance.
- **`FrnkModalSheetDefaults`** (`:ui-scaffolds`): the sheet's defaults (e.g. `MaxWidth`, the tablet width cap).

### Known limitations

- **`FrnkPresentationViewModelStore` is not retained across Android configuration changes** (rotation,
  dark-mode toggle, locale, font scale): sheet content ViewModels — including `FrnkStackShell` sheets' —
  are rebuilt, unlike nav3 destinations'. A host that holds user input in a sheet should persist it (e.g.
  `SavedStateHandle` / `rememberSaveable`) until a retained store lands.
- `FrnkModalSheet`'s `onDismiss` also fires once a host's own `visible = false` hide settles; it is not
  proof of a user dismissal.

## [0.9.2] - 2026-09-25

### Fixed

- **`:analytics-posthog` no longer captures deep links.** posthog-android's `captureDeepLinks`
  defaults to on and recorded every opened deep link as a `Deep Link Opened` event with the full URL
  and its query parameters — a host's one-time secrets among them (Faint's web-purchase redemption
  token). `PostHogConfig` now sets it off; screens and the host's own events are unchanged.

## [0.9.1] - 2026-09-25

### Fixed

- **iOS builds on Xcode 27.** `kotlin.disableSwiftPMImport=true` in `gradle.properties`: Kotlin 2.4's
  SwiftPM import, switched on by posthog-kmp's declared Swift packages, linked a synthetic package
  through a clang wrapper that rejects Xcode 27's swiftc linker flags (`-emit-library`, `-sdk`), so
  every iOS compile in `check` failed. frnk never used it — hosts link the native SDKs via SPM.
  `HOST_INTEGRATION.md` §6 now asks hosts to set the same flag.
- Two common test names (`:analytics-posthog`, `:crash-sentry`) held a comma, which Kotlin/Native
  rejects; they compile for iOS again.

## [0.9.0] - 2026-09-22

### Changed

- **Breaking: observability is mandatory and fixed — PostHog + Sentry on every host.**
  `frnkModules { }` lost its `analytics` / `crashReporting` slots; the one required call is now
  `observability(sentry = SentryCrashReportingConfig(…))`, which installs `sentryCrashReportingModule`
  from the host's config and `postHogAnalyticsModule` from a derived one (`build()` throws without it).
  Callers of the transient `observability(postHog = …, sentry = …)` form: `postHog` is now the optional
  second parameter (default `PostHogAnalyticsConfig(environment = sentry.environment)`) — a positional
  call must swap the arguments.
- **The PostHog project key ships inside the toolkit's binaries, never in source.** Every frnk app
  reports to one PostHog project, so its public `phc_…` key is `FrnkPostHogProject.API_KEY`
  (`:analytics-posthog`) and the default `PostHogAnalyticsConfig.apiKey`; `environment` is the config's
  only required parameter (now first — `PostHogAnalyticsConfig(environment, apiKey = …, host = …, …)`).
  `FrnkPostHogProject` is **generated at build time** by `:analytics-posthog`'s
  `generateFrnkPostHogProject` from `POSTHOG_API_KEY` (+ optional `POSTHOG_HOST`) in frnk's gitignored
  `local.properties`, the env var or `-PPOSTHOG_API_KEY=`; the build fails without it. Hosts never
  supply a PostHog key in code (they keep it in `frnk/local.properties`); each app supplies its own
  Sentry DSN.
- **The per-app keys standard** (`docs/HOST_INTEGRATION.md` §"Supplying per-app keys"): Android
  `local.properties` → `BuildConfig`; iOS `Configuration/Config.xcconfig` `#include?` → gitignored
  `Secrets.xcconfig` (+ tracked `.template`) → `Info.plist` `$(KEY)` → `NSBundle` in the Kotlin
  bootstrap. No key constants or placeholders in code. The demo is the worked example. `:ui-app` therefore depends on `:analytics-posthog` + `:crash-sentry` (`api`), so a
  host never imports a provider module. Hosts never bind their own `AnalyticsTracker`/`CrashReporter`;
  they inject the toolkit's for their own events and non-fatals. All of this project's apps use the same
  two vendors, so the toolkit carries no optionality for them.
- **Breaking: a blank PostHog API key or Sentry DSN now throws** (`IllegalArgumentException` at
  config construction) instead of binding a silent no-op. `isConfigured` is gone from both configs.
- The demo is treated as a real host: `SENTRY_DSN` (Android `local.properties`, iOS
  `Configuration/Secrets.xcconfig`) is required to boot; `POSTHOG_API_KEY` / `POSTHOG_HOST` are gone
  from `local.properties.example`, the iOS template and `Info.plist`. `bootstrapDemoKoin(sentry, postHog =
  derived)` assembles the graph with `frnkModules { }`; the demo's fakes cover only the paid-SDK seams.
  The iOS "Force crash" button reports to Sentry.

### Removed

- **Breaking: Firebase is gone from the toolkit.** `:identity-impl` (`firebaseIdentityModule`,
  Firebase anonymous auth), `:remote-config-impl` (`remoteConfigModule`, Firebase Remote Config), the
  `frnk.android.firebase` convention plugin (and `build-logic`'s `google-services` marker), and the
  `gitlive-firebase` / `firebase-bom` / `firebase-auth` / `firebase-config` / `firebase-firestore`
  catalog entries + the `google-services` plugin alias are deleted. `:identity-api` stays: hosts on
  `firebaseIdentityModule` move to `revenueCatIdentityModule` (`:monetization-impl`) or bind their own
  `AnonymousIdentityProvider`. Faint currently applies `frnk.android.firebase` +
  `firebaseIdentityModule` and migrates when it bumps frnk.
- **Breaking: `:remote-config-api` is gone too** (`RemoteConfigService`, `NoopRemoteConfig`,
  `noopRemoteConfigModule`), with the `frnkModules { remoteConfig = … }` slot and the validator's
  remote-config check — with no toolkit backend, a contract + no-op + slot was dead optionality. A
  host that needs remote config owns its own interface and binding outside frnk; hosts that assigned
  `remoteConfig` or installed `noopRemoteConfigModule` drop those lines. `:ui-app` no longer depends
  on it, and the demo's "Capabilities" section lost its remote-config value and fetch button.
- **Breaking: `NoopAnalyticsTracker`, `NoopCrashReporter`, `noopAnalyticsModule`,
  `noopCrashReportingModule`, `noopObservabilityModule`** (`:analytics-api`). Tests use the
  `commonTest` `FakeAnalyticsTracker` / `FakeCrashReporter`. `:analytics-api` no longer depends on Koin.
- **Breaking: `:analytics-impl`** (Firebase Analytics + Crashlytics — `firebaseAnalyticsModule`,
  `firebaseCrashReportingModule`, `firebaseObservabilityModule`, the CrashKiOS native crash handler)
  and the `firebase-analytics` / `firebase-crashlytics` / `crashkios-crashlytics` catalog entries.
- Demo: Firebase is gone from **both** demo apps — demo-android no longer applies `google-services`,
  reads `google-services.json` or installs `remoteConfigModule`; the `:remote-config-impl`
  dependency is dropped from `demo-android`.
- Demo: `LoggingAnalyticsTracker` / `LoggingCrashReporter`, the iOS CrashKiOS hook
  (`enableDemoCrashlytics`) and the RevenueCat-only `bootstrapDemoKoinWithRevenueCat`. Firebase is
  gone from the iOS demo entirely (`firebase-ios-sdk` package, `FirebaseApp.configure()`,
  `GoogleService-Info.plist`, the Crashlytics dSYM upload phase). iOS keys moved out of Swift
  constants into `demo/ios-app/Configuration/Secrets.xcconfig` (gitignored, `.template` tracked;
  `Config.xcconfig` → `Info.plist` → `NSBundle`, Faint's approach). The Xcode run-script now scrubs
  Xcode's env before calling Gradle, so Kotlin 2.4's SwiftPM synthetic-linkage integration (pulled in
  transitively by posthog-kmp) no longer interferes with the plain-XCFramework model; the RevenueCat
  SPM minimum is 5.87.1 (what purchases-kmp 3.7.0 wraps; 5.75.0 did not compile on Xcode 27).

## [0.8.0] - 2026-09-21

### Added

- **`:crash-sentry`** — `CrashReporter` over the official Sentry KMP SDK (`sentry-kotlin-multiplatform`
  0.27.0, pairs with sentry-cocoa 8.58.2). `sentryCrashReportingModule(SentryCrashReportingConfig(dsn,
  environment, release, …))` starts the SDK inside `startKoin` (`createdAtStart`); a blank DSN binds
  the no-op. Non-fatal extras are scoped per event, `log` is a breadcrumb, `identify` sets the Sentry
  user. No CrashKiOS: Sentry installs its own Kotlin unhandled-exception hook on Apple.
- **`:analytics-posthog`** — `AnalyticsTracker` over the official PostHog KMP SDK (`posthog-kmp`
  0.5.1). `postHogAnalyticsModule(PostHogAnalyticsConfig(apiKey, environment, host, …))` sets the SDK
  up inside `startKoin`; a blank key binds the no-op. `environment` is a super property,
  `personProfiles = IDENTIFIED_ONLY`, screens go through PostHog's `screen`.
- **`frnk.android.sentry`** convention plugin (build-logic): applies Sentry's Android Gradle plugin
  6.22.0 to an application host with `autoInstallation` off and the R8 mapping upload gated on
  `SENTRY_AUTH_TOKEN`, so CI and fresh clones build without a secret.
- Demo hosts install PostHog and Sentry when `local.properties` (Android) or the Swift constants
  (iOS, `bootstrapDemoKoinWithSdks`) carry keys, falling back to the Firebase pair otherwise;
  `iosDemoApp` links the `Sentry` and `PostHog` SPM products.

### Changed

- **Breaking: `frnkModules { }`'s `observability` slot is now two slots, `analytics` and
  `crashReporting`**, defaulting to the new `noopAnalyticsModule` / `noopCrashReportingModule`
  (`:analytics-api`; `noopObservabilityModule` still bundles both for the raw-list path). Analytics
  and crash reporting are different vendors, so a host can bind one without the other.
  `:analytics-impl` splits to match: `firebaseAnalyticsModule` + `firebaseCrashReportingModule`
  (`firebaseObservabilityModule` includes both). `validateFrnkBootstrap` reports each slot
  separately.
- **Breaking: `AnalyticsTracker` gains `screen(name, params)`**, the screen-view primitive every
  provider maps onto its native one (Firebase: `screen_view` + `firebase_screen`). Implementers
  and fakes must add it; hosts stop spelling `screen_view` themselves.
- **Breaking: `AnonymousIdentityProvider.idToken()` is removed.** The contract is an id, not a
  credential; whether a backend can trust that id is the host's concern. `FirebaseAuthGateway`
  loses its token method with it.
- **Breaking: `frnkModules { }` gains an `identity` slot** (`AnonymousIdentityProvider`), required
  whenever `monetization(provider)` is set — `validateFrnkBootstrap` names it when missing. New
  `revenueCatIdentityModule` (`:monetization-impl`) binds the RevenueCat app user id
  (`RevenueCatIdentityProvider`): a local read, no network, never `logOut()`, so an install
  identified under another id keeps it. `firebaseIdentityModule` is the other option; one per host,
  never both.

## [0.7.1] - 2026-09-19

### Added

- Root `AGENTS.md` (cross-agent guide), `ARCHITECTURE.md` (layered system map) and `CONVENTIONS.md` (coding rules) standardization files.
- Root `Makefile` (`make help`) wrapping the Gradle build/test/lint gates, a `clean` scoped to this checkout's Xcode DerivedData, and a read-only `release-check VERSION=x.y.z` preflight; `scripts/doctor.sh` verifies the machine-local files and tools. `AGENTS.md` gains a Quick Commands section pointing agents at it.

### Changed

- `local.properties.template` is now `local.properties.example`; it drops the `FIREBASE_*` and `BUILD_VARIANT` keys, which no build logic reads (there is no BuildKonfig plugin), and documents the optional demo-only `REVENUECAT_ANDROID_API_KEY` and companion Firebase files.

### Fixed

- `demo/shared` failed Gradle's task validation under the root `check` (and so under a host gate
  that runs `gradle -p frnk check`) after 0.7.0: AGP's host-test lint tasks read Room's KSP-generated source directories
  without a declared dependency on `kspAndroidHostTest`. The build script now declares it;
  `docs/HOST_INTEGRATION.md` §1 shows the same two lines for a host module with host tests.

## [0.7.0] - 2026-09-18

### Changed

- **Breaking: Room KMP replaces SQLDelight as the relational persistence seam** (`:data-db-api` /
  `:data-db-impl`; `docs/plans/2026-09-18-room-database-seam.md`). The toolkit still owns no
  schema. `SqlDriverFactory` and the SQLDelight-typed `databaseSingle(schema, name) { driver -> }`
  are gone; in their place `DatabaseFactory.open<MyDb>(name, upgrade, configure)` opens a
  host-named file at the platform location (Android `context.getDatabasePath(name)`, iOS
  `<Application Support>/<name>`), reconciles `SchemaUpgrade`, applies the toolkit defaults (the
  bundled SQLite driver, `Dispatchers.Default` as the query context), runs the host's `configure`
  and builds — and `databaseSingle<MyDb>(name)` registers that as a Koin `single`. The reified
  `roomDatabaseBuilder<T>(location)` hides the one platform difference in `Room.databaseBuilder`.
  Hosts own their `@Entity`/`@Dao`/`@Database` classes and apply the Room + KSP plugins in that
  module; `docs/HOST_INTEGRATION.md` §1 has the build snippet. `SchemaUpgrade.None` now leaves
  migrations to Room's own; `WipeOnVersionBump` is unchanged.
- The catalog (`frnkLibs`) carries `room` 2.8.4, `sqlite` 2.7.0 and `ksp` 2.3.11 (and the
  `androidx-room` / `ksp` plugin aliases) in place of the five `sqldelight` entries, so a host's
  Room compiler pins to the runtime `:data-db-api` exports.
- The demo's `DemoDB`/`Note.sq` is now `DemoDatabase` (`NoteEntity`, `NoteDao`, `RoomNoteStore`),
  its schema exported under `demo/shared/schemas/`; the round-trip test runs under Robolectric.

### Removed

- All SQLDelight dependencies and the `app.cash.sqldelight` Gradle plugin.

## [0.6.0] - 2026-09-09

### Added

- **`ProProduct.price`** — the store price as a number: a new `ProPrice(amountMicros, currencyCode)`
  value (with an `amount` in whole units) beside the localized `priceFormatted`, filled by the
  RevenueCat provider from `StoreProduct.price`. For analytics and revenue reporting; hosts keep
  rendering `priceFormatted`. `null` from a provider without a store price (the demo's fake).
- **`PaywallEffect.Purchased(product)`** — emitted by `PaywallViewModel` immediately before the
  `Dismiss` that follows a purchase which activated the entitlement, carrying the `ProProduct`
  bought, so a host can record its own conversion event with the plan and price at hand. Restores,
  the silent receipt sync and a purchase the store left pending still dismiss without it.
  `FrnkPaywallDestination` / `frnkPaywallNavigation` expose it as an optional `onPurchased` callback.

### Changed

- **Breaking for hosts with an exhaustive `when` over `PaywallEffect`:** the sealed interface gained
  `Purchased`, so such a `when` needs a branch (or an `else`). Hence the MINOR bump.

## [0.5.0] - 2026-09-08

### Added

- **Web-purchase redemption.** `EntitlementProvider.redeemWebPurchase(url)` and
  `EntitlementManager.redeemWebPurchase(url)` attach a RevenueCat Web Billing purchase to the
  current app user from a Redemption Link (`rc-<app>://redeem_web_purchase?redemption_token=…`),
  returning `AppResult<Boolean, WebPurchaseRedemptionError>` — the Boolean is "Pro now", the new
  sealed error names `NotARedemptionLink` / `InvalidToken` / `Expired(obfuscatedEmail)` /
  `BelongsToOtherUser` / `NetworkUnavailable` / `StoreUnavailable` / `Unknown`. The RevenueCat
  provider wraps `Purchases.parseAsWebPurchaseRedemption` + `Purchases.redeemWebPurchase`
  (purchases-kmp 3.7.0) and updates `isPro` from the returned `CustomerInfo`; the manager records
  `ToolkitEvent.WebPurchaseRedeemed` (`web_purchase_redeemed{result}`) for every outcome except
  `NotARedemptionLink`, so hosts can hand every incoming deep link through without pre-parsing.
  The deep-link plumbing (URL scheme registration, `onNewIntent` / `onOpenURL`) stays with the host —
  see `docs/HOST_INTEGRATION.md`.

### Changed

- **Breaking for custom `EntitlementProvider` / `EntitlementManager` implementations:** both
  interfaces gained the abstract `redeemWebPurchase(url)` member, so hosts with their own fake or
  provider must add an override (the demo's `FakeEntitlementProvider` answers
  `Failure(NotARedemptionLink)`). Hence the MINOR bump.

## [0.4.3] - 2026-09-05

### Changed

- **Toolchain and library versions bumped.** Gradle 9.5.1 → 9.6.0, AGP 9.3.2 → 9.4.0, GitLive Firebase
  (`dev.gitlive:firebase-*`) 2.6.0 → 2.7.0, and RevenueCat (`purchases-kmp`) 3.6.0 → 3.7.0. Routine
  currency, no API change. The `README.md`/`CLAUDE.md`/`REQUIREMENTS.md` toolchain lines, which still
  quoted AGP 9.2.1 / Gradle 9.5.1 / Kotlin 2.4.0, now match the catalog.

## [0.4.2] - 2026-08-31

### Changed

- **Toolchain and library versions bumped.** AGP 9.3.1 → 9.3.2, Compose Multiplatform 1.11.1 → 1.12.0,
  `compose-unstyled` 2.9.0 → 2.9.2, RevenueCat 3.5.0 → 3.6.0, and `navigation3Runtime` 1.1.6 → 1.1.7
  (the AndroidX runtime only — the JetBrains CMP port `navigation3UI` stays at 1.1.1, its latest
  stable, because the two coordinate groups do not release in lockstep). The hand-pinned
  `androidx-compose-ui` stays at 1.12.0, re-resolved against `androidCompileClasspath` to confirm it
  still matches what CMP 1.12.0 pulls in.
- **Corrected three stale version-catalog comments** that had drifted from the values beside them: the
  navigation3 block still described the pre-split single-ref rule, the SDK block still claimed
  `compileSdk` was 36 (it is 37) "because AGP 9 caps compileSdk at 36" (true of AGP 9.2.1 only), and
  the compose-ui pin referenced CMP 1.11.1 plus a `:shared-ui-atoms` module that no longer exists.
  These comments are load-bearing — the navigation3 one is what documents the two-coordinate-group
  trap. Also recorded that `compose-unstyled` 2.9.2+ declares `minCompileSdk=37`, which is enforced by
  `checkAarMetadata` and therefore **not** caught by `compileAndroidMain`.

### Fixed

- **Demo Home dropped every `DemoHomeEffect` (internal demo harness).** Two ViewModels meet on the Home
  tab, each with its own single-consumer effect channel, and only one was collected: the toolkit's
  pass-through `HomeViewModel` reached `HomeScreen(onEffect)`, while `DemoHomeViewModel` had its
  `state` collected but never its `effects`. Every `Navigate`/`Toast` was buffered and dropped, so
  "Open Paywall" navigated nowhere and no transient message ever appeared (the top-bar crown still
  worked, which masked it). The screen now binds the ViewModel through the toolkit's `FrnkScreen`
  primitive, which consumes the effect channel. No toolkit change — demo only.

## [0.4.1] - 2026-08-31

### Fixed

- **`:monetization-impl` ktlint violations (#70).** Three files added or touched by #69 ended with a
  trailing newline, which `.editorconfig`'s `insert_final_newline = false` makes a
  `standard:final-newline` violation. `v0.4.0` shipped with
  `:monetization-impl:ktlintCommonMainSourceSetCheck` and `ktlintCommonTestSourceSetCheck` failing.

### Changed

- **`foojay-resolver-convention` 0.8.0 → 1.0.0 (#70).** Routine currency: 0.8.0 predates Gradle 9 and
  frnk builds on Gradle 9.5.1.

## [0.4.0] - 2026-08-27

### Changed

- **Paywall offering metadata is now locale-aware (`:monetization-impl`).** `RevenueCatEntitlementProvider`
  resolves the offering's paywall copy through the new pure `resolvePaywallMetadata(metadata, languageTag,
  fallback)`: an optional additive `localizations` object in the offering metadata carries per-language
  overrides (`"localizations": { "es": { "title": …, "subtitle": …, "benefits": [ … ] } }`), matched against
  `platformLanguageTag()` — exact tag first, then primary-language prefix (`es-MX` → `es`). Each field
  resolves locale override → flat key → host fallback; the flat keys stay the canonical copy, so dashboards
  that never add `localizations` (and older clients that never read it) behave exactly as before.
- **BREAKING — `RevenueCatConfig.paywallFallback` and `savingsBadgeTemplate` are now suspend providers**
  (`suspend () -> ProMetadata` / `suspend () -> String`, defaults unchanged in content). Both are resolved
  per call, so hosts can localize them from suspending resource APIs (e.g. compose-resource `getString`)
  against the current locale instead of baking one language in at DI time. Value-style overrides migrate by
  wrapping in a lambda: `paywallFallback = { myMetadata }`.

## [0.3.1] - 2026-08-18

### Added

- **`Modifier.placeholder()` is now public (`:ui-components`).** The placeholder/shimmer trio —
  `Modifier.placeholder(...)`, the `PlaceholderHighlight` interface and its `Shimmer` implementation —
  was `internal` and therefore unusable from a host, even though the components that consume it are
  public. All three are now part of the consumer surface, so hosts can put skeleton loading states on
  their own composables instead of reimplementing the effect.

### Changed

- **iOS non-fatals now carry Kotlin stack frames (`:analytics-impl`).** `CrashReporter.recordException`
  used to go straight to gitlive, whose iOS actual is `FIRCrashlytics.recordError(throwable.asNSError())`
  — the Kotlin throwable landed in `userInfo["KotlinException"]` where Crashlytics cannot read it, and
  the report got the Objective-C stack at the *call* site instead of the throw site, so every iOS
  non-fatal grouped by exception class with an unusable stack. A new
  `internal expect fun recordNativeHandledException(throwable): Boolean` sits beside
  `enableNativeCrashHandler()`: the iOS actual routes to CrashKiOS's
  `CrashlyticsKotlin.sendHandledException(...)`, which builds a real `FIRExceptionModel` from the
  Kotlin stack addresses for the consumer's dSYM to symbolicate. Android returns `false` and keeps
  gitlive, which already hands the Crashlytics Android SDK a full JVM stack. No API change for hosts —
  `recordException` behaves the same, it just reports usefully on iOS now. Consumers still need the
  dSYM-upload build phase from `docs/HOST_INTEGRATION.md` §"Crashlytics setup".

## [0.3.0] - 2026-08-11

### Added

- **`frnk.android.firebase` convention plugin (`build-logic`).** The first convention plugin aimed at
  a **host application** rather than a toolkit module. On a `com.android.application` project it
  applies `google-services` (so `FirebaseInitProvider` auto-initializes Firebase before
  `Application.onCreate`) and `firebase-crashlytics` (so R8-minified release stack traces
  deobfuscate) — both **only when the host's `google-services.json` is present**, so CI and fresh
  clones still configure and build, degrading to the existing logged no-op at runtime. It takes no
  configuration, and frnk's catalog owns the two plugin versions so hosts stop duplicating them.
  Opt in with `pluginManagement { includeBuild("frnk/build-logic") }` — see
  `docs/HOST_INTEGRATION.md` §7.

- **`IdentitySource` (`:identity-api`).** `suspend fun identify(id: String): AppResult<Unit, IdentityError>`
  — one contract for every consumer of a user identity, implemented by `AnalyticsTracker`,
  `CrashReporter`, `EntitlementProvider` and `EntitlementManager`. Crash reports and Analytics now
  carry the host's uid (the reserved Firebase User-ID field, not a high-cardinality user property).

- **`ToolkitEvent.IdentitySynced` / `IdentitySyncFailed`.** A complete identity funnel: exactly one of
  the two is emitted per `SyncAuthUseCase.identify()` call. The failure event carries `stage`
  (`sign_in` | `entitlement`) and `error_type`, both low-cardinality, so a Firebase-auth failure and a
  billing-backend failure stay distinguishable.

- **`FrnkApp(initialAppearance)` (`:ui-app`).** New optional parameter that seeds the app-wide
  `AppearanceController` once, at first composition. A single-appearance host (e.g. a light-only
  app) passes `Appearance.Light` and the theme palette, the Android system-bar icon contrast, and
  the iOS `overrideUserInterfaceStyle` all stop following the OS dark-mode setting — previously the
  controller always started at `Appearance.System`, so such an app showed white status-bar icons
  over light content whenever the device was in dark mode. Default `null` leaves the controller
  untouched (hosts restoring a persisted appearance keep doing so), and the controller stays
  mutable, so runtime toggles keep working.
- **`:core-platform` host-service contracts.** Added an SDK-free KMP module for camera capture,
  image selection/decoding, application settings actions, and maps integrations.
- **Silent receipt sync + already-owned recovery (`:monetization-api`/`-impl`/`-ui`).** New
  `EntitlementProvider.syncPurchases()` → `EntitlementManager.syncPurchases()` →
  `PaywallPurchaseUseCase.sync()`: a silent, no-store-UI receipt sync (RevenueCat
  `awaitSyncPurchasesResult()`), safe to run opportunistically because it only posts what the
  device's store account already owns. The paywall runs it best-effort on attach — a reinstalled
  Pro user is dismissed with Pro restored (`stringPaywallRestored`) instead of being sold to; sync
  failures stay silent. New `MonetizationError.AlreadyOwned` (Play's `ProductAlreadyPurchasedError`
  / `ReceiptAlreadyInUseError`) makes a purchase that the store rejects as "already owned" fall
  through to a restore automatically instead of dead-ending on an error dialog. RC error codes now
  map through the pure, unit-testable `monetizationErrorFor(code, userCancelled)` (cancellation →
  `UserCancelled`, already-owned codes → `AlreadyOwned`, `NetworkError` → `NetworkUnavailable`).
  The paywall's Restore button gains an in-flight state (`isRestoring` disables + relabels it via
  the new `stringPaywallRestoring` token).

### Changed

- **Breaking (`:analytics-api`):** `CrashReporter.setUserId(String?)` → `identify(String)` from
  `IdentitySource`; `AnalyticsTracker` gains the same method. Both interfaces now extend
  `IdentitySource`, so `:analytics-api` gains an `api(projects.identityApi)` dependency — the one
  cross-capability api→api edge in the graph.
- **Breaking (`:monetization-api`):** `EntitlementProvider.identify` / `EntitlementManager.identify`
  move to the inherited `IdentitySource` signature — the parameter is now `id` (was `userId`) and the
  error type is `IdentityError` (was `CommonError`). `DefaultSyncAuthUseCase` gains `CrashReporter`
  and `AnalyticsTracker` constructor parameters.
- **Breaking (`:analytics-api`):** `ToolkitEvent` keys are now lowercase `snake_case`
  (`App_Opened` → `app_opened`, …), and `SignInStarted`/`SignInCompleted` were removed — nothing
  emitted them. Firebase Analytics only accepts alphanumeric-plus-underscore names starting with a
  letter and **silently drops** anything else, so keys that drift are invisible failures.
- `DefaultSyncAuthUseCase` now fans a resolved uid out to all three sinks, but **only the entitlement
  sink gates the result** — the observability results are deliberately discarded (each logs its own
  failure), so an unconfigured Firebase degrades telemetry instead of blocking the host. Pinned by
  `DefaultSyncAuthUseCaseTest`.

- **Breaking: paywall messages are now `FrnkStringSource` (`:shared-monetization-ui`).**
  `PaywallEffect.Message.text` (and the `onMessage` callbacks of `FrnkPaywallDestination` /
  `frnkPaywallNavigation`) changed `String` → `FrnkStringSource`, so toolkit copy stays a theme
  token — host `stringOverrides` + locale re-resolve apply. Hosts hold the source in state and
  render via `resolve()`. New tokens: `stringPaywallRestoring`/`Restored`/`NothingToRestore`/
  `AlreadyOwnedRestoring`/`IdentityError`.
- **Breaking: restore/purchase are identity-gated (`:shared-monetization-ui`).** `PaywallViewModel`
  now requires `SyncAuthUseCase` (resolved by `paywallScaffoldModule` from `monetizationModule`) and
  sequences every store interaction behind `identify()`, so entitlements land on the host's stable
  uid, never RC's transient anonymous id. Custom `EntitlementProvider`/`EntitlementManager`
  implementations must add `syncPurchases()`.

### Fixed

- **`FrnkApp` now hands its `AppearanceController` to `FrnkTheme` (`:ui-app`).** `FrnkApp` provided
  the Koin-resolved controller via `LocalAppearanceController` but called `FrnkTheme` without
  passing it, so the theme's default parameter instantiated a *second* controller (stuck at
  `Appearance.System`) that shadowed the first for everything under the theme. Net effect: the
  palette and the iOS interface-style pin always followed the OS — `initialAppearance` seeding
  (and any host toggle mutating the Koin controller) moved only the system-bar icon contrast,
  while chrome like the Settings footer kept flipping with device dark mode. One controller now
  drives palette, system bars, and the native interface style together.

- **Pro state now hydrates on cold launch (`:monetization-api`).** `DefaultEntitlementManager`
  launches `provider.refresh()` in its injected scope at construction. Previously nothing triggered
  a customer-info fetch on startup — the RevenueCat provider's `isPro` starts `false` and its
  `PurchasesDelegate` installs lazily on the first monetization call — so an entitled user was
  reported Free on every launch until they happened to reopen the paywall. Hosts need no wiring:
  on the validated bootstrap path (`validate = true`, `Koin::validateFrnkBootstrap`) the manager is
  resolved — and therefore hydrated — at `initializeFrnk` time; unvalidated hosts hydrate on the
  first injection. The RevenueCat SDK answers the refresh from its local cache even offline.
  (The manager binding is deliberately *not* `createdAtStart`: eager instantiation would crash
  `startKoin` with a raw Koin error before `validateFrnkBootstrap` could name a missing module.)

### Fixed (RevenueCat provider)

- **`restore()` no longer reports success from stale Pro state (`:monetization-impl`).** Its result
  is computed from the restore's **own** `CustomerInfo` instead of the provider's current `isPro`,
  so a pre-existing Pro state (e.g. god mode) can't masquerade as a successful restore; restore/sync
  failures map through `monetizationErrorFor` instead of collapsing to `Unknown`. SDK wrappers now
  rethrow `CancellationException` (the old `runCatching` swallowed it, handing cancelled callers a
  bogus `StoreUnavailable`).

## [0.2.0-alpha1] - 2026-07-08

### Changed

- **Breaking (nav contract): route catalogues tightened (Tier 3.3, `:core-nav`).** The tab-level catalogue was renamed **`FrnkRoute` → `FrnkTabRoute`** so the level is explicit in the type name (`FrnkRootRoute` keeps its name), and its vestigial `Onboarding`/`Paywall` members were **removed** — full-screen flows live on `FrnkRootRoute`. The paywall helpers in `:shared-monetization-ui` (`frnkPaywallNavigation` + `rememberFrnkSettingsHandler`) now target **`FrnkRootRoute.Paywall`** (the paywall is a `FrnkFullScreenRoute`, so it belongs above the bottom bar; `rememberFrnkSettingsHandler`'s `backStack` must be the **root** stack). The config builders are now **symmetric**: `frnkRootNavConfig` became a function `frnkRootNavConfig(hostRoutes = …)` that registers `FrnkRootRoute.Custom` (the old `val` form silently dropped it) and merges host root routes — closing a real capability gap (the root stack was not host-extensible). **Migration:** `FrnkRoute` → `FrnkTabRoute`; `{ frnkRootNavConfig }` → `{ frnkRootNavConfig() }`. Nested/tab stacks are in-memory only, so the `serialName` change needs no persistence migration; the process-death-persisted root stack (`FrnkRootRoute`) is unchanged.
- **Unified demo entry point on `FrnkAppScaffold`.** Both demo platforms now render through one shared composable, **`FrnkDemoApp`** (`:demo-shared`, renamed from `DemoScreen`), which wraps `:ui-app`'s batteries-included `FrnkAppScaffold` — so `demo-android`'s `MainActivity` (now a thin platform host: `enableEdgeToEdge` + system-bar icon sync + toast) and `iosDemoApp`'s `MainViewController` call the exact same root, and iOS is upgraded from the bare-shell `FrnkTabbedNavScaffold` to the full batteries (auto-mounted paywall + first-launch onboarding + live `EntitlementManager`-driven Settings + Koin fail-fast). `:demo-shared` now depends on `:ui-app` — **cinterop-safe** because `:ui-app` carries no `*-impl`/native cinterop (resolves `EntitlementManager`/`AnalyticsTracker` from Koin at runtime), so `DemoKit.xcframework` stays free of RevenueCat/SQLite/Firebase symbols (verified by a clean `assembleDemoKitDebugXCFramework` link). This corrects the prior (false) "`:demo-shared` can't depend on `:ui-app`" assumption — the boundary was soft architectural-purity, not a hard technical guard. This models the structure the toolkit recommends for real host apps: a `shared` module owning one App composable that both platform hosts call. (Internal demo harness only — no public-API change.)
- **Breaking:** **`FrnkAppShell` was merged into `FrnkTabbedNavScaffold`** (`:ui-bottom-nav`). There is now a single public tabbed-app composable: `FrnkTabbedNavScaffold(appVersion, …, feature, …) { homeContent }` takes over `FrnkAppShell`'s full signature/behaviour (theme wrap + nav config + the fixed `Home · feature · Settings` tabs + per-tab back stacks + built-in Home/Settings/Onboarding destinations + deep-links + `FrnkAppScope` extension points). `FrnkAppShell` is deleted; **migration is a rename** — `FrnkAppShell(...)` → `FrnkTabbedNavScaffold(...)` (identical arguments) with the import moving from `dev.jdgarita.frnk.ui.app.FrnkAppShell` to `dev.jdgarita.frnk.ui.bottomnav.FrnkTabbedNavScaffold`. The previous *generic* host-owned-state `FrnkTabbedNavScaffold(tabbed, tabs, hideBarFor, entryProvider)` form is no longer public — its render core is now a private helper; hosts wanting a custom tab shape or a Material3-free bar wire the lower-level primitives directly (`rememberFrnkTabbedBackStacks` + `FrnkNavDisplay` + `FrnkTabbedBackHandler` + own bar). `FrnkAppScope` + `FrnkFirstLaunchOnboardingEffect` are unchanged in behaviour but **moved to package `…ui.bottomnav`** (was `…ui.app`) so `:ui-bottom-nav` is single-package — update those imports if you referenced them directly. `FrnkAppScaffold` (`:ui-app`) is unaffected for hosts — it still wraps the same behaviour.

### Removed

- **Breaking:** the Material-free **`FrnkBottomNavBar`** pill atom (`:ui-components`) and its index-based **`BottomNavScaffold`** family (`BottomNavScaffold`/`BottomNavScaffoldState`/`BottomNavViewModel`/`BottomNavScaffoldModule`/`BottomNavDefaults`, plus `bottomNavScaffoldModule`) are deleted — no host or demo ever used them. **`FrnkBottomFloatingBar`** (`:ui-bottom-nav`, reached via `FrnkTabbedNavScaffold` / `FrnkAppShell`) is now the toolkit's sole bottom-nav bar. `frnkUiModules()` no longer carries `bottomNavScaffoldModule`. The shared `frnkBottomSystemBarInset()` helper (`:ui-components`) stays — the adaptive bar's `reservedHeight` reads it.

### Added

- **Scaffold system / one-call app root**: **`FrnkAppShell`** (`:shared-ui-nav`, `ui/app/`) stands up a complete tabbed app in one composable — `FrnkTheme` wrap, nav3 saved-state config, the fixed `Home · feature · Settings` adaptive tabs with per-tab back stacks, `FrnkTabbedNavScaffold`, built-in Home/Settings/Onboarding destinations, and deep-links (`FrnkPendingRouteRequest`); host extension points (`homeContent`, `entries`, `effects`, effect handlers) all receive a **`FrnkAppScope`** (`navigateTo`/`back`/`clearAndNavigateTo`). **`FrnkAppScaffold`** (`:shared`) layers the batteries on top: a fail-fast Koin assertion, a Settings tab driven by the **live** `EntitlementManager.isPro` (VM re-keys on flips), the `rememberFrnkSettingsHandler` monetization wiring with appearance/onboarding/feedback fallbacks, and an auto-mounted `ToolkitRoute.Paywall` — a fresh host boots with `initializeFrnk(context = this)` + one `FrnkAppScaffold(...)` call (~15 lines vs ~180 hand-wired). Degrades gracefully under `MonetizationChoice.None`.
- **`HomeScaffold`** (`shared-ui-atoms` `ui/scaffolds/`): `HomeScreen` (VM-backed) + `HomeScreenContent` (stateless) — a pinned `FrnkTopAppBar` over a **scaffold-owned** scrolling column the host fills through a `ColumnScope` slot (the merged bar/inset padding is applied for it). Pass-through `HomeViewModel` re-emits every interaction as a `HomeEffect` (`ActionInvoked`/`NavigationInvoked`); `homeScaffoldModule` is registered by `frnkModules()`. Tested (`HomeViewModelTest`) + previews.
- **Fixed three-tab bottom bar with a host-configurable center "feature" tab** — the adaptive bar (`FrnkBottomFloatingBar`, via `FrnkTabbedNavScaffold` / `FrnkAppShell`) always shows exactly three tabs: `Home · feature · Settings`. The center **`FrnkFeatureItem`** (`route` + `label` + `icon: ImageVector` + `iosSystemIcon`) is the only host-configurable tab — a real navigable tab (own back stack, re-tap-to-root) the host points at its signature surface and registers in `entries`. `rememberFrnkBottomNavState(homeRoot, settingsRoot, feature)` returns the fixed `FrnkBottomNavState` (`internal` ctor; Home/Settings bookends built from theme tokens).
- **Settings extra-section injection** — `rememberDefaultSettingsState(extraSections, extraSectionsPlacement)` (`AfterAppearance` / `BeforeSubscription` / `BeforeLegal` (default) / `End`) injects host sections into the default catalogue without hand-building the whole state; actions keep flowing through `SettingsAction.Custom(id)`. Tested (`SettingsDefaultsTest`).
- **`initializeFrnk(context, ...)`** (`:shared` androidMain, new `koin-android` dep): one-call Android bootstrap that absorbs `DatabaseContext.application` + `androidContext(...)`. `frnkModules()` now installs the SDK-free scaffold VM modules (home/settings/onboarding/bottomNav) unconditionally.
- Demo adoption in all three layers: `:shared-demo`'s `DemoScreen` is rewritten over `FrnkAppShell` (`DemoRoute` shrinks to `Components`/`ComponentDetail`; Home/Settings/Onboarding move to the `ToolkitRoute` defaults; "Components" becomes the center `feature` tab), `androidDemoApp` gains the debug-only `AppScaffoldSmokeActivity` exercising `FrnkAppScaffold` end-to-end on device, and `iosDemoApp` consumes the rebuilt `DemoKit`.

- Firebase Analytics + Crashlytics implementations (`FirebaseAnalyticsTracker` / `FirebaseCrashReporter`) over the gitlive SDKs, with `runCatching` no-op safety when Firebase isn't configured (BACKLOG P1-5).
- `ObservabilityChoice { None, Firebase }` — analytics + crash reporting selectable **independently of `BackendChoice`**, via `frnkModules(backend, observability)` / `initializeFrnk(...)`. `firebaseObservabilityModule` binds the real impls; `noopObservabilityModule` is the `None` default. Lets a local-storage-only app (no backend) ship Firebase telemetry.
- Recording `FakeAnalyticsTracker` / `FakeCrashReporter` (+ `ObservabilityTest`) in `:shared:backend:api` `commonTest`; `DemoViewModelTest` in `:shared-demo`.
- `androidDemoApp` applies the `google-services` + `firebase-crashlytics` Gradle plugins and installs the real `firebaseObservabilityModule` to smoke-test Firebase on a device; the demo gains an "Analytics & Crash" section across all three layers.
- iOS unhandled-crash symbolication via CrashKiOS (`co.touchlab.crashkios:crashlytics`, `:shared:backend:firebase` `iosMain`): selecting `ObservabilityChoice.Firebase` installs a Kotlin/Native unhandled-exception hook (`enableNativeCrashHandler`, no-op on Android) so *uncaught* Kotlin crashes reach Crashlytics symbolicated — not just explicitly-caught `recordException`s (BACKLOG P1-5b). The demo gains a "Force crash (unhandled)" action; `FirebaseObservabilityModuleTest` covers the JVM no-op + resolution. Consumers upload the Kotlin dSYM at their archive step (static framework).
- **Swipe-to-action** (`FrnkSwipeable` + `FrnkSwipeAction` / `FrnkSwipeController` in `shared-ui-atoms` `ui/molecules/`) — a headless **reimplementation** of [stevdza-san/Swipeable-KMP](https://github.com/stevdza-san/Swipeable-KMP) (MIT) with **no Material3** (the upstream artifact hard-depends on `compose.material3`). `FrnkSwipeable(state, onAction, …, content)` wraps any content; `FrnkSwipeBehavior { Dismiss, Reveal }` + `FrnkSwipeDirection { Left, Right, Both }` + token-styled `FrnkSwipeAction`s drive swipe-to-reveal (holds a button row open) or swipe-to-dismiss (fires past `threshold`, snaps back). Pure Compose Foundation gesture engine (`detectHorizontalDragGestures` + `Animatable`); haptics via `LocalFrnkHaptics` (`Selection` on threshold-cross, `Click` on a reveal tap, `Success` on a dismiss commit). `FrnkListRow` gains an **optional, off-by-default** `swipe`/`onSwipeAction` opt-in (+ `surfaceColor` for the sliding backdrop) — `null` renders byte-for-byte the old row. Demoed in all three layers.
- **Typed preferences** over `KeyValueStore` (BACKLOG P4-3): `Preference<T>` (a `ReadWriteProperty`, usable as `pref.value` or `var x by pref`) plus `KeyValueStore.stringPreference`/`booleanPreference`/`intPreference`/`enumPreference(...)` extension factories in `shared-database-api`. Typed accessors with defaults so hosts avoid stringly keys; Int/Enum encode losslessly over the String primitive and fall back to the default on unset/undecodable values (enum decode never throws via `enumValueOf`). Pure stdlib, no new deps, SDK-free; the `KeyValueStore` contract is unchanged. Unit-tested (`PreferenceTest`, 13 cases) and dogfooded by `DefaultEntitlementManager`'s god-mode persistence (same key/representation → no data migration).
- **Design-system tests** (BACKLOG P4-4) — the first Compose UI tests for the toolkit's highest-value atoms: `FrnkSwitch` (5), `FrnkSegmentedControl` (6), and `FrnkTopAppBar` search mode (7), 18 in total. They drive the headless atoms through a real composition (`runComposeUiTest`) and assert against the semantics tree (on/off state, tap→index, query streaming, disabled/skeleton suppression). Run as JVM **host** tests under **Robolectric** (`GraphicsMode.LEGACY`), so they gate in CI with no device/emulator. Live in a new `androidHostTest` source set on `shared-ui-atoms` (the Compose UI-test runtime + Robolectric have no common/iOS variant) and share a `RobolectricComposeTest` base + `setFrnkContent { }` helper. New test-only deps: `org.jetbrains.compose.ui:ui-test`, `androidx.compose.ui:ui-test-manifest`, `org.robolectric:robolectric` — scoped to `androidHostTest`, no production/`commonMain` surface change, XCFrameworks stay clean. Atoms/molecules/organisms otherwise remain previews-only.
- **Cross-platform haptics** (Android + iOS) over `multihaptic` 0.3.2 (BACKLOG P4-5). Compose-free contract in `shared-ui-api` (`HapticType`, `HapticFeedback`, `HapticEngine`, `DefaultHapticFeedback`, `NoOpHapticFeedback`); the `multihaptic` binding (`MultiHapticEngine`) + `LocalFrnkHaptics` live in `shared-ui-atoms`, installed by `FrnkTheme` via `rememberFrnkHaptics()` (no Context plumbing, no native cinterop). Interactive atoms (`FrnkButton`/`FrnkIconButton` → `Click`; `FrnkSwitch`/`FrnkSegmentedControl`/`FrnkBottomNavBar` → `Selection`) auto-fire, gated by the enabled flag the Settings "Haptic feedback" toggle drives through `rememberFrnkSettingsHandler`. Host one-liner: `LocalFrnkHaptics.current.perform(HapticType.Success)`. Unit-tested (`DefaultHapticFeedbackTest`); demoed in all three layers.

### Changed

- **Breaking:** the platform-adaptive bottom bar's default — and now **only** — engine is **`adaptive-nav-bar`** (`io.github.narendraanjana09:adaptive-nav-bar`): a Material3 `NavigationBar` on Android, a native glassy `UITabBar` (iOS 26+) / Material3 bar (older) on iOS, **with a built-in primary-action FAB**. The `engine` parameter is removed from `FrnkTabbedNavScaffold` / `FrnkAppShell` / `FrnkAppScaffold`, and `FrnkAdaptiveNavTab` drops its Calf-only `icon: ImageVector`. **⚠️ Android hosts must bundle the toolkit's nav drawables as raw app assets** — Compose-resource `DrawableResource`s don't package from a KMP library module under AGP 9.2.1 `com.android.kotlin.multiplatform.library` + CMP 1.11.1, so the bar crashes at first render without them (see `docs/HOST_INTEGRATION.md` §8.1). Material3 stays the sole, isolated dependency of `:ui-bottom-nav` (adaptive-nav-bar needs it too).
- **Breaking (restructure Stage 1):** host bootstrap is now an **explicit Koin module list**. `initializeFrnk(modules: List<Module>)` (+ the Android `initializeFrnk(context, modules)` overload) lives in the new **`:core-di`** (`dev.jdgarita.frnk.di`); the choice enums (`BackendChoice` / `ObservabilityChoice` / `MonetizationChoice`) and `frnkModules()` are retired — pass `frnkUiModules() + databaseModule + firebaseObservabilityModule + …` instead (see `docs/HOST_INTEGRATION.md` §4). `FrnkAppScaffold` moved to the new **`:ui-app`** (`dev.jdgarita.frnk.ui.app`, was `dev.jdgarita.frnk.shared`), which also exposes `frnkUiModules()`; `noopObservabilityModule` moved to `:shared:backend:api`. *(Supersedes the `frnkModules`/`ObservabilityChoice` entries below.)*
- **Breaking:** `frnkModules` and `initializeFrnk` gained an `observability` parameter (defaulted to `ObservabilityChoice.None`, so existing source compiles). `firebaseBackendModule` / `supabaseBackendModule` no longer bind `AnalyticsTracker` / `CrashReporter` — they're on the observability axis now.
- `bootstrapFrnkKit` (iOS entry point) gained an `observability` parameter (additive, default `ObservabilityChoice.None`) so iOS hosts can select Firebase observability and trigger the CrashKiOS hook.
- `FrnkTheme` gained a `haptics: HapticFeedback = rememberFrnkHaptics()` parameter (additive, default-provided) and now installs `LocalFrnkHaptics`. The default Settings catalog (`rememberDefaultSettingsState`) groups Notifications + the new "Haptic feedback" toggle under a titled **"Preferences"** section (Notifications was previously an untitled section).
- `FrnkScreenScaffold` gained an additive `containerColor: Color = Theme[colors][colorBackground]` parameter, painted behind the whole screen (overridable to `colorSurface` / `Color.Transparent`) so every screen on the standard template follows the active light/dark palette.
- The default Settings footer is now the minimalist **"Built by JD in 🇨🇷"** (`stringSettingsFooter`). The footer's trailing coffee icon was dropped — `SettingsFooterState` no longer has a `showCoffeeIcon` field (it renders just the text + version).

### Fixed

- Dark mode no longer leaves surfaces light. `FrnkScreenScaffold` now paints a themed background behind its content, and the adaptive bottom bar themes the Android Material3 `NavigationBar` container (`containerColor = colorSurface`) instead of falling back to the unthemed Material baseline — both previously ignored the dark palette, leaving screen content and the bottom nav bar light in dark mode.

### Removed

- **Breaking:** **Calf** (`com.mohamedrejeb.calf:calf-ui`) and the runtime engine A/B are removed entirely. Deleted: the `FrnkAdaptiveNavEngine` enum, the Calf bar `FrnkAdaptiveBottomNavBar`, the Calf-only index scaffold `FrnkAdaptiveBottomNavScaffold`, and `rememberFrnkBottomNavState`. Use `FrnkTabbedNavScaffold` (the adaptive bar) for tabbed apps, or the Material-free `FrnkBottomNavBar` pill in `:ui-components` to avoid Material3 entirely.
- **Breaking (restructure Stage 1):** the aggregators **`:shared`, `:androidApp`, `:iosApp`** — and with them the prebuilt **`FrnkKit.xcframework`** and `bootstrapFrnkKit`. Android hosts depend on the individual `dev.jdgarita.frnk:<module>` coordinates; iOS hosts build their own umbrella XCFramework exporting the modules they use (the demo's `DemoKit` is the worked example; `docs/HOST_INTEGRATION.md` §6). `frnk.kmp.library` no longer declares per-module iOS frameworks (bare targets only).
- **Breaking (restructure Stage 2):** **`AuthService` and the Supabase backend** — `:shared:backend:supabase` is deleted (`BackendChoice.Firebase` was the only remaining value before the enum itself was retired at Stage 1); `Auth.kt`/`FakeAuthService` and `FirebaseAuthService` are gone. Remote data is slated to become Firebase Remote Config (restructure Stage 11).
- **Breaking:** the collapse-on-scroll bars feature — `CollapsibleBarsState`, `rememberCollapsibleBarsState()`, and `Modifier.collapsibleBarOffset(...)` are deleted, and the `collapsibleBars` parameter is removed from `FrnkScreenScaffold`, `FrnkMviScreen`, and `BottomNavScaffoldContent`. The top app bar and the floating bottom nav bar now stay fixed on the viewport while content scrolls underneath them.

- `NoopAnalyticsTracker` / `NoopCrashReporter` removed from `:shared:backend:supabase` and **relocated** to `:shared:backend:api` (they're backend-independent no-op defaults).

## [0.1.0] - 2026-05-15

Initial tagged release of the capability-based KMP toolkit.

### Added

- Capability-based module layout with `api` / `impl` split (`:shared:backend:api` + `:shared:backend:firebase` / `:shared:backend:supabase`; `shared-database-api` + `shared-database-impl`; `shared-monetization-api` + `shared-monetization-revenuecat`).
- `:shared` aggregator module exposing `frnkModules(BackendChoice)` and `initializeFrnk()` for one-shot Koin bootstrap.
- `shared-ui-api` MVI engine (`MviContract` with `UiState`/`UiIntent`/`UiEffect`, `MviViewModel`) and `shared-ui-atoms` headless Compose components built on `compose-unstyled`.
- `AppResult<D, E : AppError>` sealed result type for non-throwing capability APIs.
- `androidApp` (KMP-Android library) and `iosApp` (`FrnkKit` XCFramework) entry points for downstream consumers.
- `:shared-demo` KMP module + `DemoKit.xcframework` powering `androidDemoApp` / `iosDemoApp`. Internal-only — not part of the consumer surface.
- `Frnk.VERSION` constant in `shared-utils` for runtime introspection.

[Unreleased]: https://github.com/jdgarita/frnk/compare/v0.14.1...HEAD
[0.14.1]: https://github.com/jdgarita/frnk/releases/tag/v0.14.1
[0.14.0]: https://github.com/jdgarita/frnk/releases/tag/v0.14.0
[0.13.1]: https://github.com/jdgarita/frnk/releases/tag/v0.13.1
[0.13.0]: https://github.com/jdgarita/frnk/releases/tag/v0.13.0
[0.12.2]: https://github.com/jdgarita/frnk/releases/tag/v0.12.2
[0.12.1]: https://github.com/jdgarita/frnk/releases/tag/v0.12.1
[0.12.0]: https://github.com/jdgarita/frnk/releases/tag/v0.12.0
[0.11.0]: https://github.com/jdgarita/frnk/releases/tag/v0.11.0
[0.10.1]: https://github.com/jdgarita/frnk/releases/tag/v0.10.1
[0.10.0]: https://github.com/jdgarita/frnk/releases/tag/v0.10.0
[0.9.2]: https://github.com/jdgarita/frnk/releases/tag/v0.9.2
[0.9.1]: https://github.com/jdgarita/frnk/releases/tag/v0.9.1
[0.9.0]: https://github.com/jdgarita/frnk/releases/tag/v0.9.0
[0.8.0]: https://github.com/jdgarita/frnk/releases/tag/v0.8.0
[0.7.1]: https://github.com/jdgarita/frnk/releases/tag/v0.7.1
[0.7.0]: https://github.com/jdgarita/frnk/releases/tag/v0.7.0
[0.6.0]: https://github.com/jdgarita/frnk/releases/tag/v0.6.0
[0.5.0]: https://github.com/jdgarita/frnk/releases/tag/v0.5.0
[0.4.3]: https://github.com/jdgarita/frnk/releases/tag/v0.4.3
[0.4.2]: https://github.com/jdgarita/frnk/releases/tag/v0.4.2
[0.4.1]: https://github.com/jdgarita/frnk/releases/tag/v0.4.1
[0.4.0]: https://github.com/jdgarita/frnk/releases/tag/v0.4.0
[0.3.1]: https://github.com/jdgarita/frnk/releases/tag/v0.3.1
[0.3.0]: https://github.com/jdgarita/frnk/releases/tag/v0.3.0
[0.2.0-alpha1]: https://github.com/jdgarita/frnk/releases/tag/v0.2.0-alpha1
[0.1.0]: https://github.com/jdgarita/frnk/releases/tag/v0.1.0
