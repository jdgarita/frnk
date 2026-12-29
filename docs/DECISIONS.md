# Decisions

Why frnk is the way it is: decisions still in force, workarounds, and open work. How things work
belongs in [ARCHITECTURE.md](ARCHITECTURE.md), [CONVENTIONS.md](CONVENTIONS.md),
[HOST_INTEGRATION.md](HOST_INTEGRATION.md) or a module's `CLAUDE.md`; release history belongs in
[CHANGELOG.md](../CHANGELOG.md).

To add an entry: put it under the matching topic as one short bullet with what was decided, why, the
main rejected alternative or gotcha, and the date. When a decision is replaced, rewrite or delete the
old entry instead of stacking a new one on top.

## Foundations

- **Kotlin Multiplatform + Compose Multiplatform.** Logic and UI are both shared. The toolkit exists
  to solve cross-cutting concerns once, and this stack still allows platform-specific code where it is
  needed. (2026-06-12)
- **`compose-unstyled` instead of Material3.** Material brings its own look and theme contract that a
  custom design system has to fight. `compose-unstyled` is headless, so frnk's tokens are the contract.
  The one exception is `:ui-bottom-nav` (see UI and navigation). (2026-06-12)
- **Koin, not compile-time DI.** It works on every target without annotation processing, and runtime
  module composition is what the explicit-module-list bootstrap needs. (2026-06-12)
- **Composite build, not published artifacts.** Hosts consume source through a Git submodule, so a
  toolkit edit is visible without a publish cycle. The Maven coordinates stay stable, so publishing
  later would not break hosts. (2026-06-12)
- **The toolkit owns no app schema, routes or screens.** The old `NoteStore` was demo scaffolding and
  moved to `demo/shared`. Keep app-specific code there or in the host. (2026-06-11)

## Modules and bootstrap

- **api/impl split.** A domain backed by an SDK has an SDK-free `*-api` and an `*-impl` that exposes a
  Koin module. Gains: parallel compilation, an impl change does not recompile api consumers, providers
  swap in the module list, and tests use fakes instead of real SDKs. (2026-06-12)
- **No aggregator module.** Hosts depend on the modules they use and pass an explicit module list to
  `initializeFrnk(...)`. What is not passed never enters the graph. The old `:shared` aggregator with
  capability enums was removed. (2026-06-11)
- **`:core-di` knows no capability.** It sits at the bottom of the graph, depends only on Koin, and runs
  whatever `validator` it is handed. `frnkModules { }` and `validateFrnkBootstrap` live in `:ui-app`
  because they must name capability types. (2026-06-25)
- **Builder and validator solve different problems.** Koin cannot inspect a module list before it
  starts, so duplicates are prevented by the single slots of `frnkModules { }`, and missing modules are
  found after start by the validator. Neither replaces the other. The validator does not check
  `KeyValueStore` or `DatabaseFactory`, but `monetizationModule` does need a `KeyValueStore`, so install
  `prefsModule` with it. (2026-06-25)
- **`frnkModules { }` names no `*-impl` module except observability.** RevenueCat and Room are assigned
  by the host, so a host that does not want them does not link them. (2026-06-25, 2026-09-22)
- **The observability pair is installed last.** With `allowOverride(true)` a later definition wins, so
  a stray tracker in the host's modules cannot silently replace production telemetry. (2026-09-22)
- **`DatabaseContext` lives in `:core-di`'s `androidMain`.** Both data impls need the Android `Context`
  and must not depend on each other. (2026-06-11)
- **`:data-db-api` exposes `koin-core`.** `databaseSingle` is an inline extension on Koin's `Module`, so
  the type is part of its public signature. The "no SDK in `*-api`" rule targets vendor SDKs, not the
  DI framework. (2026-06-25)
- **Dead optionality is removed.** The remote-config contract was deleted because the toolkit had no
  backend for it: a contract, a no-op and a slot that nobody uses only add maintenance. A host that
  needs remote config owns it. Apply the same test to new capabilities. (2026-09-22)

## UI and navigation

### Bottom navigation

- **Material3 only in `:ui-bottom-nav`.** The Android bar is Material3 Expressive's
  `HorizontalFloatingToolbar`; the iOS bar needs Material3 only for its fallback before iOS 26. The
  cost reaches every consumer of `:ui-app` and was accepted for a native-feeling bar.
  (2026-06-02, engine 2026-06-12)
- **`compose-material3-expressive` is pinned to 1.10.0-alpha05.** `HorizontalFloatingToolbar` first
  appears there; the version Compose Multiplatform resolved at the time had only its tokens. Drop the
  pin when the bundled version catches up. (2026-06-12)
- **The iOS bar is vendored** in `ui.bottomnav.vendor`, adapted from narendraanjana09's
  adaptive-nav-bar. The published library had no hook to update the `UITabBar` in place, so a theme
  change recreated it. The upstream repo had no license file, so keep the attribution headers.
  (2026-06-12)
