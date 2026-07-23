package com.amplitude.experiment

/**
 * iOS integration with the Amplitude Analytics SDK via the `AnalyticsConnector`
 * pod. Wired in a follow-up; for now [Experiment.initializeWithAmplitudeAnalytics]
 * behaves like [Experiment.initialize] on iOS.
 */
internal actual fun amplitudeAnalyticsProviders(config: ExperimentConfig): AmplitudeAnalyticsProviders? = null
