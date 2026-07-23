package com.amplitude.experiment

/**
 * Provider for logging output. Implement this to route Experiment SDK logs to a
 * custom logging system. Matches the Android SDK's `LoggerProvider`.
 */
public interface LoggerProvider {
    public fun verbose(msg: String)

    public fun debug(msg: String)

    public fun info(msg: String)

    public fun warn(msg: String)

    public fun error(msg: String)
}

/**
 * Default [LoggerProvider] that writes to standard output.
 */
public class DefaultLoggerProvider : LoggerProvider {
    override fun verbose(msg: String): Unit = println("[Experiment] V: $msg")

    override fun debug(msg: String): Unit = println("[Experiment] D: $msg")

    override fun info(msg: String): Unit = println("[Experiment] I: $msg")

    override fun warn(msg: String): Unit = println("[Experiment] W: $msg")

    override fun error(msg: String): Unit = println("[Experiment] E: $msg")
}

