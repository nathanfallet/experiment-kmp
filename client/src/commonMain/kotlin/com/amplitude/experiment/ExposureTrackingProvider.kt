package com.amplitude.experiment

import kotlinx.serialization.json.JsonElement

/**
 * Exposure event data.
 *
 * @property flagKey The flag key that was accessed
 * @property variant The variant value (may be null if no variant was assigned)
 * @property experimentKey The experiment key for analytics tracking
 * @property metadata Additional metadata about the exposure
 */
public data class Exposure(
    val flagKey: String,
    val variant: String?,
    val experimentKey: String? = null,
    val metadata: Map<String, JsonElement>? = null,
)

/**
 * Provider interface for tracking exposure events.
 * Implement this to integrate with Amplitude Analytics or other analytics systems.
 */
public interface ExposureTrackingProvider {
    /**
     * Track an exposure event.
     * @param exposure The exposure event data
     */
    public fun track(exposure: Exposure)
}

/**
 * Default no-op implementation that does not track exposures.
 */
public class DefaultExposureTrackingProvider : ExposureTrackingProvider {
    override fun track(exposure: Exposure) {
        // No-op
    }
}
