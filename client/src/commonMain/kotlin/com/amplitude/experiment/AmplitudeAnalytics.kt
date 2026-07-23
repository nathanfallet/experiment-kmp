package com.amplitude.experiment

/**
 * Platform-provided integration with the Amplitude Analytics SDK, wired through
 * the native analytics connector (Android: `com.amplitude:analytics-connector`,
 * iOS: the `AnalyticsConnector` pod). The connector is a process-wide singleton
 * that the Amplitude Analytics SDK writes to, so Experiment reads the same
 * identity and forwards exposures as analytics events — no direct dependency on
 * the analytics SDK is required.
 *
 * Returns null on platforms/configurations without a connector (e.g. JVM, or
 * Android without a context), in which case [Experiment.initializeWithAmplitudeAnalytics]
 * behaves like [Experiment.initialize].
 */
internal class AmplitudeAnalyticsProviders(
    val userProvider: ExperimentUserProvider,
    val exposureTrackingProvider: ExposureTrackingProvider,
    val addIdentityListener: (onChange: () -> Unit) -> Unit,
)

internal expect fun amplitudeAnalyticsProviders(config: ExperimentConfig): AmplitudeAnalyticsProviders?
