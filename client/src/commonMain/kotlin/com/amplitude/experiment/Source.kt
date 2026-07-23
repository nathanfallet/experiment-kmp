package com.amplitude.experiment

/**
 * The source of variants for the Experiment client.
 */
public enum class Source {
    /**
     * Load variants from local storage (SharedPreferences/UserDefaults).
     */
    LOCAL_STORAGE,

    /**
     * Load variants from the initial variants configuration.
     */
    INITIAL_VARIANTS,
}
