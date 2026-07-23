package com.amplitude.experiment

/**
 * Configuration for the Experiment client. Mirrors the Android SDK's
 * `ExperimentConfig`.
 */
public data class ExperimentConfig(
    val debug: Boolean = false,
    val logLevel: LogLevel = LogLevel.ERROR,
    val loggerProvider: LoggerProvider = DefaultLoggerProvider(),
    val fallbackVariant: Variant = Variant(),
    val initialVariants: Map<String, Variant> = emptyMap(),
    val initialFlags: String? = null,
    val source: Source = Source.LOCAL_STORAGE,
    val serverZone: ServerZone = ServerZone.US,
    val serverUrl: String = defaultServerUrl(serverZone),
    val flagsServerUrl: String = defaultFlagsServerUrl(serverZone),
    val fetchTimeoutMillis: Long = 10_000,
    val retryFetchOnFailure: Boolean = true,
    val automaticExposureTracking: Boolean = true,
    val fetchOnStart: Boolean = true,
    val pollOnStart: Boolean = false,
    val flagConfigPollingIntervalMillis: Long = 300_000,
    val automaticFetchOnAmplitudeIdentityChange: Boolean = false,
    val userProvider: ExperimentUserProvider? = null,
    val exposureTrackingProvider: ExposureTrackingProvider? = null,
    val instanceName: String = DEFAULT_INSTANCE_NAME,
    val customRequestHeaders: (() -> Map<String, String>)? = null,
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
        private var logLevel: LogLevel = LogLevel.ERROR
        private var loggerProvider: LoggerProvider = DefaultLoggerProvider()
        private var fallbackVariant: Variant = Variant()
        private var initialVariants: Map<String, Variant> = emptyMap()
        private var initialFlags: String? = null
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
        private var instanceName: String = DEFAULT_INSTANCE_NAME
        private var customRequestHeaders: (() -> Map<String, String>)? = null
        private var androidContext: Any? = null

        internal constructor()

        internal constructor(config: ExperimentConfig) {
            this.debug = config.debug
            this.logLevel = config.logLevel
            this.loggerProvider = config.loggerProvider
            this.fallbackVariant = config.fallbackVariant
            this.initialVariants = config.initialVariants
            this.initialFlags = config.initialFlags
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
            this.customRequestHeaders = config.customRequestHeaders
            this.androidContext = config.androidContext
        }

        public fun debug(debug: Boolean): Builder =
            apply {
                this.debug = debug
                this.logLevel = if (debug) LogLevel.DEBUG else LogLevel.ERROR
            }

        public fun logLevel(logLevel: LogLevel): Builder =
            apply {
                this.logLevel = logLevel
                if (logLevel != LogLevel.DEBUG) this.debug = false
            }

        public fun loggerProvider(loggerProvider: LoggerProvider): Builder = apply { this.loggerProvider = loggerProvider }

        public fun fallbackVariant(fallbackVariant: Variant): Builder = apply { this.fallbackVariant = fallbackVariant }

        public fun initialVariants(initialVariants: Map<String, Variant>): Builder =
            apply { this.initialVariants = initialVariants }

        public fun initialFlags(initialFlags: String?): Builder = apply { this.initialFlags = initialFlags }

        public fun source(source: Source): Builder = apply { this.source = source }

        public fun serverZone(serverZone: ServerZone): Builder = apply { this.serverZone = serverZone }

        public fun serverUrl(serverUrl: String): Builder = apply { this.serverUrl = serverUrl }

        public fun flagsServerUrl(flagsServerUrl: String): Builder = apply { this.flagsServerUrl = flagsServerUrl }

        public fun fetchTimeoutMillis(fetchTimeoutMillis: Long): Builder = apply { this.fetchTimeoutMillis = fetchTimeoutMillis }

        public fun retryFetchOnFailure(retryFetchOnFailure: Boolean): Builder =
            apply { this.retryFetchOnFailure = retryFetchOnFailure }

        public fun automaticExposureTracking(automaticExposureTracking: Boolean): Builder =
            apply { this.automaticExposureTracking = automaticExposureTracking }

        public fun fetchOnStart(fetchOnStart: Boolean): Builder = apply { this.fetchOnStart = fetchOnStart }

        public fun pollOnStart(pollOnStart: Boolean): Builder = apply { this.pollOnStart = pollOnStart }

        public fun flagConfigPollingIntervalMillis(flagConfigPollingIntervalMillis: Long): Builder =
            apply { this.flagConfigPollingIntervalMillis = flagConfigPollingIntervalMillis }

        public fun automaticFetchOnAmplitudeIdentityChange(automaticFetchOnAmplitudeIdentityChange: Boolean): Builder =
            apply { this.automaticFetchOnAmplitudeIdentityChange = automaticFetchOnAmplitudeIdentityChange }

        public fun userProvider(userProvider: ExperimentUserProvider?): Builder = apply { this.userProvider = userProvider }

        public fun exposureTrackingProvider(exposureTrackingProvider: ExposureTrackingProvider?): Builder =
            apply { this.exposureTrackingProvider = exposureTrackingProvider }

        public fun instanceName(instanceName: String): Builder = apply { this.instanceName = instanceName }

        public fun customRequestHeaders(customRequestHeaders: (() -> Map<String, String>)?): Builder =
            apply { this.customRequestHeaders = customRequestHeaders }

        public fun androidContext(androidContext: Any?): Builder = apply { this.androidContext = androidContext }

        public fun build(): ExperimentConfig =
            ExperimentConfig(
                debug = debug,
                logLevel = logLevel,
                loggerProvider = loggerProvider,
                fallbackVariant = fallbackVariant,
                initialVariants = initialVariants,
                initialFlags = initialFlags,
                source = source,
                serverZone = serverZone,
                serverUrl = serverUrl ?: defaultServerUrl(serverZone),
                flagsServerUrl = flagsServerUrl ?: defaultFlagsServerUrl(serverZone),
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
                customRequestHeaders = customRequestHeaders,
                androidContext = androidContext,
            )
    }

    public companion object {
        public const val DEFAULT_INSTANCE_NAME: String = "\$default_instance"

        /**
         * Creates a new builder for constructing [ExperimentConfig] instances.
         */
        public fun builder(): Builder = Builder()
    }
}

private fun defaultServerUrl(serverZone: ServerZone): String =
    when (serverZone) {
        ServerZone.US -> "https://api.lab.amplitude.com/"
        ServerZone.EU -> "https://api.lab.eu.amplitude.com/"
    }

private fun defaultFlagsServerUrl(serverZone: ServerZone): String =
    when (serverZone) {
        ServerZone.US -> "https://flag.lab.amplitude.com/"
        ServerZone.EU -> "https://flag.lab.eu.amplitude.com/"
    }
