plugins {
    id("frnk.kmp.library.composehosttest")
}

// :ui-components — the design-system component tier: the component contract, atoms, molecules, organisms,
// and the vendored placeholder/skeleton machinery, built on compose-unstyled (headless, NOT Material3).
// Sits above :ui-theme, below :ui-scaffolds. Kotlin packages:
// dev.jdgarita.frnk.ui.{contract,atoms,molecules,organisms,placeholder}.
//
// The composehosttest convention plugin supplies: frnk.kmp.library.compose, withHostTest { isInclude…},
// the commonDebug @Preview source set + its dependsOn edges, and the androidHostTest test bundle
// (kotlin-test, coroutines-test, compose-ui-test, ui-test-manifest, robolectric), shared with
// :ui-scaffolds.
kotlin {
    android {
        namespace = "${libs.versions.frnk.groupId.get()}.ui.components"
    }
    sourceSets {
        commonMain.dependencies {
            // Tokens + theme engine; transitively re-exports compose-unstyled `theming` (Theme[...] lookups)
            // and the :haptics contract (LocalFrnkHaptics / HapticType the interactive atoms call).
            api(projects.uiTheme)

            // compose-unstyled headless primitives the atoms wrap. implementation so the consumer surface
            // stays slim (`theming` is exported by :ui-theme).
            implementation(libs.compose.unstyled.primitives)
            implementation(libs.compose.unstyled.button)
            implementation(libs.compose.unstyled.icon)
            implementation(libs.compose.unstyled.separators)
            // FrnkDialog presents through compose-unstyled's Modal (its own platform window with dialog
            // semantics, as FrnkModalSheet does) and swallows back with the multiplatform BackHandler.
            implementation(libs.compose.unstyled.modal)
            implementation(libs.compose.ui.backhandler)
            // Default Lucide vectors used by atom previews + the FrnkTopAppBar host test. Hosts override
            // every icon via FrnkThemeConfig, so consumers don't take a Lucide dependency unless they
            // reference Lucide vectors at their own call sites.
            implementation(libs.icons.lucide)
        }
        // The component contract tests have their own folder, so a host can add the same folder to its own
        // androidHostTest and run them against its renderers.
        getByName("androidHostTest").kotlin.srcDir("src/contractTest/kotlin")
    }
}