- **Items carry two icons.** Android draws an `ImageVector`; the native iOS bar only renders an
  SF Symbol name. The API has no `DrawableResource` on purpose (see Known issues). (2026-06-12)
- **Fixed three tabs, `Home · <custom> · Settings`.** The host supplies only the middle tab through
  `FrnkCustomTab`. A floating action button made the native iOS bar snap with no animation, and an
  extra action item changed the number of items between screens. (2026-06-15)
- **Tab selection and per-tab back stacks live in `FrnkNestedNavViewModel`.** One live stack is
  rendered and the others are saved as snapshots. They survive configuration changes, not process
  death. (2026-06-24)
- **Material hides two things from screen readers in an icon-only bar.** `HorizontalFloatingToolbar` wraps
  its content in a semantics node of its own, so the Android bar puts `selectableGroup()` on a `Row` inside
  the toolbar, where the tabs are its direct children. `NavigationBarItem` clears the selected icon's
  semantics when `label` is not null, even if the label draws nothing, so the iOS fallback names the item
  and not the icon. (2026-12-11)
- **The native iOS bar turns on `isNativeAccessibilityEnabled`.** Compose hides a `UIKitView` from VoiceOver
  by default, so the tabs were unreachable, not only unnamed. Compose advises against the flag for simple
  views, but a `UITabBar` already gives each tab a name, a role and its state, and a Compose copy could drift
  from it. The cost: Compose removes what the view covers from the accessibility tree. A row whose text is
  completely covered loses its name, even if part of the row shows. This was seen in the accessibility tree on
  the simulator, without VoiceOver. From reading the Compose source, VoiceOver can still focus such a row in a
  scrolling list. When the whole row is inside the safe area, it does not scroll the row clear as it does for
  one below the screen. Content that does not scroll is, from the same source, not focusable at all while it
  is completely covered. The flag stays on because the alternative is worse: without it no tab can be reached
  on any screen, while a covered row gets its name back after a scroll. (2026-12-11)
- **The native iOS bar's view is only as tall as the bar.** It was 108 pt: the 68 pt bar and two transparent
  20 pt margins. With `isNativeAccessibilityEnabled` on, the margins would hide content too. They are now
  Compose padding, which hides nothing, so the bar covers 68 pt. The padding still swallows touches, so a tap
  that just misses the bar does not open the row behind it. `reservedHeight` is at least 88 dp there, the top
  of the bar, because 80 dp plus the system inset is too little on a device without a home indicator.
  (2026-12-11)

### Back, routes and app root

- **`FrnkNavDisplay` owns system back.** A `FrnkScreen` inside it installs no back handler of its own
  (`LocalFrnkBackHandledByHost`). When both did, back on a tab root closed the app instead of returning
  to Home. Pass `handleBackPressed = true` only to intercept back on purpose. (2026-06-24)
- **`FrnkTabRoute` and `FrnkRootRoute` name their level.** Full-screen flows such as onboarding and the
  paywall belong to the root, above the bottom bar. `rememberFrnkSettingsHandler` therefore needs the
  root back stack. (2026-06-25)
- **`frnkTabbedRootModule` for the common app shape, raw `FrnkApp` for full control.** A slot-based
  helper was preferred to a second app-root composable. (2026-06-24)
- **Onboarding is marked as seen when it is shown, not when it is completed.** Killing the app halfway
  does not show it again. `OnboardingGate` stores the flag. (2026-06-15)
- **Hosts brand the app through `FrnkApp`.** `themeConfig` changes token values and `components` replaces how
  buttons and text are drawn. Both are app-wide; there is no per-screen override. (2026-06-25, 2026-12-28)
- **`appTheme` exists because the host cannot wrap everything itself.** With `frnkTabbedRootModule` the tab
  scaffold sits outside the host's slots, so a renderer there could not read the host's `CompositionLocal`s. It
  is not a second theme: compose-unstyled has one `LocalTheme`, and each theme replaces it whole. (2026-12-28)
- **Sheet ViewModels live in lifecycle's retained store.** `FrnkPresentationViewModelStore` uses
  `rememberViewModelStoreProvider` and `rememberViewModelStoreOwner` (lifecycle 2.11), so they survive a
  configuration change. The store is keyed by a saved random id, not by the library's default position hash:
  Compose folds only the `hashCode` of a `key` into that hash, so `key(0, 31)` and `key(1, 0)` shared a
  store. (2026-12-11)

### Components and theme

- **View state holds token references, not resolved text or images.** `FrnkStringSource` and
  `FrnkIconSource` are resolved by the leaf composable, so ViewModels write state without composition
  and the text follows locale and theme changes. Use `FrnkStringSource.Composite` for titles only: it
  allocates on every recomposition, so it does not belong in lists. (2026-06-17)
