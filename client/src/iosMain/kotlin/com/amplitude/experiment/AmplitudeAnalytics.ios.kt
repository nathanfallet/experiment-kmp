package com.amplitude.experiment

import cocoapods.AnalyticsConnector.AnalyticsConnector
import cocoapods.AnalyticsConnector.AnalyticsEvent
import cocoapods.AnalyticsConnector.EventBridgeProtocol
import cocoapods.AnalyticsConnector.Identity
import cocoapods.AnalyticsConnector.IdentityStoreProtocol
import kotlinx.serialization.json.JsonElement

/**
 * iOS integration with the Amplitude Analytics SDK via the shared @objc
 * `AnalyticsConnector` pod singleton (the same one Amplitude-Swift writes to).
 */
internal actual fun amplitudeAnalyticsProviders(config: ExperimentConfig): AmplitudeAnalyticsProviders? {
    val connector = AnalyticsConnector.getInstance(config.instanceName)
    val identityStore = connector.identityStore()
    val eventBridge = connector.eventBridge()
    return AmplitudeAnalyticsProviders(
        userProvider = ConnectorUserProvider(identityStore),
        exposureTrackingProvider = ConnectorExposureTrackingProvider(eventBridge),
        addIdentityListener = { onChange ->
            identityStore.addIdentityListenerWithKey("com.amplitude.experiment") { _ -> onChange() }
        },
    )
}

private class ConnectorUserProvider(
    private val identityStore: IdentityStoreProtocol,
) : ExperimentUserProvider {
    override suspend fun getUser(): ExperimentUser {
        val identity: Identity = identityStore.getIdentity()
        val userProperties: Map<String, JsonElement> =
            (identity.userProperties() as Map<*, *>).entries.associate { (k, v) ->
                k.toString() to v.toJsonElement()
            }
        return ExperimentUser.builder()
            .userId(identity.userId())
            .deviceId(identity.deviceId())
            .userProperties(userProperties)
            .build()
    }
}

private class ConnectorExposureTrackingProvider(
    private val eventBridge: EventBridgeProtocol,
) : ExposureTrackingProvider {
    override fun track(exposure: Exposure) {
        val eventProperties =
            buildMap<Any?, Any?> {
                put("flag_key", exposure.flagKey)
                exposure.variant?.let { put("variant", it) }
                exposure.experimentKey?.let { put("experiment_key", it) }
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
