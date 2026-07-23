package com.amplitude.experiment

import com.amplitude.experiment.http.ExperimentHttpClient
import com.amplitude.experiment.storage.Storage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Default implementation of [ExperimentClient].
 */
internal class DefaultExperimentClient internal constructor(
    private val apiKey: String,
    private val config: ExperimentConfig,
    private val storage: Storage,
    private val httpClient: ExperimentHttpClient,
    private var userProvider: ExperimentUserProvider,
    private val exposureTrackingProvider: ExposureTrackingProvider,
) : ExperimentClient {
    private val json =
        Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

    private val logger = config.logger()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var user: ExperimentUser? = null
    private val variantsMutex = Mutex()
    private var variants: Map<String, Variant> = emptyMap()
    private val exposureCache = mutableSetOf<String>()
    private var automaticExposureTracking: Boolean = config.automaticExposureTracking

    override suspend fun start(user: ExperimentUser?) {
        this.user = user ?: userProvider.getUser()
        loadFromStorage()
        if (config.fetchOnStart) {
            try {
                fetch(this.user)
            } catch (e: Exception) {
                logger.error { "ExperimentClient: Failed to fetch on start: ${e.message}" }
                // Continue with cached variants
            }
        }
    }

    override fun stop() {
        scope.cancel()
        logger.debug { "ExperimentClient: Stopped" }
    }

    override suspend fun fetch(
        user: ExperimentUser?,
        options: FetchOptions?,
    ): ExperimentClient {
        val flagKeys = options?.flagKeys?.toSet() ?: emptySet()
        val fetchUser = user ?: this.user ?: userProvider.getUser()

        try {
            doFetch(fetchUser, flagKeys)
        } catch (e: Exception) {
            logger.error { "ExperimentClient: Fetch failed: ${e.message}" }
            if (!config.retryFetchOnFailure) {
                throw e
            }
            // Retry in the background with exponential backoff; keep cached variants meanwhile.
            scope.launch { retryFetch(fetchUser, flagKeys) }
        }

        return this
    }

    private suspend fun doFetch(
        fetchUser: ExperimentUser,
        flagKeys: Set<String>,
    ) {
        val fetchedVariants = httpClient.fetchVariants(fetchUser, flagKeys)

        variantsMutex.withLock {
            variants =
                if (flagKeys.isEmpty()) {
                    fetchedVariants
                } else {
                    variants + fetchedVariants
                }
        }

        saveToStorage(variants)
        logger.debug { "ExperimentClient: Fetched ${fetchedVariants.size} variants" }
    }

    private suspend fun retryFetch(
        fetchUser: ExperimentUser,
        flagKeys: Set<String>,
    ) {
        var delayMs = INITIAL_RETRY_DELAY_MILLIS
        repeat(MAX_FETCH_RETRIES) { attempt ->
            delay(delayMs)
            try {
                doFetch(fetchUser, flagKeys)
                logger.debug { "ExperimentClient: Fetch retry succeeded on attempt ${attempt + 1}" }
                return
            } catch (e: Exception) {
                logger.error { "ExperimentClient: Fetch retry ${attempt + 1} failed: ${e.message}" }
                delayMs = (delayMs * 2).coerceAtMost(MAX_RETRY_DELAY_MILLIS)
            }
        }
        logger.error { "ExperimentClient: Fetch failed after $MAX_FETCH_RETRIES retries; keeping cached variants" }
    }

    override fun variant(key: String): Variant = variant(key, null)

    override fun variant(
        key: String,
        fallback: Variant?,
    ): Variant {
        val result =
            variants[key]
                ?: config.initialVariants[key]
                ?: fallback
                ?: config.fallbackVariant

        if (automaticExposureTracking && !exposureCache.contains(key)) {
            exposure(key)
        }

        return result
    }

    override fun all(): Map<String, Variant> = variants

    override fun exposure(key: String) {
        if (exposureCache.contains(key)) {
            return
        }

        val variant = variants[key]

        exposureTrackingProvider.track(
            Exposure(
                flagKey = key,
                variant = variant?.value,
                experimentKey = variant?.expKey,
                metadata = variant?.metadata,
            ),
        )

        exposureCache.add(key)
        logger.debug { "ExperimentClient: Tracked exposure for $key: ${variant?.value}" }
    }

    override fun clear() {
        variants = emptyMap()
        exposureCache.clear()
    }

    override fun setUser(user: ExperimentUser) {
        this.user = user
    }

    override fun getUser(): ExperimentUser? = user

    @Deprecated("Set the user provider through ExperimentConfig instead.")
    override fun getUserProvider(): ExperimentUserProvider? = userProvider

    @Deprecated("Set the user provider through ExperimentConfig instead.")
    override fun setUserProvider(provider: ExperimentUserProvider?): ExperimentClient {
        if (provider != null) {
            this.userProvider = provider
        }
        return this
    }

    override fun setTracksAssignment(tracksAssignment: Boolean): ExperimentClient {
        this.automaticExposureTracking = tracksAssignment
        return this
    }

    private suspend fun loadFromStorage() {
        when (config.source) {
            Source.LOCAL_STORAGE -> {
                try {
                    val stored = storage.get(STORAGE_KEY_VARIANTS)
                    if (stored != null) {
                        val loaded = json.decodeFromString<Map<String, Variant>>(stored)
                        variantsMutex.withLock {
                            variants = loaded
                        }
                        logger.debug { "ExperimentClient: Loaded ${loaded.size} variants from storage" }
                    } else if (config.initialVariants.isNotEmpty()) {
                        variantsMutex.withLock {
                            variants = config.initialVariants
                        }
                        saveToStorage(config.initialVariants)
                        logger.debug { "ExperimentClient: Initialized storage with ${config.initialVariants.size} initial variants" }
                    }
                } catch (e: Exception) {
                    logger.error { "ExperimentClient: Failed to load from storage: ${e.message}" }
                }
            }
            Source.INITIAL_VARIANTS -> {
                variantsMutex.withLock {
                    variants = config.initialVariants
                }
                logger.debug { "ExperimentClient: Loaded ${config.initialVariants.size} initial variants" }
            }
        }
    }

    private suspend fun saveToStorage(variants: Map<String, Variant>) {
        if (config.source == Source.LOCAL_STORAGE) {
            try {
                val serialized = json.encodeToString(variants)
                storage.put(STORAGE_KEY_VARIANTS, serialized)
                logger.debug { "ExperimentClient: Saved ${variants.size} variants to storage" }
            } catch (e: Exception) {
                logger.error { "ExperimentClient: Failed to save to storage: ${e.message}" }
            }
        }
    }

    private companion object {
        private const val STORAGE_KEY_VARIANTS = "amplitude.experiment.variants"
        private const val MAX_FETCH_RETRIES = 8
        private const val INITIAL_RETRY_DELAY_MILLIS = 500L
        private const val MAX_RETRY_DELAY_MILLIS = 10_000L
    }
}