- **Three shapes of component `*State`.** Stateful with a `Skeleton`, variant with shared fields, and
  single-state. The differences between components are deliberate, so do not "align" them. The catalogue
  is in HOST_INTEGRATION.md section 9. (2026-06-25)
- **Contracts hold meaning, renderers hold looks.** `FrnkTextState.Content` and `FrnkButtonState.Content` say a
  role, a tone or an emphasis, so any app can draw them in its own style. `FrnkButton` keeps the haptic, the
  disabled guard and the touch target, so a replaced renderer cannot lose them. Color parameters and slots were
  rejected: they put the look back in the state. (2026-12-28)
- **Hosts replace components through a registry in `:ui-components`, not in `FrnkTheme`.** The registry names
  component states, and `:ui-theme` is below `:ui-components`. `FrnkApp` installs both. (2026-12-28)
- **A renderer is a `fun interface`, not a function type.** It gives the contract a name, KDoc and named
  parameters, and a host can declare it as an `object`, which keeps one identity and causes no recomposition.
  The cost: `Render` cannot have default arguments, so a new input goes into the state. (2026-12-28)
- **`FrnkTheme` computes the role tokens.** compose-unstyled has no aliases: a token lookup is a plain map
  read. So the theme gives each role its own override, or else the value of its raw token. (2026-12-28)
- **Button tones include `Warning` and `Success`.** `FrnkDialog` needs them for its primary action, and without
  them it would need a color parameter. (2026-12-28)
- **A disabled button fades as one layer.** Fading the fill and the label separately also blended the label with
  the faded fill: on `colorBackground`, an Accent High button had about 1.2:1 in dark and 1.3:1 in light. One
  layer gives 2.2:1 and 1.9:1, and also fades a label whose replaced renderer ignores the content color. The
  owner accepted the one loss: a light Warning button goes from 2.4:1 to 1.7:1, because its label is dark.
  (2026-12-29)
- **`FrnkTextState` and `FrnkButtonState` stay in `ui.atoms`,** although the rest of the contract is in
  `ui.contract`. A typealias cannot reach nested classes, so moving them would break every
  `FrnkButtonState.Content` in a host. (2026-12-28)
- **Strings are selected by language inside the theme.** `FrnkLanguage` picks the catalog, Spanish
  overlays English so a missing translation falls back per token, and host overrides win. Never render
  `AppError.message`: it is a diagnostic. (2026-08-26)
- **`FrnkDialog` is presented through compose-unstyled's `Modal`.** It keeps the screen below away from
  screen readers and keyboard focus. The scrim is a sibling below the card, because a wrapper that
  consumes every pointer event also cancels taps on the card. (2026-09-30)
- **A `FrnkModalSheet` with a set height fills it and recomputes its own detent.** compose-unstyled's `Sheet` box
  gets the full height of the detent but does not pass that minimum to its content, so short content floated
  above the bottom edge. `fillMaxHeight` on the surface fixes that, only with a `heightFraction` or a `topInset`:
  without them the detent follows the content. The library recomputes its anchors only when the content measures
  a new height, which content that fills the detent normally does not, so the sheet calls `invalidateDetents()` when
  `topInset` changes. It runs at once while the sheet is hidden, rising or at rest. Once the sheet has risen, one that
  is away from its detent waits until it is back at rest or has left: a pull on the content goes through nested
  scroll, which does not hold the drag lock, so the library would snap the sheet to the nearest detent under the
  finger. That loses the user's swipe, or hides the sheet and ignores what `canDismiss` answers. A sheet caught by its
  handle during its rise does not wait, because its settled detent is still Hidden. That is safe: the handle drag
  holds the lock. (2026-12-29)
- **The scaffolds reserve the close button's space.** `FrnkFullScreenScaffold` gives its content one
  merged padding (insets, close-button band, caller padding). Apply it inside the scroll, so content
  scrolls under the pinned button without starting behind it. (2026-06-15)
- **The persisted haptics switch is the ambient flag itself.** `HapticsPreference` backs
  `PersistentHapticFeedback`, so no effect has to keep two copies in sync. The storage key is required
  and owned by the host. `FrnkApp` reads it from the global Koin, because Compose's `getKoin()` can
  return a stale graph after Koin restarts in one process, as in Robolectric suites. (2026-09-30)
- **`FrnkSwipeable` never places its accessibility actions by itself.** Screen readers read custom actions only
  from the element they focus, so that element must merge its descendants. A merging node is never merged into
  its parent, so adding one around or inside host content takes the name from the host's own control or adds a
  stop. Compose has no public way to see whether content has such a control, so the host marks the element with
  `Modifier.frnkSwipeActionTarget()`, and unmarked content is left alone. `FrnkListRow(swipe = …)` knows its
  own control: the row's button, or without `onClick` the outer element, where the caller's `modifier` may hold
  a `combinedClickable`. (2026-12-11)
