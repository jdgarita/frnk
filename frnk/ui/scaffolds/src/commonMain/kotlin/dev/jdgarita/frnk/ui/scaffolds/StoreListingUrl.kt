package dev.jdgarita.frnk.ui.scaffolds

/**
 * The https URL of the app's listing in this platform's store. Each platform reads only its own
 * parameter. [appStoreId] may start with `id`.
 */
internal expect fun storeListingUrl(
    appStoreId: String,
    androidPackageName: String
): String