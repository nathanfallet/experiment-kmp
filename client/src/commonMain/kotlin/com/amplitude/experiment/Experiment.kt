package com.amplitude.experiment

import com.amplitude.experiment.http.ExperimentHttpClient
import com.amplitude.experiment.storage.Storage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Singleton factory for creating and managing [ExperimentClient] instances.
 *
 * Usage:
 * ```kotlin
 * val experiment = Experiment.initialize(
 *     apiKey = "deployment-key",
 *     config = ExperimentConfig.builder()
 *         .debug(true)
 *         .build()
 * )
 * runBlocking { experiment.start() }
 * val variant = experiment.variant("my-flag-key")
 * ```
 */
public object Experiment {
    private val instances = mutableMapOf<String, ExperimentClient>()
    private val mutex = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /**
     * Initialize an experiment client with configuration.
     *
     * If a client with the same instance key already exists, returns the existing instance.
     *
     * @param apiKey The deployment key from Amplitude Experiment
     * @param config Configuration for the client
     * @return The experiment client instance
     */
    public suspend fun initialize(
        apiKey: String,
        config: ExperimentConfig,
    ): ExperimentClient =
        mutex.withLock {
            val instanceKey = "${config.instanceName}.$apiKey"

            instances.getOrPut(instanceKey) {
                createClient(apiKey, config)
            }
        }

    /**
     * Initialize an experiment client with Amplitude Analytics integration.
     *
     * This method sets up automatic integration with the Amplitude Analytics SDK,
     * including user identity synchronization and exposure tracking.
     *
     * If a client with the same instance key already exists, returns the existing instance.
     *
     * @param apiKey The deployment key from Amplitude Experiment
     * @param config Configuration for the client
     * @return The experiment client instance
     */
    public suspend fun initializeWithAmplitudeAnalytics(
        apiKey: String,
        config: ExperimentConfig,
    ): ExperimentClient =
        mutex.withLock {
            val instanceKey = "${config.instanceName}.$apiKey"

            instances.getOrPut(instanceKey) {
                val providers = amplitudeAnalyticsProviders(config)
                val effectiveConfig =
                    if (providers == null) {
                        config
                    } else {
                        config.toBuilder().apply {
                            if (config.userProvider == null) userProvider(providers.userProvider)
                            if (config.exposureTrackingProvider == null) {
                                exposureTrackingProvider(providers.exposureTrackingProvider)
                            }
                        }.build()
                    }

                val client = createClient(apiKey, effectiveConfig)

                if (config.automaticFetchOnAmplitudeIdentityChange && providers != null) {
                    providers.addIdentityListener {
                        scope.launch {
                            try {
                                client.fetch()
                            } catch (e: Exception) {
                                // fetch() already retries per config; ignore terminal failures here.
                            }
                        }
                    }
                }

                client
            }
        }

    /**
     * Create a new client instance (internal).
     */
    private fun createClient(
        apiKey: String,
        config: ExperimentConfig,
    ): ExperimentClient {
        val storage = createStorage(config)
        val httpClient = ExperimentHttpClient(apiKey, config)
        val userProvider = config.userProvider ?: DefaultExperimentUserProvider()
        val exposureProvider = config.exposureTrackingProvider ?: DefaultExposureTrackingProvider()

        return DefaultExperimentClient(
            apiKey = apiKey,
            config = config,
            storage = storage,
            httpClient = httpClient,
            userProvider = userProvider,
            exposureTrackingProvider = exposureProvider,
        )
    }
}

/**
 * Create platform-specific storage.
 * Implemented in platform-specific source sets (androidMain, iosMain).
 */
internal expect fun createStorage(config: ExperimentConfig): Storage
