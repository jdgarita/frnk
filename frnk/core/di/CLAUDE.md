# :core-di

Host-facing Koin bootstrap helpers (`dev.jdgarita.frnk.di`).

## Public surface

- `initializeFrnk(modules: List<Module>, validate: Boolean = false, validator: (Koin) -> Unit = {}, extraConfig: KoinApplication.() -> Unit = {}): KoinApplication` — one-shot `startKoin`. Hosts pass an **explicit module list** (`frnkUiModules() + databaseModule + prefsModule + postHogAnalyticsModule(config) + sentryCrashReportingModule(config) + …`); there is no backend/observability/monetization switch. See `docs/HOST_INTEGRATION.md` §4 for the canonical snippet. The additive `validate`/`validator` params (default off/no-op) run `validator(koin)` right after `startKoin` for fail-fast bootstrap checks — but **the rule set lives in `:ui-app`** (`Koin::validateFrnkBootstrap`), not here: this module names no capability type and just runs whatever check it is handed, preserving the "no capability knowledge" rule.
- **androidMain** `initializeFrnk(context, modules, validate, validator, extraConfig)` — also sets `DatabaseContext.application` and registers `androidContext(...)`; forwards `validate`/`validator` to the common overload. iOS hosts call the common overload.
- **androidMain** `DatabaseContext` — the process-wide Android `Context` seam the data layer and in-app review read (`:data-db-api`'s Room builder, `:data-db-impl`'s database locations, `:data-prefs-impl`'s SharedPreferences-backed `KeyValueStore`, `:app-review-impl`). It lives here so the impls share it without depending on each other; they depend on this module, not the reverse. Hosts that bypass `initializeFrnk` must set it from `Application.onCreate`, before `startKoin` (the demo does): `appReviewModule` reads it at Koin start, not at the first resolve.
- `requireFrnkKoin(): Koin` — fail-fast accessor for hosts. It turns a missing bootstrap into an immediate error that names `initializeFrnk(...)`. `FrnkApp` does not call it: without a bootstrap, `FrnkApp` fails with Koin's own "not started" error when it injects `AppearanceController`.

## Rules

- Keep this module Compose-free and tiny — it's the bottom of the ui column (`ui-app` depends on it; it depends on nothing but Koin).
- Don't reintroduce capability enums or conditional module assembly here; capability selection is the host's module list by design.

## Dependencies

- `commonMain`: `api(libs.koin.core)` (Koin types are in the public signatures).
- `androidMain`: `api(libs.koin.android)`. No project deps — the impls depend on this module for `DatabaseContext`, not vice versa.
- `commonTest`: `kotlin-test` (+ coroutines-test via the `frnk.kmp.library.hosttest` plugin); run with `./gradlew :core-di:testAndroidHostTest`.