- **An open swipe panel covers the content with its "Close" control.** Compose on Android leaves out every node
  that a later control covers, so TalkBack does not reach the content until the panel closes. The outer element
  of a `FrnkListRow` without `onClick` is not covered and stays reachable, but its text is. The row therefore
  gets its title and subtitle as a content description while the panel is open, and not during a drag, when its
  text is still there and would be read twice. A row with `onClick` gets the same description. Android never
  reaches it. From reading the Compose source, iOS may, but this was not checked on a device. (2026-12-11)
- **One swipe action is offered per name.** Android finds a custom action by its label and runs the first
  match, so a second action with the same name would run the wrong one. (2026-12-11)
- **The search field's name is a child of the field once it has text.** A `contentDescription` on the field
  itself is read instead of the typed text on Android. (2026-12-11)

## MVI

- **`:core-mvi` and `:core-nav` contain no composables** and do not apply the Compose compiler plugin.
  The Compose runtime artifact still arrives transitively, through the lifecycle and Navigation3
  libraries. Bindings live in `:ui-scaffolds`. (2026-06-12)
- **Model first.** A ViewModel changes a data-only `ModelState` and the `UiState` is derived by a pure
  mapper. The mapper also runs once on the empty initial model, so it must accept empty data. Checks on
  input, such as "at least one onboarding page", belong in `Arguments`. (2026-06-18)
- **Runtime input arrives through `Arguments` at attach time, not the constructor.** Loads and "viewed"
  events then start when the screen is shown. `attach` runs once per ViewModel, so a retained ViewModel
  keeps its state. (2026-06-18)
- **`FrnkScreen` is the only effect collector.** The effect channel has a single consumer and buffers,
  so a ViewModel whose effects nobody collects fails silently. A separate `EffectCollector` was rejected
  as a second way to do the same thing. (2026-06-25)
- **A persistent ViewModel takes new configuration through a `ConfigChanged` intent.** Re-keying the
  ViewModel when `isPro` changed threw away its state. When you add a field the user can change to the
  Settings state, preserve it in `mergedWith`, or every `ConfigChanged` resets it. Nothing in the toolkit
  sends this intent today; a host sends it from a `LaunchedEffect(config)`. (2026-06-16)
- **ViewModels depend on use cases, not on `EntitlementManager`.** `ObserveProStatusUseCase` and
  `PaywallPurchaseUseCase` keep the billing manager out of the presentation layer. (2026-06-18)

## Persistence

- **Room KMP is the only relational path.** It replaced SQLDelight because Faint, the app new hosts are
  modelled on, already used Room, so the toolkit's old path was one no host exercised. (2026-09-18)
- **`roomDatabaseBuilder` is a reified `expect`/`actual`.** Room's own builder is inline and reified on
  every platform, and Android also needs a `Context`, so a Koin-bound interface could not reach it.
  (2026-09-18)
- **The host applies the Room and KSP plugins** in the module that owns its entities. The toolkit cannot
  do it for them. (2026-09-18)
- **Defaults: bundled SQLite driver and `Dispatchers.Default`.** One SQLite build on every platform, and
  `Dispatchers.IO` is not available in `commonMain`. A host can override both through `configure`.
  (2026-09-18)
- **File locations match Faint's.** Android uses `getDatabasePath(name)`; iOS uses Application Support
  directly, with no `databases/` subfolder. Changing this would orphan existing user data. One helper
  resolves the path for open, exists and delete, because a past mismatch made the wipe a silent no-op on
  iOS. (2026-06-26, 2026-09-18)
- **`SchemaUpgrade.WipeOnVersionBump` is opt-in.** It is a pre-launch substitute for migrations. It
  needs a `KeyValueStore`, and it records the new version only after the database was built. (2026-06-26)

## Observability and identity

- **PostHog and Sentry on every host, with no no-op.** Every app uses the same two vendors, so
  optionality only added code. Hosts read the toolkit's `AnalyticsTracker` and `CrashReporter` from Koin
  and never write their own. This is why `:ui-app` depends on both providers. (2026-09-22)
- **A blank key throws when the config is created.** A silent no-op would hide a misconfigured release.
  (2026-09-22)
- **One PostHog project for all apps, one Sentry project per app.** The PostHog key is compiled into
  `:analytics-posthog` from `POSTHOG_API_KEY` at build time and is never committed, because the repo is
  public. Each host supplies only its Sentry DSN. (2026-09-22)
- **One standard for per-app keys**, copied from Faint: `local.properties` to `BuildConfig` on Android,
  `Secrets.xcconfig` to `Info.plist` to `NSBundle` on iOS. No key constants in code. In an xcconfig file
  `//` starts a comment, so write URLs as `https:/$()/...`. (2026-09-22)
- **PostHog's deep-link capture is off.** It recorded full URLs, including one-time secrets such as a
  web-purchase redemption token. (2026-09-25)
