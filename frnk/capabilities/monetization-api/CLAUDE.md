# monetization-api

Pure-interface monetization contract. No RevenueCat, no Play Billing, no StoreKit.

## Contents — the frnk-owned Free/Pro layer (P3-3)

Two layers, so god mode + Pro logic stay independent of any billing SDK:

- `monetization/EntitlementProvider.kt` — the **pluggable billing backend** (RC + the demo fake implement
  it): `isPro: StateFlow<Boolean>` + `refresh()` + `offerings()` + `purchase(id)` + `restore()` +
  `syncPurchases()` (silent receipt sync — no store UI, safe to run opportunistically, e.g. before
  selling), all returning `AppResult` (never throw). **Extends `IdentitySource`** (`:identity-api`)
  for `identify(id)` — the same contract the observability sinks implement, so the log-in call is
  shaped identically everywhere. An **unconfigured** SDK still returns `AppResult.Success`, so hosts
  without billing keys are never blocked; a real login failure against a configured backend returns
  `AppResult.Failure(IdentityError.Error)` so callers can gate on the sync having happened.
- `monetization/EntitlementManager.kt` — the **toolkit's canonical source of truth** feature code reads.
  Wraps a provider and overlays a persisted **god mode** override. `status: StateFlow<EntitlementStatus>`,
  `isPro`, `isGodMode`, `setGodMode(...)`, + delegating `offerings`/`purchase`/`restorePurchases`/
  `syncPurchases`. **Also extends `IdentitySource`**, delegating `identify(id)` straight to the
  provider; this is the one sink `DefaultSyncAuthUseCase` gates on.
- `monetization/Feature.kt` — the **open marker** `interface Feature { val id: String }`. Type-safe and
  host-extensible (Tier 3.1): hosts implement it (typically via their own enum:
  `enum class AppFeature(override val id: String) : Feature { … }`), so `Feature("typo")` no longer
  compiles. Mirrors the `NavKey`-marker / `FrnkTabRoute`-catalogue split.
