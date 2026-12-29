import org.jetbrains.kotlin.gradle.plugin.mpp.apple.XCFramework

plugins {
    id("frnk.kmp.base")
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    // Demo-owned Room schema: the demo carries its own DemoDatabase, opened through :data-db-api's
    // DatabaseFactory exactly the way a real host opens its schema. The Room + KSP plugins belong to
    // whichever module owns the entities — here, as in a host.
    alias(libs.plugins.androidx.room)
    alias(libs.plugins.ksp)
}

kotlin {
    android {
        namespace = "${libs.versions.frnk.groupId.get()}.demo.shared"
        withHostTest {}
    }

    val xcf = XCFramework("DemoKit")
    listOf(iosArm64(), iosSimulatorArm64()).forEach { t ->
        t.binaries.framework {
            baseName = "DemoKit"
            xcf.add(this)
            isStatic = true
            // No *-impl module is exported. The demo's common surface avoids the optional SDK-backed
            // ones (:monetization-impl / :data-db-impl), so DemoKit carries no bundled SQLite
            // (:data-db-api has only Room's pure-Kotlin runtime) and gets RevenueCat from iosMain only
            // (below). Observability is the deliberate exception: PostHog + Sentry are mandatory for
            // every host, the demo included, so :ui-app (and this module's commonMain) carry them and
            // iosDemoApp links the `PostHog` + `Sentry` SPM products.
            export(projects.sharedUtils)
            // Kotlin/Native `export` is non-transitive, so every module Swift needs is listed directly.
            export(projects.coreMvi)
            export(projects.coreNav)
            export(projects.haptics)
            export(projects.uiTheme)
            export(projects.uiComponents)
            export(projects.uiScaffolds)
            export(projects.uiBottomNav)
            export(projects.analyticsApi)
            // Capability scaffolds: api modules only (their impls, if any, stay out of the
            // common surface so DemoKit links no extra native cinterop).
            export(projects.camera)
            export(projects.permissions)
            // Local notifications contract (trial reminders). Its impl uses only the OS
            // UserNotifications framework — no third-party native SDK — so it ships in DemoKit's
            // common surface without adding any link-time dependency.
            export(projects.localNotificationsApi)
            // In-app review contract. StoreKit is an OS framework, so its impl adds no third-party native
            // SDK on iOS either.
            export(projects.appReviewApi)
            export(projects.dataDbApi)
            export(projects.dataPrefsApi)
            export(projects.monetizationApi)
            export(projects.sharedMonetizationUi)
            // The app root (FrnkApp / frnkTabbedRootModule / FrnkStackShell).
            export(projects.uiApp)
            // The Sentry / PostHog native symbols resolve through the app's SPM products at its link
            // step; defer them here (same approach as a host's own umbrella framework). RevenueCat's are
            // bundled by purchases-kmp.
            linkerOpts("-undefined", "dynamic_lookup")
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(projects.sharedUtils)
            // Matches the iOS export list above: `export` requires a direct api dependency.
            api(projects.coreMvi)
            api(projects.coreNav)
            api(projects.haptics)
            api(projects.uiTheme)
            api(projects.uiComponents)
            api(projects.uiScaffolds)
            // Platform-adaptive bottom nav. The demo consumes the toolkit default from here rather than
            // carrying any nav-bar implementation itself.
            api(projects.uiBottomNav)
            api(projects.analyticsApi)
            // Capability scaffolds (matches the iOS export list above). Only the *-api modules.
            api(projects.camera)
            api(projects.permissions)
            api(projects.localNotificationsApi)
            implementation(projects.localNotificationsImpl)
            api(projects.appReviewApi)
            implementation(projects.appReviewImpl)
            api(projects.dataDbApi)
            api(projects.dataPrefsApi)
            api(projects.monetizationApi)
            api(projects.sharedMonetizationUi)
            // The batteries-included app root. :ui-app carries the mandatory observability pair
            // (:analytics-posthog + :crash-sentry, native SDKs supplied by iosDemoApp via SPM under
            // dynamic_lookup) and otherwise no *-impl, so it adds no RevenueCat/SQLite symbols.
            api(projects.uiApp)
            // The demo bootstraps observability itself (bootstrapDemoKoin takes the two configs).
            implementation(projects.analyticsPosthog)
            implementation(projects.crashSentry)
            api(compose.runtime)
            api(compose.foundation)
            api(compose.ui)
            api(libs.koin.compose)
            api(libs.koin.compose.viewmodel)
            implementation(libs.koin.core)
            // The demo acts as a host and references Lucide glyphs at the call site (its onboarding
            // pages). Real consumers only need this if they likewise name Lucide icons directly;
            // otherwise every icon is overridable through FrnkThemeConfig.
            implementation(libs.icons.lucide)
        }
        // iOS-only native SDK the demo opts into (kept out of commonMain so DemoKit's common surface
        // stays free of it): RevenueCat, so DemoKit can install the REAL revenueCatModule over the fake
        // and iosDemoApp exercises the RevenueCat Test Store path. purchases-kmp bundles the native
        // purchases-ios SDK, so iosDemoApp must NOT link it too: two copies crash at launch.
        iosMain.dependencies {
            implementation(projects.monetizationImpl)
            implementation(libs.revenuecat.core)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
        // The NoteStore round-trip test opens an in-memory Room database under Robolectric (Room's
        // Android builder needs a Context) on the framework driver, which runs on the JVM.
        getByName("androidHostTest").dependencies { implementation(libs.robolectric) }
    }
}

dependencies {
    add("kspAndroid", libs.androidx.room.compiler)
    add("kspIosArm64", libs.androidx.room.compiler)
    add("kspIosSimulatorArm64", libs.androidx.room.compiler)
}

room {
    schemaDirectory("$projectDir/schemas")
}

// Room's KSP task for the host-test compilation writes the generated source directories that
// AGP's lint tasks for that variant read as inputs, but nothing wires the two under the KMP
// Android plugin's `withHostTest {}`, so `check` fails Gradle's task validation ("property has
// implicit dependency"). Declare it; a host applying Room + KSP to a module with host tests and
// running `check` (not just `testAndroidHostTest`) needs the same two lines.
tasks
    .matching { it.name == "generateAndroidHostTestLintModel" || it.name == "lintAnalyzeAndroidHostTest" }
    .configureEach { dependsOn("kspAndroidHostTest") }