- **PostHog surveys and feature-flag preloading are off.** Both default to on in the SDK. A survey is UI
  that PostHog shows over a host's screens, and frnk offers none. frnk reads no feature flags, so loading
  them at launch is a wasted request. Both SDKs still attach cached flag values to every event, and now
  refresh them only when `identify` changes the user, on a reset, on a manual reload or when a host calls the
  SDK's own group and flag-property functions, so the values can be old. When the PostHog project has no
  flags, the `/config` response clears the cache and events carry none. frnk's shared project has no flags,
  confirmed 2026-12-11. Before using flags there, turn loading back on in frnk. (2026-12-11)
- **frnk does not filter PostHog's `$push_notification_opened`.** posthog-ios captures it by default since
  3.69.0 when a user opens a remote push, as Android already did, and posthog-kmp 1.3.1 passes its push
  options to Android only. A `beforeSend` filter on iOS was rejected: no app uses remote push, it was only
  partial protection, and host tests cannot run it. It matters only to a host with remote push. (2026-12-11)
- **frnk cannot turn off posthog-ios's push token registration.** posthog-kmp 1.3.1 does not pass that option
  to iOS either. Unless the user is opted out, the SDK swizzles the app delegate's two remote-notification
  registration callbacks and the notification-center delegate, which can matter to a host with another push
  SDK. It normally sends a token only if the host registers for remote notifications, but `optIn()` from an
  opted-out state makes the SDK register by itself. If PostHog's remote config has a list of push apps, only
  the apps on it send a token; an empty list blocks all. (2026-12-11)
- **No Firebase.** No app uses it: PostHog, Sentry and RevenueCat cover analytics, crashes and identity.
  (2026-09-22)
- **`IdentitySource` is the one contract for every identity consumer.** It lives in `:identity-api`,
  which costs one api-to-api edge (`:analytics-api` to `:identity-api`). Duplicating the interface was
  the rejected alternative. (2026-08-11)
- **Only billing decides whether an identity sync succeeded.** `DefaultSyncAuthUseCase` ignores the
  analytics and crash results on purpose, so a telemetry problem never blocks an app. A test pins this.
  (2026-08-11)

## Monetization