- `monetization/FrnkFeature.kt` — the toolkit's own catalogue: `enum class FrnkFeature(override val id) :
  Feature { Premium, UnlimitedExports, AdFree }` — closed, exhaustive, the shape hosts copy.
- `monetization/DefaultEntitlementManager.kt` — the pure-Kotlin impl. `isPro = provider.isPro || godMode`;
  god mode persisted via `KeyValueStore`'s typed `booleanPreference("frnk.god_mode", default = false)`
  (P4-3 — same key/representation as a raw `putBoolean`); sets analytics user-properties
  `is_pro`/`pro_source`/`god_mode` and emits the purchase funnel events. Construction launches
  `provider.refresh()` in the injected scope so purchased state hydrates on cold launch (a provider
  whose `isPro` starts `false` would otherwise report Free until some paywall interaction fetched
  customer info); the binding stays lazy (NOT `createdAtStart`, which would crash `startKoin` before
  `validateFrnkBootstrap` can explain a missing dep) — the validated path resolves it at bootstrap.
- `monetization/EntitlementStatus.kt` — `EntitlementStatus(isPro, source: ProSource{None,Purchase,GodMode},
  isTrial = false, expiresAt: Instant? = null, willRenew = false)`. The three trial fields come from
  `EntitlementProvider.proDetails` (`ProEntitlementDetails`; defaulted to a constant `None` flow so
  older providers/fakes compile) and are populated **only** for `ProSource.Purchase` — Free and god
  mode always report no trial / expiration / renewal. Providers publish details before turning
  `isPro` on and after turning it off, so the manager's `combine` never pairs Pro with stale details.
- `monetization/ProProduct.kt` — SDK-free purchasable plan (`ProPlan{Weekly,Monthly,Yearly,Lifetime,Other}`,
  prices, `hasFreeTrial`, `badge`, `freeTrialPeriod: ProPeriod?` — the store's trial length as `value` + `ProPeriodUnit`,
  with `approximateDays` for plural copy) the paywall renders.
- `monetization/MonetizationError.kt` — typed offerings/purchase/restore failures. `AlreadyOwned`
  means "the store says you already own this" — callers recover by falling through to a restore
  instead of dead-ending (the paywall does exactly that).
- `monetization/FeatureGate.kt` — gating helper over the manager: `canUse(feature)`, reactive
  `observe(feature)`, `requestUpgrade(source)` (emits `paywall_viewed`, returns `PAYWALL_ROUTE_KEY`),
  host-configurable `freeFeatures` (matched by `Feature.id`, so the check is correct across any `Feature`
  impl). Note: `freeFeatures` is **not** wired through `monetizationModule` today (binds the `emptySet()`
  default) — configuring it requires overriding the `FeatureGate` Koin binding.
- `monetization/usecase/ObserveProStatusUseCase.kt` — the toolkit's **first use case**: an injectable
  `fun interface` returning `StateFlow<Boolean>` so ViewModels read Free/Pro via Koin instead of having
  it threaded down through Compose. `DefaultObserveProStatusUseCase` re-exposes `EntitlementManager.isPro`.
  Consumed by `:ui-scaffolds`' `HomeViewModel` and `SettingsViewModel`, which require it, and by
  `:shared-monetization-ui`'s `PaywallViewModel`.
- `monetization/usecase/PaywallPurchaseUseCase.kt` — the paywall's **purchase use case**: an injectable
  `interface` exposing `offerings()`/`purchase(id)`/`restore()`/`sync()` (all `AppResult`, never throw) so
  `PaywallViewModel` runs the billing flow via Koin instead of depending on `EntitlementManager`
  directly. `DefaultPaywallPurchaseUseCase` delegates to `EntitlementManager` (which keeps the analytics
  funnel). Consumed by `:shared-monetization-ui`'s `PaywallViewModel`.
- `monetization/usecase/SyncAuthUseCase.kt` — the **auth-sync use case** (moved in from the Faint host):
  `identify()` ensures the anonymous identity exists (`:identity-api`'s `AnonymousIdentityProvider`)
  and fans that uid out to every `IdentitySource` in the graph, so a request never leaves the device
  with a uid the billing backend doesn't know. Gate-on-sync callers stop on the `AppResult.Failure`;
  best-effort callers (e.g. a bootstrap warmup) ignore the result.

  `DefaultSyncAuthUseCase` takes four dependencies — `AnonymousIdentityProvider`,
  `EntitlementManager`, `CrashReporter`, `AnalyticsTracker` — and runs `ensureSignedIn()` →
  `crashReporter.identify(id)` → `analyticsTracker.identify(id)` → `entitlementManager.identify(id)`.
  Three rules are load-bearing and easy to break:
  1. **Only the entitlement sink gates.** The two observability results are deliberately discarded
     (each already logs its own failure), so an unreachable sink degrades telemetry rather than
     blocking a scan — the same graceful-degradation promise `EntitlementProvider` makes for a
     missing billing key. `DefaultSyncAuthUseCaseTest` pins this; don't turn it into a checked call.
  2. **`IdentitySynced` is emitted here, not in the analytics binding** — after the step that decides
     success, so it can't report a sync that then failed in RevenueCat.
  3. **Exactly one funnel event per call**: `IdentitySynced` xor `IdentitySyncFailed`. The failure
     event carries `stage` (`sign_in` | `entitlement`) and `error_type`, both low-cardinality, so the
     two failure modes — identity provider down vs. billing backend unreachable — stay distinguishable.
     `IdentityError` collapses to `CommonError.Unknown` on the public contract, since it carries no
     cause worth forwarding.
- `monetization/MonetizationModule.kt` — `monetizationModule` binds `EntitlementManager`
  (`DefaultEntitlementManager`) + `FeatureGate` + `ObserveProStatusUseCase`
  (`DefaultObserveProStatusUseCase`) + `PaywallPurchaseUseCase` (`DefaultPaywallPurchaseUseCase`) +
  `SyncAuthUseCase` (`DefaultSyncAuthUseCase`) over whatever `EntitlementProvider` the host installs.
  Requires an `EntitlementProvider` + `KeyValueStore` + `AnalyticsTracker` + `AnonymousIdentityProvider`
  in the graph.

## Rules

- **No SDK dependencies.** RevenueCat artifacts live in `:monetization-impl`. A new provider
  (Adapty, …) implements `EntitlementProvider` in its own `*-impl` module, installed by the host's
  `initializeFrnk(...)` module list; `monetizationModule` is unchanged.
- **No DI-bootstrap seam here.** Host-facing Koin assembly lives entirely in `:core-di`
  (`initializeFrnk` + `requireFrnkKoin`); the vestigial `di/ToolkitDiModule.kt` expect/actual
  (both actuals returned `emptyList()`) was deleted at restructure Stage 8.
- `api`-exports `:analytics-api` (`AnalyticsTracker`, `AppResult`/error types), `:data-prefs-api`
  (`KeyValueStore` + the typed `Preference` layer, for god-mode persistence in
  `DefaultEntitlementManager` — monetization never touches the SQL driver SPI, so `:data-db-api`
  is deliberately NOT a dependency since the Stage 4 split), **and** `:identity-api`
  (`AnonymousIdentityProvider`, the identity half of `SyncAuthUseCase`).
- `koin.core` is on the `api` surface — these types are resolved via Koin at call sites.

## Dependencies

- `api(projects.analyticsApi)`, `api(projects.identityApi)`, `api(projects.dataPrefsApi)`,
  `api(libs.kotlinx.coroutines.core)`, `api(libs.koin.core)`. `commonTest`: `kotlin.test` +
  `kotlinx.coroutines.test`.

## Demo

`SyncAuthUseCase` has no dedicated demo surface: it was moved in as-is from the Faint host (where the
scanner and the bootstrap warmup exercise it), and the demo has no backend to sync against. The demo
graph stays resolvable — `:demo-shared`'s `frnkAppModule` binds a `FakeAnonymousIdentityProvider`
alongside its `FakeEntitlementProvider` — and the behavior is covered by
`DefaultSyncAuthUseCaseTest` in `commonTest`.
