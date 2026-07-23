package com.amplitude.experiment

import android.content.Context
import com.amplitude.experiment.storage.AndroidStorage
import com.amplitude.experiment.storage.InMemoryStorage
import com.amplitude.experiment.storage.Storage

/**
 * Create Android-specific storage using SharedPreferences.
 */
internal actual fun createStorage(config: ExperimentConfig): Storage {
    val context = config.androidContext as? Context
    return if (context != null) {
        AndroidStorage(context)
    } else {
        if (config.debug) {
            println("ExperimentClient: No Android context provided, using in-memory storage")
        }
        InMemoryStorage()
    }
}
