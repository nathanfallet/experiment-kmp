package com.amplitude.experiment.http

import com.amplitude.experiment.ExperimentConfig
import com.amplitude.experiment.ExperimentUser
import com.amplitude.experiment.Variant
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * HTTP client for fetching variants from the Experiment API.
 */
@OptIn(ExperimentalEncodingApi::class)
internal class ExperimentHttpClient(
    private val apiKey: String,
    private val config: ExperimentConfig,
) {
    private val json =
        Json {
            ignoreUnknownKeys = true
            isLenient = true
            coerceInputValues = true
            explicitNulls = false
        }

    private val client =
        HttpClient {
            install(ContentNegotiation) {
                json(json)
            }
            install(HttpTimeout) {
                requestTimeoutMillis = config.fetchTimeoutMillis
            }
        }

    /**
     * Fetch variants for a user.
     * @param user The user to fetch variants for
     * @param flagKeys Optional set of flag keys to fetch (if empty, fetches all)
     * @return Map of flag key to variant
     */
    internal suspend fun fetchVariants(
        user: ExperimentUser,
        flagKeys: Set<String> = emptySet(),
    ): Map<String, Variant> {
        val userJson = json.encodeToString(user)
        val encodedUser = Base64.encode(userJson.encodeToByteArray())

        val response =
            client.get("${config.serverUrl.trimEnd('/')}/sdk/v2/vardata") {
                parameter("v", "0")
                header("Authorization", "Api-Key $apiKey")
                header("X-Amp-Exp-User", encodedUser)

                if (flagKeys.isNotEmpty()) {
                    val flagKeysJson = json.encodeToString(flagKeys)
                    val encodedFlagKeys = Base64.encode(flagKeysJson.encodeToByteArray())
                    header("X-Amp-Exp-Flag-Keys", encodedFlagKeys)
                }

                config.customRequestHeaders?.invoke()?.forEach { (name, value) ->
                    header(name, value)
                }
            }

        return response.body()
    }

    /**
     * Close the HTTP client and release resources.
     */
    internal fun close() {
        client.close()
    }
}
