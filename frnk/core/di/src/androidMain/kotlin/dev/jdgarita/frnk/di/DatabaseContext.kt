package dev.jdgarita.frnk.di

import android.content.Context

/**
 * Process-wide Android [Context] seam for the data layer and in-app review — `:data-db-api`'s Room
 * builder, `:data-db-impl`'s database locations, `:data-prefs-impl`'s SharedPreferences-backed
 * `KeyValueStore` and `:app-review-impl` all read it.
 *
 * The androidMain `initializeFrnk(context, modules)` overload sets it; a host that bypasses
 * `initializeFrnk` MUST set it from `Application.onCreate` before `startKoin`. Before the first resolve
 * is not enough, because `appReviewModule` reads it at Koin start.
 * Lives here (not in an impl module) so the impls can share it without depending on each other.
 */
object DatabaseContext {
    lateinit var application: Context
}