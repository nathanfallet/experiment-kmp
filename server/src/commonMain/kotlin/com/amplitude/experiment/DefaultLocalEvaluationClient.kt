package com.amplitude.experiment

import com.amplitude.experiment.evaluation.CycleException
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
import kotlin.concurrent.Volatile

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
    private val logger = config.logger()

    private val flagConfigsMutex = Mutex()

    @Volatile
    private var flagConfigs: Map<String, EvaluationFlag> = emptyMap()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var pollerJob: Job? = null

    override suspend fun start() {
        logger.debug { "LocalEvaluationClient: Starting client" }
        fetchFlagConfigs()
        if (config.flagConfigPollerIntervalMillis > 0) {
            startPoller()
        }
        logger.debug { "LocalEvaluationClient: Client started" }
    }

    override fun stop() {
        logger.debug { "LocalEvaluationClient: Stopping client" }
        pollerJob?.cancel()
        pollerJob = null
        scope.cancel()
        httpClient.close()
        flagConfigs = emptyMap()
        logger.debug { "LocalEvaluationClient: Client stopped" }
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
            logger.debug { "LocalEvaluationClient: No flag configs available" }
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
        } catch (e: CycleException) {
            logger.error { "LocalEvaluationClient: Flag dependency cycle detected: ${e.message}" }
            emptyMap()
        } catch (e: Exception) {
            logger.error { "LocalEvaluationClient: Evaluation failed: ${e.message}" }
            emptyMap()
        }
    }

    override suspend fun fetchFlagConfigs() {
        try {
            val fetched = httpClient.fetchFlagConfigs()
            flagConfigsMutex.withLock {
                flagConfigs = fetched.associateBy { it.key }
            }
            logger.debug { "LocalEvaluationClient: Fetched ${fetched.size} flag configs" }
        } catch (e: Exception) {
            logger.error { "LocalEvaluationClient: Failed to fetch flag configs: ${e.message}" }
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
                        logger.error { "LocalEvaluationClient: Poller failed: ${e.message}" }
                        // Continue polling even if a fetch fails
                    }
                }
            }
    }
}
