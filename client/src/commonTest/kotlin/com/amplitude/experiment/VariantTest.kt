package com.amplitude.experiment

import com.amplitude.experiment.Variant
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class VariantTest {
    @Test
    fun testEmptyVariant() {
        val variant = Variant()
        assertNull(variant.value)
        assertNull(variant.key)
        assertNull(variant.payload)
        assertNull(variant.expKey)
        assertNull(variant.metadata)
    }

    @Test
    fun testVariantWithValue() {
        val variant = Variant(value = "on")
        assertEquals("on", variant.value)
        assertNull(variant.key)
    }

    @Test
    fun testVariantWithAllFields() {
        val variant =
            Variant(
                value = "treatment",
                key = "variant-key",
                payload = JsonPrimitive("test-payload"),
                expKey = "exp-123",
                metadata = mapOf("source" to JsonPrimitive("experiment")),
            )

        assertEquals("treatment", variant.value)
        assertEquals("variant-key", variant.key)
        assertEquals(JsonPrimitive("test-payload"), variant.payload)
        assertEquals("exp-123", variant.expKey)
        assertEquals(1, variant.metadata?.size)
        assertEquals(JsonPrimitive("experiment"), variant.metadata?.get("source"))
    }

    @Test
    fun testEmptyCompanion() {
        val empty = Variant.EMPTY
        assertNull(empty.value)
        assertNull(empty.key)
    }
}
