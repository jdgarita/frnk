plugins {
    id("frnk.kmp.library.hosttest")
}

kotlin {
    android {
        namespace = "${libs.versions.frnk.groupId.get()}.review.impl"
    }
    sourceSets {
        commonMain.dependencies {
            api(projects.appReviewApi)
            // appReviewModule is a Koin Module — part of the public surface.
            api(libs.koin.core)
            implementation(libs.kotlinx.coroutines.core)
        }
        androidMain.dependencies {
            // DatabaseContext — the bootstrap-owned Android Context seam (set by initializeFrnk(context, …)).
            implementation(projects.coreDi)
            implementation(libs.play.review)
        }
        getByName("androidHostTest").dependencies {
            implementation(libs.robolectric)
        }
    }
}