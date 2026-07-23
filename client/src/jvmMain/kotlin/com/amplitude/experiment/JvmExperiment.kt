package com.amplitude.experiment

import com.amplitude.experiment.storage.JvmStorage
import com.amplitude.experiment.storage.Storage

/**
 * Create JVM-specific storage backed by [java.util.prefs.Preferences].
 */
internal actual fun createStorage(config: ExperimentConfig): Storage {
    return JvmStorage("com.amplitude.experiment.${config.instanceName}")
}
