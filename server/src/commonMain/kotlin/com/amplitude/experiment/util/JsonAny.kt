package com.amplitude.experiment.util

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull

/**
 * Bridge between the public SDK models, which use [JsonElement] for flexible
 * typed data, and the evaluation engine, which operates on raw [Any] values.
 */

/**
 * Convert a [JsonElement] into the raw [Any] value the evaluation engine expects
 * (String / Boolean / Long / Double / List / Map), or null.
 */
internal fun JsonElement.toAny(): Any? =
    when (this) {
        is JsonNull -> null
        is JsonPrimitive ->
            when {
                isString -> content
                else -> booleanOrNull ?: longOrNull ?: doubleOrNull ?: content
            }
        is JsonObject -> mapValues { it.value.toAny() }
        is JsonArray -> map { it.toAny() }
    }

/**
 * Convert a raw [Any] value produced by the evaluation engine back into a
 * [JsonElement] for the public SDK models.
 */
internal fun Any?.toJsonElement(): JsonElement =
    when (this) {
        null -> JsonNull
        is JsonElement -> this
        is String -> JsonPrimitive(this)
        is Boolean -> JsonPrimitive(this)
        is Number -> JsonPrimitive(this)
        is Map<*, *> -> JsonObject(entries.associate { (k, v) -> k.toString() to v.toJsonElement() })
        is Collection<*> -> JsonArray(map { it.toJsonElement() })
        else -> JsonPrimitive(toString())
    }
