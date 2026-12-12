plugins {
    id("frnk.kmp.library.hosttest")
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    android {
        namespace = "${libs.versions.frnk.groupId.get()}.core.nav"
    }
    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.coroutines.core)
            // Type-safe nav routes (FrnkTabRoute / FrnkRootRoute are @Serializable). Core only —
            // Navigation3 encodes routes via savedstate's SavedStateEncoder, so
            // kotlinx-serialization-json is not needed.
            api(libs.kotlinx.serialization.core)
            // Navigation3 runtime: the half of nav3 without NavDisplay (NavKey, NavBackStack). It brings
            // compose.runtime transitively, but this module has no composables and no Compose compiler
            // plugin. `api` so the routes' `: NavKey` supertype and the back-stack helpers are visible to
            // consumers.
            api(libs.androidx.navigation3.runtime)
        }
    }
}