- **Monetization is part of the standard graph.** The Home and Settings scaffolds require
  `ObserveProStatusUseCase`, and `validateFrnkBootstrap` reports a missing stack. Do not add nullable or
  no-op fallbacks to them. The host chooses the provider. The one narrow opt-out is in
  [HOST_INTEGRATION.md](HOST_INTEGRATION.md#4-bootstrap-koin-with-an-explicit-module-list). (2026-06-25)
- **`Feature` is an open interface and `FrnkFeature` an enum that implements it.** A public constructor
  let a typo compile and return `false`; hosts copy the enum pattern. `FeatureGate` compares by `id`.
  (2026-06-25)
- **`PaywallEffect.Purchased` is the host's conversion hook.** It fires only when a purchase activated
  the entitlement, never for a pending purchase or a restore. The toolkit's own `purchase_*` events stay
  id-only, and the host decides how to value a trial. (2026-09-09)
- **A hard paywall closes only when the customer becomes Pro.** The ViewModel ignores `Close`, and the
  screen swallows system back. Both layers are needed, because some hosts drive the ViewModel from their
  own screen. A pending purchase keeps it open. (2026-09-30)
- **Trials are read differently per platform.** purchases-kmp reports no introductory discount on
  Android, so the trial comes from the free phase of the default option. On iOS it is shown only when
  RevenueCat says the customer is `ELIGIBLE`; an unknown status shows the regular price. (2026-09-30)
- **`proDetails` is a separate flow next to `isPro`.** Existing providers and fakes kept compiling.
  Providers publish details before turning `isPro` on, and after turning it off. (2026-11-17)
- **A failed entitlement verification is reported, not acted on.** `:monetization-impl` sends one handled
  error through `CrashReporter`, and `isPro` does not change. A failure alone does not prove that the
  customer tampered with anything. Both native SDKs compare the signing key's expiry with the device
  clock, so an honest customer whose clock is far enough ahead can fail. RevenueCat's docs describe
  `VerificationResult.FAILED` as "possibly due to a MiTM attack". Their entry for the related error code
  `SIGNATURE_VERIFICATION_FAILED` says it indicates a tampered request, and also says to check that a proxy
  is not modifying the API's responses. Blocking could lock out someone who paid, and would be a separate
  decision. (2026-12-11)
- **God mode reports no trial, expiry or renewal**, so a forced-Pro session never schedules a reminder.
  (2026-11-17)
- **RevenueCat Test Store products have no trial phase.** A device test there always shows
  `isTrial = false`; the fake provider and `ProEntitlementDetailsMappingTest` cover the other case.
  (2026-11-17)
- **Local notifications use WorkManager, not AlarmManager.** No exact-alarm permission, and schedules
  survive a reboot. The Android permission prompt runs in a translucent activity, so
  `requestPermission()` is a plain suspend call. Android cannot tell "never asked" from "denied", so a
  stored flag does. (2026-11-17)

## In-app review

- **Success means "handed to the store".** Neither store reports whether the prompt was shown or a review was
  left, so `AppReviewRequester` does not pretend to know. Hosts continue the same way on success and failure.
  (2026-12-28)
- **The prompt is driven by state, and concurrent requests join the one in flight.** `FrnkAppReviewPrompt` is
  composed from ViewModel state like `FrnkDialog`. A rotation composes it again while the first request may
  still be running. The request runs in a scope the module owns, so the new caller joins it and the store is
  not asked twice. (2026-12-28)
- **An Activity tracker, created at Koin start, finds the Activity that Play needs.** `LocalActivity` was
  rejected because a ViewModel could not use it. A translucent activity, as local notifications use for the
  permission prompt, was rejected too: Play can show its sheet on the Activity already on screen. The cost is
  that Koin must start before the first Activity resumes. The tracker belongs to the process, not to the Koin
  graph: there is one per `Application`, never unregistered. A graph that restarts while an Activity is already
  resumed would otherwise not see it. (2026-12-28)
- **On Android a request ends when Play's task ends or when an app Activity resumes.** Play can drop its
  callback, and the task then never ends. A timeout on this step was rejected because a user may take minutes
  to write a review. A rotation under the sheet resumes and pauses the Activity below it in one main thread message, so
  the wait runs on `Dispatchers.Main`, which queues and looks only after that message. `Main.immediate` would
  end the wait too early. Accepted limit: a second app Activity that resumes while the sheet is open, or a
  rotation in the instant between the launch and the sheet appearing, also ends the wait and can lead to a
  second store request. (2026-12-28)
- **Play has 10 seconds to answer the request that comes before the sheet.** If Play never answered, the
  request would never end, and every later caller would join it. The limit covers only this step, because
  nothing is on screen yet and no user action is needed. After it, the result is `Unknown` and the next call
  asks Play again. (2026-12-28)
- **On an iPad with two active windows of the app, the prompt may appear in either one.** Accepted limit: each
  scene has its own key window, so the key window does not tell which scene the user is in. (2026-12-28)
- **iOS calls `SKStoreReviewController`, deprecated since iOS 18.** Its replacement,
  `AppStore.requestReview(in:)`, is Swift-only, so Kotlin cannot call it. A host that wants it can bind its own
  `AppReviewRequester`, written in Swift, and export `app-review-api` from its framework
  ([HOST_INTEGRATION.md](HOST_INTEGRATION.md) §6). (2026-12-28)
- **`appReviewModule` is optional, with no `frnkModules { }` slot and no no-op.** An app that never asks for a
  review does not link Play's library. A no-op would hide a forgotten module, while a missing binding fails
  with Koin's error. (2026-12-28)
- **"Rate the App" opens the store listing, and the host passes both ids.** The store may ignore a request for
  the prompt, so a button that used it could look broken. The toolkit does not know the App Store id, and a
  debug build's own package name may not be the published one. (2026-12-28)

## Build and tooling

- **Convention plugins live in `build-logic`, not `buildSrc`.** `buildSrc` puts its classpath on every
  project and clashes with `alias(...) apply false`. (2026-06-12)
- **The version catalog is the single source for the group id and SDK levels.** It is the only place
  that both `build-logic` and the module scripts can read. Composite-build hosts read it too, so a
  `compileSdk` bump reaches them. (2026-06-12)
- **`compileSdk` is 37 because of `compose-unstyled`.** Version 2.9.2 and later require it in their AAR
  metadata. `compileAndroidMain` does not run `checkAarMetadata`, so run the test gate after any
  dependency bump. Before you take a new version, read its floor from the published AAR. (2026-08-31)

  ```bash
  V=<version>
  curl -fsSo /tmp/p.aar "https://repo.maven.apache.org/maven2/com/composables/composeunstyled-primitives-android/$V/composeunstyled-primitives-android-$V.aar"
  unzip -p /tmp/p.aar META-INF/com/android/build/gradle/aar-metadata.properties | grep minCompileSdk=
  ```

- **multihaptic is held at 0.3.2.** Version 0.4.0 requires compileSdk 37.2, which would break every host
  on 37. (2026-11-10)
- **navigation3 has two version refs.** The JetBrains `navigation3-ui` and the AndroidX
  `navigation3-runtime` are released separately. A shared ref broke resolution. (2026-08-31)
- **`frnk.android.sentry` keeps Sentry's `autoInstallation` off.** Otherwise the plugin adds a newer
  sentry-android than the KMP SDK expects. The mapping upload runs only with `SENTRY_AUTH_TOKEN` set.
  (2026-09-21)
- **Preview helpers need a different package per module.** `commonDebug` feeds iOS, and two klibs with
  the same signature fail the framework link ("IrSimpleFunctionSymbolImpl is already bound"). That is
  why `PreviewSurface` exists twice. (2026-06-11)
- **CI builds with a placeholder PostHog key, not a secret.** The build only needs a value that starts with
  `phc_`, and CI ships nothing. A secret would not reach pull requests from forks. (2026-12-11)
- **CI does not cover iOS.** The framework build and the Kotlin/Native tests need macOS and Xcode, so they
  stay local. (2026-12-11)

## iOS linking

- **Hosts build one static umbrella framework.** Kotlin/Native `export` is not transitive, so every
  module Swift needs is listed, and is also a direct `api` dependency. (2026-06-11)
- **`-undefined dynamic_lookup` defers Sentry and PostHog.** The app links both through SwiftPM, and the
  framework links without them. `:analytics-posthog`, `:crash-sentry` and `:ui-app` skip standalone iOS
  simulator tests for the same reason. See
  [the test policy](plans/2026-07-28-native-backed-ios-test-policy.md). (2026-06-12, 2026-09-22)
- **Never link `purchases-ios` in the app.** purchases-kmp 4.x already bundles it, and two copies crash
  at launch in `Purchases.init` (purchases-kmp #882). Configure RevenueCat from Kotlin. (2026-11-17)
- **`:monetization-impl` skips standalone iOS simulator tests because of Swift libraries,** not because an
  app must supply an SDK. The bundled purchases-ios needs Swift compatibility libraries
  (`swiftCompatibility56` and others) that a Kotlin/Native test executable does not find, so its link fails
  with undefined symbols. (2026-12-11)
- **sentry-cocoa must match the sentry-kmp in the catalog.** Version 0.30.0 is built against 9.35.0,
  so hosts link 9.35.x. An 8.x version fails the app link with undefined `Sentry*` symbols. (2026-12-11)
- **posthog-ios is "Up to Next Major" from 4.2.0.** posthog-kmp 1.3.1 is built against exactly 4.2.0, and
  its own SwiftPM import pins that version. frnk allows later 4.x versions, so if one breaks the link or
  the app, pin 4.2.0. (2026-12-11)
- **`kotlin.disableSwiftPMImport=true`, in frnk and in hosts.** posthog-kmp declares Swift packages, so
  Kotlin 2.4 tries to link them itself, and that fails on Xcode 27. (2026-09-25)
- **The demo's Xcode script hides Xcode's variables from Gradle** (`env -u ...`). With them, the Kotlin
  plugin switches to its own embed-and-sign integration. Suppressing only its check was rejected,
  because the generator still ran. (2026-09-22)
- **An aggregate target builds the XCFramework, and its script declares the XCFramework as output.** Xcode
  runs `ProcessXCFramework` before every phase of the target that links the framework, so a script in the app
  target linked the previous framework on the first build after a Kotlin change. Both parts are needed. The
  output declared in the app target is a dependency cycle, and the aggregate target without the output still
  links the old framework. A scheme pre-action was rejected because its failure does not stop the build.
  (2026-12-11)
- **The app's XCFramework path uses `$(CONFIGURATION:lower)`.** It was fixed to `debug`, so Release builds
  linked the debug framework. `FRAMEWORK_SEARCH_PATHS` did not help, because the copy made by
  `ProcessXCFramework` comes first in the search order. (2026-12-11)

## Known issues and workarounds

- **Drawables in a KMP library module may not reach the Android APK.** Seen with AGP 9.2.1 and Compose
  Multiplatform 1.11.1: a `MissingResourceException` at runtime while iOS worked. frnk avoids it by
  using `ImageVector` on Android. Unconfirmed on the current AGP. (2026-06-12)
- **`HorizontalFloatingToolbar` has no shadow by default without a floating action button.** The Android
  bar pins `expandedShadowElevation` to the value of the overload with a button. (2026-06-12)
- **Swift does not see a changed `DemoKit` API** ("cannot find ... in scope" while the header is right).
  Xcode kept a stale module cache. Clean the build folder or use a new DerivedData path. (2026-09-22)
- **A sheet dismissed while an Android configuration change is under way keeps its ViewModels until the
  enclosing owner (normally the Activity) is cleared.** Their `viewModelScope` work keeps running until then.
  The content is never composed again, so `rememberViewModelStoreProvider` gets no signal to clear them. A
  later presentation does not receive them if the host's presentation key survives the change, as
  `FrnkStackShell`'s does. (2026-12-11)
- **A sheet may close by itself after a configuration change cut its previous exit animation short.** Found
  by reading the source, not reproduced. compose-unstyled 2.10.2 restores the `FrnkModalSheet`'s expanded
  detent while its modal is saved as hidden, and the hide that follows waits for anchors, which arrive only
  with the next presentation. A non-dismissible `FrnkStackShell` sheet ignores `onDismiss`, so the shell may
  believe the sheet is still up and swallow back. (2026-12-12)
- **A `FrnkModalSheet` can still jump or close under the finger, ignoring `canDismiss`.** Found by reading the
  source, not reproduced. It needs a window that grew while the sheet's state was kept (an iOS rotation, or an
  Android activity that handles the change itself), and then a `topInset` that shrinks during a pull on the content.
  The detent reads the new inset while measuring, before frnk's wait ends, and compose-unstyled 2.10.2 then
  recomputes its anchors itself. Possible fix: let the detent read an applied inset that changes only when the wait
  ends. (2026-12-29)
  - Accepted limit: when the content is pulled down and pushed all the way back up without lifting the finger, the
    sheet counts as at rest, so a new inset applies with the finger still down.
- **Onboarding buttons did not respond when onboarding was pushed onto a tab's stack.** Seen on Android
  on 2026-06-10, with no known cause. Unconfirmed today: onboarding is now a root destination and its
  ViewModel was rewritten, but no fix was ever recorded.

## Open work

Public API candidates are tracked in [api-improvements](api-improvements/README.md).

- **Settings as configuration (A4).** Proposal with open questions in
  [a4-settings-proposal.md](plans/a4-settings-proposal.md). It includes showing
  `NoSubscriptionFoundDialog` after an empty restore; today neither `rememberFrnkSettingsHandler` nor
  the paywall raises it.
- **`FrnkStringSource` in the remaining components.** `FrnkSectionCard`, `FrnkSegmentedControl`,
  `FrnkListRow`, `FrnkListSection`, `FrnkLabeledValue`, `FrnkEmptyState` and `FrnkProfileHeader` still
  take `String`. This is consistency work, not a bug.
- **`freeFeatures` is not configurable through `monetizationModule`.** A host has to override the
  `FeatureGate` binding.
- **`EntitlementManager` is still public API.** Hiding it needs use cases for restore, subscription
  management and god mode first.
- **`:camera` and `:permissions` have no implementation**, only no-op defaults.
- **Tab back stacks do not survive process death.**
- **Remove the deprecated text and button API.** That is `FrnkButtonVariant` and the two `FrnkButtonState.Content`
  constructors that bridge it, `FrnkTextState.Legacy` with its subtypes, `FrnkTextDefaultSkeleton`,
  `FrnkLegacyText`, the four old `spacing*` role tokens with their `FrnkSpacing` constants, and
  `FrnkDialogDefaults.ActionMinHeight`. Until then a replaced text renderer never sees a deprecated state. Still
  has one deprecated call, a debug button in `StillPaywallDestination.kt`. No date is set.
- **The contract work is not verified on iOS.** No simulator runtime was installed. `make test-ios` has not run,
  nobody has looked at the demo there, and whether dialogs and sheets inherit `components` and `appTheme` is
  unknown. They do on Android. (2026-12-29)
- **The paywall loading cards have not been seen on a device.** They now use the generic text skeleton at
  24 dp. (2026-12-29)
- **The theme's ripple is shadowed.** `FrnkTheme` provides `LocalIndication` outside the compose-unstyled theme,
  which provides its own inside, so `FrnkThemeConfig.indication` and frnk's ripple have no effect.
  `FrnkDefaultButtonRenderer` passes `indication = null`, so frnk's buttons show no press feedback at all. Found
  by reading the source. Confirm it on a device before changing it. (2026-12-28)
- **Some button labels miss WCAG AA (4.5:1) in the default light palette.** On `colorSurface`, in Medium and Low
  emphasis, Warning has 2.8:1, Success 2.28:1 and Destructive 3.76:1. High fixes only Warning (6.4:1): white on
  `colorSuccess` is 2.28:1 and white on `colorError` is 3.76:1. The dark palette passes for these three tones.
  Fixing the light one means changing colors, which is a design decision of its own. (2026-12-28)
- **The paywall's "Terms" and "Privacy" links are about 32 dp tall,** below the 48 dp minimum. They are clickable
  text, not `FrnkButton`s. (2026-12-28)
- **Row titles on `FrnkSectionCard` use the ambient content color** (settings and list sections), on a card that
  paints its own `colorSurface` fill. A host whose `colorOnBackground` does not read on `colorSurface` gets
  unreadable titles. The paywall plan cards had the same problem and now provide `colorOnSurface`. (2026-12-29)
- **The title of `FrnkSheetHeader` is not a heading for screen readers.** (2026-12-29)
- **The paywall plan cards announce no role and no selected state.** (2026-12-29)
- **A `FrnkModalSheet` can stop closing on a tap outside.** Dragging it by its handle past halfway, back up, and
  releasing leaves the sheet up, but a tap outside no longer dismisses it. It happens without any inset change.
  Likely cause, not confirmed: `confirmDetentChange` is also called mid-drag at the halfway point, and
  `fadeScrimWithSwipe` treats that as the release. (2026-12-29)
- **Two `topInset` cases of `FrnkModalSheet` have no test:** a change while the sheet is caught during its rise, and
  one during a swipe's exit after the release. (2026-12-29)
