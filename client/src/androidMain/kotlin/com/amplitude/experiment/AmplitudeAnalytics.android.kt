package com.amplitude.experiment

import android.content.Context
import com.amplitude.analytics.connector.AnalyticsConnector
import com.amplitude.analytics.connector.AnalyticsEvent
import com.amplitude.analytics.connector.EventBridge
import com.amplitude.analytics.connector.IdentityStore

/**
 * Android integration with the Amplitude Analytics SDK via the shared
 * `com.amplitude.analytics.connector.AnalyticsConnector` singleton.
 */
internal actual fun amplitudeAnalyticsProviders(config: ExperimentConfig): AmplitudeAnalyticsProviders? {
    // The connector is only useful when the Analytics SDK is present (it also
    // registers a Context). Without a context there is nothing to bridge.
    config.androidContext as? Context ?: return null
    val connector = AnalyticsConnector.getInstance(config.instanceName)
    return AmplitudeAnalyticsProviders(
        userProvider = ConnectorUserProvider(connector.identityStore),
        exposureTrackingProvider = ConnectorExposureTrackingProvider(connector.eventBridge),
        addIdentityListener = { onChange -> connector.identityStore.addIdentityListener { onChange() } },
    )
}

/**
 * Pulls the current user identity (userId / deviceId / user properties) from the
 * Amplitude Analytics identity store.
 */
internal class ConnectorUserProvider(
    private val identityStore: IdentityStore,
) : ExperimentUserProvider {
    override suspend fun getUser(): ExperimentUser {
        val identity = identityStore.getIdentity()
        return ExperimentUser.builder()
            .userId(identity.userId)
            .deviceId(identity.deviceId)
            .userProperties(identity.userProperties.mapValues { it.value.toJsonElement() })
            .build()
    }
}

/**
 * Forwards Experiment exposures to the Amplitude Analytics SDK as `$exposure`
 * events through the connector's event bridge.
 */
internal class ConnectorExposureTrackingProvider(
    private val eventBridge: EventBridge,
) : ExposureTrackingProvider {
    override fun track(exposure: Exposure) {
        eventBridge.logEvent(
            AnalyticsEvent(
                eventType = "\$exposure",
                eventProperties =
                    buildMap {
                        put("flag_key", exposure.flagKey)
                        exposure.variant?.let { put("variant", it) }
                        exposure.experimentKey?.let { put("experiment_key", it) }
                        exposure.metadata?.let { metadata ->
                            put("metadata", metadata.mapValues { it.value.toAny() })
                        }
                    },
            ),
        )
    }
}
