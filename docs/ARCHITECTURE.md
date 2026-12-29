# Architecture

The module graph, layers and runtime contracts of `frnk`, as they are today.

- How to write code here: [CONVENTIONS.md](CONVENTIONS.md)
- How a host app consumes the toolkit: [HOST_INTEGRATION.md](HOST_INTEGRATION.md)
- Why things are the way they are: [DECISIONS.md](DECISIONS.md)
- Detail about one module: the `CLAUDE.md` in that module's directory

## Shape

`frnk` is a multi-module Kotlin Multiplatform and Compose Multiplatform toolkit for Android and iOS
(`iosArm64`, `iosSimulatorArm64`). It ships as source: a host app pins a git tag as a submodule and
includes it as a Gradle composite build. Nothing is published to a Maven repository.

- **Shared code first.** Contracts, ViewModels and UI live in `commonMain`. Platform source sets hold
  bindings and adapters only.
- **Native wrappers are thin.** An Android `Activity` or an iOS `UIViewController` starts Koin and
  mounts one shared composable. There are no SwiftUI screens and no XML layouts.
- **No aggregator module.** A host depends on the individual modules it uses. An iOS host builds its
  own umbrella framework from them.
- **The toolkit owns no app schema, routes or screens.** Hosts own those.

## Module graph

