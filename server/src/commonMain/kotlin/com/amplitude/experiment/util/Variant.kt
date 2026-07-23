package com.amplitude.experiment.util

import com.amplitude.experiment.Variant
import com.amplitude.experiment.evaluation.EvaluationVariant

/**
 * Convert an evaluation engine [EvaluationVariant] into the public [Variant].
 * The value is stringified; payload and metadata are carried over as
 * [kotlinx.serialization.json.JsonElement] for the public model.
 */
internal fun EvaluationVariant.toVariant(): Variant =
    Variant(
        value = value?.toString(),
        payload = payload?.toJsonElement(),
        expKey = metadata?.get("experimentKey")?.toString(),
        key = key,
        metadata = metadata?.mapValues { it.value.toJsonElement() },
    )

internal fun Map<String, EvaluationVariant>.toVariants(): Map<String, Variant> = mapValues { it.value.toVariant() }
