package com.amplitude.experiment

import cocoapods.AnalyticsConnector.AnalyticsConnector
import cocoapods.AnalyticsConnector.AnalyticsEvent
import cocoapods.AnalyticsConnector.EventBridgeProtocol
import cocoapods.AnalyticsConnector.Identity
import cocoapods.AnalyticsConnector.IdentityStoreProtocol
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import platform.Foundation.NSJSONSerialization
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import kotlin.random.Random

/**
 * iOS integration with the Amplitude Analytics SDK via the shared @objc
 * `AnalyticsConnector` pod singleton (the same one Amplitude-Swift writes to).
 */
@OptIn(ExperimentalForeignApi::class)
internal actual fun amplitudeAnalyticsProviders(config: ExperimentConfig): AmplitudeAnalyticsProviders? {
    val connector = AnalyticsConnector.getInstance(config.instanceName)
    val identityStore = connector.identityStore()
    val eventBridge = connector.eventBridge()
    return AmplitudeAnalyticsProviders(
        userProvider = ConnectorUserProvider(identityStore),
        exposureTrackingProvider = ConnectorExposureTrackingProvider(eventBridge),
        addIdentityListener = { onChange ->
            // Unique key per registration — a constant key would overwrite other
            // clients' listeners on the same shared identity store.
            val key = "com.amplitude.experiment.${Random.nextLong()}"
            identityStore.addIdentityListenerWithKey(key) { _ -> onChange() }
        },
    )
}

@OptIn(ExperimentalForeignApi::class)
private class ConnectorUserProvider(
    private val identityStore: IdentityStoreProtocol,
) : ExperimentUserProvider {
    override suspend fun getUser(): ExperimentUser {
        val identity: Identity = identityStore.getIdentity()
        return ExperimentUser.builder()
            .userId(identity.userId())
            .deviceId(identity.deviceId())
            .userProperties(nsObjectToJsonObject(identity.userProperties()))
            .build()
    }
}

@OptIn(ExperimentalForeignApi::class)
private class ConnectorExposureTrackingProvider(
    private val eventBridge: EventBridgeProtocol,
) : ExposureTrackingProvider {
    override fun track(exposure: Exposure) {
        val eventProperties =
            buildMap<Any?, Any?> {
                put("flag_key", exposure.flagKey)
                exposure.variant?.let { put("variant", it) }
                exposure.experimentKey?.let { put("experiment_key", it) }
                exposure.metadata?.let { metadata ->
                    put("metadata", metadata.mapValues { it.value.toAny() })
                }
            }
        eventBridge.logEventWithEvent(
            AnalyticsEvent(
                eventType = "\$exposure",
                eventProperties = eventProperties,
                userProperties = null,
            ),
        )
    }
}

/**
 * Convert an ObjC dictionary (e.g. the analytics identity's user properties,
 * bridged to a Kotlin map of ObjC values) into typed [JsonElement]s. Uses
 * [NSJSONSerialization] so that NSNumber values keep their JSON number/boolean
 * type instead of being stringified.
 */
@OptIn(ExperimentalForeignApi::class)
private fun nsObjectToJsonObject(properties: Any?): Map<String, JsonElement> {
    val dict = properties ?: return emptyMap()
    if (!NSJSONSerialization.isValidJSONObject(dict)) return emptyMap()
    val data = NSJSONSerialization.dataWithJSONObject(dict, 0u, null) ?: return emptyMap()
    val string = (NSString.create(data, NSUTF8StringEncoding) as String?) ?: return emptyMap()
    return (Json.parseToJsonElement(string) as? JsonObject) ?: emptyMap()
}
