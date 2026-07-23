package com.amplitude.experiment

import com.amplitude.experiment.ExperimentUser
import com.amplitude.experiment.Variant
import com.amplitude.experiment.evaluation.EvaluationFlag

/**
 * Client for local evaluation of experiment flags on the server side.
 *
 * This client fetches flag configurations from Amplitude Experiment and evaluates
 * them locally using the experiment-evaluation library.
 *
 * Usage:
 * ```kotlin
 * val client = LocalEvaluation.initialize(
 *     apiKey = "server-key",
 *     config = LocalEvaluationConfig.builder().build()
 * )
 * client.start()
 *
 * val user = ExperimentUser.builder()
 *     .userId("user-123")
 *     .build()
 *
 * val variant = client.evaluate(user, "my-flag-key")
 * println("Variant: ${variant.value}")
 * ```
 */
public interface LocalEvaluationClient {
    /**
     * Start the client.
     *
     * This will:
     * 1. Fetch flag configurations from the server
     * 2. Start polling for flag configuration updates (if configured)
     * 3. Start cohort syncing (if cohorts are used)
     */
    public suspend fun start()

    /**
     * Stop the client and clean up resources.
     *
     * This will:
     * 1. Stop flag configuration polling
     * 2. Stop cohort syncing
     * 3. Clear all cached data
     */
    public fun stop()

    /**
     * Evaluate a single flag for the given user.
     *
     * @param user The user context for evaluation
     * @param flagKey The flag key to evaluate
     * @param fallback Optional fallback variant if evaluation fails
     * @return The evaluated variant, or fallback if provided, or Variant.EMPTY
     */
    public fun evaluate(
        user: ExperimentUser,
        flagKey: String,
        fallback: Variant? = null,
    ): Variant

    /**
     * Evaluate all flags for the given user.
     *
     * @param user The user context for evaluation
     * @return A map of flag keys to evaluated variants
     */
    public fun evaluateAll(user: ExperimentUser): Map<String, Variant>

    /**
     * Manually fetch flag configurations from the server.
     *
     * This is useful if you want to force a refresh of flag configurations
     * outside of the automatic polling cycle.
     */
    public suspend fun fetchFlagConfigs()

    /**
     * Get the current flag configurations.
     *
     * @return A map of flag keys to evaluation flag configurations
     */
    public fun getFlagConfigs(): Map<String, EvaluationFlag>
}
