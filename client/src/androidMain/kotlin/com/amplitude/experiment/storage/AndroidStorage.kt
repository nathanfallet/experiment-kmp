package com.amplitude.experiment.storage

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Android storage implementation using SharedPreferences.
 */
internal class AndroidStorage(
    context: Context,
    private val name: String = "com.amplitude.experiment",
) : Storage {
    private val preferences = context.getSharedPreferences(name, Context.MODE_PRIVATE)

    override suspend fun get(key: String): String? =
        withContext(Dispatchers.IO) {
            preferences.getString(key, null)
        }

    override suspend fun put(
        key: String,
        value: String,
    ): Unit =
        withContext(Dispatchers.IO) {
            preferences.edit().putString(key, value).apply()
        }

    override suspend fun delete(key: String): Unit =
        withContext(Dispatchers.IO) {
            preferences.edit().remove(key).apply()
        }

    override suspend fun clear(): Unit =
        withContext(Dispatchers.IO) {
            preferences.edit().clear().apply()
        }
}
