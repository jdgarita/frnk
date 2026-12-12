package dev.jdgarita.frnk.ui.scaffolds.settings

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/**
 * Koin bindings for the settings scaffold. Hosts that drive [FrnkSettingsScreen] with [SettingsViewModel]
 * must install this module (or `includes(settingsScaffoldModule)` it from a parent module);
 * `frnkUiModules()` in `:ui-app` includes it.
 *
 * The ViewModel takes no initial state: it starts from [SettingsModelState.DEFAULT], and a host hands
 * over its own catalogue with [SettingsIntent.ConfigChanged].
 *
 * The `ObserveProStatusUseCase` is resolved via Koin (`get()`) — its binding ships in
 * `monetizationModule`, so hosts that resolve [SettingsViewModel] must install monetization. A
 * `HapticsPreference` (`hapticsPreferenceModule`) is optional: when bound, the haptics row shows the
 * stored switch.
 */
val settingsScaffoldModule =
    module {
        viewModel { SettingsViewModel(observeProStatus = get(), hapticsPreference = getOrNull()) }
    }