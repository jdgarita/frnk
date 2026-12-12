package dev.jdgarita.frnk.monetization.usecase

import kotlinx.coroutines.flow.StateFlow

/**
 * The toolkit's first **use case** — a thin, injectable domain operation that ViewModels resolve via
 * Koin instead of receiving domain state threaded down through Compose.
 *
 * Exposes the canonical reactive Free/Pro flag (provider OR god mode) sourced from
 * [EntitlementManager][dev.jdgarita.frnk.monetization.EntitlementManager]. The default binding
 * ([DefaultObserveProStatusUseCase]) ships in
 * [monetizationModule][dev.jdgarita.frnk.monetization.monetizationModule], which is part of the standard
 * graph. Resolve it with `get()`. Do not add a `getOrNull()` or no-op fallback that reads as Free: it hides
 * an incomplete graph. `docs/HOST_INTEGRATION.md` §4 has the one narrow opt-out.
 */
fun interface ObserveProStatusUseCase {
    /** Reactive Free/Pro status (provider OR god mode). */
    operator fun invoke(): StateFlow<Boolean>
}