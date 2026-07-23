package com.amplitude.experiment

import com.amplitude.experiment.evaluation.EvaluationEngineImpl
import com.amplitude.experiment.evaluation.EvaluationFlag
import com.amplitude.experiment.evaluation.topologicalSort
import com.amplitude.experiment.http.flagConfigJson
import com.amplitude.experiment.util.toEvaluationContext
import com.amplitude.experiment.util.toVariants
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Evaluates flags that were deserialized from raw `/sdk/v2/flags`-style JSON,
 * exercising the AnySerializer number/array typing on deserialized values — the
 * path hand-built fixtures skip.
 */
class FlagDeserializationTest {
    private val json = flagConfigJson
    private val engine = EvaluationEngineImpl()

    private fun evaluate(
        user: ExperimentUser,
        flags: List<EvaluationFlag>,
    ) = engine.evaluate(user.toEvaluationContext(), topologicalSort(flags)).toVariants()

    private val flagsJson =
        """
        [
          {
            "key": "num-flag",
            "variants": { "on": {"key":"on","value":"on"}, "off": {"key":"off","value":"off"} },
            "segments": [
              { "conditions": [[ {"selector":["context","user","user_properties","age"],"op":"greater","values":["18"]} ]], "variant": "on" },
              { "variant": "off" }
            ]
          },
          {
            "key": "version-flag",
            "variants": { "on": {"key":"on","value":"on"}, "off": {"key":"off","value":"off"} },
            "segments": [
              { "conditions": [[ {"selector":["context","user","version"],"op":"version greater","values":["1.2.0"]} ]], "variant": "on" },
              { "variant": "off" }
            ]
          },
          {
            "key": "set-flag",
            "variants": { "on": {"key":"on","value":"on"}, "off": {"key":"off","value":"off"} },
            "segments": [
              { "conditions": [[ {"selector":["context","user","user_properties","tags"],"op":"set contains any","values":["premium"]} ]], "variant": "on" },
              { "variant": "off" }
            ]
          },
          {
            "key": "numeric-value-flag",
            "variants": { "treatment": {"key":"treatment","value":42,"payload":{"discount":10}} },
            "segments": [ { "variant": "treatment" } ]
          }
        ]
        """.trimIndent()

    @Test
    fun testDeserializedNumericOperator() {
        val flags = json.decodeFromString<List<EvaluationFlag>>(flagsJson)
        val adult = ExperimentUser(userId = "a", userProperties = mapOf("age" to JsonPrimitive(21)))
        val minor = ExperimentUser(userId = "m", userProperties = mapOf("age" to JsonPrimitive(15)))
        assertEquals("on", evaluate(adult, flags)["num-flag"]?.value)
        assertEquals("off", evaluate(minor, flags)["num-flag"]?.value)
    }

    @Test
    fun testDeserializedVersionOperator() {
        val flags = json.decodeFromString<List<EvaluationFlag>>(flagsJson)
        val newer = ExperimentUser(userId = "a", version = "1.5.0")
        val older = ExperimentUser(userId = "b", version = "1.0.0")
        assertEquals("on", evaluate(newer, flags)["version-flag"]?.value)
        assertEquals("off", evaluate(older, flags)["version-flag"]?.value)
    }

    @Test
    fun testDeserializedNumericVariantValueAndObjectPayload() {
        // Variant value is a JSON number and payload a JSON object (via AnySerializer).
        val flags = json.decodeFromString<List<EvaluationFlag>>(flagsJson)
        val variant = evaluate(ExperimentUser(userId = "u"), flags)["numeric-value-flag"]
        assertEquals("treatment", variant?.key)
        // Non-string engine value is stringified in the public Variant.
        assertEquals("42", variant?.value)
        // Object payload is preserved as a JSON object.
        assertEquals(JsonPrimitive(10), (variant?.payload as? JsonObject)?.get("discount"))
    }

    @Test
    fun testDeserializedSetOperator() {
        val flags = json.decodeFromString<List<EvaluationFlag>>(flagsJson)
        val premium =
            ExperimentUser(
                userId = "a",
                userProperties = mapOf("tags" to JsonArray(listOf(JsonPrimitive("premium"), JsonPrimitive("beta")))),
            )
        val basic =
            ExperimentUser(
                userId = "b",
                userProperties = mapOf("tags" to JsonArray(listOf(JsonPrimitive("beta")))),
            )
        assertEquals("on", evaluate(premium, flags)["set-flag"]?.value)
        assertEquals("off", evaluate(basic, flags)["set-flag"]?.value)
    }
}
