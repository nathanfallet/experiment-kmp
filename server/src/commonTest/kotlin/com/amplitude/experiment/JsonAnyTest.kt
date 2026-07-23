package com.amplitude.experiment

import com.amplitude.experiment.util.toAny
import com.amplitude.experiment.util.toJsonElement
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class JsonAnyTest {
    @Test
    fun testPrimitiveToAny() {
        assertEquals("hello", JsonPrimitive("hello").toAny())
        assertEquals(true, JsonPrimitive(true).toAny())
        assertEquals(42L, JsonPrimitive(42).toAny())
        assertEquals(3.5, JsonPrimitive(3.5).toAny())
    }

    @Test
    fun testObjectAndArrayToAny() {
        val obj =
            buildJsonObject {
                put("a", JsonPrimitive("x"))
                put("n", JsonPrimitive(1))
            }.toAny()
        assertEquals(mapOf("a" to "x", "n" to 1L), obj)

        val arr = buildJsonArray { add(JsonPrimitive(1)); add(JsonPrimitive("y")) }.toAny()
        assertEquals(listOf(1L, "y"), arr)
    }

    @Test
    fun testAnyToJsonElement() {
        assertEquals(JsonPrimitive("hello"), "hello".toJsonElement())
        assertEquals(JsonPrimitive(true), true.toJsonElement())
        assertEquals(JsonPrimitive(7), 7.toJsonElement())
        assertTrue(mapOf("k" to "v").toJsonElement() is JsonObject)
        assertTrue(listOf(1, 2).toJsonElement() is JsonArray)
    }

    @Test
    fun testRoundTrip() {
        val original =
            buildJsonObject {
                put("s", JsonPrimitive("str"))
                put("b", JsonPrimitive(true))
                put("nested", buildJsonObject { put("k", JsonPrimitive(1)) })
            }
        val roundTripped = original.toAny().toJsonElement()
        assertEquals(original, roundTripped)
    }
}
