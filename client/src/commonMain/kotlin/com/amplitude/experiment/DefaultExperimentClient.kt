package com.amplitude.experiment

import com.amplitude.experiment.http.ExperimentHttpClient
import com.amplitude.experiment.storage.Storage
import com.amplitude.experiment.ExperimentUser
import com.amplitude.experiment.Variant
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Default implementation of [ExperimentClient].
 */
public class DefaultExperimentClient
    internal constructor(
        private val apiKey: String,
        private val config: ExperimentConfig,
        private val storage: Storage,
        private val httpClient: ExperimentHttpClient,
        private val userProvider: ExperimentUserProvider,
        private val exposureTrackingProvider: ExposureTrackingProvider,
    ) : ExperimentClient {
        private val json =
            Json {
                ignoreUnknownKeys = true
                isLenient = true
            }

        private var user: ExperimentUser? = null
        private val variantsMutex = Mutex()
        private var variants: Map<String, Variant> = emptyMap()
        private val exposureCache = mutableSetOf<String>()
        private var automaticExposureTracking: Boolean = config.automaticExposureTracking

        override suspend fun start(user: ExperimentUser?) {
            // 1. Set user
            this.user = user ?: userProvider.getUser()

            // 2. Load from storage based on config
            loadFromStorage()

            // 3. Fetch if configured
            if (config.fetchOnStart) {
                try {
                    fetch(this.user)
                } catch (e: Exception) {
                    if (config.debug) {
                        println("ExperimentClient: Failed to fetch on start: ${e.message}")
                    }
                    // Continue with cached variants
                }
            }
        }

        override fun stop() {
            // Clean up resources
            // Currently no background tasks to stop, but this is for future compatibility
            if (config.debug) {
                println("ExperimentClient: Stopped")
            }
        }

        override suspend fun fetch(
            user: ExperimentUser?,
            options: FetchOptions?,
        ): ExperimentClient {
            val flagKeys = options?.flagKeys?.toSet() ?: emptySet()
            val fetchUser = user ?: this.user ?: userProvider.getUser()

            try {
                val fetchedVariants = httpClient.fetchVariants(fetchUser, flagKeys)

                variantsMutex.withLock {
                    variants =
                        if (flagKeys.isEmpty()) {
                            // Replace all variants
                            fetchedVariants
                        } else {
                            // Merge with existing variants
                            variants + fetchedVariants
                        }
                }

                saveToStorage(variants)

                if (config.debug) {
                    println("ExperimentClient: Fetched ${fetchedVariants.size} variants")
                }
            } catch (e: Exception) {
                if (config.debug) {
                    println("ExperimentClient: Fetch failed: ${e.message}")
                }
                if (!config.retryFetchOnFailure) {
                    throw e
                }
                // TODO: Implement retry with exponential backoff
            }

            return this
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
                    ?: Variant.EMPTY

            // Track exposure if configured and not already tracked
            if (automaticExposureTracking && !exposureCache.contains(key)) {
                exposure(key)
            }

            return result
        }

        override fun all(): Map<String, Variant> = variants

        override fun exposure(key: String) {
            // Don't track if already tracked
            if (exposureCache.contains(key)) {
                return
            }

            val variant = variants[key]
            val currentUser = user

            exposureTrackingProvider.track(
                Exposure(
                    flagKey = key,
                    variant = variant?.value,
                    experimentKey = variant?.expKey,
                    metadata = variant?.metadata,
                ),
            )

            exposureCache.add(key)

            if (config.debug) {
                println("ExperimentClient: Tracked exposure for $key: ${variant?.value}")
            }
        }

        override fun clear() {
            variants = emptyMap()
            exposureCache.clear()
        }

        override fun setUser(user: ExperimentUser) {
            this.user = user
        }

        override fun getUser(): ExperimentUser? = user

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
                            if (config.debug) {
                                println("ExperimentClient: Loaded ${loaded.size} variants from storage")
                            }
                        } else if (config.initialVariants.isNotEmpty()) {
                            // Storage is empty, use initial variants and save them
                            variantsMutex.withLock {
                                variants = config.initialVariants
                            }
                            saveToStorage(config.initialVariants)
                            if (config.debug) {
                                println("ExperimentClient: Initialized storage with ${config.initialVariants.size} initial variants")
                            }
                        }
                    } catch (e: Exception) {
                        if (config.debug) {
                            println("ExperimentClient: Failed to load from storage: ${e.message}")
                        }
                    }
                }
                Source.INITIAL_VARIANTS -> {
                    variantsMutex.withLock {
                        variants = config.initialVariants
                    }
                    if (config.debug) {
                        println("ExperimentClient: Loaded ${config.initialVariants.size} initial variants")
                    }
                }
            }
        }

        private suspend fun saveToStorage(variants: Map<String, Variant>) {
            if (config.source == Source.LOCAL_STORAGE) {
                try {
                    val json = this.json.encodeToString(variants)
                    storage.put(STORAGE_KEY_VARIANTS, json)
                    if (config.debug) {
                        println("ExperimentClient: Saved ${variants.size} variants to storage")
                    }
                } catch (e: Exception) {
                    if (config.debug) {
                        println("ExperimentClient: Failed to save to storage: ${e.message}")
                    }
                }
            }
        }

        private companion object {
            private const val STORAGE_KEY_VARIANTS = "amplitude.experiment.variants"
        }
    }
