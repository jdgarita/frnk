package dev.jdgarita.frnk.ui.scaffolds.onboarding

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/**
 * Koin bindings for the onboarding scaffold. Hosts that drive [FrnkOnboardingScreen] with
 * [OnboardingViewModel] must install this module (or `includes(onboardingScaffoldModule)` it
 * from a parent module).
 *
 * The ViewModel takes no constructor params: the page catalog arrives as [OnboardingArguments] at
 * attach time (via the host's [dev.jdgarita.frnk.ui.mvi.FrnkScreen]), keeping it
 * at the composable boundary rather than in the DI graph.
 */
val onboardingScaffoldModule =
    module {
        viewModel { OnboardingViewModel() }
    }