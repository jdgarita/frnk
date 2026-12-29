plugins {
    id("frnk.kmp.library.composehosttest")
}

// :ui-scaffolds: page templates (Onboarding / Settings / Home / FrnkScreenScaffold), the modal sheet
// and step flow, and the Compose binding layer for the MVI engine (FrnkScreen) and the Navigation3
// engine (FrnkNavDisplay, rememberFrnkNavBackStack, slide animations). Sits above :ui-components,
// below :ui-bottom-nav. Kotlin packages: dev.jdgarita.frnk.ui.{scaffolds,mvi,nav}.
kotlin {
    android {
        namespace = "${libs.versions.frnk.groupId.get()}.ui.scaffolds"
    }
    sourceSets {
        commonMain.dependencies {
            // The atoms/molecules/organisms design system (and, transitively, :ui-theme + :haptics).
            api(projects.uiComponents)
            // The MVI engine (MviViewModel/UiState/…) + the Compose-free Nav3 contract (NavKey/NavBackStack/
            // FrnkTabRoute/FrnkRootRoute) these Compose bindings bind. api so hosts get them transitively.
            api(projects.coreMvi)
            api(projects.coreNav)
            // FeedbackEmail (mailto draft) behind FeedbackEmailLauncher; available transitively via coreMvi
            // but declared directly since used here.
            implementation(projects.sharedUtils)
            // KeyValueStore + Preference<T> backing OnboardingGate (the first-launch gate).
            // implementation (not api): OnboardingGate's constructor is internal, so KeyValueStore
            // never appears in this module's public API and consumers don't need it transitively.
            // Pure stdlib, no SDK/native cinterop, so umbrella XCFrameworks stay clean.
            implementation(projects.dataPrefsApi)
            // ObserveProStatusUseCase — required by HomeViewModel and SettingsViewModel, so the VMs read
            // Free/Pro internally instead of having it threaded down through Compose. Pure-interface
            // domain module (no billing SDK / no native cinterop). implementation (not api): the VM is
            // constructed only via Koin, so the use case never appears on this module's public surface.
            implementation(projects.monetizationApi)
            // AppReviewRequester behind FrnkAppReviewPrompt. api: AppReviewError (and AppResult, which it
            // exports from :shared-utils) are in the prompt's public signature. Pure contract: the host
            // installs :app-review-impl.
            api(projects.appReviewApi)

            // Koin: koinViewModel() in the VM-backed scaffolds, koinEntryProvider() + the navigation<Route>
            // DSL in FrnkNavDisplay. api so hosts build their own graphs/screens without redeclaring.
            api(libs.koin.compose)
            api(libs.koin.compose.viewmodel)
            api(libs.koin.navigation3)
            // Lifecycle-aware Compose collection (collectAsStateWithLifecycle / repeatOnLifecycle) powering
            // FrnkScreen. api so hosts inherit it for their own screens.
            api(libs.androidx.lifecycle.runtime.compose)
            // Navigation3 engine: ui = NavDisplay/scene, runtime = NavKey/NavBackStack, viewmodel = the
            // ViewModel-store entry decorator. api so hosts can build their own graphs. Pure Kotlin/Compose,
            // no native cinterop, so umbrella XCFrameworks stay clean.
            api(libs.androidx.navigation3.ui)
            api(libs.androidx.navigation3.runtime)
            api(libs.androidx.navigation3.viewmodel)
            // Multiplatform BackHandler (androidx.compose.ui.backhandler), used by FrnkScreen,
            // FrnkModalSheet and FrnkStepFlow.
            implementation(libs.compose.ui.backhandler)
            // FrnkModalSheet: compose-unstyled's modal bottom sheet (+ the modal window it lives in).
            // implementation: the sheet's public API takes only Compose/frnk types.
            implementation(libs.compose.unstyled.modal.bottom.sheet)
            implementation(libs.compose.unstyled.modal)
        }

        // The plugin adds test dependencies only to androidHostTest. iosTest covers the iOS actuals.
        iosTest.dependencies {
            implementation(libs.kotlin.test)
        }

        // HomeViewModelTest constructs a FrnkTopAppBarAction with a Lucide vector directly (the scaffold
        // production code resolves icons from FrnkIcons tokens, so Lucide is test-only here).
        getByName("androidHostTest").dependencies {
            implementation(libs.icons.lucide)
        }
    }
}