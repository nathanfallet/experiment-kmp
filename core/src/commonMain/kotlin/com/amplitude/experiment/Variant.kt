package com.amplitude.experiment

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/**
 * Variant returned by the Experiment client for a specific flag key.
 *
 * @property value The value of the variant (e.g., "on", "off", "control", "treatment")
 * @property key The unique key for this variant (optional)
 * @property payload Additional data associated with the variant (optional)
 * @property expKey The experiment key (optional, for analytics tracking)
 * @property metadata Additional metadata about the variant (optional)
 */
@Serializable
public data class Variant(
    val value: String? = null,
    val payload: JsonElement? = null,
    val expKey: String? = null,
    val key: String? = null,
    val metadata: Map<String, JsonElement>? = null,
) {
    /**
     * Check if the variant key equals the given value.
     *
     * This is a convenience method for checking if a variant is a specific value.
     * For example, `variant.is("on")` is equivalent to `variant.key == "on"`.
     *
     * @param value The value to compare against
     * @return true if the variant key equals the value, false otherwise
     */
    @Suppress("ktlint:standard:function-naming")
    public fun `is`(value: String): Boolean = key == value

    /**
     * Check if the variant is null or empty.
     *
     * A variant is considered empty if both the value and key are null.
     *
     * @return true if the variant is empty, false otherwise
     */
    public fun isNullOrEmpty(): Boolean =
        value == null && key == null && payload == null && expKey == null && metadata == null

    /**
     * Check if this variant is a default variant.
     *
     * A variant is considered default if it has metadata with "default" set to true.
     *
     * @return true if the variant is marked as default, false otherwise
     */
    public fun isDefaultVariant(): Boolean {
        val defaultMetadata = metadata?.get("default")
        return when (defaultMetadata) {
            is kotlinx.serialization.json.JsonPrimitive -> defaultMetadata.content == "true" || defaultMetadata.content == "1"
            else -> false
        }
    }

    public companion object {
        /**
         * Empty variant returned when no variant is found for a flag key.
         */
        public val EMPTY: Variant = Variant()
    }
}
