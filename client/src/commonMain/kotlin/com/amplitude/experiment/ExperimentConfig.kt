package com.amplitude.experiment

import com.amplitude.experiment.ServerZone
import com.amplitude.experiment.Variant

/**
 * Configuration for the Experiment client.
 *
 * @property debug Enable debug logging
 * @property fallbackVariant Default variant to return if no variant is found
 * @property initialVariants Initial variants to use before fetching from the server
 * @property source Source of variants (LOCAL_STORAGE or INITIAL_VARIANTS)
 * @property serverZone Amplitude server zone for data residency
 * @property serverUrl Custom server URL (overrides serverZone)
 * @property flagsServerUrl Custom flags server URL for fetching flag configurations
 * @property fetchTimeoutMillis Timeout for fetch requests in milliseconds
 * @property retryFetchOnFailure Retry failed fetch requests
 * @property automaticExposureTracking Automatically track exposures when variants are accessed
 * @property fetchOnStart Fetch variants when start() is called
 * @property pollOnStart Start polling for flag configuration updates when start() is called
 * @property flagConfigPollingIntervalMillis Interval for polling flag configurations in milliseconds
 * @property automaticFetchOnAmplitudeIdentityChange Automatically fetch variants when Amplitude identity changes
 * @property userProvider Provider for getting the current user
 * @property exposureTrackingProvider Provider for tracking exposures
 * @property instanceName Instance name for managing multiple clients
 * @property initialFlags Initial flag configurations (JSON string)
 * @property androidContext Android context (required on Android platform)
 */
