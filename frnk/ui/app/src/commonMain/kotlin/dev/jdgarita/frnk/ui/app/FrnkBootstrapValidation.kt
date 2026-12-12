package dev.jdgarita.frnk.ui.app

import dev.jdgarita.frnk.backend.AnalyticsTracker
import dev.jdgarita.frnk.backend.CrashReporter
import dev.jdgarita.frnk.identity.AnonymousIdentityProvider
import dev.jdgarita.frnk.monetization.EntitlementManager
import dev.jdgarita.frnk.monetization.usecase.ObserveProStatusUseCase
import org.koin.core.Koin
import org.koin.core.KoinApplication
import org.koin.core.error.InstanceCreationException

/**
 * Fail-fast check that the started [Koin] graph holds the modules a frnk-UI host requires, turning an
 * incomplete `initializeFrnk(...)` list into one explained crash naming the missing module instead of a
 * deep `NoDefinitionFound` the first time a scaffold resolves a binding.
 *
 * Wire it via `initializeFrnk(modules = …, validate = true, validator = Koin::validateFrnkBootstrap)`,
 * or call [KoinApplication.checkFrnkModules] on the returned application.
 *
 * **Required** (missing ⇒ throw): the observability pair (`AnalyticsTracker` = PostHog,
 * `CrashReporter` = Sentry — `frnkModules { observability(…) }` cannot omit them, so these two checks
 * only ever fire on a hand-built `initializeFrnk(modules = listOf(…))` list) and the monetization stack
 * (`ObserveProStatusUseCase` + `EntitlementManager` — the Home and Settings scaffolds read
 * pro-status) together with the `AnonymousIdentityProvider` its `SyncAuthUseCase` fans out from.
 * **Never checked:** `DatabaseFactory`, which a host without a database omits, and `KeyValueStore` and
 * `EntitlementProvider`, which `monetizationModule` needs. If one of those two is missing, this check
 * passes and the app crashes when a screen first resolves the stack, so install `prefsModule` and a
 * provider with `monetizationModule`.
 *
 * This runs **after** `startKoin`, so it can only detect *missing* bindings — it cannot see a *duplicate*
 * install (two modules collapse to one binding). Preventing that double-install is [frnkModules]'s
 * job (one `observability(…)` call and the single-slot `identity` make it unrepresentable).
 */
fun Koin.validateFrnkBootstrap() {
    val missing =
        buildList {
            if (!isBound<AnalyticsTracker>()) {
                add(
                    "analytics — install postHogAnalyticsModule(config) (:analytics-posthog); " +
                        "frnkModules { observability(sentry = …) } does it for you"
                )
            }
            if (!isBound<CrashReporter>()) {
                add(
                    "crash reporting — install sentryCrashReportingModule(config) (:crash-sentry); " +
                        "frnkModules { observability(sentry = …) } does it for you"
                )
            }
            if (!isBound<ObserveProStatusUseCase>() || !isBound<EntitlementManager>()) {
                add(
                    "monetization — the Home and Settings scaffolds need ObserveProStatusUseCase; install " +
                        "monetizationModule (:monetization-api) over an EntitlementProvider " +
                        "(e.g. revenueCatModule from :monetization-impl) + paywallScaffoldModule"
                )
            } else if (!isBound<AnonymousIdentityProvider>()) {
                // Only reported once the stack is there: SyncAuthUseCase (monetizationModule) is the
                // sole toolkit consumer of an identity.
                add(
                    "identity — monetizationModule's SyncAuthUseCase needs an AnonymousIdentityProvider; " +
                        "assign frnkModules { identity = revenueCatIdentityModule } (:monetization-impl, " +
                        "the RevenueCat app user id) or a host AnonymousIdentityProvider binding"
                )
            }
        }
    check(missing.isEmpty()) {
        buildString {
            append("frnk bootstrap is incomplete — initializeFrnk(...) is missing required bindings:")
            missing.forEach { append("\n  • ").append(it) }
            append("\nSee docs/HOST_INTEGRATION.md §4, or assemble the list with frnkModules { }.")
        }
    }
}

/** [validateFrnkBootstrap] over a [KoinApplication]'s [Koin] — call it on the `initializeFrnk(...)` result. */
fun KoinApplication.checkFrnkModules() = koin.validateFrnkBootstrap()

/**
 * Whether [T] has a binding the host installed. A definition that is present but fails to construct
 * because a *transitive* dep is missing ([InstanceCreationException]) counts as bound, so a
 * leaf that has its own check is reported once (e.g. a missing `AnalyticsTracker` surfaces as
 * "analytics", not as a misleading "monetization missing" when `monetizationModule` is in fact
 * installed). A missing `KeyValueStore` or `EntitlementProvider` has no check and is not reported. Only
 * a truly absent definition (`getOrNull` returns `null`) is unbound.
 */
private inline fun <reified T : Any> Koin.isBound(): Boolean =
    try {
        getOrNull<T>() != null
    } catch (_: InstanceCreationException) {
        true
    }