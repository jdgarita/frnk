package dev.jdgarita.frnk.ui.scaffolds

internal actual fun storeListingUrl(
    appStoreId: String,
    androidPackageName: String
): String = "https://play.google.com/store/apps/details?id=$androidPackageName"