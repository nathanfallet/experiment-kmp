package com.amplitude.experiment

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/**
 * User context for experiment evaluation and variant assignment.
 *
 * @property userId The user's unique identifier
 * @property deviceId The device's unique identifier
 * @property country The user's country (ISO 3166-1 alpha-2 code)
 * @property region The user's region/state
 * @property dma The user's Designated Market Area (DMA) code
 * @property city The user's city
 * @property language The user's language (ISO 639-1 code)
 * @property platform The platform (e.g., "Android", "iOS", "Web")
 * @property version The app version
 * @property os The operating system
 * @property deviceModel The device model
 * @property deviceBrand The device brand
 * @property deviceManufacturer The device manufacturer
 * @property carrier The carrier
 * @property library The library name and version
 * @property userProperties Custom user properties for targeting
 * @property groups Group memberships for group-based targeting
 * @property groupProperties Properties for each group
 */
@Serializable
public data class ExperimentUser(
    @SerialName("user_id")
    val userId: String? = null,
    @SerialName("device_id")
    val deviceId: String? = null,
    val country: String? = null,
    val region: String? = null,
    val dma: String? = null,
    val city: String? = null,
    val language: String? = null,
    val platform: String? = null,
    val version: String? = null,
    val os: String? = null,
    @SerialName("device_model")
    val deviceModel: String? = null,
    @SerialName("device_brand")
    val deviceBrand: String? = null,
    @SerialName("device_manufacturer")
    val deviceManufacturer: String? = null,
    val carrier: String? = null,
    val library: String? = null,
    @SerialName("user_properties")
    val userProperties: Map<String, JsonElement>? = null,
    val groups: Map<String, Set<String>>? = null,
    @SerialName("group_properties")
    val groupProperties: Map<String, Map<String, Map<String, JsonElement>>>? = null,
) {
    /**
     * Creates a builder for this user with all current values.
     */
    public fun toBuilder(): Builder = Builder(this)

    /**
     * Creates a builder for this user with all current values (alias for toBuilder).
     *
     * This method is provided for compatibility with the Android SDK.
     */
    public fun copyToBuilder(): Builder = toBuilder()

    /**
     * Builder for creating [ExperimentUser] instances.
     */
    public class Builder {
        private var userId: String? = null
        private var deviceId: String? = null
        private var country: String? = null
        private var region: String? = null
        private var dma: String? = null
        private var city: String? = null
        private var language: String? = null
        private var platform: String? = null
        private var version: String? = null
        private var os: String? = null
        private var deviceModel: String? = null
        private var deviceBrand: String? = null
        private var deviceManufacturer: String? = null
        private var carrier: String? = null
        private var library: String? = null
        private val userProperties: MutableMap<String, JsonElement> = mutableMapOf()
        private val groups: MutableMap<String, MutableSet<String>> = mutableMapOf()
        private val groupProperties: MutableMap<String, MutableMap<String, MutableMap<String, JsonElement>>> = mutableMapOf()

        internal constructor()

        internal constructor(user: ExperimentUser) {
            this.userId = user.userId
            this.deviceId = user.deviceId
            this.country = user.country
            this.region = user.region
            this.dma = user.dma
            this.city = user.city
            this.language = user.language
            this.platform = user.platform
            this.version = user.version
            this.os = user.os
            this.deviceModel = user.deviceModel
            this.deviceBrand = user.deviceBrand
            this.deviceManufacturer = user.deviceManufacturer
            this.carrier = user.carrier
            this.library = user.library
            user.userProperties?.let { userProperties.putAll(it) }
            user.groups?.let { groups.putAll(it.mapValues { (_, v) -> v.toMutableSet() }) }
            user.groupProperties?.let {
                groupProperties.putAll(
                    it.mapValues { (_, groupMap) ->
                        groupMap.mapValues { (_, props) ->
                            props.toMutableMap()
                        }.toMutableMap()
                    },
                )
            }
        }

        public fun userId(userId: String?): Builder = apply { this.userId = userId }

        public fun deviceId(deviceId: String?): Builder = apply { this.deviceId = deviceId }

        public fun country(country: String?): Builder = apply { this.country = country }

        public fun region(region: String?): Builder = apply { this.region = region }

        public fun dma(dma: String?): Builder = apply { this.dma = dma }

        public fun city(city: String?): Builder = apply { this.city = city }

        public fun language(language: String?): Builder = apply { this.language = language }

        public fun platform(platform: String?): Builder = apply { this.platform = platform }

        public fun version(version: String?): Builder = apply { this.version = version }

        public fun os(os: String?): Builder = apply { this.os = os }

        public fun deviceModel(deviceModel: String?): Builder = apply { this.deviceModel = deviceModel }

        public fun deviceBrand(deviceBrand: String?): Builder = apply { this.deviceBrand = deviceBrand }

        public fun deviceManufacturer(deviceManufacturer: String?): Builder =
            apply {
                this.deviceManufacturer = deviceManufacturer
            }

        public fun carrier(carrier: String?): Builder = apply { this.carrier = carrier }

        public fun library(library: String?): Builder = apply { this.library = library }

        public fun userProperty(
            key: String,
            value: JsonElement,
        ): Builder =
            apply {
                userProperties[key] = value
            }

        public fun userProperties(properties: Map<String, JsonElement>): Builder =
            apply {
                userProperties.putAll(properties)
            }

        public fun group(
            groupType: String,
            groupName: String,
        ): Builder =
            apply {
                groups.getOrPut(groupType) { mutableSetOf() }.add(groupName)
            }

        public fun groups(groups: Map<String, Set<String>>): Builder =
            apply {
                groups.forEach { (groupType, groupNames) ->
                    this.groups.getOrPut(groupType) { mutableSetOf() }.addAll(groupNames)
                }
            }

        public fun groupProperty(
            groupType: String,
            groupName: String,
            key: String,
            value: JsonElement,
        ): Builder =
            apply {
                groupProperties
                    .getOrPut(groupType) { mutableMapOf() }
                    .getOrPut(groupName) { mutableMapOf() }[key] = value
            }

        public fun build(): ExperimentUser =
            ExperimentUser(
                userId = userId,
                deviceId = deviceId,
                country = country,
                region = region,
                dma = dma,
                city = city,
                language = language,
                platform = platform,
                version = version,
                os = os,
                deviceModel = deviceModel,
                deviceBrand = deviceBrand,
                deviceManufacturer = deviceManufacturer,
                carrier = carrier,
                library = library,
                userProperties = userProperties.takeIf { it.isNotEmpty() },
                groups = groups.takeIf { it.isNotEmpty() },
                groupProperties = groupProperties.takeIf { it.isNotEmpty() },
            )
    }

    public companion object {
        /**
         * Creates a new builder for constructing [ExperimentUser] instances.
         */
        public fun builder(): Builder = Builder()
    }
}
