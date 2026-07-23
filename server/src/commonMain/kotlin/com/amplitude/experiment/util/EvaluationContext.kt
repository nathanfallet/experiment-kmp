package com.amplitude.experiment.util

import com.amplitude.experiment.ExperimentUser
import com.amplitude.experiment.evaluation.EvaluationContext

/**
 * Build the [EvaluationContext] the evaluation engine expects from an
 * [ExperimentUser].
 *
 * The context is nested: user fields live under the "user" key and group
 * memberships under the "groups" key, matching the format produced by the
 * canonical server SDK (experiment-jvm-server).
 */
internal fun ExperimentUser.toEvaluationContext(): EvaluationContext {
    val context = EvaluationContext()
    val groups = this.groups
    if (!groups.isNullOrEmpty()) {
        val groupsContext = mutableMapOf<String, Map<String, Any?>>()
        for ((groupType, groupNames) in groups) {
            if (groupNames.isEmpty()) continue
            val groupName = groupNames.first()
            val groupNameMap = mutableMapOf<String, Any?>("group_name" to groupName)
            val groupProperties = this.groupProperties?.get(groupType)?.get(groupName)
            if (!groupProperties.isNullOrEmpty()) {
                groupNameMap["group_properties"] = groupProperties.mapValues { it.value.toAny() }
            }
            groupsContext[groupType] = groupNameMap
        }
        if (groupsContext.isNotEmpty()) {
            context["groups"] = groupsContext
        }
    }
    val userMap = toEvaluationMap().toMutableMap()
    userMap.remove("groups")
    userMap.remove("group_properties")
    context["user"] = userMap
    return context
}

private fun ExperimentUser.toEvaluationMap(): Map<String, Any?> =
    mapOf(
        "user_id" to userId,
        "device_id" to deviceId,
        "country" to country,
        "region" to region,
        "dma" to dma,
        "city" to city,
        "language" to language,
        "platform" to platform,
        "version" to version,
        "os" to os,
        "device_manufacturer" to deviceManufacturer,
        "device_brand" to deviceBrand,
        "device_model" to deviceModel,
        "carrier" to carrier,
        "library" to library,
        "user_properties" to userProperties?.mapValues { it.value.toAny() },
        "groups" to groups,
        "group_properties" to groupProperties,
    ).filterValues { it != null }
