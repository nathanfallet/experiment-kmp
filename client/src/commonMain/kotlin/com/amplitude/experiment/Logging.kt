package com.amplitude.experiment

/**
 * Internal logger that filters messages by [LogLevel] and forwards them to the
 * configured [LoggerProvider].
 */
internal class Logger(
    private val logLevel: LogLevel,
    private val provider: LoggerProvider,
) {
    fun verbose(msg: () -> String) {
        if (shouldLog(LogLevel.VERBOSE)) provider.verbose(msg())
    }

    fun debug(msg: () -> String) {
        if (shouldLog(LogLevel.DEBUG)) provider.debug(msg())
    }

    fun info(msg: () -> String) {
        if (shouldLog(LogLevel.INFO)) provider.info(msg())
    }

    fun warn(msg: () -> String) {
        if (shouldLog(LogLevel.WARN)) provider.warn(msg())
    }

    fun error(msg: () -> String) {
        if (shouldLog(LogLevel.ERROR)) provider.error(msg())
    }

    private fun shouldLog(level: LogLevel): Boolean = level.priority <= logLevel.priority
}

/**
 * Build a [Logger] from this config. `debug = true` raises the effective level
 * to at least [LogLevel.DEBUG], matching the deprecated Android `debug` flag.
 */
internal fun ExperimentConfig.logger(): Logger {
    val level =
        if (debug && logLevel.priority < LogLevel.DEBUG.priority) LogLevel.DEBUG else logLevel
    return Logger(level, loggerProvider)
}
