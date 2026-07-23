package com.amplitude.experiment.storage

import platform.Foundation.NSUserDefaults

/**
 * iOS storage implementation backed by [NSUserDefaults].
 */
internal class IosStorage(
    private val suiteName: String = "com.amplitude.experiment",
) : Storage {
    private val defaults: NSUserDefaults =
        NSUserDefaults(suiteName = suiteName)

    override suspend fun get(key: String): String? = defaults.stringForKey(key)

    override suspend fun put(
        key: String,
        value: String,
    ) {
        defaults.setObject(value, forKey = key)
    }

    override suspend fun delete(key: String) {
        defaults.removeObjectForKey(key)
    }

    override suspend fun clear() {
        defaults.removePersistentDomainForName(suiteName)
    }
}
