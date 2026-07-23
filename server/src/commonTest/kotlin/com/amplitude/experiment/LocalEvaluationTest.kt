package com.amplitude.experiment

import com.amplitude.experiment.ExperimentUser
import com.amplitude.experiment.evaluation.CycleException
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
import com.amplitude.experiment.util.evaluateFlagConfigs
import com.amplitude.experiment.util.toEvaluationContext
import com.amplitude.experiment.util.toVariant
import com.amplitude.experiment.util.toVariants
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull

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

    @Test
    fun testNumericOperatorTargeting() {
        // age > 18 -> "on"
        val flag =
            EvaluationFlag(
                key = "age-flag",
                variants = onOffVariants,
                segments =
                    listOf(
                        EvaluationSegment(
                            conditions =
                                listOf(
                                    listOf(
                                        EvaluationCondition(
                                            selector = listOf("context", "user", "user_properties", "age"),
                                            op = EvaluationOperator.GREATER_THAN,
                                            values = setOf("18"),
                                        ),
                                    ),
                                ),
                            variant = "on",
                        ),
                        EvaluationSegment(variant = "off"),
                    ),
            )
        val adult = ExperimentUser(userId = "a", userProperties = mapOf("age" to JsonPrimitive(21)))
        val minor = ExperimentUser(userId = "m", userProperties = mapOf("age" to JsonPrimitive(15)))
        assertEquals("on", evaluate(adult, flag)["age-flag"]?.value)
        assertEquals("off", evaluate(minor, flag)["age-flag"]?.value)
    }

    @Test
    fun testGroupPropertyTargeting() {
        // group org's tier == "gold" -> "on"
        val flag =
            EvaluationFlag(
                key = "group-flag",
                variants = onOffVariants,
                segments =
                    listOf(
                        EvaluationSegment(
                            conditions =
                                listOf(
                                    listOf(
                                        EvaluationCondition(
                                            selector = listOf("context", "groups", "org", "group_properties", "tier"),
                                            op = EvaluationOperator.IS,
                                            values = setOf("gold"),
                                        ),
                                    ),
                                ),
                            variant = "on",
                        ),
                        EvaluationSegment(variant = "off"),
                    ),
            )
        val gold =
            ExperimentUser(
                userId = "u",
                groups = mapOf("org" to setOf("acme")),
                groupProperties = mapOf("org" to mapOf("acme" to mapOf("tier" to JsonPrimitive("gold")))),
            )
        val silver =
            ExperimentUser(
                userId = "u",
                groups = mapOf("org" to setOf("acme")),
                groupProperties = mapOf("org" to mapOf("acme" to mapOf("tier" to JsonPrimitive("silver")))),
            )
        assertEquals("on", evaluate(gold, flag)["group-flag"]?.value)
        assertEquals("off", evaluate(silver, flag)["group-flag"]?.value)
    }

    @Test
    fun testPayloadMetadataAndExpKeyConversion() {
        val variant =
            EvaluationVariant(
                key = "treatment",
                value = "treatment",
                payload = "some-payload",
                metadata = mapOf("experimentKey" to "exp-123", "custom" to "x"),
            ).toVariant()
        assertEquals("treatment", variant.value)
        assertEquals("treatment", variant.key)
        assertEquals(JsonPrimitive("some-payload"), variant.payload)
        assertEquals("exp-123", variant.expKey)
        assertEquals(JsonPrimitive("x"), variant.metadata?.get("custom"))
    }

    @Test
    fun testToVariantWithNullMetadataHasNoExpKey() {
        val variant = EvaluationVariant(key = "on", value = "on").toVariant()
        assertEquals("on", variant.value)
        assertEquals(null, variant.expKey)
        assertEquals(null, variant.metadata)
        assertEquals(null, variant.payload)
    }

    @Test
    fun testDependencyCycleThrows() {
        val a =
            EvaluationFlag(
                key = "a",
                variants = onOffVariants,
                segments = listOf(EvaluationSegment(variant = "on")),
                dependencies = setOf("b"),
            )
        val b =
            EvaluationFlag(
                key = "b",
                variants = onOffVariants,
                segments = listOf(EvaluationSegment(variant = "on")),
                dependencies = setOf("a"),
            )
        assertFailsWith<CycleException> {
            topologicalSort(mapOf("a" to a, "b" to b), setOf("a"))
        }
    }

    @Test
    fun testEvaluateFlagConfigsSwallowsCycle() {
        // The client's evaluate path must return an empty map (not throw) on a cycle.
        val a =
            EvaluationFlag(
                key = "a",
                variants = onOffVariants,
                segments = listOf(EvaluationSegment(variant = "on")),
                dependencies = setOf("b"),
            )
        val b =
            EvaluationFlag(
                key = "b",
                variants = onOffVariants,
                segments = listOf(EvaluationSegment(variant = "on")),
                dependencies = setOf("a"),
            )
        var errorMessage: String? = null
        val result =
            evaluateFlagConfigs(
                engine,
                mapOf("a" to a, "b" to b),
                ExperimentUser(userId = "u"),
                setOf("a"),
            ) { errorMessage = it }
        assertEquals(emptyMap(), result)
        assertNotNull(errorMessage)
    }
}
