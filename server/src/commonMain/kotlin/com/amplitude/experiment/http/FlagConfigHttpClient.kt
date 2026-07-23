package com.amplitude.experiment.http

import com.amplitude.experiment.evaluation.EvaluationFlag
import com.amplitude.experiment.LocalEvaluationConfig
import com.amplitude.experiment.logger
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.http.HttpStatusCode
import kotlinx.serialization.json.Json

/**
 * Shared JSON configuration for deserializing flag configs. Single source of
 * truth used by every platform HTTP client (and tests).
 */
internal val flagConfigJson: Json =
    Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        explicitNulls = false
    }

/**
 * HTTP client for fetching flag configurations from Amplitude Experiment.
 *
 * The API returns the evaluation engine's [EvaluationFlag] type directly, so no
 * intermediate model is needed — targeting, bucketing and dependencies are
 * preserved as-is for the engine.
 */
internal class FlagConfigHttpClient(
    private val apiKey: String,
    private val config: LocalEvaluationConfig,
) {
    private val client = createPlatformHttpClient()
    private val logger = config.logger()

    /**
     * Fetch all flag configurations from the server.
     */
    internal suspend fun fetchFlagConfigs(): List<EvaluationFlag> {
        logger.debug { "FlagConfigHttpClient: Fetching flag configs from ${config.serverUrl}" }

        val response =
            client.get("${config.serverUrl.trimEnd('/')}/sdk/v2/flags") {
                parameter("v", "0")
                header("Authorization", "Api-Key $apiKey")
            }

        if (response.status != HttpStatusCode.OK) {
            throw Exception("Failed to fetch flag configs: ${response.status}")
        }

        val flags = response.body<List<EvaluationFlag>>()

        logger.debug { "FlagConfigHttpClient: Fetched ${flags.size} flag configs" }

        return flags
    }

    /**
     * Close the HTTP client and clean up resources.
     */
    internal fun close() {
        client.close()
    }
}

/**
 * Create platform-specific HTTP client.
 */
internal expect fun createPlatformHttpClient(): HttpClient
