package com.amplitude.experiment

import com.amplitude.experiment.ExperimentUser
import com.amplitude.experiment.Variant
import com.amplitude.experiment.evaluation.EvaluationEngineImpl
import com.amplitude.experiment.evaluation.EvaluationFlag
import com.amplitude.experiment.evaluation.topologicalSort
import com.amplitude.experiment.http.FlagConfigHttpClient
import com.amplitude.experiment.util.toEvaluationContext
import com.amplitude.experiment.util.toVariants
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Default implementation of [LocalEvaluationClient].
 *
 * Flag configurations are fetched as [EvaluationFlag] objects and evaluated by
 * the shared evaluation engine from evaluation-core — the SDK does not
 * reimplement any evaluation logic.
 */
internal class DefaultLocalEvaluationClient(
    private val apiKey: String,
    private val config: LocalEvaluationConfig,
) : LocalEvaluationClient {
    private val httpClient = FlagConfigHttpClient(apiKey, config)
    private val evaluationEngine = EvaluationEngineImpl()

    private val flagConfigsMutex = Mutex()
    private var flagConfigs: Map<String, EvaluationFlag> = emptyMap()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var pollerJob: Job? = null

    override suspend fun start() {
        if (config.debug) {
            println("LocalEvaluationClient: Starting client")
        }

        // Fetch initial flag configurations
        fetchFlagConfigs()

        // Start polling if configured
        if (config.flagConfigPollerIntervalMillis > 0) {
            startPoller()
        }

        if (config.debug) {
            println("LocalEvaluationClient: Client started")
        }
    }

    override fun stop() {
        if (config.debug) {
            println("LocalEvaluationClient: Stopping client")
        }

        pollerJob?.cancel()
        pollerJob = null
        scope.cancel()
        httpClient.close()
        flagConfigs = emptyMap()

        if (config.debug) {
            println("LocalEvaluationClient: Client stopped")
        }
    }

    override fun evaluate(
        user: ExperimentUser,
        flagKey: String,
        fallback: Variant?,
    ): Variant = evaluateFlags(user, setOf(flagKey))[flagKey] ?: fallback ?: Variant.EMPTY

    override fun evaluateAll(user: ExperimentUser): Map<String, Variant> = evaluateFlags(user, emptySet())

    /**
     * Evaluate the given flag keys (or all flags if [flagKeys] is empty) for a
     * user, using the shared evaluation engine. Flags are topologically sorted
     * so dependencies are evaluated before their dependents.
     */
    private fun evaluateFlags(
        user: ExperimentUser,
        flagKeys: Set<String>,
    ): Map<String, Variant> {
        val currentFlagConfigs = flagConfigs
        if (currentFlagConfigs.isEmpty()) {
            if (config.debug) {
                println("LocalEvaluationClient: No flag configs available")
            }
            return emptyMap()
        }

        return try {
            val sortedFlagConfigs = topologicalSort(currentFlagConfigs, flagKeys)
            if (sortedFlagConfigs.isEmpty()) {
                return emptyMap()
            }
            evaluationEngine
                .evaluate(user.toEvaluationContext(), sortedFlagConfigs)
                .toVariants()
        } catch (e: Exception) {
            if (config.debug) {
                println("LocalEvaluationClient: Evaluation failed: ${e.message}")
            }
            emptyMap()
        }
    }

    override suspend fun fetchFlagConfigs() {
        try {
            val fetched = httpClient.fetchFlagConfigs()

            flagConfigsMutex.withLock {
                flagConfigs = fetched.associateBy { it.key }
            }

            if (config.debug) {
                println("LocalEvaluationClient: Fetched ${fetched.size} flag configs")
            }
        } catch (e: Exception) {
            if (config.debug) {
                println("LocalEvaluationClient: Failed to fetch flag configs: ${e.message}")
            }
            throw e
        }
    }

    override fun getFlagConfigs(): Map<String, EvaluationFlag> = flagConfigs

    private fun startPoller() {
        pollerJob =
            scope.launch {
                while (isActive) {
                    delay(config.flagConfigPollerIntervalMillis)
                    try {
                        fetchFlagConfigs()
                    } catch (e: Exception) {
                        if (config.debug) {
                            println("LocalEvaluationClient: Poller failed: ${e.message}")
                        }
                        // Continue polling even if a fetch fails
                    }
                }
            }
    }
}
