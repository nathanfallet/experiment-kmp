package com.amplitude.experiment

/**
 * No analytics connector on the JVM; [Experiment.initializeWithAmplitudeAnalytics]
 * behaves like [Experiment.initialize].
 */
internal actual fun amplitudeAnalyticsProviders(config: ExperimentConfig): AmplitudeAnalyticsProviders? = null
