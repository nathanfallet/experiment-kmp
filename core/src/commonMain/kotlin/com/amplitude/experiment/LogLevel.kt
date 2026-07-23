package com.amplitude.experiment

/**
 * Log level for the Experiment SDK, matching the Android SDK.
 */
public enum class LogLevel(
    public val priority: Int,
) {
    DISABLE(0),
    ERROR(1),
    WARN(2),
    INFO(3),
    DEBUG(4),
    VERBOSE(5),
}
