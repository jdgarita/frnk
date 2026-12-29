package dev.jdgarita.frnk.ui.scaffolds

import kotlin.test.Test
import kotlin.test.assertEquals

/** Verifies the iOS actual of [storeListingUrl]. */
class StoreListingUrlTest {
    @Test
    fun the_ios_listing_is_the_app_store_review_page_with_or_without_the_id_prefix() {
        listOf("123456789", "id123456789").forEach { appStoreId ->
            assertEquals(
                "https://apps.apple.com/app/id123456789?action=write-review",
                storeListingUrl(appStoreId = appStoreId, androidPackageName = "dev.example.app")
            )
        }
    }

    /** The App Store is keyed by the id alone, so the Android package does not change the URL. */
    @Test
    fun the_ios_listing_ignores_the_android_package_name() {
        assertEquals(
            storeListingUrl(appStoreId = "123456789", androidPackageName = "dev.example.app"),
            storeListingUrl(appStoreId = "123456789", androidPackageName = "")
        )
    }
}