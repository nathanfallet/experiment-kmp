package com.amplitude.experiment

import com.amplitude.experiment.storage.IosStorage
import com.amplitude.experiment.storage.Storage

/**
 * Create iOS-specific storage backed by NSUserDefaults.
 */
internal actual fun createStorage(config: ExperimentConfig): Storage {
    val suiteName = config.instanceName?.let { "com.amplitude.experiment.$it" } ?: "com.amplitude.experiment"
    return IosStorage(suiteName)
}
