package com.amplitude.experiment.storage

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.prefs.Preferences

/**
 * JVM storage implementation backed by [Preferences] for persistence across
 * application restarts.
 */
internal class JvmStorage(
    name: String = "com.amplitude.experiment",
) : Storage {
    private val preferences: Preferences = Preferences.userRoot().node(name)

    override suspend fun get(key: String): String? =
        withContext(Dispatchers.IO) {
            preferences.get(key, null)
        }

    override suspend fun put(
        key: String,
        value: String,
    ): Unit =
        withContext(Dispatchers.IO) {
            preferences.put(key, value)
            preferences.flush()
        }

    override suspend fun delete(key: String): Unit =
        withContext(Dispatchers.IO) {
            preferences.remove(key)
            preferences.flush()
        }

    override suspend fun clear(): Unit =
        withContext(Dispatchers.IO) {
            preferences.clear()
            preferences.flush()
        }
}
