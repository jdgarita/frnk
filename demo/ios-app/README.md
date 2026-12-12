# iosDemoApp

Internal smoke harness for the Frnk toolkit on iOS. Mirrors `demo-android` —
renders the same Compose-Multiplatform `FrnkDemoApp` from `:demo-shared` and
exercises the MVI engine + `FeatureGate` via fakes.

## Architecture

| Piece | Where |
|---|---|
| Compose UI, MVI ViewModel, Koin module, fakes | `:demo-shared` (commonMain) |
| Swift entry point for Compose | `:demo-shared` (iosMain) `MainViewController()` |
| Framework | `DemoKit.xcframework` (`./gradlew :demo-shared:assembleDemoKitDebugXCFramework`) |
| Xcode app | This folder |

`DemoKit.xcframework` exports the toolkit's **`*-api`** modules plus
`:ui-theme`/`:ui-components`/`:ui-scaffolds` + `:ui-bottom-nav` + `:ui-app`. Its common surface carries
no *optional* SDK-backed `*-impl` module. It uses three native SDKs: Sentry and PostHog, supplied by this
app via SPM under `dynamic_lookup`, and RevenueCat, which is bundled inside DemoKit:
- **Sentry + PostHog** — the toolkit's **mandatory** crash-reporting and analytics providers
  (`sentryCrashReportingModule` / `postHogAnalyticsModule`, carried by `:ui-app` for every host),
  installed by `DemoSdksKt.bootstrapDemoKoinWithSdks()` from the keys in
  `Configuration/Secrets.xcconfig` (below). **The DSN and API key are required** — the demo is a real
  host, there is no logging fake, and a blank value fails at bootstrap with a message naming it.
- **RevenueCat** (`iosMain` only) — the paywall runs against the RevenueCat **Test
  Store** (real `RevenueCatEntitlementProvider` + `revenueCatIdentityModule`, parity with
  `demo-android`), through the same `bootstrapDemoKoinWithSdks(...)` call.

So this app links the **native Sentry + PostHog SDKs** (added via SPM, below). RevenueCat needs no
package: purchases-kmp 4.x bundles purchases-ios inside DemoKit. There is
**no Firebase on iOS**: nothing in DemoKit's iOS path reads it (identity comes from RevenueCat; the
toolkit has no remote config), so the project carries no `firebase-ios-sdk` package and no
`GoogleService-Info.plist`.

For apps that need real backends, build your own umbrella XCFramework over the frnk
modules you use (this demo's `DemoKit` is the worked example) and follow the
integration notes in `docs/HOST_INTEGRATION.md` §6.

## RevenueCat setup (one-time, for the paywall)

The paywall runs against the RevenueCat **Test Store** — no App Store Connect / sandbox
tester needed. **Don't add the `purchases-ios` Swift package**: purchases-kmp 4.x already bundles
purchases-ios inside DemoKit, and a second copy crashes the app at launch in `Purchases.init`.

Put the Test Store `test_` API key in `Configuration/Secrets.xcconfig` as `REVENUECAT_API_KEY` (see
below). It is the public key of the `frnk-demo` project; use your own key, products and offering for
a different store.

`Purchases.configure(...)` runs inside the Kotlin bootstrap helper — no Swift configure call needed.

## Sentry + PostHog setup (one-time)

Both packages are already declared in `iosDemoApp.xcodeproj` (`sentry-cocoa` 9.35.x, product
`Sentry`; `posthog-ios` 4.2+, product `PostHog`) — Xcode 26 or later resolves them on first open. Keys follow
Faint's approach — an xcconfig, not Swift constants:

```bash
cp demo/ios-app/Configuration/Secrets.xcconfig.template demo/ios-app/Configuration/Secrets.xcconfig
# then fill in SENTRY_DSN — the same frnk-demo value local.properties holds. No PostHog key: it ships inside frnk.
```

`Configuration/Config.xcconfig` (tracked, the target's base configuration) does
`#include? "Secrets.xcconfig"` (gitignored), `Info.plist` forwards each value as `$(KEY)`, and
`bootstrapDemoKoinWithSdks()` reads them from `NSBundle` at launch. **The DSN is required**: with no
`Secrets.xcconfig` it expands empty and the Kotlin config fails at launch naming the key. PostHog needs
nothing here — every frnk app reports to the one toolkit-wide project (`FrnkPostHogProject`).
xcconfig treats `//` as a comment, so URLs are written `https:/$()/…` (see the template). Sentry
installs its own unhandled-Kotlin-exception hook, so no extra native wiring is needed.

## Run

1. Build the framework once from the repo root: `make xcframework` for Debug, or
   `./gradlew :demo-shared:assembleDemoKitReleaseXCFramework` for Release and for Profile, which uses the
   Release configuration. Do this on a clean checkout, after `make clean`, and before the first build of the
   other configuration. Xcode refuses to start a build while the `DemoKit.xcframework` of that configuration
   is missing.
2. `xed iosDemoApp.xcodeproj`
3. Select an iPhone simulator (or a device) and ⌘R

If Xcode still says "There is no XCFramework found at ..." after you built it, delete the project's
DerivedData folder, or pass a new `-derivedDataPath` to `xcodebuild` for command-line builds.

While the framework for the configuration exists, one Xcode build contains the current Kotlin code. The app
depends on the aggregate target `BuildDemoKit`, whose script runs Gradle on every build and declares the
XCFramework as its output, so Xcode copies and links the framework after Gradle finishes. Debug builds use
the debug framework and Release builds use the release one. Keep the script out of the app target: see
"Xcode build phases" in `docs/HOST_INTEGRATION.md`.

## Testing the iOS crash → Sentry

1. Run the app, go to the **Analytics & Crash** section, tap **Force crash (unhandled)**.
2. The app terminates (an uncaught Kotlin exception → Sentry's unhandled-exception hook).
3. **Relaunch the app** — Sentry uploads the pending report on the next launch.
4. Open the Sentry project the DSN belongs to; the crash appears within a few minutes. For
   readable **Kotlin** stack frames, the build's dSYM must be uploaded (`sentry-cli debug-files
   upload`, see `docs/HOST_INTEGRATION.md` §6); otherwise the event still shows but with native
   frames only.

## What the demo demonstrates

- Compose Multiplatform UI rendered inside SwiftUI via
  `UIViewControllerRepresentable` (`ComposeViewController.swift`).
- MVI effects (`DemoHomeEffect.Toast`, `DemoHomeEffect.Navigate`) handled in shared Compose code; toasts
  are drawn by `DemoMessageOverlay`, so Swift handles no effects.
- Theming via a `FrnkThemeConfig` demo palette (applied through `:ui-app`'s `FrnkApp`/`FrnkTheme`) —
  the same palette Android uses, defined once in `:demo-shared` commonMain.
- `FeatureGate` exercised against the **real** RevenueCat Test Store provider (offerings,
  sandbox purchase, restore) — plus the frnk-owned **god mode** override (the
  **God mode** button on the Home tab), which forces Pro independent of RevenueCat.
