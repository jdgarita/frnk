<p align="center">
  <img width="224" height="353" alt="frnk-2-clean (1)" src="https://github.com/user-attachments/assets/dc37abec-66be-4754-ad36-a92093c91e0b" />
</p>


# frnk

A Kotlin Multiplatform + Compose Multiplatform **toolkit** — not a standalone app. Consumed by downstream apps as a Git submodule via a Gradle composite build (`includeBuild("../frnk")`), it provides a strict, modular baseline so feature work doesn't start from zero.

> See [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) for the canonical module graph and api/impl rationale. Product scope lives in [`REQUIREMENTS.md`](REQUIREMENTS.md); decision rationale, known issues and open work live in [`docs/DECISIONS.md`](docs/DECISIONS.md).

## 🎯 Objective

Give indie / small-team apps a fast-compiling foundation with a clean architecture, aggressive modularization, and a standardized MVI presentation layer — so the day-to-day work stays on features and business logic.

## 🏗️ Architecture

Hosts depend on the **individual modules** they use (there is no aggregator), organized as an **api / impl** split: `*-api` modules hold only interfaces and DTOs; impl modules hold the concrete bindings (Room's bundled SQLite driver, PostHog, Sentry, RevenueCat) wired via Koin. All modules use flat Gradle paths. What runs is decided by the **explicit Koin module list** the host passes to `initializeFrnk(...)` — un-passed capability modules never enter the graph. Two parts are not optional extras. Observability is fixed: every host ships PostHog + Sentry via `frnkModules { observability(…) }`. Monetization is part of the standard graph, because the Home and Settings scaffolds and `validateFrnkBootstrap` require it. The host chooses the provider, and the one narrow opt-out is in [`docs/HOST_INTEGRATION.md`](docs/HOST_INTEGRATION.md#4-bootstrap-koin-with-an-explicit-module-list) §4.

### Module map

| Module | Purpose |
| --- | --- |
| `core-di` | Host bootstrap: `initializeFrnk(modules)` (+ the Android `initializeFrnk(context, modules)` overload that wires `androidContext` + `DatabaseContext.application`) and the fail-fast `requireFrnkKoin()`. |
| `ui-app` | The app root: `FrnkApp(onSavedStateConfiguration, onNavigationModule)` (owns `FrnkTheme` + appearance + a root `NavDisplay` seeded at `FrnkRootRoute.Onboarding`, handing the nav graph to the host — no batteries auto-wired) + `frnkUiModules()` (the SDK-free scaffold VM modules). Its only SDK-backed dependencies are `analytics-posthog` and `crash-sentry` (`api`), the mandatory observability pair. |
| `shared-utils` | Root utilities — coroutines, datetime, `Logger`, `PlatformInfo` (OS + device), `platformLanguageTag()` / `localizedDateTime(...)` (device locale), `FeedbackEmail` (`mailto:` draft builder), and `Frnk.VERSION`. Most modules depend on it, directly or transitively. `core-nav`, `core-platform`, `core-di`, `haptics` and the `data-*` modules do not. |
| `core-mvi` | The **MVI engine**, with no composables and no Compose compiler plugin: `MviContract` (`Arguments` / `ModelState` / `UiState` / `UiIntent` / `UiEffect`), `MviViewModel<A, M, S, I, E>` (a data-only model mapped to a `StateFlow` of UI state + intent and effect channels; `updateModel`/`onIntent`/`emit`), plus `UiText`. Feature ViewModels subclass `MviViewModel` here without depending on the UI modules. The Compose runtime artifact still arrives transitively through the lifecycle library. |
| `core-nav` | The **type-safe Navigation3 contract**: `FrnkTabRoute` (tab-level) + `FrnkRootRoute` (app-root), the `NavBackStack<NavKey>` mutation helpers, the symmetric saved-state config builders (`frnkRootNavConfig(...)` + `frnkNestedNavConfig(...)`), the `FrnkPendingRouteRequest` deep-link signal, and the `FrnkFullScreenRoute` marker. It has no composables and no Compose compiler plugin; the Compose runtime artifact still arrives transitively through Navigation3. |
| `core-platform` | SDK-free host-service contracts for camera capture, image selection/decoding, application settings actions, and maps. |
| `haptics` | The Compose-free `HapticFeedback`/`HapticType` contract + the `multihaptic`-backed engine binding and `LocalFrnkHaptics`. A UI-feedback concern (like the ripple), not an api/impl split. |
| `ui-theme` | The **design-system foundation** on headless `compose-unstyled` (no Material3): tokens (`FrnkColors` / `FrnkTypography` / `FrnkSpacing` / `FrnkShapes` / `FrnkIconSize`) and the `FrnkTheme` engine (`FrnkThemeConfig` / `FrnkStrings` / `FrnkIcons` / `FrnkRipple`). `FrnkTheme` installs the automatic **press ripple** (`rememberFrnkRipple()` as `LocalIndication`) and **haptics** (`LocalFrnkHaptics`). |
| `ui-components` | The **component tier** on `compose-unstyled`: `Frnk*` atoms (`FrnkText`, `FrnkButton`, `FrnkIcon`, `FrnkIconButton`, `FrnkDivider`, `FrnkSwitch`, `FrnkSegmentedControl`, `FrnkTopAppBar`), molecules (`FrnkListRow`, `FrnkLabeledValue`, `FrnkEmptyState`, `FrnkSwipeable` swipe-to-action), organisms (`FrnkListSection`, `FrnkProfileHeader`), and the built-in **loading skeleton** (`FrnkSkeleton` + `Modifier.frnkSkeleton`). |
| `ui-scaffolds` | The **page templates** + the Compose binding layer for the MVI/nav engines: scaffolds (`FrnkOnboardingScreen`, `FrnkSettingsScreen`, `FrnkHomeScreen`, `FrnkScreenScaffold`), `FrnkScreen` (the MVI Compose binding), and `FrnkNavDisplay` + `rememberFrnkNavBackStack` + the slide animations. |
| `ui-bottom-nav` | **Platform-adaptive bottom navigation** — `FrnkBottomFloatingBar`, an `expect`/`actual` composable: a Material3 *Expressive* `HorizontalFloatingToolbar` (floating pill) on Android and a native glassy `UITabBar` (iOS 26+) / Material3 bar (older) on iOS (vendored from [adaptive-nav-bar](https://github.com/narendraanjana09/adaptive-navigation-bar)), both themed from `FrnkTheme` tokens. It also owns `FrnkNestedNavScaffold(customTab, onNestedNavigationModule)` (replaced `FrnkTabbedNavScaffold`) — a fixed `Home · <custom> · Settings` multiple-back-stack tabbed scaffold (Home + Settings toolkit-fixed; the host supplies the middle `customTab` + the nested-nav Koin module registering the destinations behind the three routes), and the bar's view state **and per-tab back stacks** live in the MVI `FrnkNestedNavViewModel` (`frnkNestedNavModule`) — each tab keeps its own in-memory back stack. Icons are `FrnkIconSource` (Android) + SF-Symbol string (iOS). **The toolkit's sole Material3 dependency**, deliberately isolated here so `ui-theme`/`ui-components`/`ui-scaffolds` stay `compose-unstyled`-only. Android never touches `DrawableResource`, so there's **no host-side asset step**. |
| `analytics-api` | `AnalyticsTracker` (events, screens, user properties) / `CrashReporter` (non-fatals, breadcrumbs) interfaces. No no-op: every host installs the two providers below; `commonTest` ships `FakeAnalyticsTracker` / `FakeCrashReporter` for tests. |
| `analytics-posthog` | PostHog impl of `AnalyticsTracker` (official `posthog-kmp`) — the toolkit's only analytics provider. Exposes `postHogAnalyticsModule(PostHogAnalyticsConfig)`; a blank key fails at config construction. |
| `crash-sentry` | Sentry impl of `CrashReporter` (official `sentry-kotlin-multiplatform`) — the toolkit's only crash reporter. Exposes `sentryCrashReportingModule(SentryCrashReportingConfig)`; a blank DSN fails at config construction. |
| `identity-api` | SDK-free `AnonymousIdentityProvider` contract exposing UID state and `ensureSignedIn()`, plus `IdentitySource` — the shared `identify(id)` contract implemented by the analytics, crash and billing sinks. |
| `camera` / `permissions` | api-only **scaffolds** — interface + no-op default (`NoopCameraController` / `NoopPermissionController`) + Koin module (`cameraModule` / `permissionsModule`); no impl yet, no native cinterop. |
| `local-notifications-api` | `LocalNotificationScheduler` contract: schedule, cancel, and the notification permission. Local only, no push. |
| `local-notifications-impl` | WorkManager (Android) / `UNUserNotificationCenter` (iOS) impl, OS APIs only. Exposes `localNotificationsModule`. |
| `app-review-api` | `AppReviewRequester` contract: ask the store for its in-app review prompt. |
| `app-review-impl` | Play In-App Review (Android) / StoreKit (iOS) impl. Exposes `appReviewModule`. |
| `data-db-api` | The Room persistence seam: `DatabaseFactory` + the reified `roomDatabaseBuilder`/`databaseSingle` helpers (the toolkit owns no schema — hosts bring their own Room `@Database`; the demo's `DemoDatabase` is the worked example). |
| `data-db-impl` | Platform database locations + the bundled SQLite driver defaults. Exposes `databaseModule`. |
| `data-prefs-api` | Key-value contracts: `KeyValueStore` + the typed `Preference<T>` accessors. |
| `data-prefs-impl` | Multiplatform Settings impl — `SettingsKeyValueStore`. Exposes `prefsModule`. |
| `monetization-api` | Entitlement / feature-gate interfaces. |
| `monetization-impl` | RevenueCat impl. Exposes `revenueCatModule` (`EntitlementProvider`) and `revenueCatIdentityModule` (`AnonymousIdentityProvider` over the RevenueCat app user id — the app's anonymous identity, a local read). |
| `shared-monetization-ui` | frnk-owned monetization **UI** (no RevenueCat dep): the `PaywallScreen`/`PaywallViewModel` MVI paywall wired via `FrnkPaywallDestination(...)` / `frnkPaywallNavigation(...)` + `paywallScaffoldModule`, plus the host-facing `rememberFrnkSettingsHandler()` (backed by an internal `platformManageSubscriptionsUrl()` `expect/actual` supplying the native subscription-management URL). |
| `demo-shared` | Demo-only KMP module — bundles `FrnkDemoApp` / `DemoHomeViewModel` / `frnkAppModule` + fakes for the smoke harnesses. Its common code uses no optional `*-impl` module that adds a third-party native SDK on iOS; PostHog + Sentry are there because they are mandatory, and RevenueCat is added in `iosMain` only. `iosDemoApp` links the Sentry and PostHog SDKs through SPM. |
| `demo-android` / `iosDemoApp` | Internal smoke harnesses — not the shipping product. |

## 🧰 Tech stack

Versions are not repeated here: [`gradle/libs.versions.toml`](gradle/libs.versions.toml) is the source of truth, and [`gradle-wrapper.properties`](gradle/wrapper/gradle-wrapper.properties) for Gradle.

- **Language:** Kotlin
- **UI:** Compose Multiplatform + `compose-unstyled` (the granular `com.composables:composeunstyled-*` artifacts — **not** `com.composables:core`, **not** Material3) + Lucide icons (`icons-lucide-cmp`). The lone exception to the no-Material3 rule is `ui-bottom-nav`'s adaptive bottom bar: the Android floating toolbar, and the iOS fallback bar before iOS 26, are Material3. It stays isolated to that one module.
- **DI:** Koin
- **Navigation:** AndroidX Navigation3 — `navigation3-runtime` (`androidx.navigation3`, NavKey/NavBackStack) + the JetBrains CMP `navigation3-ui` port (`org.jetbrains.androidx.navigation3`), with the `lifecycle-viewmodel-navigation3` decorator
- **Persistence:** Room KMP (androidx.sqlite bundled driver, KSP), Multiplatform Settings
- **Identity:** the RevenueCat app user id, bound by `revenueCatIdentityModule` (`:monetization-impl`) — or a host-owned `AnonymousIdentityProvider`
- **Analytics:** PostHog (`posthog-kmp`) via `postHogAnalyticsModule` — mandatory, installed by `frnkModules { observability(…) }`
- **Crash reporting:** Sentry (`sentry-kotlin-multiplatform`; the catalog comment names the sentry-cocoa version iOS hosts must link) via `sentryCrashReportingModule` + the `frnk.android.sentry` convention plugin — mandatory, installed by `frnkModules { observability(…) }`
- **Monetization:** RevenueCat (`purchases-kmp`)
- **Haptics:** multihaptic (`top.ltfan.multihaptic`) — cross-platform Android/iOS, no native cinterop
- **Build:** AGP, Gradle, JDK 17 (auto-provisioned via the Foojay resolver in `settings.gradle.kts`)

## 🚀 Consume as a composite build

This toolkit is designed to live alongside the consuming app as a Git submodule.

**1. Add the submodule and pin it to a release tag:**
```bash
git submodule add git@github.com:jdgarita/frnk.git frnk
cd frnk && git checkout <latest tag> && cd ..    # pin to a published release tag
git add frnk && git commit -m "Pin frnk to <latest tag>"
```

> The submodule pointer is a commit SHA — checking out a tag records the tagged commit, which is how the consumer locks the toolkit version. To bump later: `cd frnk && git fetch --tags && git checkout <tag> && cd .. && git add frnk && git commit`.

**2. Wire it into the consumer's `settings.gradle.kts`:**
```kotlin
includeBuild("frnk")   // path to the submodule, relative to this file (the steps above put it at ./frnk)

dependencyResolutionManagement {
    repositories { google(); mavenCentral() }
}

rootProject.name = "MyApp"
include(":app")
```

> `includeBuild` belongs at the top level of `settings.gradle.kts`, not inside `pluginManagement`: the host's normal `implementation(...)` dependencies on `dev.jdgarita.frnk:<module>` coordinates are what trigger the composite-build substitution. The two Gradle plugins frnk offers hosts, `frnk.android.sentry` for the application module and the optional `frnk.kmp.library` for KMP modules, need their own `pluginManagement { includeBuild("frnk/build-logic") }`; see [`docs/HOST_INTEGRATION.md`](docs/HOST_INTEGRATION.md) §7.

**3. Declare the modules you use in the consumer's app module:**
```kotlin
dependencies {
    implementation("dev.jdgarita.frnk:ui-app")                          // FrnkApp + frnkUiModules() (pulls ui/nav/theme + core-di)
    implementation("dev.jdgarita.frnk:data-db-impl")                    // databaseModule (DatabaseFactory)
    implementation("dev.jdgarita.frnk:data-prefs-impl")                 // prefsModule (KeyValueStore)
    implementation("dev.jdgarita.frnk:monetization-impl")               // revenueCatModule (or bind your own EntitlementProvider)
    // PostHog + Sentry arrive transitively through ui-app (frnkModules { observability(…) } installs them)
    // + any other impl modules you install
}
```

**4. Bootstrap in `Application.onCreate`:**
```kotlin
import dev.jdgarita.frnk.di.initializeFrnk
import dev.jdgarita.frnk.ui.app.frnkUiModules

// Explicit module list — what you don't pass is never in the graph. The Android overload
// also wires androidContext(...) and DatabaseContext.application for you.
initializeFrnk(
    context = this,
    modules = frnkUiModules() +                  // scaffold VMs (Home/Settings/Onboarding/bottom nav/shell)
        listOf(
            databaseModule, prefsModule,         // Room DatabaseFactory / KeyValueStore
            postHogAnalyticsModule(postHogConfig), sentryCrashReportingModule(sentryConfig), // mandatory pair
            revenueCatModule, revenueCatIdentityModule,   // EntitlementProvider + anonymous identity
            monetizationModule, paywallScaffoldModule,   // required by the Home and Settings scaffolds
        ) + listOf(hostDatabaseModule) + hostFeatureModules, // host-defined; see docs/HOST_INTEGRATION.md
)
```

> The toolkit owns the database factory, not the schema. The host owns its Room entities, DAOs and `@Database` (and applies the Room + KSP plugins in that module) and opens it with `databaseSingle<MyDb>("my.db")` in `hostDatabaseModule` — see [`docs/HOST_INTEGRATION.md`](docs/HOST_INTEGRATION.md) for the full pattern.

For iOS, there is no prebuilt toolkit framework: the host adds a small KMP shared module that `api()`-depends on the frnk modules it uses and bundles them into its own umbrella `XCFramework` — the demo's `DemoKit` (`demo/shared/build.gradle.kts`) is the worked example, and [`docs/HOST_INTEGRATION.md`](docs/HOST_INTEGRATION.md) §6 has the recipe.

> ⚠️ The consumer iOS Xcode project must bring in the `Sentry` and `PostHog` SDKs via SPM. The umbrella framework defers their symbol resolution via `-undefined dynamic_lookup`. Do **not** add the `RevenueCat` Swift package: purchases-kmp 4.x already bundles purchases-ios in your framework, and a second copy crashes the app at launch.

## ⚙️ Setup

The toolkit itself has no required secrets beyond the build-time `POSTHOG_API_KEY` (see below) — the RevenueCat client and the Sentry DSN are supplied by the host app at runtime, not baked into frnk.

`local.properties` is gitignored and needs two values: `sdk.dir`, which Android Studio writes on first open, and `POSTHOG_API_KEY`, without which `:analytics-posthog` does not build (the `POSTHOG_API_KEY` env var or `-PPOSTHOG_API_KEY=` also work). From the CLI, copy the template:

```bash
cp local.properties.example local.properties   # then set sdk.dir and POSTHOG_API_KEY
```

Demo apps (the internal smoke harnesses) additionally need:
- **Both:** `SENTRY_DSN` — in `local.properties` for Android; for iOS copy
  `demo/ios-app/Configuration/Secrets.xcconfig.template` to `Secrets.xcconfig` (gitignored) and fill it in.
  (No separate PostHog key: the one above is compiled into frnk, and every app reports to that project.)

## 🔧 Common commands

```bash
./gradlew compileAndroidMain                          # fast compile-only check across every shared module (the standard pre-push gate)
./gradlew :demo-android:compileDebugKotlin            # compile the demo harness
./gradlew testAndroidHostTest                         # commonTest + androidHostTest across all KMP modules
./gradlew :data-prefs-api:testAndroidHostTest         # run a single module's tests
./gradlew ktlintFormat                                # auto-fix style (also runs from the pre-commit hook)
./gradlew assemble                                    # full build of every target
./gradlew :demo-shared:assembleDemoKitDebugXCFramework    # produce DemoKit.xcframework (iosDemoApp consumes this)
./gradlew clean
```

> Under the AGP 9 KMP-Android plugin (`com.android.kotlin.multiplatform.library`), the per-module compile task is `compileAndroidMain` — `compileDebugKotlinAndroid` is the AGP 8 name and no longer exists for KMP-Android modules. The host unit-test task is likewise `testAndroidHostTest` (not `testDebugUnitTest`), and a module only gets it after opting in with `kotlin { android { withHostTest {} } }`. The demo app is a plain `com.android.application`, so it keeps `compileDebugKotlin` / `testDebugUnitTest`.

Shared constants live in `gradle/libs.versions.toml` (there is no `buildSrc`): the `dev.jdgarita.frnk` group id is the `frnk-groupId` catalog entry (read via `libs.versions.frnk.groupId.get()` in build scripts, `findVersion("frnk-groupId")` in the convention plugin), and min/compile/target SDK live there too — read from the catalog rather than hardcoding. (The toolkit owns no Room schema — the demo's `DemoDatabase` applies the Room + KSP plugins inline in `demo/shared/build.gradle.kts`.)

## 🎨 Style: pre-commit hook

Ktlint is enforced via a **git pre-commit hook** at `.githooks/pre-commit`. It runs `./gradlew ktlintFormat` against staged Kotlin files and re-stages the fixes, so commits land already-formatted. CI runs `make lint` and fails on a violation, which catches commits made without the hook.

Installation is automatic: the root build registers `installGitHooks`, wired to `prepareKotlinBuildScriptModel`, so it runs on IDE sync. To install on a fresh checkout without opening the IDE: `./gradlew installGitHooks`. To bypass for one commit: `SKIP_KTLINT=1 git commit ...` or `git commit --no-verify`.

## 🏷️ Releases & versioning

Releases are cut as Git tags (`vMAJOR.MINOR.PATCH` or prerelease tags like `vX.Y.Z-alphaN`) on `main`. There are no published artifacts — downstream apps pin via submodule checkout (see above). [`docs/RELEASING.md`](docs/RELEASING.md) is the maintainer procedure in full and [`CHANGELOG.md`](CHANGELOG.md) is the history.

Pre-1.0 versioning policy: `0.x.0` may break API, `0.x.y` is additive/fix-only. Once `1.0.0` ships, standard SemVer applies. The current version is exposed at runtime as `dev.jdgarita.frnk.utils.Frnk.VERSION`.

### Cutting a release from the terminal

All `git` + [`gh`](https://cli.github.com), from the repo root, with every wanted change already merged to `main`.

**1. Validate.** Check that the `ci` run on `main` is green, then run the gates locally. CI does not cover iOS (see [CI](#-ci)), so a broken iOS build shows up only if you build the iOS demo yourself.

```bash
git checkout main && git pull --ff-only origin main
./gradlew compileAndroidMain :demo-android:compileDebugKotlin --parallel --build-cache
./gradlew testAndroidHostTest :demo-android:testDebugUnitTest --parallel --build-cache
```

**2. Pick the version.** Read the `## [Unreleased]` section of `CHANGELOG.md`: anything API-affecting under `Changed` / `Removed` means a `MINOR` bump while pre-1.0, otherwise `PATCH`. Confirm what actually shipped rather than trusting the CHANGELOG — a version can be written up, and even have `Frnk.VERSION` bumped, without ever being tagged:

```bash
git fetch origin --tags
git tag --sort=-v:refname | head -5
gh release list --limit 5
export VER=0.3.1          # every command below reads $VER
```

**3. Write the release commit on a branch.** `main` is protected — a direct push is rejected — so the bookkeeping commit goes through a PR like any other change. Two files:

- `frnk/core/util/src/commonMain/kotlin/dev/jdgarita/frnk/utils/Frnk.kt` → `VERSION = "$VER"`. `release.yml` hard-fails when this disagrees with the tag.
- `CHANGELOG.md` → rename `## [Unreleased]` to `## [$VER] - YYYY-MM-DD`, drop that version's empty `### …` subsections, add a fresh empty `## [Unreleased]` above it, and update the link refs at the bottom (point `[Unreleased]` at `compare/v$VER...HEAD` and add `[$VER]: …/releases/tag/v$VER`).

```bash
git switch -c "release/v$VER"
git add CHANGELOG.md frnk/core/util/src/commonMain/kotlin/dev/jdgarita/frnk/utils/Frnk.kt
git commit -m "Release v$VER"
git push -u origin "release/v$VER"
gh pr create --base main --title "Release v$VER" --body "Cuts v$VER — see CHANGELOG.md."
```

**4. Merge it.** The `main` ruleset requires one **code-owner approval** (and re-approval after any further push), so a plain `gh pr merge` from the author will bounce until someone reviews it or an admin bypasses:

```bash
gh pr merge --squash --delete-branch      # --merge / --rebase are allowed too
git checkout main && git pull --ff-only origin main
```

**5. Tag the merged commit — last, and as its own push.**

```bash
git log --oneline -1                    # this is the commit to tag
git tag -a "v$VER" -m "v$VER"
git push origin "v$VER"
git branch --contains "v$VER"           # must print main
```

> **Tag after the merge, on its own push.** Two traps, both hit while cutting `v0.3.1`:
>
> - `git push origin main "v$VER"` is **not atomic** — if the ruleset rejects `main`, the tag lands anyway, `release.yml` fires, and you get a published Release for a commit on no branch.
> - Tagging the pre-merge commit does not survive a **squash** merge, which rewrites the SHA. The tree is identical, so a consumer who pinned it gets the right code, but the tag points at an orphan and `git branch --contains` comes back empty.

**6. Watch the release land.** `release.yml` fires on the `v*` tag push, verifies `Frnk.VERSION` against the tag, extracts the matching `## [$VER]` CHANGELOG section as the release body, and marks any hyphenated version (`-alpha1`, `-rc1`) as a prerelease:

```bash
gh run watch "$(gh run list --workflow release.yml --limit 1 --json databaseId --jq '.[0].databaseId')"
gh release view "v$VER" --web
```

**7. Bump the consumers.** A release is only real once a host pins it — in a downstream app, checking out the tag inside the submodule is what records the new gitlink:

```bash
cd frnk && git fetch --tags && git checkout "v$VER" && cd ..
git add frnk && git commit -m "Pin frnk to v$VER"
```

### Undoing a bad tag

For a tag on the wrong commit, or a `Frnk.VERSION` mismatch that failed the workflow: delete the release and the tag on both ends, fix, re-cut. Tags are outside the ruleset, so none of this needs a PR — but anyone who already pinned the tag keeps the old commit, so prefer a new patch version once a release has been out for more than a moment.

```bash
gh release delete "v$VER" --yes         # only if the workflow got far enough to publish one
git push origin ":refs/tags/v$VER"
git tag -d "v$VER"
```

## 💖 Sponsor

If frnk saves you time, consider [sponsoring the project on GitHub](https://github.com/sponsors/jdgarita). Sponsorships fund ongoing maintenance, releases, and new modules.

## 🧪 CI

**`ci.yml`** runs `make compile`, `make lint` and `make test` on every pull request and on every push to `main`. It needs no secrets, so it also works for pull requests from forks: the PostHog key it builds with is a placeholder. **It does not cover iOS.** Two more workflows exist: **`release.yml`** (fires on a `v*` tag push to publish the GitHub Release or prerelease — see [`docs/RELEASING.md`](docs/RELEASING.md)) and an on-demand `@claude` assistant (`claude.yml`). Branch protection and PRs are enforced on `main` (one code-owner approval, no direct pushes).

**Validate locally before pushing:**

1. `make compile` (`./gradlew compileAndroidMain :demo-android:compileDebugKotlin`) — covers every shared module's `commonMain` + `androidMain` plus the demo harness
2. `make test` (`./gradlew testAndroidHostTest :demo-android:testDebugUnitTest`) — covers every shared module's `commonTest` + `androidHostTest` (KMP host tests run under `testAndroidHostTest`, not `testDebugUnitTest`) plus the demo app's unit tests

The pre-commit hook covers style locally. `assemble` is intentionally out of both gates, because downstream consumer builds cover it. `./gradlew allTests` is also available, but four modules skip their standalone iOS simulator test binaries. `analytics-posthog`, `crash-sentry` and `ui-app` skip them because those binaries have no Xcode target to supply the PostHog and Sentry SDKs. `monetization-impl` skips them because purchases-kmp bundles RevenueCat's Swift SDK, and the link does not find the Swift compatibility libraries it needs. Their common tests still run through `testAndroidHostTest`.

Validate the native Apple linkage of those modules through the demo host, which links Sentry and PostHog through SwiftPM:

```bash
./gradlew :demo-shared:assembleDemoKitDebugXCFramework
xcodebuild build \
  -project demo/ios-app/iosDemoApp.xcodeproj \
  -scheme iosDemoApp \
  -destination 'generic/platform=iOS Simulator' \
  CODE_SIGNING_ALLOWED=NO
```

The SDK-backed and `*-impl` modules ship `commonTest` coverage, except `data-db-impl`, which has no tests of its own (the demo's Room round-trip test opens its database directly). The **design system** is tested too: `ui-components` carries Compose UI tests for its highest-value atoms (for example `FrnkSwitch`, `FrnkSegmentedControl` and `FrnkTopAppBar`'s search mode) that drive a real composition with `runComposeUiTest` and assert the semantics tree. They run as JVM host tests under **Robolectric** (`GraphicsMode.LEGACY`, no device needed) from an `androidHostTest` source set, so they gate in the same `testAndroidHostTest` step — see `frnk/ui/components/CLAUDE.md`.
