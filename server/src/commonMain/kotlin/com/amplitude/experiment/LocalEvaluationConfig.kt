package com.amplitude.experiment

import com.amplitude.experiment.ServerZone

/**
 * Configuration for local evaluation client.
 *
 * Use [Builder] to create instances:
 * ```kotlin
 * val config = LocalEvaluationConfig.builder()
 *     .serverZone(ServerZone.EU)
 *     .debug(true)
 *     .build()
 * ```
 */
public data class LocalEvaluationConfig(
    /**
     * Set to true to enable debug logging.
     */
    val debug: Boolean = false,
    /**
     * The minimum level of logs to emit.
     */
    val logLevel: LogLevel = LogLevel.ERROR,
    /**
     * Provider used to emit log messages.
     */
    val loggerProvider: LoggerProvider = DefaultLoggerProvider(),
    /**
     * The server zone to use for API requests.
     */
    val serverZone: ServerZone = ServerZone.US,
    /**
     * Custom server URL. If set, overrides the server zone.
     */
    val serverUrl: String = getDefaultServerUrl(serverZone),
    /**
     * The timeout for flag configuration fetches in milliseconds.
     */
    val flagConfigPollerTimeoutMillis: Long = 10000,
    /**
     * The interval for flag configuration polling in milliseconds.
     * Set to 0 to disable automatic polling.
     */
    val flagConfigPollerIntervalMillis: Long = 30000,
    /**
     * The timeout for cohort fetches in milliseconds.
     */
    val cohortSyncTimeoutMillis: Long = 10000,
    /**
     * The maximum number of cohorts to sync in parallel.
     */
    val cohortSyncMaxConcurrency: Int = 5,
) {
    /**
     * Convert this config to a builder for modification.
     */
    public fun toBuilder(): Builder = Builder(this)

    /**
     * Builder for [LocalEvaluationConfig].
     */
    public class Builder internal constructor(config: LocalEvaluationConfig? = null) {
        private var debug: Boolean = config?.debug ?: false
        private var logLevel: LogLevel = config?.logLevel ?: LogLevel.ERROR
        private var loggerProvider: LoggerProvider = config?.loggerProvider ?: DefaultLoggerProvider()
        private var serverZone: ServerZone = config?.serverZone ?: ServerZone.US
        private var serverUrl: String? = config?.serverUrl
        private var flagConfigPollerTimeoutMillis: Long = config?.flagConfigPollerTimeoutMillis ?: 10000
        private var flagConfigPollerIntervalMillis: Long = config?.flagConfigPollerIntervalMillis ?: 30000
        private var cohortSyncTimeoutMillis: Long = config?.cohortSyncTimeoutMillis ?: 10000
        private var cohortSyncMaxConcurrency: Int = config?.cohortSyncMaxConcurrency ?: 5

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

        public fun serverZone(serverZone: ServerZone): Builder = apply { this.serverZone = serverZone }

        public fun serverUrl(serverUrl: String): Builder = apply { this.serverUrl = serverUrl }

        public fun flagConfigPollerTimeoutMillis(timeout: Long): Builder =
            apply {
                this.flagConfigPollerTimeoutMillis = timeout
            }

        public fun flagConfigPollerIntervalMillis(interval: Long): Builder =
            apply {
                this.flagConfigPollerIntervalMillis = interval
            }

        public fun cohortSyncTimeoutMillis(timeout: Long): Builder = apply { this.cohortSyncTimeoutMillis = timeout }

        public fun cohortSyncMaxConcurrency(concurrency: Int): Builder =
            apply {
                this.cohortSyncMaxConcurrency = concurrency
            }

        public fun build(): LocalEvaluationConfig =
            LocalEvaluationConfig(
                debug = debug,
                logLevel = logLevel,
                loggerProvider = loggerProvider,
                serverZone = serverZone,
                serverUrl = serverUrl ?: getDefaultServerUrl(serverZone),
                flagConfigPollerTimeoutMillis = flagConfigPollerTimeoutMillis,
                flagConfigPollerIntervalMillis = flagConfigPollerIntervalMillis,
                cohortSyncTimeoutMillis = cohortSyncTimeoutMillis,
                cohortSyncMaxConcurrency = cohortSyncMaxConcurrency,
            )
    }

    public companion object {
        /**
         * Create a new builder.
         */
        public fun builder(): Builder = Builder()
    }
}

/**
 * Get default server URL for the given server zone.
 */
private fun getDefaultServerUrl(serverZone: ServerZone): String =
    when (serverZone) {
        ServerZone.US -> "https://api.lab.amplitude.com"
        ServerZone.EU -> "https://api.lab.eu.amplitude.com"
    }
