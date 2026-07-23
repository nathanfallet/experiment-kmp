package com.amplitude.experiment

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Singleton factory for creating and managing [LocalEvaluationClient] instances.
 *
 * Usage:
 * ```kotlin
 * val client = LocalEvaluation.initialize(
 *     apiKey = "server-key",
 *     config = LocalEvaluationConfig.builder()
 *         .serverZone(ServerZone.EU)
 *         .build()
 * )
 * client.start()
 *
 * val user = ExperimentUser.builder()
 *     .userId("user-123")
 *     .build()
 * val variant = client.evaluate(user, "my-flag-key")
 * ```
 */
public object LocalEvaluation {
    private val instances = mutableMapOf<String, LocalEvaluationClient>()
    private val mutex = Mutex()

    /**
     * Initialize a local evaluation client with configuration.
     *
     * If a client with the same API key already exists, returns the existing instance.
     *
     * @param apiKey The server deployment key from Amplitude Experiment
     * @param config Configuration for the client
     * @return The local evaluation client instance
     */
    public suspend fun initialize(
        apiKey: String,
        config: LocalEvaluationConfig = LocalEvaluationConfig(),
    ): LocalEvaluationClient =
        mutex.withLock {
            instances.getOrPut(apiKey) {
                createClient(apiKey, config)
            }
        }

    /**
     * Create a new client instance (internal).
     */
    private fun createClient(
        apiKey: String,
        config: LocalEvaluationConfig,
    ): LocalEvaluationClient =
        DefaultLocalEvaluationClient(
            apiKey = apiKey,
            config = config,
        )
}
