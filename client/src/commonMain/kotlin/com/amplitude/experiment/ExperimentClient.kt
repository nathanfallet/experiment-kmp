package com.amplitude.experiment

import com.amplitude.experiment.ExperimentUser
import com.amplitude.experiment.Variant

/**
 * Experiment client for fetching and evaluating feature flags and experiments.
 */
public interface ExperimentClient {
    /**
     * Start the client and optionally fetch initial variants.
     *
     * This method:
     * 1. Sets the user context
     * 2. Loads variants from storage (if configured)
     * 3. Fetches new variants from the server (if [ExperimentConfig.fetchOnStart] is true)
     *
     * @param user The user context (if null, uses [ExperimentConfig.userProvider])
     */
    public suspend fun start(user: ExperimentUser? = null)

    /**
     * Stop the client and clean up resources.
     *
     * This method stops any ongoing polling and cleans up resources.
     */
    public fun stop()

    /**
     * Fetch variants from the server for the given user.
     *
     * @param user The user to fetch variants for (if null, uses current user)
     * @param options Optional fetch options (if null, fetches all flags)
     * @return This client instance for chaining
     * @throws Exception if fetch fails and [ExperimentConfig.retryFetchOnFailure] is false
     */
    public suspend fun fetch(
        user: ExperimentUser? = null,
        options: FetchOptions? = null,
    ): ExperimentClient

    /**
     * Get the variant for a flag key.
     *
     * If [ExperimentConfig.automaticExposureTracking] is enabled, this will automatically
     * track an exposure event the first time a flag is accessed.
     *
     * @param key The flag key
     * @return The variant, or [ExperimentConfig.fallbackVariant], or [Variant.EMPTY]
     */
    public fun variant(key: String): Variant

    /**
     * Get the variant for a flag key with a fallback.
     *
     * If [ExperimentConfig.automaticExposureTracking] is enabled, this will automatically
     * track an exposure event the first time a flag is accessed.
     *
     * @param key The flag key
     * @param fallback Fallback variant if no variant is found
     * @return The variant, or fallback, or [ExperimentConfig.fallbackVariant], or [Variant.EMPTY]
     */
    public fun variant(
        key: String,
        fallback: Variant? = null,
    ): Variant

    /**
     * Get all variants.
     *
     * @return Map of flag key to variant
     */
    public fun all(): Map<String, Variant>

    /**
     * Manually track an exposure for a flag.
     *
     * Use this when [ExperimentConfig.automaticExposureTracking] is disabled.
     *
     * @param key The flag key
     */
    public fun exposure(key: String)

    /**
     * Clear all variants and exposure tracking state.
     */
    public fun clear()

    /**
     * Set the current user context.
     *
     * @param user The user context
     */
    public fun setUser(user: ExperimentUser)

    /**
     * Get the current user context.
     *
     * @return The current user, or null if not set
     */
    public fun getUser(): ExperimentUser?

    /**
     * Get the user provider.
     */
    @Deprecated("Set the user provider through ExperimentConfig instead.")
    public fun getUserProvider(): ExperimentUserProvider?

    /**
     * Set the user provider.
     *
     * @return This client instance for chaining
     */
    @Deprecated("Set the user provider through ExperimentConfig instead.")
    public fun setUserProvider(provider: ExperimentUserProvider?): ExperimentClient

    /**
     * Set whether to track assignment events for variant access.
     *
     * This is equivalent to setting [ExperimentConfig.automaticExposureTracking].
     *
     * @param tracksAssignment true to track assignment events, false to disable
     * @return This client instance for chaining
     */
    public fun setTracksAssignment(tracksAssignment: Boolean): ExperimentClient
}
