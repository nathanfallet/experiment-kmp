package com.amplitude.experiment

import com.amplitude.experiment.ExperimentUser

/**
 * Provider interface for getting the current user context.
 * Implement this to integrate with Amplitude Analytics or other user management systems.
 */
public interface ExperimentUserProvider {
    /**
     * Get the current user context.
     * @return The current [ExperimentUser]
     */
    public suspend fun getUser(): ExperimentUser
}

/**
 * Default implementation that returns an empty user.
 */
public class DefaultExperimentUserProvider : ExperimentUserProvider {
    override suspend fun getUser(): ExperimentUser = ExperimentUser()
}
