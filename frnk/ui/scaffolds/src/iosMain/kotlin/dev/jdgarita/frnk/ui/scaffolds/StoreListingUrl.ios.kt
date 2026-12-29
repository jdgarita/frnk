package dev.jdgarita.frnk.ui.scaffolds

internal actual fun storeListingUrl(
    appStoreId: String,
    androidPackageName: String
): String = "https://apps.apple.com/app/id${appStoreId.removePrefix("id")}?action=write-review"