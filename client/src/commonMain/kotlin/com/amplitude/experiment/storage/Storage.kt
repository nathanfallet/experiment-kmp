package com.amplitude.experiment.storage

/**
 * Platform-agnostic storage interface for persisting variants.
 */
internal interface Storage {
    /**
     * Get a value from storage.
     * @param key The storage key
     * @return The stored value, or null if not found
     */
    public suspend fun get(key: String): String?

    /**
     * Store a value.
     * @param key The storage key
     * @param value The value to store
     */
    public suspend fun put(
        key: String,
        value: String,
    )

    /**
     * Delete a value from storage.
     * @param key The storage key
     */
    public suspend fun delete(key: String)

    /**
     * Clear all stored values.
     */
    public suspend fun clear()
}

/**
 * In-memory storage implementation for testing.
 */
internal class InMemoryStorage : Storage {
    private val storage = mutableMapOf<String, String>()

    override suspend fun get(key: String): String? = storage[key]

    override suspend fun put(
        key: String,
        value: String,
    ) {
        storage[key] = value
    }

    override suspend fun delete(key: String) {
        storage.remove(key)
    }

    override suspend fun clear() {
        storage.clear()
    }
}
