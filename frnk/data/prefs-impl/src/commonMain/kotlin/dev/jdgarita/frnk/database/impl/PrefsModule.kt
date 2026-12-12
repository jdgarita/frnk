package dev.jdgarita.frnk.database.impl

import dev.jdgarita.frnk.database.KeyValueStore
import org.koin.dsl.module

/**
 * Default key-value persistence binding: [KeyValueStore] over `multiplatform-settings`
 * (SharedPreferences on Android, NSUserDefaults on iOS). Separate from
 * `databaseModule` (Room), so install either without the other; the typed
 * `Preference<T>` layer (`:data-prefs-api`) works over whatever this binds.
 */
val prefsModule =
    module {
        single<KeyValueStore> { defaultKeyValueStore() }
    }