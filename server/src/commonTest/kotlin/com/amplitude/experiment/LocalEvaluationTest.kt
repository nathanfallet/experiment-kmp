package com.amplitude.experiment

import com.amplitude.experiment.ExperimentUser
import com.amplitude.experiment.evaluation.EvaluationAllocation
import com.amplitude.experiment.evaluation.EvaluationBucket
import com.amplitude.experiment.evaluation.EvaluationCondition
import com.amplitude.experiment.evaluation.EvaluationDistribution
import com.amplitude.experiment.evaluation.EvaluationEngineImpl
import com.amplitude.experiment.evaluation.EvaluationFlag
import com.amplitude.experiment.evaluation.EvaluationOperator
import com.amplitude.experiment.evaluation.EvaluationSegment
import com.amplitude.experiment.evaluation.EvaluationVariant
import com.amplitude.experiment.evaluation.topologicalSort
import com.amplitude.experiment.util.toEvaluationContext
import com.amplitude.experiment.util.toVariants
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Exercises the real evaluation path: [ExperimentUser.toEvaluationContext] +
 * the shared engine + [toVariants]. These are the pieces that were previously
 * broken (targeting/bucketing were dropped when converting to the engine).
 */
class LocalEvaluationTest {
    private val engine = EvaluationEngineImpl()

    private fun evaluate(
        user: ExperimentUser,
        vararg flags: EvaluationFlag,
    ) = engine
        .evaluate(user.toEvaluationContext(), topologicalSort(flags.toList()))
        .toVariants()

    private val onOffVariants =
        mapOf(
            "on" to EvaluationVariant(key = "on", value = "on"),
            "off" to EvaluationVariant(key = "off", value = "off"),
        )

    @Test
    fun testTargetingConditionMatchesUserProperty() {
        // premium == true -> "on", everyone else -> "off"
        val flag =
            EvaluationFlag(
                key = "targeting-flag",
                variants = onOffVariants,
                segments =
                    listOf(
                        EvaluationSegment(
                            conditions =
                                listOf(
                                    listOf(
                                        EvaluationCondition(
                                            selector = listOf("context", "user", "user_properties", "premium"),
                                            op = EvaluationOperator.IS,
                                            values = setOf("true"),
                                        ),
                                    ),
                                ),
                            variant = "on",
                        ),
                        EvaluationSegment(variant = "off"),
                    ),
            )

        val premium =
            ExperimentUser(userId = "u1", userProperties = mapOf("premium" to JsonPrimitive(true)))
        val free =
            ExperimentUser(userId = "u2", userProperties = mapOf("premium" to JsonPrimitive(false)))

        assertEquals("on", evaluate(premium, flag)["targeting-flag"]?.value)
        assertEquals("off", evaluate(free, flag)["targeting-flag"]?.value)
    }

    @Test
    fun testFullRolloutBucketing() {
        // 100% allocation + 100% distribution to "on".
        val flag =
            EvaluationFlag(
                key = "rollout-flag",
                variants = onOffVariants,
                segments =
                    listOf(
                        EvaluationSegment(
                            bucket =
                                EvaluationBucket(
                                    selector = listOf("context", "user", "device_id"),
                                    salt = "salty",
                                    allocations =
                                        listOf(
                                            EvaluationAllocation(
                                                range = listOf(0, 100),
                                                distributions =
                                                    listOf(
                                                        EvaluationDistribution(
                                                            variant = "on",
                                                            range = listOf(0, 42949673),
                                                        ),
                                                    ),
                                            ),
                                        ),
                                ),
                            variant = "off",
                        ),
                    ),
            )

        val user = ExperimentUser(userId = "u1", deviceId = "device-123")
        assertEquals("on", evaluate(user, flag)["rollout-flag"]?.value)
    }

    @Test
    fun testUnknownFlagKeyReturnsNoVariant() {
        val flag =
            EvaluationFlag(
                key = "known",
                variants = onOffVariants,
                segments = listOf(EvaluationSegment(variant = "on")),
            )
        val result = evaluate(ExperimentUser(userId = "u1"), flag)
        assertEquals(null, result["unknown"])
        assertEquals("on", result["known"]?.value)
    }
}
