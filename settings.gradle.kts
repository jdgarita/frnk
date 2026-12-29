@file:Suppress("UnstableApiUsage")

pluginManagement {
    // frnk's Gradle convention plugins (frnk.kmp.library, …) live in a standalone included build so
    // their plugin classpath attaches only to projects that apply them — avoiding the buildSrc
    // whole-build classpath leak that clashes with `alias(...) apply false` version requests.
    includeBuild("build-logic")
    repositories {
        google {
            content {
                includeGroupByRegex(".*google.*")
                includeGroupByRegex(".*android.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven("https://maven.pkg.jetbrains.space/public/p/compose/dev")
    }
}

plugins { id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0" }

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

rootProject.name = "frnk"

include(
    ":core-di",
    ":shared-utils",
    ":core-mvi",
    ":core-nav",
    ":core-platform",
    ":haptics",
    ":ui-theme",
    ":ui-components",
    ":ui-scaffolds",
    ":ui-bottom-nav",
    ":data-db-api",
    ":data-db-impl",
    ":data-prefs-api",
    ":data-prefs-impl",
    ":analytics-api",
    ":analytics-posthog",
    ":crash-sentry",
    ":identity-api",
    ":camera",
    ":permissions",
    ":local-notifications-api",
    ":local-notifications-impl",
    ":app-review-api",
    ":app-review-impl",
    ":monetization-api",
    ":monetization-impl",
    ":shared-monetization-ui",
    ":ui-app",
    ":demo-shared",
    ":demo-android"
)

// Gradle project names are flat; the directories are layered under frnk/ (core/data/ui/capabilities)
// and demo/. Composite-build substitution matches group:name, so a directory can move without
// breaking hosts, but renaming a project does.
mapOf(
    "core-di" to "frnk/core/di",
    "shared-utils" to "frnk/core/util",
    "core-mvi" to "frnk/core/mvi",
    "core-nav" to "frnk/core/nav",
    "core-platform" to "frnk/core/platform",
    "haptics" to "frnk/capabilities/haptics",
    "ui-theme" to "frnk/ui/theme",
    "ui-components" to "frnk/ui/components",
    "ui-scaffolds" to "frnk/ui/scaffolds",
    "data-db-api" to "frnk/data/db-api",
    "data-db-impl" to "frnk/data/db-impl",
    "data-prefs-api" to "frnk/data/prefs-api",
    "data-prefs-impl" to "frnk/data/prefs-impl",
    "ui-bottom-nav" to "frnk/ui/bottom-nav",
    "ui-app" to "frnk/ui/app",
    "analytics-api" to "frnk/capabilities/analytics-api",
    "analytics-posthog" to "frnk/capabilities/analytics-posthog",
    "crash-sentry" to "frnk/capabilities/crash-sentry",
    "identity-api" to "frnk/capabilities/identity-api",
    "camera" to "frnk/capabilities/camera",
    "permissions" to "frnk/capabilities/permissions",
    "local-notifications-api" to "frnk/capabilities/local-notifications-api",
    "local-notifications-impl" to "frnk/capabilities/local-notifications-impl",
    "app-review-api" to "frnk/capabilities/app-review-api",
    "app-review-impl" to "frnk/capabilities/app-review-impl",
    "monetization-api" to "frnk/capabilities/monetization-api",
    "monetization-impl" to "frnk/capabilities/monetization-impl",
    "shared-monetization-ui" to "frnk/capabilities/monetization-ui",
    "demo-shared" to "demo/shared",
    "demo-android" to "demo/android-app"
).forEach { (name, dir) ->
    project(":$name").projectDir = file(dir)
}