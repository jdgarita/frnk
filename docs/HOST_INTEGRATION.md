# Host App Integration

`frnk` is a Kotlin Multiplatform toolkit consumed by host apps as a Gradle composite build
(`includeBuild("../frnk")` in the host's `settings.gradle.kts`). The toolkit ships interfaces and a
design system; the host owns the application, wires impls, overrides tokens, and extends the DI graph.

This is the single canonical host-integration guide. `docs/ARCHITECTURE.md` is the module graph; this
doc is the recipe. (The former `HOST_ALIGNMENT.md` was folded in here — §7–§10 below.)

## 0. Module coordinates

Hosts depend on the individual modules they use — there is no aggregator. Every host build script,
Android or KMP, uses the Maven coordinate `"dev.jdgarita.frnk:<name>"` with no version (composite-build
substitution matches by group:name). The accessor column is for frnk's own build only: Gradle generates
`projects.<accessor>` from the `settings.gradle.kts` of the build that uses it, so a host that
`includeBuild`s frnk does not get these accessors. `settings.gradle.kts` is the source of truth for
names → dirs.

| Module | Coordinate (`dev.jdgarita.frnk:`) | Accessor | Purpose |
| --- | --- | --- | --- |
| `:core-di` | `core-di` | `projects.coreDi` | Bootstrap: `initializeFrnk(modules, validate, validator)` + `requireFrnkKoin()`. |
| `:shared-utils` | `shared-utils` | `projects.sharedUtils` | Root utils: coroutines, datetime, `AppResult`, `PlatformInfo`, `Frnk.VERSION`. |
| `:core-mvi` | `core-mvi` | `projects.coreMvi` | MVI engine (`MviViewModel`, `UiText`). No composables and no Compose compiler plugin; the Compose runtime artifact arrives transitively. |
| `:core-nav` | `core-nav` | `projects.coreNav` | Navigation3 contract (`FrnkTabRoute` / `FrnkRootRoute`, back-stack helpers). No composables and no Compose compiler plugin; the Compose runtime artifact arrives transitively. |
| `:core-platform` | `core-platform` | `projects.corePlatform` | SDK-free camera, image, settings, and maps host-service contracts. |
| `:haptics` | `haptics` | `projects.haptics` | `HapticFeedback`/`HapticType` contract + multihaptic engine. |
| `:ui-theme` | `ui-theme` | `projects.uiTheme` | `FrnkTheme` + tokens (compose-unstyled). |
| `:ui-components` | `ui-components` | `projects.uiComponents` | `Frnk*` atoms / molecules / organisms, and the contracts that let a host replace the button and the text (§9.2). |
| `:ui-scaffolds` | `ui-scaffolds` | `projects.uiScaffolds` | Page templates + Compose MVI/nav bindings. |
| `:ui-bottom-nav` | `ui-bottom-nav` | `projects.uiBottomNav` | Adaptive bottom nav + `FrnkNestedNavScaffold` (the multiple-back-stack tabbed scaffold). **Sole Material3 module.** |
| `:ui-app` | `ui-app` | `projects.uiApp` | `FrnkApp` + `frnkUiModules()` + `frnkModules { }` builder + `Koin::validateFrnkBootstrap`/`checkFrnkModules()` (§4.1). The app-root apex. |
| `:data-db-api` | `data-db-api` | `projects.dataDbApi` | Room `DatabaseFactory` seam + `databaseSingle` (toolkit owns no schema). |
| `:data-db-impl` | `data-db-impl` | `projects.dataDbImpl` | Platform locations + bundled SQLite driver → `databaseModule`. |
| `:data-prefs-api` | `data-prefs-api` | `projects.dataPrefsApi` | `KeyValueStore` + typed `Preference<T>`. |
| `:data-prefs-impl` | `data-prefs-impl` | `projects.dataPrefsImpl` | multiplatform-settings → `prefsModule`. |
| `:analytics-api` | `analytics-api` | `projects.analyticsApi` | `AnalyticsTracker`/`CrashReporter` contracts (no no-op). |
| `:analytics-posthog` | `analytics-posthog` | `projects.analyticsPosthog` | PostHog `AnalyticsTracker` → `postHogAnalyticsModule(config)`. Mandatory; `:ui-app` carries it. |
| `:crash-sentry` | `crash-sentry` | `projects.crashSentry` | Sentry `CrashReporter` → `sentryCrashReportingModule(config)`. Mandatory; `:ui-app` carries it. |
| `:identity-api` | `identity-api` | `projects.identityApi` | SDK-free `AnonymousIdentityProvider` contract (bound by `revenueCatIdentityModule`, `:monetization-impl`). |
| `:camera` | `camera` | `projects.camera` | api-only no-op scaffold → `cameraModule` (no impl yet). |
| `:permissions` | `permissions` | `projects.permissions` | api-only no-op scaffold → `permissionsModule` (no impl yet). |
| `:local-notifications-api` | `local-notifications-api` | `projects.localNotificationsApi` | `LocalNotificationScheduler` contract (schedule / cancel / permission). |
| `:local-notifications-impl` | `local-notifications-impl` | `projects.localNotificationsImpl` | WorkManager (Android) / `UNUserNotificationCenter` (iOS) → `localNotificationsModule`. |
| `:app-review-api` | `app-review-api` | `projects.appReviewApi` | `AppReviewRequester` contract (the store's in-app review prompt). `:ui-scaffolds` carries it. |
| `:app-review-impl` | `app-review-impl` | `projects.appReviewImpl` | Play In-App Review (Android) / StoreKit (iOS) → `appReviewModule`. |
| `:monetization-api` | `monetization-api` | `projects.monetizationApi` | `EntitlementManager`/`FeatureGate` → `monetizationModule`. |
| `:monetization-impl` | `monetization-impl` | `projects.monetizationImpl` | RevenueCat `EntitlementProvider` → `revenueCatModule`. |
| `:shared-monetization-ui` | `shared-monetization-ui` | `projects.sharedMonetizationUi` | Paywall UI + `paywallScaffoldModule` + `rememberFrnkSettingsHandler`. |

(`:demo-shared` / `:demo-android` and the `iosDemoApp` Xcode target are internal smoke harnesses —
never host-consumable.)

## 1. Bring your own Room schema

The toolkit owns the **database factory** (`DatabaseFactory`, `:data-db-api`, bound by
`databaseModule` from `:data-db-impl`), never a schema. Your entities, DAOs and `@Database` class
live in a module of yours, which applies the Room and KSP Gradle plugins — the toolkit cannot do
that for you (frnk offers no Room or KSP convention plugin), so the
schema-owning module's build script looks like this:

```kotlin
plugins {
    // … your KMP + Android plugins …
    alias(frnkLibs.plugins.androidx.room)
    alias(frnkLibs.plugins.ksp)
}

kotlin.sourceSets.commonMain.dependencies {
    api("dev.jdgarita.frnk:data-db-api")          // RoomDatabase + DatabaseFactory + databaseSingle
}

dependencies {
    add("kspAndroid", frnkLibs.androidx.room.compiler)
    add("kspIosArm64", frnkLibs.androidx.room.compiler)
    add("kspIosSimulatorArm64", frnkLibs.androidx.room.compiler)
}

room { schemaDirectory("$projectDir/schemas") }   // commit the exported schemas; review every bump

// Only if the module has `withHostTest {}` AND you run `check`/`lint` on it: AGP's host-test lint
// reads the KSP-generated dirs without depending on the task that writes them, and Gradle's task
// validation fails the build. (`testAndroidHostTest` alone never trips it.)
tasks
    .matching { it.name == "generateAndroidHostTestLintModel" || it.name == "lintAnalyzeAndroidHostTest" }
    .configureEach { dependsOn("kspAndroidHostTest") }
```

The database class is ordinary Room KMP — `@ConstructedBy` plus the `expect object` constructor
KSP fills in per target:

```kotlin
@Database(entities = [MyEntity::class], version = 1, exportSchema = true)
@ConstructedBy(MyDbConstructor::class)
abstract class MyDb : RoomDatabase() {
    abstract fun myDao(): MyDao
}

@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object MyDbConstructor : RoomDatabaseConstructor<MyDb> {
    override fun initialize(): MyDb
}
```

In your host app's DI graph, use the `databaseSingle` Koin helper (`:data-db-api`) — it resolves
the `DatabaseFactory`, opens the file at the platform location, applies the toolkit defaults (the
bundled SQLite driver, `Dispatchers.Default` as the query context) and registers the built
database as a `single<MyDb>`:

```kotlin
val hostDatabaseModule = module {
    databaseSingle<MyDb>("host.db")
    single<MyRepository> { RoomMyRepository(get<MyDb>().myDao()) }
}
```

(`demo/shared`'s `demoNotesModule` + `DemoDatabase` is the worked example.) The trailing lambda
adjusts the builder after the defaults — callbacks, a different query context, Room's own
`fallbackToDestructiveMigration` — and the raw long form stays valid for anything the helper
doesn't cover:

```kotlin
single<MyDb> { get<DatabaseFactory>().open<MyDb>("host.db") { setQueryCoroutineContext(Dispatchers.IO) } }
```

**Where the file lives.** Android: `context.getDatabasePath(name)` (Room's own default). iOS:
`<Application Support>/<name>`. Both are what the blueprint host has shipped since its first
release, so a host moving onto the seam finds its existing data.

**Wipe-on-version-bump (pre-launch alternative to writing migrations).** Pass a `SchemaUpgrade` to drop
and recreate the database when your schema generation changes — no migration files:

```kotlin
databaseSingle<MyDb>("host.db", SchemaUpgrade.WipeOnVersionBump(4))
```

`version` is *your* schema generation counter (bump it on any schema-shape change; independent of the
`@Database(version = …)` Room tracks). When the value persisted for that db name differs from `version`
**and** a file already exists, the factory deletes the file (+ `-wal`/`-shm`) before Room opens it, then
records the new version. The factory persists the version through the host's `KeyValueStore`, so
**`WipeOnVersionBump` requires `prefsModule`** in the graph (it throws otherwise). The default
`SchemaUpgrade.None` opens the file as-is and leaves migrations to Room.

On Android, before `startKoin { ... }`, point the toolkit at your `Application` context
(`DatabaseContext` lives in `:core-di`, package `dev.jdgarita.frnk.di` — Room's builder and the
SharedPreferences-backed `KeyValueStore` both resolve through it):

```kotlin
DatabaseContext.application = applicationContext
```

(The Android `initializeFrnk(context, …)` overload in §4 does this for you.)

## 2. Override UI tokens (colors, typography, spacing, sizes, shapes, strings, icons)

Wrap your host's content in `FrnkTheme` with a `FrnkThemeConfig` (`:ui-theme`). Every design axis
has bundled defaults and is host-overridable through this single entry point. Every `Frnk*` atom
reads styling through `Theme[...]`, so per-token overrides take effect everywhere — supply only the
tokens you want to change (they merge over the defaults via `Map.plus`; host values win):

```kotlin
FrnkTheme(
    config = FrnkThemeConfig(
        lightColorOverrides = mapOf(colorPrimary to Brand.Primary, colorPrimaryContainer to Brand.Tint),
        darkColorOverrides  = mapOf(colorPrimary to Brand.PrimaryDark),
        textStyleOverrides  = mapOf(titleLarge to Brand.Title),
        fontFamily          = Brand.Inter,                 // restyle ALL text styles at once
        letterCaseOverrides = mapOf(textRoleSectionTitle to FrnkLetterCase.AsWritten), // section titles are uppercase by default
        shapeOverrides      = mapOf(shapeButton to RoundedCornerShape(8.dp)),
        spacingOverrides    = mapOf(
            spacingMd to 12.dp,                            // raw token: also moves the roles that follow it
            spacingCardPadding to 16.dp,                   // role token: moves only this one
        ),
        iconSizeOverrides   = mapOf(iconSizeMd to 28.dp),  // also moves iconSizeFab and iconSizeAppBar
        sizeOverrides       = mapOf(sizeControlHeight to 52.dp),
        opacityOverrides    = mapOf(opacityDisabled to 0.5f),
        stringOverrides     = mapOf(stringUpgrade to "Go Pro"),
        iconOverrides       = mapOf(iconBack to Brand.Icons.Back),
    ),
) {
    MyAppContent()
}
```

`FrnkApp` wraps `FrnkTheme` for you, with the `AppearanceController`-driven light/dark palette. Pass your
host token overrides straight through its `themeConfig: FrnkThemeConfig` parameter (§8) — `FrnkApp` hands it
to the `FrnkTheme` it owns, so the whole app picks them up (default `FrnkThemeConfig.Default` leaves the
bundled palette unchanged). Only hosts that hand-wire the nav primitives without `FrnkApp` wrap their own
`FrnkTheme(config) { … }`.

**Raw tokens and role tokens.** A raw token is a step on a scale (`spacingMd`, `titleLarge`). A role token
names a use (`spacingCardPadding`, `textRoleTitle`) and follows one raw token. frnk's text and buttons read
roles. Override the raw token to move every role that follows it, or the role to move only that one. A role's
own override wins. In the example, `spacingMd to 12.dp` moves `spacingScreenEdge` too, and
`titleLarge to Brand.Title` restyles `textRoleTitle`.

| Raw token | Roles that follow it |
| --- | --- |
| `displayLarge` | `textRoleDisplay` |
| `headlineLarge` | `textRoleScreenTitle` |
| `headlineMedium` | `textRoleHeroTitle` |
| `headlineSmall` | `textRoleModalTitle` |
| `titleLarge` | `textRoleTitle` |
| `titleMedium` | `textRoleCardTitle`, `textRoleRowTitle`, `textRoleMetric` |
| `titleSmall` | `textRoleSubtitle` |
| `bodyLarge` | `textRoleBody` |
| `bodyMedium` | `textRoleBodySecondary` |
| `bodySmall` | `textRoleCaption` |
| `labelLarge` | `textRoleButtonLabel` |
| `labelMedium` | `textRoleSectionTitle`, `textRoleButtonLabelCompact` |
| `labelSmall` | `textRoleFootnote`, `textRoleEyebrow` |
| `spacingMd` | `spacingScreenEdge`, `spacingCardPadding` |
| `spacingLg` | `spacingModalGutter`, `spacingSectionGap` |
| `spacingSm` | `spacingItemGap`, `spacingRowIconGap` |
| `spacingXs` | `spacingSectionHeaderGap`, `spacingInlineIconGap` |
| `spacingXxs` | `spacingTitleDetailGap` |
| `shapeMedium` | `shapeButton`, `shapeCard` |
| `shapeSmall` | `shapeTextField` |
| `shapeLarge` | `shapeBottomSheet` |
| `iconSizeSm` | `iconSizeButton` |
| `iconSizeMd` | `iconSizeFab`, `iconSizeAppBar` |
| `iconSizeXxl` | `iconSizeEmptyState` |

frnk's own components do not read `spacingScreenEdge`, `shapeTextField`, `iconSizeFab`, `iconSizeAppBar` or
`iconSizeEmptyState`. They are there for your screens.

Three maps have rules of their own:

- **`letterCaseOverrides`** takes text role tokens only. A raw token such as `labelMedium` has no effect in it.
- **`sizeOverrides`** sets `sizeControlHeight` and `sizeControlHeightCompact` (the two button heights),
  `sizeTouchTarget` (the smallest click area of a button), `sizeBorder` (the outline of buttons and paywall
  cards) and `sizeRowMinHeight` (a `FrnkListRow` while it loads). `sizeTouchTarget` can be raised, but it stays
  at 48 dp or more.
- **`opacityOverrides`** sets `opacityDisabled`, how much a disabled control fades. Values are clamped to 0 to 1.

To change how a button or a text is drawn, and not only its values, see
[Replacing a component](#92-replacing-a-component).

**Language.** The string axis is language-aware: the toolkit ships default catalogs per `FrnkLanguage`
(English + Spanish today), and `FrnkTheme` picks the catalog from `FrnkThemeConfig.language` — or, when
that is `null` (the default), from the device language (`systemFrnkLanguage()`). Your `stringOverrides`
are applied on top and always win per token, so override values should already be in the language you
want shown. A host with an in-app language selector persists its choice and passes
`FrnkThemeConfig(language = …)`; the theme re-reads the config every composition, so switching re-renders
all toolkit copy immediately. A missing translation in a non-English catalog falls back to English per
token, never to a blank. Billing errors surface through the same axis: `PaywallViewModel` maps
`MonetizationError` to the `stringError*` tokens (`MonetizationError.toStringSource()`), so never render
`AppError.message` directly — it is the enum's English diagnostic. RevenueCat hosts localize the offline
paywall fallback and the savings badge through `RevenueCatConfig`. That copy is the host's, not the
toolkit's. Both fields are suspend lambdas, called on each fetch, so they can read localized resources:

```kotlin
// In a host module listed after revenueCatModule, so it replaces the default config.
single {
    RevenueCatConfig(
        paywallFallback = {
            ProMetadata(title = "Acme Pro", subtitle = "Everything, unlocked.", benefits = emptyList())
        },
        savingsBadgeTemplate = { "Save %1\$d%" }   // keep the %1$d placeholder; `\$` stops Kotlin interpolation
    )
}
```

**Custom icon pack.** The toolkit ships a default Lucide-backed icon registry (`iconBack`, `iconClose`,
`iconSearch`, `iconNavSettings`, …). A host overrides any or all of them — **or adds brand-specific icons** —
through `iconOverrides`. `Theme[icons][token]` resolves overrides transparently at every call site, so
atoms don't know or care whether an icon is a Lucide default or a host glyph. Hosts that never reference
Lucide icons by name don't take the Lucide dependency at all.

```kotlin
FrnkThemeConfig(
    iconOverrides = mapOf(
        iconBack     to MyIcons.ChevronLeft,   // override a generic default with a brand glyph
        iconUpgrade  to MyIcons.Crown,
        myBrandToken to MyIcons.Rocket,        // brand-only token the host declares itself
    ),
)
```

## 3. Map routes to Compose screens

The toolkit ships **two** `@Serializable sealed interface … : NavKey` route catalogues (`:core-nav`):
**`FrnkTabRoute`** keys the **nested/tab** stack — the fixed three tabs (`Home`, `Settings`, `Custom`) — and
**`FrnkRootRoute`** keys the **root** stack and owns the full-screen flows (`Onboarding`, `Paywall`, plus the
`Tab` shell). Reach for `FrnkRootRoute` for anything above the bottom bar. The host wires them itself:
register them on your `FrnkNavDisplay` `entryProvider` (or, with `FrnkApp` / `FrnkNestedNavScaffold` (§8), in
the Koin `navigation<Route> { … }` module you hand the scaffold) and drive navigation through the MVI effect
channel, mutating the host-owned `NavBackStack`:

```kotlin
// FrnkScreen consumes the VM's one-shot effects via its single-consumer onEffect:
FrnkScreen(
    viewModel = viewModel,
    arguments = MyArgs,
    onEffect = { effect ->
        when (effect) {
            is MyEffect.Navigate -> backStack.navigateTo(effect.route)   // route: NavKey
            MyEffect.Upgrade     -> backStack.navigateTo(FrnkRootRoute.Paywall)
            MyEffect.Back        -> backStack.back()
        }
    }
) { state -> /* render with Frnk* atoms */ }
```

See `docs/ARCHITECTURE.md` → Navigation for `frnkRootNavConfig(...)` / `frnkNestedNavConfig(...)` /
`rememberFrnkNavBackStack` / `FrnkNavDisplay` and the multiple-back-stack `FrnkNestedNavScaffold`.

## 4. Bootstrap Koin with an explicit module list

There is no backend/observability/monetization switch — the host passes exactly the toolkit
modules it wants to `initializeFrnk` (`:core-di`, package `dev.jdgarita.frnk.di`). Unwanted
capabilities are simply not installed, so their bindings never appear in the graph.

```kotlin
// Application.onCreate (Android). iOS calls the common overload (no context param).
initializeFrnk(
    context = this,
    modules = frnkUiModules() +                  // :ui-app — scaffold VMs (Home/Settings/Onboarding/BottomNav) + frnkShellModule (FrnkStackShell)
        listOf(
            databaseModule,                      // :data-db-impl — Room DatabaseFactory (bring your own schema, §1)
            prefsModule,                         // :data-prefs-impl — KeyValueStore (multiplatform-settings); monetizationModule needs it
            postHogAnalyticsModule(PostHogAnalyticsConfig(environment = env)),                // AnalyticsTracker — MANDATORY; key ships in frnk
            sentryCrashReportingModule(SentryCrashReportingConfig(dsn = BuildConfig.SENTRY_DSN, environment = env)), // CrashReporter — MANDATORY; YOUR Sentry project
            // Monetization stack. The Home and Settings scaffolds need it; you choose the provider and the identity:
            revenueCatModule,                    // :monetization-impl — EntitlementProvider
            revenueCatIdentityModule,            // :monetization-impl — AnonymousIdentityProvider (or your own binding)
            monetizationModule,                  // :monetization-api — EntitlementManager/FeatureGate
            paywallScaffoldModule,               // :shared-monetization-ui — paywall VM
            hapticsPreferenceModule("myapp.haptics.enabled"), // :haptics — persisted haptics switch (optional; needs prefsModule). FrnkApp and Settings pick it up (0.10.1)
            appReviewModule,                     // :app-review-impl — AppReviewRequester (optional; FrnkAppReviewPrompt needs it, §6)
        ) + hostModules,                         // your repositories, feature VMs, schema module — after the toolkit's
) {
    // extraConfig: Koin DSL escape hatch (logging, overrides).
    // allowOverride(true)  // lets a host module override a toolkit binding (e.g. a custom EntitlementProvider)
}
```

- **Host modules** go in the same list, **after** the toolkit's — so with `allowOverride(true)` a
  host can override a toolkit binding (a custom `DatabaseFactory`, a custom `EntitlementProvider`).
  The one exception is the observability pair: `frnkModules { }` installs PostHog + Sentry **last**,
  after your `modules(...)`, so a stray `AnalyticsTracker`/`CrashReporter` in a host module can never
  shadow them; on the raw list, keep the two provider modules last yourself.
- The Android overload also sets `DatabaseContext.application` and registers `androidContext(...)`,
  so the §1 context line is only needed if you bypass `initializeFrnk`.
- **Monetization is part of the standard graph. The provider is your choice.** The Home and Settings
  scaffold ViewModels require `ObserveProStatusUseCase`, which `monetizationModule` binds. They have no
  fallback without it.
  - **Another provider:** replace `revenueCatModule` with a module that binds your own
    `EntitlementProvider`, and keep `monetizationModule`. Keep `paywallScaffoldModule` if you show the
    toolkit's paywall. `revenueCatIdentityModule` needs RevenueCat, so also bind your own
    `AnonymousIdentityProvider`.
  - **`monetizationModule` needs a `KeyValueStore`** (it stores god mode), so install `prefsModule` or
    your own binding with it. `validateFrnkBootstrap` does not catch a missing one (§4.1).
  - **Opt-out:** only for a host that uses none of the Home scaffold, the Settings scaffold and the
    toolkit's paywall. It leaves out the four modules of the stack (`revenueCatModule`,
    `revenueCatIdentityModule`, `monetizationModule`, `paywallScaffoldModule`) and does not run
    `validateFrnkBootstrap`, which always reports a missing stack.
- **`appReviewModule` is optional.** Install it if you ask for [store reviews](#asking-for-a-store-review).
  With `frnkModules { }` (§4.1), pass it to `modules(...)`. `validateFrnkBootstrap` does not check it: without
  it, `FrnkAppReviewPrompt` fails with Koin's error when it is first shown. On Android, start Koin in
  `Application.onCreate`, because the module must see the first Activity resume.
- **Web purchases (RevenueCat Web Billing + Redemption Links).** A purchase made on the web reaches
  the phone as a one-time deep link, `rc-<rc-app-id>://redeem_web_purchase?redemption_token=…`
  (each RevenueCat *app* has its own scheme — copy it from the dashboard). The toolkit owns the
  redemption (`EntitlementManager.redeemWebPurchase(url)` → `AppResult<Boolean,
  WebPurchaseRedemptionError>`, `isPro` updated on success, `web_purchase_redeemed{result}` tracked)
  but **not** the plumbing: the host registers the scheme (an `android.intent.action.VIEW` +
  `BROWSABLE` intent filter on the launcher Activity with `launchMode="singleTop"`, forwarding
  `intent.data` from both `onCreate` and `onNewIntent`; `CFBundleURLTypes` in `Info.plist` plus
  SwiftUI's `.onOpenURL`) and hands the URL string through. Gate the call on `SyncAuthUseCase.identify()`
  first, exactly like a restore — the purchase attaches to whatever app user is current, and an
  offline launch may have left RevenueCat on its transient anonymous id. `Expired` carries the
  obfuscated address RevenueCat re-mailed a fresh link to; `NotARedemptionLink` means the URL was
  something else and is not tracked, so it is safe to route every incoming link through.
- **Observability is not optional.** Every host installs `postHogAnalyticsModule(PostHogAnalyticsConfig(environment = …))`
  and `sentryCrashReportingModule(SentryCrashReportingConfig(dsn = …, environment = …))` — the toolkit's only
  `AnalyticsTracker` / `CrashReporter` and there is no no-op; `frnkModules { observability(sentry = …) }` (§4.1)
  does it for you. **The host supplies only its Sentry DSN** (each app has its own Sentry project); the PostHog
  key is the toolkit's — every frnk app reports to one PostHog project, whose key ships in `:analytics-posthog`
  (`FrnkPostHogProject.API_KEY`, the default `PostHogAnalyticsConfig.apiKey`, generated at build time from
  `POSTHOG_API_KEY` in the **frnk checkout's** gitignored `local.properties` — never committed; see §7). A blank DSN throws at config
  construction, so wire it from your build config exactly as described in
  [Supplying per-app keys — the standard](#supplying-per-app-keys--the-standard). Never bind your
  own `AnalyticsTracker`/`CrashReporter`; inject the toolkit's (`koinInject<AnalyticsTracker>()`) for your
  app's own `trackCustom`/`screen`/`recordException`. There is no remote-config capability (retired 2026-09-22 — a host that needs one owns it outside frnk). `:camera` / `:permissions` are
  api-only scaffolds — install `cameraModule` / `permissionsModule` for their no-op defaults until a
  real impl ships.

**Identity is one slot, one binding.** `revenueCatIdentityModule` binds `AnonymousIdentityProvider`
over the RevenueCat app user id: a local read, no network, minted the moment the host calls
`Purchases.configure(...)` and persisted by the SDK across launches — the natural choice for an
accountless host on RevenueCat. The toolkit never calls `Purchases.logOut()`, so an install that once
identified RevenueCat with another id keeps it. It is the toolkit's only identity binding (the
Firebase-backed `firebaseIdentityModule` was retired on 2026-09-22); a host with its own account
system binds its own `AnonymousIdentityProvider` instead. Install exactly one (`frnkModules { identity
= … }` makes a second one unrepresentable; on the raw list, two would silently shadow each other). The API module contains no
SDK types, and no longer exposes a signed token — a backend credential is the host's concern.

**Propagating the identity.** `AnonymousIdentityProvider` only *produces* a uid. Everything that
*consumes* one — `AnalyticsTracker`, `CrashReporter`, `EntitlementProvider`, `EntitlementManager` —
implements `IdentitySource` (`suspend fun identify(id: String)`), and `SyncAuthUseCase` is what fans
the uid out to all of them. Call it once at bootstrap (best-effort, ignore the result) and again
wherever you must not proceed with an unsynced identity (gate on the `AppResult`). Crash reports then
carry the uid automatically, and Analytics gets it in the reserved User-ID field.

A telemetry sink failing **never** fails the sync — only the billing backend does — so an
unconfigured or unreachable sink degrades telemetry rather than blocking your app. Anonymous credentials normally persist across launches but are not recoverable after
uninstall or cleared app data unless the host later links the user to a durable account.

**iOS** (on launch, via a Kotlin bootstrap function your umbrella shared module exposes to Swift —
the common `initializeFrnk(modules)` overload, no context param):

```kotlin
fun bootstrapMyAppKit(): KoinApplication =
    initializeFrnk(modules = frnkUiModules() + databaseModule + prefsModule + /* … */ myAppModules)
```

After bootstrap, `FrnkApp(onSavedStateConfiguration, onNavigationModule)` (§8) is the app root. It injects
the `AppearanceController` from Koin, so if `initializeFrnk` didn't run, the first composition fails with
Koin's own "not started" error. For an error that names the missing call, call `requireFrnkKoin()`
(`:core-di`) before you compose `FrnkApp`.

### Supplying per-app keys — the standard

> **Claude: every frnk host follows this layout, Faint included. When scaffolding a new app, set it up
> exactly like this — no key constants in Kotlin or Swift, no placeholders in code.**

Which keys are whose:

| Key | Owner | Where it lives |
| --- | --- | --- |
| PostHog project API key | **the toolkit** — one PostHog project for every frnk app | `FrnkPostHogProject.API_KEY` (`:analytics-posthog`), **generated at build time** from `POSTHOG_API_KEY` in the frnk checkout's gitignored `local.properties` (`frnk/local.properties` in a host — copy `frnk/local.properties.example`; `-PPOSTHOG_API_KEY=` / the env var also work, e.g. on CI). The build fails without it. Never in host code, never committed. Apps are told apart by the SDK's `$app_namespace`/`$app_name`, debug vs release by the `environment` super property. |
| Sentry DSN | **each app** (its own Sentry project) | the host's build config, below |
| RevenueCat public SDK keys (`goog_…` / `appl_…` / `test_…`) | **each app, per platform** | the host's build config, below |

**Android** — the gitignored `local.properties` feeds `BuildConfig` (track a `local.properties.example`):

```kotlin
// app/build.gradle.kts
val localProperties = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}
android.defaultConfig {
    buildConfigField("String", "SENTRY_DSN", "\"${localProperties.getProperty("SENTRY_DSN", "")}\"")
    buildConfigField("String", "REVENUECAT_API_KEY", "\"${localProperties.getProperty("REVENUECAT_ANDROID_API_KEY", "")}\"")
}
// Application.onCreate: SentryCrashReportingConfig(dsn = BuildConfig.SENTRY_DSN, environment = if (BuildConfig.DEBUG) "debug" else "release")
```

**iOS** — an xcconfig pair, forwarded through `Info.plist`, read by the Kotlin bootstrap:

```
<app>/Configuration/Config.xcconfig            tracked; the app target's base configuration (Debug + Release)
<app>/Configuration/Secrets.xcconfig           gitignored; the real values
<app>/Configuration/Secrets.xcconfig.template  tracked; blank values + comments
```

```
// Config.xcconfig — `#include?`, not `#include`: a fresh clone still configures and builds,
// the keys expand empty, and the Kotlin config fails at launch naming the missing one.
#include? "Secrets.xcconfig"
```

```
// Secrets.xcconfig — xcconfig treats "//" as a comment, so URLs split the slashes with "$()":
SENTRY_DSN = https:/$()/<key>@<org>.ingest.sentry.io/<project>
REVENUECAT_API_KEY = appl_…
```

```xml
<!-- Info.plist -->
<key>SENTRY_DSN</key>          <string>$(SENTRY_DSN)</string>
<key>REVENUECAT_API_KEY</key>  <string>$(REVENUECAT_API_KEY)</string>
```

```kotlin
// umbrella module, iosMain — the bootstrap Swift calls; an unexpanded "$(…)" counts as blank
private fun infoPlistValue(key: String): String {
    val raw = (NSBundle.mainBundle.objectForInfoDictionaryKey(key) as? String).orEmpty().trim()
    return if (raw.startsWith("$(")) "" else raw
}
fun bootstrapMyAppKit(): KoinApplication =
    initializeFrnk(modules = frnkModules {
        observability(sentry = SentryCrashReportingConfig(dsn = infoPlistValue("SENTRY_DSN"), environment = env))
        // …
    })
```

Set the base configuration in the pbxproj (`baseConfigurationReference = <Config.xcconfig file ref>` on
the target's Debug and Release `XCBuildConfiguration`s, or Xcode → project → Info → Configurations) and
add `Configuration/Secrets.xcconfig` to `.gitignore`. The demo is the worked example of exactly this
layout: `demo/android-app/build.gradle.kts` + `DemoApplication.kt` (Android) and
`demo/ios-app/Configuration/*` + `Info.plist` + `demo/shared`'s `DemoSdks.kt` (iOS).

### 4.1 Optional: the `frnkModules { }` builder + `validate = true`

The explicit list above stays the canonical path. Two **additive** opt-ins (both in `:ui-app`) remove the
two footguns it leaves to host discipline:

```kotlin
initializeFrnk(
    context = this,
    modules = frnkModules {
        observability(sentry = SentryCrashReportingConfig(dsn = BuildConfig.SENTRY_DSN, environment = env))
                                                      // mandatory — build() throws without it; PostHog derives from it
        monetization(provider = revenueCatModule)     // bundles monetizationModule + paywallScaffoldModule
        identity = revenueCatIdentityModule           // single slot; or your own AnonymousIdentityProvider module
        modules(databaseModule, prefsModule, *hostModules.toTypedArray())
    },
    validate = true,
    validator = Koin::validateFrnkBootstrap,
)
```

- **`frnkModules { }`** assembles the list. `observability(sentry = …)` is mandatory and installs the toolkit's
  PostHog + Sentry pair (you never import a provider module or hold a PostHog key): the `postHog` parameter is
  optional and defaults to `PostHogAnalyticsConfig(environment = sentry.environment)` on the toolkit-wide project —
  pass it only to tune a flag (`debug`, `optOut`, …), or `host` for [a reverse proxy](#42-sending-posthog-events-through-a-reverse-proxy); `identity` is a single slot (unset until you
  choose), so installing two identity bindings — the silent-shadowing footgun — is **unrepresentable**; `monetization(provider)` also installs `monetizationModule` and
  `paywallScaffoldModule`, so you can't forget them (you still add `prefsModule` yourself); `frnkUiModules()` is always included. The other impl
  `val`s (`revenueCatModule`, `revenueCatIdentityModule`, …) you still import yourself and assign to a slot.
- **`validate = true` + `validator = Koin::validateFrnkBootstrap`** runs a post-`startKoin` check that throws a
  message naming the exact missing module (one analytics, one crash-reporting, the monetization
  stack the Home and Settings scaffolds need and the `AnonymousIdentityProvider` it reads). This catches the *missing-module* footgun on **either** path — it works with a raw
  `initializeFrnk(modules = …)` list too. Note it runs after start, so it can detect a *missing* module but **not**
  a *duplicate* one (two bindings for one slot collapse to one) — that's what the builder's single slots
  prevent. It never checks `KeyValueStore` or `DatabaseFactory`. `monetizationModule` does need a
  `KeyValueStore`, so install `prefsModule` with it: a definition that exists but cannot be built counts as
  bound, so validation passes and the app crashes when a screen first resolves the stack. A missing
  `EntitlementProvider` is hidden in the same way.

### 4.2 Sending PostHog events through a reverse proxy

Skip this if events go straight to PostHog Cloud. PostHog's managed reverse proxy needs no change either.
If `PostHogAnalyticsConfig.host` (or `POSTHOG_HOST`) is your own proxy, it must:

- **Serve `/i/v1/analytics/events`.** The SDKs do not fall back to the old `/batch`. On a 404 they keep
  retrying, and events stay queued until a full queue (1000 events) evicts the oldest.
- **Forward these request headers unchanged:** `Authorization`, every `PostHog-*` header, `Content-Type`,
  `Content-Encoding` and `User-Agent`. Without `Authorization` PostHog answers 401, without the others 400,
  and the events are lost. A proxy built from PostHog's guides before 2026-10-29 strips `Authorization`, so
  update it from the [current guide](https://posthog.com/docs/advanced/proxy).
- **Send the client's IP in `X-Forwarded-For`.** Otherwise PostHog geolocates every event to the proxy.
- **Return PostHog's status, body and `Retry-After` unchanged.** A 2xx response with another body loses the
  events.
- **Not redirect,** except with a 307 or 308 to the same scheme, host and port. Any other redirect loses the
  events.
- **Accept request bodies up to 20 MB,** as PostHog asks.

## 5. Custom analytics

The toolkit fires a generic event vocabulary (`ToolkitEvent.AppOpened`, `PaywallViewed`, …)
through whichever `AnalyticsTracker` is bound. Push your own events through the same instance:

```kotlin
val analytics: AnalyticsTracker by inject()
analytics.trackCustom("recipe_saved", mapOf("recipe_id" to id))
```

## 6. iOS: build your own umbrella framework

frnk publishes **no** prebuilt XCFramework (the old `FrnkKit` died with the `:iosApp` aggregator).
An iOS host adds a small KMP "shared" module in its own repo that `api()`-depends on the frnk
modules it uses, `export(...)`s them from an `XCFramework("<YourAppKit>")`, and links that from
Xcode. `demo/shared/build.gradle.kts` is the worked example; everything below is lifted from it and
generalized so you can copy it without opening the demo.

Three rules for the framework and its build:

- `isStatic = true` + `linkerOpts("-undefined", "dynamic_lookup")` on the framework — the
  always-present `:analytics-posthog` + `:crash-sentry` reference
  native iOS SDKs (posthog-ios, sentry-cocoa) that **your app** supplies via SPM; deferred symbol
  resolution lets the framework link without them. purchases-ios is the exception: purchases-kmp 4.x
  bundles its own copy in the klib, so it ends up inside your framework (see RevenueCat setup below).
- Don't add `linkerOpts` for specific frameworks — the consumer keeps full control of the native
  dep list.
- Set `kotlin.disableSwiftPMImport=true` in the host's `gradle.properties`, as frnk's own does.
  Kotlin 2.4 otherwise turns on SwiftPM import for posthog-kmp's declared Swift packages and links
  them itself, which conflicts with the app supplying them — and fails outright on Xcode 27, whose
  linker flags the import's clang wrapper rejects.

The same ownership boundary applies to tests. `:analytics-posthog`, `:crash-sentry` and `:ui-app` run
their common tests through `testAndroidHostTest`, but skip standalone iOS simulator test executables:
those executables have no consuming Xcode target to supply the native SDKs. `:monetization-impl` skips
them too, because the bundled purchases-ios needs Swift compatibility libraries that the test link does
not find.
Validate their native Apple linkage through an integration host that supplies the `PostHog` and `Sentry`
packages. RevenueCat needs no package, because purchases-kmp bundles purchases-ios. The
repository demo is the canonical gate:

```bash
./gradlew :demo-shared:assembleDemoKitDebugXCFramework
xcodebuild build \
  -project demo/ios-app/iosDemoApp.xcodeproj \
  -scheme iosDemoApp \
  -destination 'generic/platform=iOS Simulator' \
  CODE_SIGNING_ALLOWED=NO
```

### The umbrella module's `build.gradle.kts`

`export(...)` is **non-transitive**, so list every frnk module whose Swift API you want visible —
depending on it via `api(...)` is not enough. Each exported module must *also* be a direct `api(...)`
dependency. Use the Maven coordinates from §0: `projects.…` accessors do not exist in a host build.

```kotlin
kotlin {
    val xcf = XCFramework("YourAppKit")
    listOf(iosArm64(), iosSimulatorArm64()).forEach { t ->
        t.binaries.framework {
            baseName = "YourAppKit"
            xcf.add(this)
            isStatic = true
            // Export every frnk module whose symbols Swift calls (export is non-transitive).
            export("dev.jdgarita.frnk:shared-utils")
            export("dev.jdgarita.frnk:core-mvi")
            export("dev.jdgarita.frnk:core-nav")
            export("dev.jdgarita.frnk:haptics")
            export("dev.jdgarita.frnk:ui-theme")
            export("dev.jdgarita.frnk:ui-components")
            export("dev.jdgarita.frnk:ui-scaffolds")
            export("dev.jdgarita.frnk:ui-bottom-nav")
            export("dev.jdgarita.frnk:analytics-api")
            export("dev.jdgarita.frnk:data-db-api")
            export("dev.jdgarita.frnk:data-prefs-api")
            export("dev.jdgarita.frnk:monetization-api")
            export("dev.jdgarita.frnk:shared-monetization-ui")
            export("dev.jdgarita.frnk:ui-app")
            // Only if you bind your own AppReviewRequester in Swift:
            // export("dev.jdgarita.frnk:app-review-api")
            // Defer the native Sentry/PostHog symbols to the app's own link step.
            linkerOpts("-undefined", "dynamic_lookup")
        }
    }

    sourceSets {
        commonMain.dependencies {
            // One api(...) per export(...) above.
            api("dev.jdgarita.frnk:shared-utils")
            // …
            api("dev.jdgarita.frnk:ui-app")
        }
    }
}
```

Keep the **common** surface free of *optional* `*-impl` modules so the framework links no native
cinterop it doesn't need. PostHog + Sentry are the exception by design — `:ui-app` carries them, so
every umbrella framework references posthog-ios + sentry-cocoa and the Xcode project links the
`PostHog` + `Sentry` SPM products. Add `https://github.com/PostHog/posthog-ios.git` "Up to Next Major"
from **4.2.0**, the version posthog-kmp 1.3.1 is built against; it needs **Xcode 26 or later**. If a later 4.x
causes problems, pin 4.2.0. The `sentry-cocoa` version is under [Sentry setup](#sentry-setup-the-crash-reporter). RevenueCat goes **only** in `iosMain` (the demo adds
`:monetization-impl` + purchases-kmp's core artifact there). purchases-kmp 4.x carries purchases-ios inside the klib,
so the framework is self-contained for RevenueCat and the Xcode project must **not** add it again.

Build it with the generated task `assemble<Name>{Debug,Release}XCFramework` — e.g.
`./gradlew :your-shared:assembleYourAppKitDebugXCFramework`.

### Xcode build phases

Two **Run Script** phases wire the framework and symbolication into the Xcode build. The first belongs to
its own aggregate target, the second to the app target. Add both with **"Based on dependency analysis"
unchecked** so they run every build. The demo's `iosDemoApp.xcodeproj` is the working reference for the
first phase only. It has no dSYM upload phase, so add that one from this guide.

**1. Build the XCFramework in an aggregate target.** Do not put this script in the app target. Xcode
copies the XCFramework (`ProcessXCFramework`) before it runs any phase of the app target, so the app would
link the framework from the previous build.

1. Add a target of type **Other > Aggregate**, for example `BuildYourAppKit`.
2. In that target's **Build Settings**, set **User Script Sandboxing** (`ENABLE_USER_SCRIPT_SANDBOXING`) to
   **No**. Gradle reads and writes files that the phase does not declare. Xcode's project template sets this
   to Yes for the whole project, and a No on the app target does not apply to the aggregate target.
3. Give the target one Run Script phase with the script below.
4. Add the XCFramework to the phase's **Output Files**. This is required, even with the target dependency:
   without it Xcode does not know that the script changes the framework, and links the old copy. A wrong path
   gives no error and has the same effect, so check that it is the same file as the reference in step 7.
   Adjust the path to your layout. The samples here assume that `your-shared` and the folder with the Xcode
   project are both directly under the repo root:

   ```text
   $(SRCROOT)/../your-shared/build/XCFrameworks/$(CONFIGURATION:lower)/YourAppKit.xcframework
   ```

5. In the app target, under **Build Phases > Target Dependencies**, add `BuildYourAppKit`. Do the same for
   every other target that links the framework.
6. If the app does not have the XCFramework yet, build it once (see "On a clean checkout" below) and add it
   to the app target under **General > Frameworks, Libraries, and Embedded Content** with **Embed & Sign**,
   as the demo does.
7. Make the app's reference to the XCFramework follow the configuration. A path fixed to `debug` links the
   debug framework in Release builds too. Xcode's file inspector cannot do this. Close the project in Xcode
   first, then edit the `PBXFileReference` in `project.pbxproj` by hand. It must point to the same file as the
   output in step 4 (`SOURCE_ROOT` and `$(SRCROOT)` are the same folder):

   ```text
   path = "../your-shared/build/XCFrameworks/$(CONFIGURATION:lower)/YourAppKit.xcframework"; sourceTree = SOURCE_ROOT;
   ```

The script:

```sh
set -e
cd "$SRCROOT/.."   # adjust to your repo root
TASK=:your-shared:assembleYourAppKitDebugXCFramework
if [ "$CONFIGURATION" = "Release" ]; then TASK=:your-shared:assembleYourAppKitReleaseXCFramework; fi
env -u ACTION -u ARCHS -u BUILT_PRODUCTS_DIR -u CONFIGURATION -u DWARF_DSYM_FOLDER_PATH \
    -u ENABLE_USER_SCRIPT_SANDBOXING -u EXPANDED_CODE_SIGN_IDENTITY -u FRAMEWORKS_FOLDER_PATH \
    -u KOTLIN_FRAMEWORK_BUILD_TYPE -u PROJECT_FILE_PATH -u SDK_NAME -u TARGET_BUILD_DIR \
    ./gradlew "$TASK"
```

`env -u` hides Xcode's variables from Gradle, because with them the Kotlin plugin switches to its own
embed-and-sign integration and tries to link the Swift packages itself.

**If you have other configurations, such as Staging,** do not use `$(CONFIGURATION:lower)`: it points to a
`staging` folder that Gradle never creates. Let one setting drive the script and both paths:

1. In the **project's** Build Settings (not a target's), add a user-defined setting, for example
   `XCFRAMEWORK_VARIANT`. Set it to `debug` or `release` for each configuration.
2. Replace `$(CONFIGURATION:lower)` with `$(XCFRAMEWORK_VARIANT)` in the output file (step 4) and in the file
   reference (step 7).
3. In the script, replace the two lines that set `TASK` with:

   ```sh
   case "$XCFRAMEWORK_VARIANT" in
     debug) TASK=:your-shared:assembleYourAppKitDebugXCFramework ;;
     release) TASK=:your-shared:assembleYourAppKitReleaseXCFramework ;;
     *) echo "error: set XCFRAMEWORK_VARIANT to debug or release" >&2; exit 1 ;;
   esac
   ```

Do not only point the paths at `release` for such a configuration. The original script builds the debug
framework for everything except `Release`, so the app would link whatever old release framework is there, with
no error.

If Xcode says "There is no XCFramework found at ..." and the path has an empty folder name (`XCFrameworks//`),
the likely cause is that `XCFRAMEWORK_VARIANT` is not set for that configuration.

**On a clean checkout, build the framework once from the terminal.** Build the variant that your configuration
uses: `./gradlew :your-shared:assembleYourAppKitDebugXCFramework` for debug, or the `Release` task for release.
An archive normally uses the Release configuration. A Staging configuration mapped to `release` also needs the
`Release` task. Xcode reads the XCFramework when it plans the build, before any script runs, and stops with
"There is no XCFramework found at ..." when it is missing. Xcode can keep reporting that error after the
framework exists. If it does, delete the project's DerivedData folder, or pass a new `-derivedDataPath` to
`xcodebuild` for command-line builds.

**If your app already has the script in the app target,** move it to an aggregate target with the steps above
and remove the old phase. Declaring the output on the old phase does not work: Xcode fails with "Cycle inside
YourApp". Check two more things:

- If you turned User Script Sandboxing off only on the app target, turn it off on the aggregate target too.
- CI and release jobs that start from a clean checkout must first build the variant that their configuration
  uses. For Release, and for a configuration such as Staging that is mapped to `release`, run
  `./gradlew :your-shared:assembleYourAppKitReleaseXCFramework`. Building only the debug framework first is
  no longer enough, because these builds now read the release one.

**2. Upload dSYMs to Sentry.** This is the last phase of the app target. It uploads the app dSYM (which,
because the framework is static, already carries frnk's Kotlin frames) so crashes symbolicate. See
[Sentry setup](#sentry-setup-the-crash-reporter) below for the `sentry-cli debug-files upload`
phase and its skip-when-absent guard.

### RevenueCat consumer setup

The toolkit never calls `Purchases.configure(...)`; the consumer app must:

1. **Don't link `purchases-ios` in Xcode.** purchases-kmp 4.x bundles it (purchases-kmp 4.4.0 carries
   purchases-ios 5.107.0) inside the klib, so it ships in your umbrella framework. Adding the
   `RevenueCat` Swift package too loads two copies, and the app crashes at launch with
   `EXC_BAD_ACCESS` in `Purchases.init` (purchases-kmp #882). Remove it if an older frnk told you to add it.
2. Call purchases-kmp's `Purchases.configure(apiKey)` from the Kotlin bootstrap on launch, before using
   the gate (not the Swift API, which would need the SPM package). Use a RevenueCat
   **Test Store** `test_…` key for testing (project-level, same key works on iOS and Android), the
   platform's production key (`appl_…` / `goog_…`) for release.
3. Ensure the dashboard entitlement identifier matches `RevenueCatConfig.proEntitlementId`
   (default `"pro"`); override the `RevenueCatConfig` Koin binding if it differs.

Until configured, `EntitlementManager` degrades to a safe no-op (`isPro == false`) — every SDK
call is `runCatching`-wrapped.

### Gating features with `FeatureGate`

`Feature` is an **open marker interface** (`interface Feature { val id: String }`), so gates are
type-safe and host-extensible — there's no public `Feature("…")` constructor to fat-finger. The toolkit
ships its own catalogue as `enum class FrnkFeature(override val id) : Feature { Premium, … }`; declare
your own the same way:

```kotlin
enum class AppFeature(override val id: String) : Feature {
    CloudSync("cloud_sync"),
    DarkThemes("dark_themes")
}

// resolve the FeatureGate from Koin, then:
if (gate.canUse(AppFeature.CloudSync)) sync() else navigate(gate.requestUpgrade(source = "sync_button"))
```

`canUse` / `observe` return Pro-or-free; `requestUpgrade(source)` logs `paywall_viewed` and returns the
toolkit paywall route key. `FeatureGate(freeFeatures = …)` whitelists features for Free users (matched by
`Feature.id`) — but note it's **not wired through `monetizationModule`** today (binds the empty default),
so configuring it means overriding the `FeatureGate` Koin binding.

### Reminding users before a free trial ends

`EntitlementManager.status` carries the purchased entitlement's `isTrial`, `expiresAt`
(`kotlin.time.Instant`, `null` for lifetime) and `willRenew` — mapped by `revenueCatModule` from the
`proEntitlementId` entitlement's `periodType == TRIAL` / `expirationDate` / `willRenew`. Free and god
mode report no trial, no expiration, no renewal. Pair it with `:local-notifications-impl`:

```kotlin
// modules: … + localNotificationsModule  (override LocalNotificationsConfig for a localized channel name / icon)
val status = entitlementManager.status.value
val ends = status.expiresAt
if (status.isTrial && status.willRenew && ends != null) {
    if (scheduler.requestPermission() == NotificationPermissionStatus.Granted) {
        scheduler.schedule(id = "trial_reminder", at = ends - 2.days, title = …, body = …)
    }
} else {
    scheduler.cancel("trial_reminder")
}
```

Re-run it on each launch / status change: re-using an `id` replaces the pending notification, so it
stays idempotent. Android delivery is **inexact** (WorkManager — no exact-alarm permission), so leave
slack. `requestPermission()` is a plain suspend call — the impl hosts the Android 13+ prompt in its own
translucent activity, and its manifest merges `POST_NOTIFICATIONS`. A tapped Android notification
opens the launcher activity with `LocalNotificationWorker.EXTRA_NOTIFICATION_ID`. iOS hides
notifications while the app is in the foreground unless the host's `UNUserNotificationCenterDelegate`
opts in. Host tests can copy `FakeLocalNotificationScheduler` (`:local-notifications-api` `commonTest`).

### Asking for a store review

Install `appReviewModule` (§4). Rules for every host:

- **Ask after a moment that went well,** such as a finished task. **Never ask from a button:** the store may
  show nothing. A button opens the store listing instead (below).
- **Do not ask for an opinion first,** such as "Do you like the app?".
- **Continue the normal flow on success and on failure.** `Success` means only that the store received the
  request, not that the prompt was shown or a review was left. Do not thank the user or unlock anything.

**From ViewModel state,** with `FrnkAppReviewPrompt` (`:ui-scaffolds`). It draws nothing itself:

```kotlin
if (state.isReviewPromptVisible) {
    FrnkAppReviewPrompt(onFinished = { viewModel.send(MyIntent.ReviewPromptFinished) })
}
```

Set the flag to `false` on `ReviewPromptFinished`, whatever the result. The prompt makes a new request each
time it enters the composition, so a flag that stays `true` asks again.

- **If the user can leave the screen before the request ends,** `onFinished` is not called, so clear the flag
  where you navigate away. This includes navigating forward: the ViewModel of a `FrnkNavDisplay` destination
  survives while another screen is on top, and coming back would ask again. Only popping the destination needs
  nothing, if the ViewModel is scoped to it, because the flag goes with it. Do not clear the flag in a
  `DisposableEffect`, which also runs on an Android rotation.
- **A rotation at the exact moment a request ends** can ask the store a second time. The store quotas keep this
  harmless.

**From a ViewModel directly,** with `AppReviewRequester` as a constructor parameter:

```kotlin
MyIntent.TaskFinished -> {
    viewModelScope.launch { appReview.requestReview() }   // the result changes nothing
    emit(MyEffect.ShowSummary)
}
```

Launch it, as above. On Android the call returns only when Play's review flow ends or the app resumes, and an
`MviViewModel` handles no other intent while `onIntent` is suspended.

**"Rate the App" in Settings** opens the store listing: Google Play on Android, the App Store's "write a
review" page on iOS. It does not need `appReviewModule`. Pass the published ids, because a debug build can
have another package name:

```kotlin
val rateApp = rememberStoreListingLauncher(appStoreId = "1234567890", androidPackageName = "com.acme.app")

// in the onEffect of the FrnkScreen that hosts FrnkSettingsScreen:
is SettingsEffect.ActionInvoked -> when (effect.action) {
    SettingsAction.RateApp -> rateApp()
    // …
}
```

With `rememberFrnkSettingsHandler`, handle `RateApp` in its `fallback`.

**Testing.**

- **Android:** Google's real sheet needs a build delivered by Play, through the internal testing track or
  internal app sharing. Play also applies a quota that it does not publish, so the sheet may not appear.
- **iOS:** the prompt appears in development builds and does nothing in TestFlight. In the App Store version,
  Apple shows it at most 3 times in 365 days.
- **Host tests:** copy `FakeAppReviewRequester` (`:app-review-api` `commonTest`).

### Sentry setup (the crash reporter)

> **Claude: when the user is creating/scaffolding a new iOS app on frnk, walk them through this
> checklist.** The toolkit cannot wire any of this — it's per-app Xcode setup. Skipping step 4 is the
> #1 reason "crashes don't show up in Sentry." (Crashlytics is gone: Sentry is the only crash reporter.)

Your umbrella framework is static, so frnk's Kotlin symbols link into the **app binary**.
`sentryCrashReportingModule` (installed by `frnkModules { observability(…) }`) needs no Swift call and
no native hook of its own: `Sentry.init` runs inside `startKoin` (the binding is `createdAtStart`) and
installs the SDK's unhandled-Kotlin-exception hook on Apple itself. What the app must still do:

1. **Link `sentry-cocoa`** — SPM product `Sentry`, at the version frnk's catalog pairs with
   `sentry-kmp` (see the comment above `sentry-kmp` in `gradle/libs.versions.toml`): today
   **9.35.x** for sentry-kmp 0.30.0 ("Up to Next Minor" from 9.35.0). An 8.x checkout fails the app
   link with undefined `SentryId` / `Sentry*` symbols. Cocoa 9 requires iOS 15+. The umbrella framework defers the symbols under
   `dynamic_lookup`, so a project that forgets this fails at the app link step, loudly.
2. **Supply the DSN** from the gitignored `Configuration/Secrets.xcconfig` → `Info.plist` value, read
   with `NSBundle` in the Kotlin bootstrap — [the standard](#supplying-per-app-keys--the-standard).
   Blank throws at `SentryCrashReportingConfig` construction — there is no no-op. (No PostHog key to
   supply: it is the toolkit's.)
3. **Confirm Release builds emit dSYMs** — `DEBUG_INFORMATION_FORMAT = dwarf-with-dsym`.
4. **Upload dSYMs** with a run-script phase: `sentry-cli debug-files upload --include-sources
   "$DWARF_DSYM_FOLDER_PATH"`, keyed by `SENTRY_AUTH_TOKEN` / `~/.sentryclirc` on the machine that
   archives (never CI). Declare the dSYM as an input path so Xcode orders the phase after
   `GenerateDSYMFile` under Archive, and skip-with-warning when the token or `sentry-cli` is absent.
5. **Never install another unhandled-exception hook** (CrashKiOS and the like) — two hooks double-report.

KMP specifics: because the umbrella framework is **static**, your app's own dSYM already contains
frnk's Kotlin frames — no separate Kotlin-framework dSYM step. A crash with unsymbolicated Kotlin
frames means no matching dSYM was uploaded — usually a Debug build (`dwarf`, no dSYM) or a missing
run-script. `frnk/capabilities/crash-sentry/CLAUDE.md` has the module's own notes.

## 7. Inherit build configuration (single source of truth)

The host **does not** redeclare SDK targets or library versions — it inherits them from frnk.

**frnk's own `local.properties`.** The submodule keeps its own gitignored `frnk/local.properties`
(copy `frnk/local.properties.example`): `sdk.dir` for its Android build **and `POSTHOG_API_KEY`**, the
toolkit-wide PostHog project key that `:analytics-posthog` compiles into the binaries every host links
(see [Supplying per-app keys](#supplying-per-app-keys--the-standard)). Without it frnk does not build.
On CI, pass `-PPOSTHOG_API_KEY=…` or export the `POSTHOG_API_KEY` env var from a secret instead.

**Version catalog.** A composite build does not auto-share `gradle/libs.versions.toml`, so import it
explicitly under a distinct name:

```kotlin
// host settings.gradle.kts
dependencyResolutionManagement {
    versionCatalogs {
        create("frnkLibs") { from(files("frnk/gradle/libs.versions.toml")) }
    }
}
```

Now the host references the same pinned versions frnk uses — e.g. `implementation(frnkLibs.koin.core)`,
`alias(frnkLibs.plugins.kotlin.multiplatform)`.

**SDK targets.** `min/compile/targetSdk` are the **single source of truth** in
`frnk/gradle/libs.versions.toml` (`android-minSdk` / `android-compileSdk` / `android-targetSdk`) — read
by frnk's own modules and inherited by hosts via the catalog:

```kotlin
// host android block
compileSdk = frnkLibs.versions.android.compileSdk.get().toInt()
minSdk     = frnkLibs.versions.android.minSdk.get().toInt()
```

**Convention plugins.** frnk's `build-logic` included build publishes its Gradle convention plugins.
A host opts in once, in `settings.gradle.kts`:

```kotlin
pluginManagement {
    includeBuild("frnk/build-logic")   // path to the submodule's build-logic
    // …repositories
}
```

This coexists with the top-level `includeBuild("frnk")` composite — Gradle dedupes the build even
though frnk also includes `build-logic` from its own `pluginManagement`.

Two plugins are host-facing (`frnk.kmp.library` for host-owned KMP modules, `frnk.android.sentry` for the application module):

- **`frnk.kmp.library`** *(optional)* — for host-owned KMP library modules: jvmToolchain 17 + Android
  SDK levels + bare iOS targets in one line, identical to what frnk's own modules get. It reads the host's
  own `libs` catalog, not `frnkLibs`, so `libs` must define the versions `android-compileSdk`,
  `android-minSdk` and `frnk-groupId`. It also sets the module's Maven group to `frnk-groupId`.
- **`frnk.android.sentry`** *(for every Android host — Sentry is mandatory)* — apply it in
  the **application** module:

  ```kotlin
  plugins {
      alias(libs.plugins.androidApplication)
      id("frnk.android.sentry")
  }
  ```

  The plugin takes no configuration, and the host does **not** declare the Sentry Gradle plugin
  version — frnk's catalog owns it, which is the point: two catalogs pinning the same plugin is a
  drift bug waiting to happen. It applies Sentry's Android Gradle plugin so the R8
  mapping's UUID lands in the manifest and the mapping uploads, making minified release traces
  symbolicate in Sentry. It needs no secret to build: the upload runs only when `SENTRY_AUTH_TOKEN`
  is in the environment (the release machine's — CI builds without it), with org/project from
  `SENTRY_ORG`/`SENTRY_PROJECT` or a gitignored `sentry.properties`. `autoInstallation` stays off
  (it would raise `sentry-android` above what the KMP SDK bundles) and bytecode instrumentation
  too (nothing in a Compose Multiplatform app benefits).

## 8. Spin up the whole app with `FrnkApp`

> **Shortcut for the common shape.** If your app is the standard `onboarding → tab shell
> (Home · <custom> · Settings) → paywall`, use **`frnkTabbedRootModule(customTab) { … }`** (`:ui-app`) for
> `FrnkApp`'s `onNavigationModule` instead of hand-writing the root + nested Koin modules. You declare only
> the content slots — `home { nav -> }`, `custom { route, nav -> }`, `settings { nav -> }` (required) +
> optional `onboarding { onComplete -> }` / `paywall { onClose -> }`; the helper wires the `navigation<…>`
> registration, the cross-level navigation (the slots get a `FrnkTabNavigator` with `open`/`back`/
> `openPaywall`/`showOnboarding`), and the onboarding→Tab / paywall→back conventions. Pair it with
> `startRoute = rememberFrnkRootStartRoute()` for first-launch onboarding gating. See `:demo-shared`'s
> `FrnkDemoApp` for the reference call. The rest of this section documents the lower-level `FrnkApp` path for
> full control.

> **No bottom bar? Use `FrnkStackShell`.** An app that is one stack of screens with modal sheets over it
> (Faint's, Still's shape) mounts **`FrnkStackShell(startRoute, hostRoutes, sheets) { navigator -> entry<…> { … } }`**
> (`:ui-app`, `dev.jdgarita.frnk.ui.app.shell`) instead of the tabbed shell. It owns one saveable back stack
> (routes serialized through your `hostRoutes` `SerializersModule`) plus the sheets declared as
> `FrnkShellSheet(key, dismissible, dismissOnClickOutside) { navigator -> … }`; entries and sheet content get a
> `FrnkShellNavigator` (`push` / `back` / `present(key)` / `dismiss(key)`). Sheet visibility lives in an MVI
> ViewModel registered by **`frnkShellModule`**, which `frnkUiModules()` already carries — no extra Koin
> module. Each presentation composes its content under a fresh `FrnkPresentationViewModelStore`.
> Rules: `navigator.back()` at the start route is a no-op; a non-dismissible sheet swallows back, the
> swipe and the outside tap, and only `navigator.dismiss(key)` lowers it; sheet keys must be unique; and
> the shell's ViewModel is keyed by class, so use **one `FrnkStackShell` per `ViewModelStoreOwner`**.
> An open sheet and its ViewModels survive an Android configuration change, but plain `remember` state in the
> sheet does not. Neither sheet presentation nor its ViewModels survive process death. Pick
> `frnkTabbedRootModule` for `Home · <custom> · Settings` with a bottom bar, `FrnkStackShell` otherwise.

> **Calling `FrnkPresentationViewModelStore` yourself?** Wrap it in `key(presentation)`. The key **and any state
> that decides when it changes** must survive a configuration change, in a ViewModel or `rememberSaveable`:
>
> ```kotlin
> var presentation by rememberSaveable { mutableIntStateOf(0) }
> var raised by rememberSaveable { mutableStateOf(false) } // the last seen `visible`; save this one too
> if (visible != raised) {
>     raised = visible
>     if (visible) presentation++
> }
> FrnkModalSheet(visible = visible, onDismiss = onDismiss) {
>     key(presentation) { FrnkPresentationViewModelStore { SheetContent() } }
> }
> ```
>
> `visible` itself comes from a ViewModel. If only `presentation` is saved, every rotation looks like a new
> presentation and the ViewModels are always lost. If `presentation` is in plain `remember`, it restarts: after
> a second or later opening a rotation gives new ViewModels, and a configuration change during the exit
> animation can hand the next opening the earlier ones.
>
> This is a requirement, not a tip. When a configuration change makes the key change, nothing clears the old
> ViewModels: they stay in memory, with their `viewModelScope` work running, until the enclosing owner
> (normally the Activity) is cleared. Each further change can leave another set behind.

After `initializeFrnk(...)` (§4), **`FrnkApp`** (`:ui-app`) is the app root. It owns only the app chrome —
`FrnkTheme` + the `AppearanceController`-driven light/dark + system-bar appearance + a single root
`NavDisplay` over `FrnkRootRoute` (seeded at `Onboarding`) — and hands the navigation graph to you. You
supply two lambdas: `onSavedStateConfiguration` (the root saved-state config, normally `frnkRootNavConfig()`)
and `onNavigationModule(backStack)`, which returns a Koin `navigation<Route> { … }` module registering your
root destinations (it's loaded via `loadKoinModules`). Brand the whole app by passing a `themeConfig`
(`FrnkThemeConfig`, §2) — it flows into the `FrnkTheme` `FrnkApp` owns; omit it for the bundled palette.
A single-appearance host additionally passes `initialAppearance = Appearance.Light` (or `.Dark`) to seed
the `AppearanceController` once — theme palette, Android system-bar icon contrast, and the iOS interface
style then stop following the OS dark-mode setting (omit it to keep following the system, or when the
host restores a persisted appearance itself):

```kotlin
setContent {
    FrnkApp(
        onSavedStateConfiguration = { frnkRootNavConfig() },
        themeConfig = FrnkThemeConfig(lightColorOverrides = mapOf(colorPrimary to Brand.Primary)),
        onNavigationModule = { backStack -> myRootNavigationModule(backStack) },
    )
}
```

`FrnkApp` takes two more optional parameters, for a host with its own design system:

```kotlin
FrnkApp(
    onSavedStateConfiguration = { frnkRootNavConfig() },
    components = FrnkComponents(button = MyButtonRenderer),
    appTheme = { content -> MyAppTheme(content) },
    onNavigationModule = { backStack -> myRootNavigationModule(backStack) },
)

@Composable
fun MyAppTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalMyColors provides DefaultMyColors, content = content)
}
```

**`components`** replaces the way frnk draws its buttons and text
([Replacing a component](#92-replacing-a-component)).

**`appTheme`** provides your own `CompositionLocal`s to everything frnk draws, so your renderers can read them on
frnk's screens too. It runs inside `FrnkTheme`, so it can read frnk's tokens. You need it only when a renderer
reads a local of yours. Its rules:

- **Only provide your own `CompositionLocal`s.** Never call another compose-unstyled theme in it (`buildTheme`,
  `buildPlatformTheme`). It replaces all of frnk's tokens, and the app crashes at the first composition.
- **Change tokens in `themeConfig`,** also the background and the content color. `FrnkApp` sets both again
  inside `appTheme`, from `colorBackground` and `colorOnBackground`.
- **Call `content` once and from one place,** never from the branches of an `if`.
- **Pass the same lambda for the life of the app.** To react to a change, change the values you provide. If
  `content` moves or the lambda is swapped, Compose discards the root back stack and the app starts again at
  `startRoute`.
- If it provides `LocalIndication`, the press feedback of frnk's own rows changes too.

The root module registers the `FrnkRootRoute` destinations (`Onboarding` / `Tab` / `Paywall`) and mounts the
tabbed surface — **`FrnkNestedNavScaffold`** — at the `Tab` destination. Nothing is auto-mounted: you wire the
paywall, onboarding, and tab navigation yourself:

```kotlin
private val libraryTab = FrnkCustomTab(
    route = FrnkTabRoute.Custom("Library"),
    icon = FrnkIconSource.Token(iconNavComponent),   // or FrnkIconSource.Vector(yourImageVector)
    iosSystemIcon = "books.vertical",
    label = "Library",
)

@OptIn(KoinExperimentalAPI::class)
fun myRootNavigationModule(backStack: NavBackStack<NavKey>) = module {
    navigation<FrnkRootRoute.Onboarding> {
        MyOnboardingScreen(onDone = { backStack.clearAndNavigateTo(FrnkRootRoute.Tab) })
    }

    navigation<FrnkRootRoute.Tab> {
        FrnkNestedNavScaffold(
            customTab = libraryTab,
            onNestedNavigationModule = { tabBackStack -> myTabNavigationModule(backStack, tabBackStack) },
        )
    }

    navigation<FrnkRootRoute.Paywall> {
        FrnkPaywallDestination(features = listOf("Unlimited everything", "No ads"), onClose = { backStack.back() })
    }
}

@OptIn(KoinExperimentalAPI::class)
fun myTabNavigationModule(rootBackStack: NavBackStack<NavKey>, tabBackStack: NavBackStack<NavKey>) = module {
    navigation<FrnkTabRoute.Home> {
        MyHomeScreen(onUpgrade = { rootBackStack.navigateTo(FrnkRootRoute.Paywall) })
    }

    // The middle tab's root and the screens pushed onto it share this route type. Tell them apart by id.
    navigation<FrnkTabRoute.Custom> { route ->
        if (route.id == "Library") {
            MyLibraryScreen(onOpen = { id -> tabBackStack.navigateTo(FrnkTabRoute.Custom(id)) })
        } else {
            MyLibraryDetailScreen(id = route.id, onBack = { tabBackStack.back() })
        }
    }

    navigation<FrnkTabRoute.Settings> { MySettingsScreen() }
}
```

- **`FrnkNestedNavScaffold(customTab, modifier, onNestedNavigationModule)`** is a **fixed three-tab**
  (`Home · <custom> · Settings`) scaffold with one back stack per tab. The toolkit owns the Home and Settings
  items and their routes (`FrnkTabRoute.Home` / `FrnkTabRoute.Settings`). You supply the middle tab as a
  `FrnkCustomTab` and a Koin navigation module that registers the destinations behind the three routes. The
  middle route can be a `FrnkTabRoute.Custom` or your own `NavKey`. The scaffold owns the `FrnkNavDisplay` and
  the persistent adaptive bottom bar, and provides the height to keep free as `LocalFrnkBottomBarInset`.
- `FrnkScreenScaffold` includes that inset in the `PaddingValues` it passes to its content. It does not apply
  it: your content must, for example as the `contentPadding` of a `LazyColumn`. On a screen without
  `FrnkScreenScaffold`, add `LocalFrnkBottomBarInset.current` to the bottom padding of the scrolling content
  yourself. On both, keep fixed content above the inset. On iOS 26 and later this also affects accessibility:
  VoiceOver does not read the name of a row whose text is completely behind the bar, and cannot reach fixed
  content that is completely behind it.
- Tab selection and the **per-tab back stacks** live in the MVI `FrnkNestedNavViewModel` (registered by
  `frnkNestedNavModule`, which `frnkUiModules()` carries), not in `remember`. The `tabBackStack` you receive
  is the live stack of the active tab. Tapping the active tab again pops it to its root. System back at the
  root of another tab returns to Home. The stacks are in memory: they survive recomposition and configuration
  changes, not process death, so the scaffold takes no saved-state configuration.
- Drive navigation through the MVI effect channel: a ViewModel emits a navigation `UiEffect`, a single
  effect collector (e.g. `FrnkScreen`'s `onEffect`) mutates the host-owned `NavBackStack`
  (`backStack.navigateTo` / `back` / `clearAndNavigateTo`) — collect it in exactly one place (single-consumer channel).
- The **batteries are yours to wire** — paywall (`FrnkPaywallDestination` from `:shared-monetization-ui`),
  onboarding, and the entitlement-driven Settings are registered by your navigation module, not auto-mounted.
  `FrnkPaywallDestination`'s optional `onPurchased: (ProProduct) -> Unit` (backed by
  `PaywallEffect.Purchased`, emitted right before the `Dismiss` of a purchase that activated the
  entitlement) is where a host records its own conversion event — the `ProProduct` carries the plan
  and, from a store-backed provider, `price` (`ProPrice`: `amountMicros` + `currencyCode`).
- **Hard paywall, legal links, disclosure (0.11.0).** `dismissible = false` (on `FrnkPaywallDestination`,
  `frnkPaywallNavigation`, `PaywallScreen`, or `PaywallArguments` for a host that drives `PaywallViewModel`
  itself) hides the close button, swallows system back / the iOS back swipe (pre-empting the enclosing
  `FrnkNavDisplay`'s pop) and makes the ViewModel ignore `PaywallIntent.Close`; `onClose` then fires only once
  the customer is Pro — a purchase that activated it, a restore, the silent receipt sync, or (with
  `monetizationModule`'s `ObserveProStatusUseCase` in the graph) Pro arriving any other way, e.g. an approved
  pending purchase. A pending purchase keeps it up with a "pending" message. The host decides when it is due
  (e.g. while not entitled) and navigates on from `onClose`. The mode is read once per presentation (a hard
  one gets its own ViewModel key). Failed offerings show a **Retry** (`PaywallIntent.Retry`, reloading in the
  same ViewModel), so the stock destination is never a dead end; a host with its own destination sends
  `PaywallIntent.Retry` from its own control. `legalLinks =
  PaywallLegalLinks(termsUrl, privacyUrl)` turns the footer's "Terms · Privacy" into links opened through
  `LocalUriHandler` (provide your own `UriHandler` to open them differently or report failure), with
  `onLegalLinkClick` as the analytics hook (it fires on the tap, before opening, even if opening fails). `planDisclosure = { product -> … }` renders the host's
  trial / renewal line under the CTA for the selected plan; `ProProduct.freeTrialPeriod` (`ProPeriod`:
  `value` + `unit`, `approximateDays`) carries the store's trial length for it — on iOS only when RevenueCat
  says the customer is eligible for the introductory offer, so the line never promises a trial they won't get.
- `:demo-shared`'s `FrnkDemoApp` is the reference integration — the single shared composable both
  `demo-android` and `iosDemoApp` call. It builds this same graph with `frnkTabbedRootModule`: a Home /
  Components / Settings tabbed surface, where "Components" is the demo's `customTab`, plus its own onboarding
  and paywall slots.

### 8.1 Bottom-nav icons — fixed, theme-token driven, no host asset step

The toolkit owns the icons of the two fixed tabs. You supply the middle one through `FrnkCustomTab`:

| Tab | Android icon (`FrnkIconSource`) | iOS 26+ icon (SF Symbol) |
| --- | --- | --- |
| Home | `Token(iconNavHome)` | `"house"` |
| Middle | `customTab.icon`: a `Token`, or a `Vector` for your own `ImageVector` | `customTab.iosSystemIcon` |
| Settings | `Token(iconNavSettings)` | `"gearshape"` |

On **Android** the bar is a Material3 Expressive `HorizontalFloatingToolbar` that resolves each
`FrnkIconSource` to an `ImageVector` and renders it directly. It never touches `DrawableResource`, so
**there is no host-side asset-bundling step** (the old `MissingResourceException` / `assets/composeResources/…`
workaround is gone). `FrnkThemeConfig.iconOverrides` changes `Token` icons, on Android only.

On **iOS 26 and later** the native `UITabBar` renders the SF Symbols. On **older iOS** the Compose fallback
bar needs a `DrawableResource`, so the toolkit passes one bundled placeholder for every item. You have nothing
to configure, but all three tabs then show the same house glyph, and the bar shows no labels.

## 9. Component style guide — the component `*State` taxonomy

Every frnk UI component takes an `@Immutable *State` value (callbacks are separate params, before
`modifier`). The *shape* of that state falls into exactly one of **three sanctioned categories** — pick by
what the component actually does, and don't force a component into the wrong one:

**Category A — Stateful (the default).** A `sealed interface` with a `Content` data class and a
`data object Skeleton` (plus a `data class Error` where there's a real error visual). Use it whenever the
component toggles between runtime visual states (loading vs loaded). The composable `when`-switches; the
`Skeleton` branch is a **non-interactive** token-driven placeholder. Copy this shape for new components
(host or toolkit):

```kotlin
sealed interface MyPlanChipState {
    @Immutable
    data class Content(
        val label: String,
        val selected: Boolean = false,
    ) : MyPlanChipState

    data object Skeleton : MyPlanChipState
    // data class Error(val message: String) : MyPlanChipState   // when the component shows errors
}

@Composable
fun MyPlanChip(state: MyPlanChipState, onClick: () -> Unit, modifier: Modifier = Modifier) {
    when (state) {
        is MyPlanChipState.Content -> { /* interactive chip, styled from Theme[...] tokens */ }
        MyPlanChipState.Skeleton   -> FrnkText(FrnkTextState.Skeleton, modifier) // inert placeholder
    }
}
```

`FrnkButton` and `FrnkText` have the same state shape, but a replaceable renderer does the `when` (§9.2).

Members today: `FrnkButton`, `FrnkText`, `FrnkSwitch`, `FrnkSegmentedControl`, `FrnkIcon`, `FrnkIconButton`,
`FrnkListRow`, `FrnkLabeledValue`, `FrnkProfileHeader`.

**Category B — Variant (shared-field).** A `sealed class` whose mutually-exclusive variants share *stored*
`open val` styling fields. This is the **one** case a sealed *class* is correct rather than an interface: a
sealed interface can't carry stored properties, so variants that share fields need the class. It may still add
a `Skeleton` object if the component loads. Members: `FrnkDividerState` (`Horizontal`/`Vertical`; no skeleton
— a divider is always-on chrome) and the deprecated `FrnkTextState.Legacy`.

**Category C — Single-state.** A plain `@Immutable data class`, no `Skeleton`. Use it when the component has
exactly one visual state, is terminal, is interaction-only chrome, or delegates its skeleton to child states
— and say which in a doc comment. Members: `FrnkTopAppBarState` (single visual state; search is a field),
`FrnkEmptyStateState` (terminal zero-content — you skeletonize the *eventual* content, never the empty
state), `FrnkSwipeableState` (interaction chrome; the wrapped content owns its skeleton), `FrnkListSectionState`
(skeleton carried by the child `FrnkListRowState` rows).

**Ergonomic secondary constructors (cross-cutting).** A `Content` (or a Category-B variant) may add a
secondary constructor that wraps a raw Compose type in the toolkit's source wrapper so the common call site
stays terse — `FrnkIconState.Content(imageVector)` → `FrnkIconSource.Vector`,
`FrnkIconButtonState.Content(imageVector)` → `FrnkIconSource.Vector`, `FrnkTextState.Content(text, role)` and
`FrnkButtonState.Content(text)` → `FrnkStringSource.Raw`. The **primary** constructor stays the source-wrapper form; add the secondary only
when the wrapped type is the overwhelmingly common case (it deliberately doubles a small slice of the surface
to keep call sites clean).

Rules across all categories: state is hoisted into the feature's `MviViewModel` (never
`remember { mutableStateOf }` for screen/business state); styling comes from
`Theme[colors|textStyles|shapes|spacing|iconSizes|sizes|opacities][token]`, never hardcoded `Color(0xFF…)` /
raw `.dp`; any `Skeleton` branch renders no clickable/toggleable node. Each outlier `*State` (Categories B and C) carries a
one-line `State shape — **Category X**` marker at its declaration. See `frnk/ui/components/CLAUDE.md` for the
full per-component convention.

### 9.1 Text and buttons

`FrnkText` and `FrnkButton` take what the element means, not how it looks. The renderer picks the look.

```kotlin
FrnkText(FrnkTextState.Content(text = "Today", role = FrnkTextRole.ScreenTitle))
FrnkText(FrnkTextState.Content(text = "3 items", role = FrnkTextRole.Caption, tone = FrnkTextTone.Muted, maxLines = 1))

FrnkButton(FrnkButtonState.Content("Save"), onClick = { … })
FrnkButton(
    state = FrnkButtonState.Content(
        label = FrnkStringSource.Token(stringCancel),     // a token, or a plain String as `text`
        emphasis = FrnkButtonEmphasis.Medium,
        tone = FrnkButtonTone.Neutral,
        leadingIcon = FrnkIconSource.Token(iconClose),
    ),
    onClick = { … },
)
```

| Input | Values | frnk draws |
| --- | --- | --- |
| Text `role` (required) | `Display`, `HeroTitle`, `ScreenTitle`, `ModalTitle`, `Title`, `SectionTitle`, `CardTitle`, `RowTitle`, `Subtitle`, `Body`, `BodySecondary`, `Caption`, `Footnote`, `Eyebrow`, `ButtonLabel`, `ButtonLabelCompact`, `Metric` | the style of the `textRole*` token with the same name, in its letter case |
| | `Inherit` | the ambient text style, as written |
| Text `tone` | `Inherit` (default) | the ambient content color with its alpha. On a fill, wrap the text in `ProvideContentColor` |
| | `Strong`, `Muted`, `Accent`, `Destructive`, `Warning`, `Success` | `colorOnSurface`, `colorOnSurfaceVariant`, `colorPrimary`, `colorError`, `colorWarning`, `colorSuccess` |
| Button `emphasis` | `High` (default), `Medium`, `Low` | a fill, an outline, a bare label |
| Button `tone` | `Accent` (default), `Neutral`, `Destructive`, `Warning`, `Success` | `colorPrimary`, `colorOnSurface`, `colorError`, `colorWarning`, `colorSuccess` |
| Button `size` | `Regular` (default), `Compact` | 48 dp or 44 dp tall. The click area is at least 48 dp in both |

In the default light palette, the labels of some `Warning`, `Success` and `Destructive` buttons miss the 4.5:1
contrast of WCAG AA. The KDoc of `FrnkButtonTone` says which, and which token to override.

### 9.2 Replacing a component

A host can draw frnk's buttons or text itself. The replacement shows everywhere frnk draws them: settings,
onboarding, the paywall, dialogs and sheets.

Write a renderer. This one draws `High` buttons as a pill and leaves the rest to frnk:

```kotlin
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import com.composeunstyled.ProvideContentColor
import com.composeunstyled.theme.Theme
import dev.jdgarita.frnk.ui.atoms.*
import dev.jdgarita.frnk.ui.contract.*
import dev.jdgarita.frnk.ui.theme.*

object MyButtonRenderer : FrnkButtonRenderer {
    @Composable
    override fun Render(state: FrnkButtonState, onClick: () -> Unit, modifier: Modifier) {
        if (state is FrnkButtonState.Content && state.emphasis == FrnkButtonEmphasis.High) {
            MyPillButton(state, onClick, modifier)
        } else {
            // Medium, Low and Skeleton keep frnk's look. Never call FrnkButton here: it calls this renderer again.
            FrnkDefaultButtonRenderer.Render(state, onClick, modifier)
        }
    }
}

@Composable
private fun MyPillButton(state: FrnkButtonState.Content, onClick: () -> Unit, modifier: Modifier) {
    val (fill, onFill) = when (state.tone) {
        FrnkButtonTone.Accent      -> colorPrimary to colorOnPrimary
        FrnkButtonTone.Neutral     -> colorOnSurface to colorSurface
        FrnkButtonTone.Destructive -> colorError to colorOnError
        FrnkButtonTone.Warning     -> colorWarning to colorOnWarning
        FrnkButtonTone.Success     -> colorSuccess to colorOnSuccess
    }
    val labelRole = when (state.size) {
        FrnkButtonSize.Regular -> FrnkTextRole.ButtonLabel
        FrnkButtonSize.Compact -> FrnkTextRole.ButtonLabelCompact
    }
    Box(
        modifier = modifier                               // first, on the outermost node
            .clip(Theme[shapes][shapeFull])
            .clickable(enabled = state.enabled, role = Role.Button, onClick = onClick)
            .alpha(if (state.enabled) 1f else Theme[opacities][opacityDisabled])
            .background(Theme[colors][fill])
            .padding(horizontal = Theme[spacing][spacingLg], vertical = Theme[spacing][spacingSm]),
        contentAlignment = Alignment.Center,
    ) {
        ProvideContentColor(Theme[colors][onFill]) {
            FrnkText(FrnkTextState.Content(content = state.label, role = labelRole, textAlign = TextAlign.Center))
        }
    }
}
```

Register it in `FrnkApp`. Components you leave out keep frnk's look:

```kotlin
FrnkApp(
    onSavedStateConfiguration = { frnkRootNavConfig() },
    components = FrnkComponents(button = MyButtonRenderer),   // text = MyTextRenderer replaces text
    appTheme = { content -> MyAppTheme(content) },            // only if a renderer reads your CompositionLocals
    onNavigationModule = { backStack -> myRootNavigationModule(backStack) },
)
```

A host that uses `FrnkTheme` without `FrnkApp` wraps its content inside the theme:
`FrnkTheme(config) { ProvideFrnkComponents(FrnkComponents(button = MyButtonRenderer)) { … } }`.
The rules of `appTheme` are in [section 8](#8-spin-up-the-whole-app-with-frnkapp).

**What `FrnkButton` guarantees for any renderer.** Do not repeat these:

- `onClick` does nothing when the button is disabled or a skeleton.
- Each accepted click fires one `HapticType.Click`, then the caller's callback.
- `modifier` holds a minimum size of 48 × 48 dp. A caller that fixes a smaller size still wins.

**What a button renderer must do:**

- Put `modifier` on the outermost node, first in its chain, and make that node the clickable one. It carries the
  caller's `weight`, focus, semantics and test tag, and the minimum size.
- Make a `Content` button one node with `Role.Button`, named by its label.
- Pass `state.enabled` to `clickable`. The guard stops the click, but only this tells a screen reader that the
  button is disabled.
- Give `Skeleton` no text and no click action.
- Use every field of the state, or delegate. The example draws no icons, and frnk's own screens pass none. If
  your app passes `leadingIcon` or `trailingIcon`, draw them too.

**What a text renderer must do** (`FrnkTextRenderer`, `Render(state, modifier)`):

- **The outermost node exposes the text itself.** `BasicText(text, modifier)` is right.
  `Box(modifier) { BasicText(text) }` is wrong, because a `heading()` from the caller lands on the box and not on
  the text.
- That node must not merge its descendants. A clickable row around the text would lose its name.
- To reuse frnk's drawing, call `FrnkDefaultTextRenderer`, never `FrnkText`.
- Use every field of the state. The letter case of a role is in the theme too, for example
  `Theme[letterCases][ThemeToken(textRoleSectionTitle.name)]`.
- It also draws button labels, unless your button renderer draws its label another way.
- It never receives the deprecated text states. frnk draws those.

**Limits:**

- Declare a renderer as an `object` or a top-level `val`. One built during composition recomposes every button or
  text.
- Write renderers in Kotlin. Swift sees `FrnkButtonRenderer` and `FrnkTextRenderer` as empty protocols, because
  composable functions are not exported.
- Only `FrnkButton` and `FrnkText` are replaceable. Icon buttons, swipe actions, rows, the badge of
  `FrnkHeadlineTopBar`, and the paywall's plan cards and legal links keep frnk's shape, and only their text
  changes.
- `components` does not change the tab bar. On iOS it draws its own labels, and on Android it shows only icons.
- On Android, dialogs and sheets inherit `components` and `appTheme`. On iOS this is not checked yet
  ([DECISIONS.md](DECISIONS.md#open-work)).

The demo's "Replaced components" page shows a complete renderer, with an outline for `Medium` and with icons:
`demo/shared/src/commonMain/kotlin/dev/jdgarita/frnk/demo/ui/component/DemoButtonRenderer.kt`.

### 9.3 Testing your renderer

frnk's own contract tests are in `frnk/ui/components/src/contractTest/kotlin`. They check the rules above:
name, role, minimum size, disabled state, haptics, and that the caller's modifier works. They check semantics and
sizes, not the look.

Add the folder to the host tests of the module that holds your renderer. The path assumes the submodule is at
`frnk/`:

```kotlin
kotlin {
    android {
        withHostTest { isIncludeAndroidResources = true }
    }
    sourceSets {
        getByName("androidHostTest") {
            kotlin.srcDir(rootDir.resolve("frnk/frnk/ui/components/src/contractTest/kotlin"))
            dependencies {
                implementation(frnkLibs.kotlin.test)
                implementation(frnkLibs.compose.ui.test)
                implementation(frnkLibs.androidx.compose.ui.test.manifest)
                implementation(frnkLibs.robolectric)
            }
        }
    }
}
```

Then add one class per renderer in `src/androidHostTest`:

```kotlin
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.LEGACY)
@Config(sdk = [34])
class MyButtonRendererContractTest : FrnkButtonContractTest() {
    override val renderer: FrnkButtonRenderer = MyButtonRenderer
}
```

`FrnkTextContractTest` does the same for a `FrnkTextRenderer`. If your renderer reads your own
`CompositionLocal`s, override `WrapInTheme` and provide them inside `FrnkTheme(config = themeConfig)`. Run them
with `./gradlew :<module>:testAndroidHostTest`.

### 9.4 Moving off the deprecated text and button API

The old API still compiles, with warnings, except for the cases below the table. Deprecated text is drawn as
before, always by frnk, so a replaced text renderer does not change it.

| Deprecated | Use instead |
| --- | --- |
| `variant = FrnkButtonVariant.Filled` / `Outlined` / `Ghost` | `emphasis = FrnkButtonEmphasis.High` / `Medium` / `Low` |
| `leadingIcon = imageVector` on a button | `leadingIcon = FrnkIconSource.Vector(imageVector)` |
| `FrnkTextState.Title(…)` | `FrnkTextState.Content(…, role = FrnkTextRole.Title)` |
| `FrnkTextState.TitleMedium(…)` | role `CardTitle`, `RowTitle` or `Metric` |
| `FrnkTextState.HeadlineSmall(…)` | role `ModalTitle` |
| `FrnkTextState.Body(…)`, `BodyMedium(…)`, `BodySmall(…)` | role `Body`, `BodySecondary`, `Caption` |
| `FrnkTextState.Raw(…)` | the role that says what the text is for, or `Inherit` to keep the ambient style |
| `color = token` on a text | a `tone`. For any other color, wrap the text in `ProvideContentColor` |
| `style`, `fontSize`, `fontWeight` on a text | a role, restyled with `textStyleOverrides` if needed |
| `singleLine = true` on a text | `maxLines = 1` |
| `skeleton = …` on a text, `FrnkTextDefaultSkeleton` | `FrnkTextState.Skeleton` while the text loads |
| `FrnkTextState.AppName(…)` | your own composable: brand text is a look, not a role |
| `spacingScreenPadding`, `spacingIconPadding`, `spacingListItemPadding`, `spacingSectionSpacing` | `spacingScreenEdge`, `spacingInlineIconGap`, `spacingCardPadding`, `spacingSectionGap` |
| `FrnkSpacing.screenPadding`, `iconPadding`, `listItemPadding`, `sectionSpacing` | the same four roles, read with `Theme[spacing][…]` |
| `FrnkDialogDefaults.ActionMinHeight` | `sizeOverrides` with `sizeControlHeight` |

These do not compile any more:

- `FrnkButtonState.Content("Save", false)`. Name the argument: `enabled = false`.
- A nullable `ImageVector?` as `leadingIcon` without a `variant`. Pass `icon?.let { FrnkIconSource.Vector(it) }`.
- `.text`, `.variant` or `copy(text = …)` on a button state. Use `label` and `emphasis`.
- `.color`, `.style` and the other look fields on a plain `FrnkTextState`. They are on `FrnkTextState.Legacy`.
- An exhaustive `when` over `FrnkTextState`. Add a `Content` branch.
- `FrnkApp` with `onNavigationModule` passed by position inside the parentheses. Name it, or pass it as the
  trailing lambda.

## 10. Demo isolation & the upstream rule

`demo-android` / `iosDemoApp` are **pure host harnesses**: they only initialize frnk, provide config
overrides, and showcase default behavior — they contain **zero** reusable library logic (the shared demo UI
itself lives in `:demo-shared`, consumed by both). Treat them as disposable references for how a host wires
the toolkit.

**The upstream rule:** anything reusable belongs **inside** a `frnk` module, never at the app layer. When
building a feature in a host, ask whether it can be abstracted upstream into the toolkit (a new atom, a
backend interface + impl pair, a scaffold) so every future host inherits it. If something genuinely must live
at the app level (a host-only screen, brand assets), keep it there — but the default is upstream.