public data class ExperimentConfig(
    val debug: Boolean = false,
    val fallbackVariant: Variant? = null,
    val initialVariants: Map<String, Variant> = emptyMap(),
    val source: Source = Source.LOCAL_STORAGE,
    val serverZone: ServerZone = ServerZone.US,
    val serverUrl: String =
        when (serverZone) {
            ServerZone.US -> "https://api.lab.amplitude.com"
            ServerZone.EU -> "https://api.lab.eu.amplitude.com"
        },
    val flagsServerUrl: String? = null,
    val fetchTimeoutMillis: Long = 10_000,
    val retryFetchOnFailure: Boolean = true,
    val automaticExposureTracking: Boolean = true,
    val fetchOnStart: Boolean = true,
    val pollOnStart: Boolean = false,
    val flagConfigPollingIntervalMillis: Long = 300_000,
    val automaticFetchOnAmplitudeIdentityChange: Boolean = false,
    val userProvider: ExperimentUserProvider? = null,
    val exposureTrackingProvider: ExposureTrackingProvider? = null,
    val instanceName: String? = null,
    val initialFlags: String? = null,
    val androidContext: Any? = null,
) {
    /**
     * Creates a builder for this config with all current values.
     */
    public fun toBuilder(): Builder = Builder(this)

    /**
     * Builder for creating [ExperimentConfig] instances.
     */
    public class Builder {
        private var debug: Boolean = false
        private var fallbackVariant: Variant? = null
        private var initialVariants: Map<String, Variant> = emptyMap()
        private var source: Source = Source.LOCAL_STORAGE
        private var serverZone: ServerZone = ServerZone.US
        private var serverUrl: String? = null
        private var flagsServerUrl: String? = null
        private var fetchTimeoutMillis: Long = 10_000
        private var retryFetchOnFailure: Boolean = true
        private var automaticExposureTracking: Boolean = true
        private var fetchOnStart: Boolean = true
        private var pollOnStart: Boolean = false
        private var flagConfigPollingIntervalMillis: Long = 300_000
        private var automaticFetchOnAmplitudeIdentityChange: Boolean = false
        private var userProvider: ExperimentUserProvider? = null
        private var exposureTrackingProvider: ExposureTrackingProvider? = null
        private var instanceName: String? = null
        private var initialFlags: String? = null
        private var androidContext: Any? = null

        internal constructor()

        internal constructor(config: ExperimentConfig) {
            this.debug = config.debug
            this.fallbackVariant = config.fallbackVariant
            this.initialVariants = config.initialVariants
            this.source = config.source
            this.serverZone = config.serverZone
            this.serverUrl = config.serverUrl
            this.flagsServerUrl = config.flagsServerUrl
            this.fetchTimeoutMillis = config.fetchTimeoutMillis
            this.retryFetchOnFailure = config.retryFetchOnFailure
            this.automaticExposureTracking = config.automaticExposureTracking
            this.fetchOnStart = config.fetchOnStart
            this.pollOnStart = config.pollOnStart
            this.flagConfigPollingIntervalMillis = config.flagConfigPollingIntervalMillis
            this.automaticFetchOnAmplitudeIdentityChange = config.automaticFetchOnAmplitudeIdentityChange
            this.userProvider = config.userProvider
            this.exposureTrackingProvider = config.exposureTrackingProvider
            this.instanceName = config.instanceName
            this.initialFlags = config.initialFlags
            this.androidContext = config.androidContext
        }

        public fun debug(debug: Boolean): Builder = apply { this.debug = debug }

        public fun fallbackVariant(fallbackVariant: Variant?): Builder = apply { this.fallbackVariant = fallbackVariant }

        public fun initialVariants(initialVariants: Map<String, Variant>): Builder =
            apply {
                this.initialVariants = initialVariants
            }

        public fun source(source: Source): Builder = apply { this.source = source }

        public fun serverZone(serverZone: ServerZone): Builder = apply { this.serverZone = serverZone }

        public fun serverUrl(serverUrl: String): Builder = apply { this.serverUrl = serverUrl }

        public fun flagsServerUrl(flagsServerUrl: String): Builder = apply { this.flagsServerUrl = flagsServerUrl }

        public fun fetchTimeoutMillis(fetchTimeoutMillis: Long): Builder =
            apply {
                this.fetchTimeoutMillis = fetchTimeoutMillis
            }

        public fun retryFetchOnFailure(retryFetchOnFailure: Boolean): Builder =
            apply {
                this.retryFetchOnFailure = retryFetchOnFailure
            }

        public fun automaticExposureTracking(automaticExposureTracking: Boolean): Builder =
            apply {
                this.automaticExposureTracking = automaticExposureTracking
            }

        public fun fetchOnStart(fetchOnStart: Boolean): Builder = apply { this.fetchOnStart = fetchOnStart }

        public fun pollOnStart(pollOnStart: Boolean): Builder = apply { this.pollOnStart = pollOnStart }

        public fun flagConfigPollingIntervalMillis(flagConfigPollingIntervalMillis: Long): Builder =
            apply {
                this.flagConfigPollingIntervalMillis = flagConfigPollingIntervalMillis
            }

        public fun automaticFetchOnAmplitudeIdentityChange(automaticFetchOnAmplitudeIdentityChange: Boolean): Builder =
            apply {
                this.automaticFetchOnAmplitudeIdentityChange = automaticFetchOnAmplitudeIdentityChange
            }

        public fun userProvider(userProvider: ExperimentUserProvider?): Builder =
            apply {
                this.userProvider = userProvider
            }

        public fun exposureTrackingProvider(exposureTrackingProvider: ExposureTrackingProvider?): Builder =
            apply {
                this.exposureTrackingProvider = exposureTrackingProvider
            }

        public fun instanceName(instanceName: String?): Builder = apply { this.instanceName = instanceName }

        public fun initialFlags(initialFlags: String?): Builder = apply { this.initialFlags = initialFlags }

        public fun androidContext(androidContext: Any?): Builder = apply { this.androidContext = androidContext }

        public fun build(): ExperimentConfig {
            val finalServerUrl =
                serverUrl ?: when (serverZone) {
                    ServerZone.US -> "https://api.lab.amplitude.com"
                    ServerZone.EU -> "https://api.lab.eu.amplitude.com"
                }

            return ExperimentConfig(
                debug = debug,
                fallbackVariant = fallbackVariant,
                initialVariants = initialVariants,
                source = source,
                serverZone = serverZone,
                serverUrl = finalServerUrl,
                flagsServerUrl = flagsServerUrl,
                fetchTimeoutMillis = fetchTimeoutMillis,
                retryFetchOnFailure = retryFetchOnFailure,
                automaticExposureTracking = automaticExposureTracking,
                fetchOnStart = fetchOnStart,
                pollOnStart = pollOnStart,
                flagConfigPollingIntervalMillis = flagConfigPollingIntervalMillis,
                automaticFetchOnAmplitudeIdentityChange = automaticFetchOnAmplitudeIdentityChange,
                userProvider = userProvider,
                exposureTrackingProvider = exposureTrackingProvider,
                instanceName = instanceName,
                initialFlags = initialFlags,
                androidContext = androidContext,
            )
        }
    }

    public companion object {
        /**
         * Creates a new builder for constructing [ExperimentConfig] instances.
         */
        public fun builder(): Builder = Builder()
    }
}
