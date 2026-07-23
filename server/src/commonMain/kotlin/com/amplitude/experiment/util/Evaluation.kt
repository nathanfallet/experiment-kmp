package com.amplitude.experiment.util

import com.amplitude.experiment.ExperimentUser
import com.amplitude.experiment.Variant
import com.amplitude.experiment.evaluation.CycleException
import com.amplitude.experiment.evaluation.EvaluationEngine
import com.amplitude.experiment.evaluation.EvaluationFlag
import com.amplitude.experiment.evaluation.topologicalSort

/**
 * Evaluate the given flag keys (or all flags if [flagKeys] is empty) for a user
 * using the shared engine. Flags are topologically sorted so dependencies are
 * evaluated first. Returns an empty map (never throws) if there are no configs,
 * nothing to evaluate, a dependency cycle, or any evaluation error — [onError]
 * is invoked with a message in the failure cases.
 */
internal fun evaluateFlagConfigs(
    engine: EvaluationEngine,
    flagConfigs: Map<String, EvaluationFlag>,
    user: ExperimentUser,
    flagKeys: Set<String>,
    onError: (String) -> Unit = {},
): Map<String, Variant> {
    if (flagConfigs.isEmpty()) {
        return emptyMap()
    }
    return try {
        val sortedFlagConfigs = topologicalSort(flagConfigs, flagKeys)
        if (sortedFlagConfigs.isEmpty()) {
            emptyMap()
        } else {
            engine.evaluate(user.toEvaluationContext(), sortedFlagConfigs).toVariants()
        }
    } catch (e: CycleException) {
        onError("Flag dependency cycle detected: ${e.message}")
        emptyMap()
    } catch (e: Exception) {
        onError("Evaluation failed: ${e.message}")
        emptyMap()
    }
}
