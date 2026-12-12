plugins {
    id("frnk.kmp.library.hosttest")
}

kotlin {
    android {
        namespace = "${libs.versions.frnk.groupId.get()}.monetization.revenuecat"
    }
    sourceSets {
        commonMain.dependencies {
            api(projects.monetizationApi)
            implementation(libs.koin.core)
            implementation(libs.revenuecat.core)
            implementation(libs.revenuecat.result)
        }
    }
}

// purchases-kmp bundles RevenueCat's Swift SDK, which needs Swift compatibility libraries
// (swiftCompatibility56, ...) that a standalone Kotlin/Native test executable does not find, so its link
// fails with undefined symbols. The common tests still run via testAndroidHostTest; native linkage is
// verified by the demo Xcode integration build.
listOf("linkDebugTestIosSimulatorArm64", "iosSimulatorArm64Test").forEach { taskName ->
    tasks.named(taskName) {
        enabled = false
    }
}