Gradle project names are flat. `settings.gradle.kts` maps each name to its directory and is the source
of truth. The purpose and Maven coordinate of each module are in
[HOST_INTEGRATION.md](HOST_INTEGRATION.md#0-module-coordinates).

The table lists every project dependency declared in the build files. `(impl)` means the dependency is
not exposed to consumers, and `(android)` means it is an `implementation` dependency of `androidMain`.

| Module | Directory | Depends on |
| --- | --- | --- |
| `:shared-utils` | `frnk/core/util` | none |
| `:core-mvi` | `frnk/core/mvi` | `:shared-utils` |
| `:core-nav` | `frnk/core/nav` | none |
| `:core-platform` | `frnk/core/platform` | none |
| `:core-di` | `frnk/core/di` | none |
| `:data-prefs-api` | `frnk/data/prefs-api` | none |
| `:data-prefs-impl` | `frnk/data/prefs-impl` | `:data-prefs-api`, `:core-di` (android) |
| `:data-db-api` | `frnk/data/db-api` | `:core-di` (android) |
| `:data-db-impl` | `frnk/data/db-impl` | `:data-db-api`, `:data-prefs-api` (impl), `:core-di` (android) |
| `:identity-api` | `frnk/capabilities/identity-api` | `:shared-utils` |
| `:analytics-api` | `frnk/capabilities/analytics-api` | `:shared-utils`, `:identity-api` |
| `:analytics-posthog` | `frnk/capabilities/analytics-posthog` | `:analytics-api` |
| `:crash-sentry` | `frnk/capabilities/crash-sentry` | `:analytics-api` |
| `:monetization-api` | `frnk/capabilities/monetization-api` | `:analytics-api`, `:identity-api`, `:data-prefs-api` |
| `:monetization-impl` | `frnk/capabilities/monetization-impl` | `:monetization-api` |
| `:shared-monetization-ui` | `frnk/capabilities/monetization-ui` | `:ui-scaffolds`, `:monetization-api` |
| `:local-notifications-api` | `frnk/capabilities/local-notifications-api` | `:shared-utils` |
| `:local-notifications-impl` | `frnk/capabilities/local-notifications-impl` | `:local-notifications-api`, `:core-di` (android) |
| `:app-review-api` | `frnk/capabilities/app-review-api` | `:shared-utils` |
| `:app-review-impl` | `frnk/capabilities/app-review-impl` | `:app-review-api`, `:core-di` (android) |
| `:camera` | `frnk/capabilities/camera` | `:shared-utils` |
| `:permissions` | `frnk/capabilities/permissions` | `:shared-utils` |
| `:haptics` | `frnk/capabilities/haptics` | `:data-prefs-api` |
| `:ui-theme` | `frnk/ui/theme` | `:haptics`, `:shared-utils` (impl) |
| `:ui-components` | `frnk/ui/components` | `:ui-theme` |
| `:ui-scaffolds` | `frnk/ui/scaffolds` | `:ui-components`, `:core-mvi`, `:core-nav`, `:app-review-api`, `:shared-utils` (impl), `:data-prefs-api` (impl), `:monetization-api` (impl) |
| `:ui-bottom-nav` | `frnk/ui/bottom-nav` | `:ui-scaffolds` |
| `:ui-app` | `frnk/ui/app` | `:ui-bottom-nav`, `:shared-monetization-ui`, `:analytics-api`, `:analytics-posthog`, `:crash-sentry`, `:core-di` |
| `:demo-shared` | `demo/shared` | see [Demo](#demo) |
| `:demo-android` | `demo/android-app` | see [Demo](#demo) |

The UI column reads bottom to top:
`:haptics` ← `:ui-theme` ← `:ui-components` ← `:ui-scaffolds` ← `:ui-bottom-nav` ← `:ui-app`.

Kotlin packages do not always match module names. `:data-prefs-api` and `:data-db-api` share
`dev.jdgarita.frnk.database`, and the analytics modules live under `dev.jdgarita.frnk.backend`.

### Dependency rules

1. `frnk/core/*` modules depend on nothing above them and contain no composables. `:shared-utils`
   depends on no other module.
2. An `*-api` module has no vendor SDK dependency. Room's pure Kotlin runtime in `:data-db-api` is the
   one library exception, because `RoomDatabase.Builder` is part of its contract.
3. No toolkit module depends on an `*-impl` module. Hosts and the demo install implementations through
   Koin.
4. `:ui-app` has `api` dependencies on `:analytics-posthog` and `:crash-sentry`. This is the one
   deliberate SDK-backed edge in the UI column, because [observability](#observability) is mandatory.
5. Material3 is a dependency of `:ui-bottom-nav` only. Consumers of that module and of `:ui-app`
   receive it at runtime.
6. `:haptics` stays below `:ui-theme` and never depends on a `ui` module. `FrnkTheme` installs
   `LocalFrnkHaptics` and the atoms call it.
7. `:core-di` names no capability type. Bootstrap validation rules live in `:ui-app`.

## Layers

Dependencies point inward: presentation → domain contracts ← data implementations.

### Domain contracts: `frnk/core/util` and the `*-api` modules

Pure Kotlin interfaces, immutable models, sealed errors and use cases, for example
`DefaultSyncAuthUseCase`, `DefaultEntitlementManager` and `FeatureGate`.

`AppResult<D, E : AppError>` in `:shared-utils` is the result envelope: `Success(data)` or
`Failure(error)`. An operation that can fail returns it and does not throw, so callers handle errors with
an exhaustive `when` or `fold`. It lives in the root module so that one `*-api` module does not have to
depend on another just to return it.

Some contracts have another shape on purpose. Fire-and-forget telemetry (`AnalyticsTracker.track`,
`CrashReporter.log`) returns `Unit`, `KeyValueStore` returns plain values, and
`DatabaseFactory.open` returns the host's Room database. `:core-platform` has its own
`PlatformResult` / `PlatformError` pair. It declares SDK-free camera, image, settings and maps contracts
for hosts to implement, and no toolkit module uses it.

### Data: the `*-impl` modules and the two observability providers

They map SDK types, Room rows and wire DTOs to domain models inside the module. No layer above sees an
SDK type. SDK calls are guarded and become an `AppResult` before they leave the module. A missing
RevenueCat configuration degrades to Free instead of crashing.

The toolkit has no HTTP client. A capability that needs one uses Ktor inside a new `*-impl` module, never
in an `*-api` module.

### Presentation: `:core-mvi`, `:core-nav`, `frnk/ui/*` and `:shared-monetization-ui`

The MVI engine and the navigation contract contain no composables and do not apply the Compose compiler.
Their bindings (`FrnkScreen`, `FrnkNavDisplay`) sit one layer up in `:ui-scaffolds`, so a feature module
with ViewModels but no UI depends only on `frnk/core`. The Compose runtime artifact still arrives
transitively, through the lifecycle and Navigation3 libraries.

### Why api and impl are separate modules

A vendor SDK can be replaced without touching its consumers, Gradle builds the pairs in parallel, an
implementation change does not recompile api consumers, and tests use fakes without importing an SDK.

| Contract | Implementation | Koin module |
| --- | --- | --- |
| `:analytics-api` `AnalyticsTracker` | `:analytics-posthog` (PostHog) | `postHogAnalyticsModule(config)` |
| `:analytics-api` `CrashReporter` | `:crash-sentry` (Sentry) | `sentryCrashReportingModule(config)` |
| `:monetization-api` `EntitlementProvider` | `:monetization-impl` (RevenueCat) | `revenueCatModule` |
| `:identity-api` `AnonymousIdentityProvider` | `:monetization-impl` (RevenueCat app user id) | `revenueCatIdentityModule` |
| `:data-db-api` `DatabaseFactory` | `:data-db-impl` (Room, bundled SQLite driver) | `databaseModule` |
| `:data-prefs-api` `KeyValueStore` | `:data-prefs-impl` (multiplatform-settings) | `prefsModule` |
| `:local-notifications-api` `LocalNotificationScheduler` | `:local-notifications-impl` (OS APIs) | `localNotificationsModule` |
| `:app-review-api` `AppReviewRequester` | `:app-review-impl` (Play In-App Review, StoreKit) | `appReviewModule` |

`:camera` and `:permissions` are scaffolds: a contract, a no-op default and a Koin module
(`cameraModule`, `permissionsModule`). They have no real implementation yet.

`:haptics` is one module with both contract and engine. It is UI feedback, like the ripple, and not a
replaceable backend.

## Bootstrap and dependency injection

Dependency injection is Koin. A host passes an explicit module list. What it does not pass is not in the
graph. There are no enums that select a backend.

```kotlin
// :core-di, dev.jdgarita.frnk.di
fun initializeFrnk(
    modules: List<Module>,
    validate: Boolean = false,
    validator: (Koin) -> Unit = {},
    extraConfig: KoinApplication.() -> Unit = {}
): KoinApplication
// androidMain adds an overload that takes `context: Context` first.
fun requireFrnkKoin(): Koin

// :ui-app, dev.jdgarita.frnk.ui.app
fun frnkUiModules(): List<Module>
fun frnkModules(block: FrnkModulesScope.() -> Unit): List<Module>
fun Koin.validateFrnkBootstrap()
```

- The Android overload also sets `DatabaseContext.application` and registers `androidContext(...)`.
  The data, local notification and in-app review implementations read their `Context` from
  `DatabaseContext`, and PostHog reads Koin's. A host that bypasses `initializeFrnk` must do both before Koin resolves them.
  `appReviewModule` reads `DatabaseContext` at Koin start, so set it before `startKoin`, not only before the
  first resolve.
- `frnkUiModules()` holds the modules with no SDK: `appearanceModule`, the Home, Settings and Onboarding
  scaffold ViewModels, `frnkNestedNavModule` and `frnkShellModule`.
- `frnkModules { }` assembles the list. `observability(sentry = …)` is required, `identity` is a single
  slot, and `monetization(provider)` also installs `monetizationModule` and `paywallScaffoldModule`. It
  installs the observability pair last, so a host module cannot shadow it.
- `validateFrnkBootstrap` runs after `startKoin` and reports missing bindings in one message. It cannot
  detect a duplicate binding, or a missing `KeyValueStore` or `EntitlementProvider`.
- Monetization is part of the standard graph. The Home and Settings scaffolds read the Pro status, so
  validation requires `monetizationModule`. The provider is the host's choice. The one narrow opt-out is in
  [HOST_INTEGRATION.md](HOST_INTEGRATION.md#4-bootstrap-koin-with-an-explicit-module-list).

[HOST_INTEGRATION.md](HOST_INTEGRATION.md#4-bootstrap-koin-with-an-explicit-module-list) has the full
host snippets.

## Capabilities

### Observability

Every host ships PostHog analytics and Sentry crash reporting. There is no no-op provider and no
alternative, and hosts do not write their own tracker. They inject `AnalyticsTracker` and `CrashReporter`
for their own events.

- The PostHog key belongs to the toolkit. All apps report to one project. The
  `generateFrnkPostHogProject` task writes `FrnkPostHogProject` under `build/` from `POSTHOG_API_KEY`,
  read from `-P`, then the environment, then the frnk checkout's `local.properties`. The build fails
  without it.
- The Sentry DSN belongs to each app. A blank DSN or key throws when the config object is created, so
  telemetry is never dropped silently.
- Both bindings are `createdAtStart`, so a crash in the first frames is reported. On iOS, Sentry installs
  its own hook for unhandled Kotlin exceptions. Do not add another one.

### Identity

`AnonymousIdentityProvider` produces a user id. `IdentitySource` consumes one:
`suspend fun identify(id: String): AppResult<Unit, IdentityError>`. `AnalyticsTracker`, `CrashReporter`,
`EntitlementProvider` and `EntitlementManager` all extend `IdentitySource`, so telemetry and billing take
the same id through the same call. That is why `:analytics-api` depends on `:identity-api`.

`DefaultSyncAuthUseCase` resolves the id, passes it to all three sinks, and emits `IdentitySynced` or
`IdentitySyncFailed`. **Only the billing sink can fail the sync.** The two telemetry results are ignored
on purpose, so an unreachable sink cannot block the app. `DefaultSyncAuthUseCaseTest` covers this.

### Monetization

Free or Pro is a frnk concept, independent of the billing SDK. An `EntitlementProvider` supplies the
purchased state, offerings, purchase and restore. `DefaultEntitlementManager` wraps it and adds a
persisted god mode override. `FeatureGate` and `ObserveProStatusUseCase` read the manager.

- `EntitlementStatus` carries `isTrial`, `expiresAt` and `willRenew`, only for a purchased entitlement.
- `yearlySavingsPercent()` compares store prices and returns `null` when it cannot.
- `EntitlementManager.redeemWebPurchase(url)` redeems RevenueCat web purchases. The host registers the
  URL scheme and passes the link in.
- `:shared-monetization-ui` is the paywall UI (`PaywallScreen`, `FrnkPaywallDestination`,
  `Module.frnkPaywallNavigation`) and `rememberFrnkSettingsHandler`. It has no RevenueCat dependency.
  `dismissible = false` makes a hard paywall that closes only when the customer is Pro.

### Persistence

The toolkit owns the database factory, never a schema. A host applies the Room and KSP plugins, owns its
entities, DAOs and `@Database` class, and opens it with `databaseSingle<MyDb>("my.db")`. Opening goes
through `DatabaseFactory`, which supplies the platform file location and the bundled SQLite driver.
`SchemaUpgrade.WipeOnVersionBump` is a pre-launch alternative to migrations and needs a `KeyValueStore`
in the graph.

Key-value state uses `KeyValueStore` with the typed `Preference<T>` layer.

### Local notifications

`LocalNotificationScheduler` schedules one-shot notifications on the device. There is no push. Android
uses WorkManager, so delivery is inexact and survives a reboot, and a translucent activity hosts the
permission prompt. iOS uses `UNUserNotificationCenter`. Together with `EntitlementStatus` it supports
[trial-end reminders](HOST_INTEGRATION.md#reminding-users-before-a-free-trial-ends).

### In-app review

`AppReviewRequester.requestReview()` asks Google Play or the App Store for its review prompt. `Success`
means only that the store received the request. Concurrent callers join the request in flight.

- Android uses Play In-App Review on the resumed Activity, which `:app-review-impl` tracks from Koin start.
  iOS uses StoreKit on the foreground scene.
- `FrnkAppReviewPrompt(onFinished)` in `:ui-scaffolds` makes one request each time it enters the
  composition. The host shows it from ViewModel state.
- `rememberStoreListingLauncher(appStoreId, androidPackageName)` in `:ui-scaffolds` opens the store listing.
  It is for "Rate the App" buttons and does not use `AppReviewRequester`.

`appReviewModule` is optional. The host recipe is in
[HOST_INTEGRATION.md](HOST_INTEGRATION.md#asking-for-a-store-review).

### Haptics

`HapticFeedback` and `HapticType` are the Compose-free contract, and `MultiHapticEngine` is the binding.
`FrnkTheme` installs `LocalFrnkHaptics`, and interactive atoms call it on press. With
`hapticsPreferenceModule(key)` in the graph, `FrnkApp` builds it over the stored switch, so the Settings
toggle survives a relaunch. Without it the switch is on and kept in memory.

## MVI engine

`MviViewModel<A, M, S, I, E>(factory, mapper)` in `:core-mvi` is the base of every screen ViewModel.

1. A composable sends a `UiIntent` with `viewModel.send(intent)`. Intents go through an ordered,
   unlimited channel, so none is dropped.
2. `onIntent` changes the data-only `ModelState` with `updateModel { copy(...) }`, or calls an `*-api`
   interface and folds its `AppResult`.
3. The engine derives `UiState` from the model with the pure `mapper` passed to the constructor. Nothing
   sets `UiState` directly. The mapper runs during construction, so it must not read subclass properties.
4. One-shot work, such as navigation or a toast, is a `UiEffect` sent with `emit(effect)`.

Runtime inputs are `Arguments`. They arrive once, when the screen attaches, through
`onAttached(arguments)`. Services are constructor parameters.

`FrnkScreen(viewModel, arguments, onEffect = { … }) { state -> … }` in `:ui-scaffolds` attaches the
ViewModel, collects state with the lifecycle, and delivers effects to `onEffect`. The effect channel has
a single consumer: collect it in one place. System back reaches `onEffect` as
`CommonUiEffect.DidPressBack`.

## Navigation

Navigation uses AndroidX Navigation3. Routes are `@Serializable` `NavKey` types, and navigating means
changing a `NavBackStack`. A ViewModel emits an effect, and one collector calls `navigateTo`, `back` or
`clearAndNavigateTo`. `navigateTo` is single-top by default.

**Contract, `:core-nav`.** There are two route catalogues:

| Catalogue | Keys | Members | Saved-state config |
| --- | --- | --- | --- |
| `FrnkRootRoute` | the root stack | `Onboarding`, `Tab`, `Paywall`, `Custom(id)` | `frnkRootNavConfig(hostRoutes)` |
| `FrnkTabRoute` | a stack inside the tab shell | `Home`, `Custom(id)`, `Settings` | `frnkNestedNavConfig(hostRoutes)` |

Hosts can add their own routes and register them through `hostRoutes`. `FrnkPendingRouteRequest` carries
a deep link until the UI is ready. Serialization uses `kotlinx-serialization-core`, not `-json`.

**Bindings, `:ui-scaffolds`.** `rememberFrnkNavBackStack(config, startRoute)` creates a saveable stack.
`FrnkNavDisplay(backStack)` renders it with the saveable-state and ViewModel-store decorators and the
slide transition. It resolves destinations from Koin's `navigation<Route> { … }` by default.
`FrnkNavDisplay` owns system back for its entries, so a `FrnkScreen` inside it installs no back handler
unless told to (`LocalFrnkBackHandledByHost`).

**App root, `:ui-app`.** `FrnkApp(onSavedStateConfiguration, startRoute, themeConfig, initialAppearance,
components, appTheme, onNavigationModule)` owns the theme, the component registry, the appearance, the system
bars and one root `NavDisplay`. The host supplies the destinations as a Koin module. Nothing is mounted
automatically. Everything frnk draws sits inside the host's `components` and `appTheme`:

```
FrnkTheme → ProvideFrnkComponents(components) → appTheme { AppScaffold → NavDisplay }
```

On top of it, pick a shell:

- **Tabs: `frnkTabbedRootModule(customTab) { … }`** builds the common graph of onboarding, tab shell and
  paywall from content slots. `rememberFrnkRootStartRoute()` skips onboarding after the first launch.
- **One stack, no bottom bar: `FrnkStackShell`** holds one saveable stack and the sheets above it.
  `FrnkShellNavigator` pushes routes and presents or dismisses a `FrnkShellSheet` by key. Use one shell
  per `ViewModelStoreOwner`. Presented sheets are not restored after process death.

### Tab shell

`FrnkNestedNavScaffold(customTab, modifier, onNestedNavigationModule)` in `:ui-bottom-nav` always shows
three tabs: `Home · <custom> · Settings`. Home and Settings are fixed by the toolkit. The host supplies
the middle one as a `FrnkCustomTab`, and registers the destinations of all three routes in
`onNestedNavigationModule`.

- `FrnkNestedNavViewModel` owns the selected tab and one back stack per tab. The live `backStack` belongs
  to the active tab. Switching tabs saves the old stack and swaps in the new one.
- Tapping the active tab returns it to its root. Back at the root of another tab returns to Home.
- The stacks survive recomposition and configuration changes, not process death. The scaffold therefore
  takes no saved-state configuration.
- The bar does not hide for a `FrnkFullScreenRoute` yet. Put full-screen flows on the root stack.
- `LocalFrnkBottomBarInset` carries the bar height, and `FrnkScreenScaffold` reserves it.

`FrnkBottomFloatingBar` is an `expect`/`actual` composable. Android draws a Material3 Expressive
`HorizontalFloatingToolbar`. iOS uses a vendored bar: a native `UITabBar` on iOS 26 and later, and a
Material3 bar before that. Each tab has a `FrnkIconSource` for Android and an SF Symbol name for iOS.

## Design system

The design system is built on `compose-unstyled`, without Material3.

- **`:ui-theme`**: tokens and `FrnkTheme`. `FrnkThemeConfig` is the only place a host overrides token values:
  colors, text styles, letter cases, shapes, spacing, sizes, opacities, strings and icons. A role token names a
  use (`textRoleTitle`, `spacingCardPadding`) and follows a raw token (`titleLarge`, `spacingMd`) unless the host
  overrides the role itself. `FrnkTheme` resolves the roles when it builds each axis. The theme also provides
  haptics, and `frnkReducedMotion()` reports whether the OS asks for less motion.
- **`:ui-components`**: the component contracts, and the atoms, molecules and organisms, including `FrnkDialog`
  and `FrnkHeadlineTopBar`.
  - `FrnkText` and `FrnkButton` take meaning: a role, a tone, an emphasis, a size. A renderer decides the look.
    The vocabulary, the renderer interfaces and the registry are in `dev.jdgarita.frnk.ui.contract`.
  - `FrnkComponents(button, text)` is the registry. `ProvideFrnkComponents` installs it, and without one frnk's
    own renderers draw. A host replaces a renderer to change that component everywhere frnk draws it. See
    [Replacing a component](HOST_INTEGRATION.md#92-replacing-a-component).
  - `FrnkButton` itself keeps what must hold for any renderer: no click when disabled, one haptic per click and
    the 48 dp minimum.
- **`:ui-scaffolds`**: page templates above components and below features.
  - `FrnkScreenScaffold` (top bar over scrolling content) and `FrnkFullScreenScaffold` (immersive).
  - `FrnkHomeScreen`, `FrnkSettingsScreen` and `FrnkOnboardingScreen`, each with its own ViewModel.
    `FrnkHomeScreen` resolves its ViewModel from Koin. The other two are stateless: the host resolves the
    ViewModel and attaches it with `FrnkScreen`.
  - `FrnkModalSheet`, the modal bottom sheet. `canDismiss` vetoes a swipe or an outside tap, never the
    host's own `visible = false`. A sheet that only its own buttons may close also needs
    `draggable = false`.
  - `FrnkStepFlow` and `FrnkStepMeter`, a short run of pages that turn in place and respect reduced motion.
  - `FrnkPresentationViewModelStore`, which gives each presentation its own ViewModels.

Dates shown to users come from `localizedDateTime(instant, skeleton)` in `:shared-utils`, which uses the
device's locale and time zone.

## iOS linking

iOS consumption is through an umbrella framework only. No module declares its own framework. A host
writes one, and `DemoKit` is the worked example. `export(...)` is not transitive, so every module Swift
needs must be listed.

- `:analytics-posthog` and `:crash-sentry` need posthog-ios and sentry-cocoa. The toolkit does not ship
  them. The app links both with Swift Package Manager, and the framework defers the symbols with
  `linkerOpts("-undefined", "dynamic_lookup")`.
- purchases-kmp already bundles purchases-ios. **The app must not link it again**: two copies crash at
  launch.
- The SDK versions an app links must match the ones the catalog pairs them with. See the comments in
  `gradle/libs.versions.toml`.
- `:analytics-posthog`, `:crash-sentry` and `:ui-app` disable their standalone iOS test binaries, because
  those have no app to supply the PostHog and Sentry SDKs. `:monetization-impl` disables its own for another
  reason: the bundled purchases-ios needs Swift compatibility libraries that the test link does not find.
  The common tests of all four run on the Android host.
- `kotlin.disableSwiftPMImport=true` in `gradle.properties` keeps Kotlin from linking the Swift packages
  itself. Hosts need the same flag.

[HOST_INTEGRATION.md](HOST_INTEGRATION.md#6-ios-build-your-own-umbrella-framework) has the host setup.

## Demo

`demo/` holds test harnesses, not a product. Hosts never depend on it.

- **`:demo-shared`** owns `FrnkDemoApp`, the composable both platforms mount, `frnkAppModule` with the
  demo's fakes, the demo's own Room schema (`DemoDatabase`, `demoNotesModule`), and
  `bootstrapDemoKoin(sentry, postHog, extraConfig)`. It builds `DemoKit.xcframework`.
- **`:demo-android`** starts Koin in `DemoApplication`, replaces the fake note store with the real Room
  path, and uses RevenueCat when a key is present.
- **`demo/ios-app`** (`iosDemoApp`) is a SwiftUI shell around `MainViewController()`. It calls
  `bootstrapDemoKoinWithSdks()`, which installs the real RevenueCat modules.

The demo may depend on `*-impl` modules, but keeps RevenueCat and SQLite out of DemoKit's common surface.
`commonMain` of `:demo-shared` uses the `*-api` and UI modules, the PostHog and Sentry providers,
`:local-notifications-impl`, which uses OS APIs only, and `:app-review-impl`, which adds no third-party
native SDK on iOS. `:monetization-impl` is in `iosMain`.
`:data-db-impl` is used only by `:demo-android`. Observability is not faked: the demo needs a Sentry DSN
to start.

## Build logic

Module builds share convention plugins from the included build `build-logic/`. There is no `buildSrc`. A
module script declares only its namespace and dependencies.

| Plugin | Adds |
| --- | --- |
| `frnk.kmp.base` | Kotlin Multiplatform, AGP's KMP library plugin, JDK 17, SDK levels and the Maven group. No iOS targets. `:demo-shared` uses it directly. |
| `frnk.kmp.library` | `frnk.kmp.base` and the two iOS targets |
| `frnk.kmp.library.compose` | `frnk.kmp.library`, the Compose plugins, and `api` on runtime, foundation and ui |
| `frnk.kmp.library.hosttest` | `frnk.kmp.library`, `withHostTest {}` and the `commonTest` dependencies |
| `frnk.kmp.library.composehosttest` | `frnk.kmp.library.compose`, Robolectric Compose UI tests in `androidHostTest`, and the `commonDebug` preview source set |
| `frnk.android.sentry` | Sentry's Gradle plugin for a host's `com.android.application` module |

Applying two of them to one module is safe. `:demo-android` has a hand-written build.

`gradle/libs.versions.toml` is the single source for library versions, SDK levels and the group id
(`frnk-groupId`). Composite-build hosts read the same file.
