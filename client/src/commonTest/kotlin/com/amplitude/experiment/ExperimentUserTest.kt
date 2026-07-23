package com.amplitude.experiment
import com.amplitude.experiment.ExperimentUser
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ExperimentUserTest {
    @Test
    fun testEmptyUser() {
        val user = ExperimentUser()
        assertNull(user.userId)
        assertNull(user.deviceId)
        assertNull(user.userProperties)
    }

    @Test
    fun testBuilderBasicProperties() {
        val user =
            ExperimentUser.builder()
                .userId("test-user")
                .deviceId("test-device")
                .country("US")
                .city("San Francisco")
                .region("CA")
                .language("en")
                .platform("Android")
                .version("1.0.0")
                .build()

        assertEquals("test-user", user.userId)
        assertEquals("test-device", user.deviceId)
        assertEquals("US", user.country)
        assertEquals("San Francisco", user.city)
        assertEquals("CA", user.region)
        assertEquals("en", user.language)
        assertEquals("Android", user.platform)
        assertEquals("1.0.0", user.version)
    }

    @Test
    fun testBuilderUserProperties() {
        val user =
            ExperimentUser.builder()
                .userId("test-user")
                .userProperty("premium", JsonPrimitive(true))
                .userProperty("age", JsonPrimitive(25))
                .build()

        assertEquals(2, user.userProperties?.size)
        assertEquals(JsonPrimitive(true), user.userProperties?.get("premium"))
        assertEquals(JsonPrimitive(25), user.userProperties?.get("age"))
    }

    @Test
    fun testBuilderGroups() {
        val user =
            ExperimentUser.builder()
                .userId("test-user")
                .group("org", "amplitude")
                .group("org", "internal")
                .group("team", "engineering")
                .build()

        assertEquals(2, user.groups?.size)
        assertEquals(setOf("amplitude", "internal"), user.groups?.get("org"))
        assertEquals(setOf("engineering"), user.groups?.get("team"))
    }

    @Test
    fun testBuilderGroupProperties() {
        val user =
            ExperimentUser.builder()
                .userId("test-user")
                .groupProperty("org", "amplitude", "plan", JsonPrimitive("enterprise"))
                .groupProperty("org", "amplitude", "seats", JsonPrimitive(100))
                .build()

        val orgProps = user.groupProperties?.get("org")?.get("amplitude")
        assertEquals(2, orgProps?.size)
        assertEquals(JsonPrimitive("enterprise"), orgProps?.get("plan"))
        assertEquals(JsonPrimitive(100), orgProps?.get("seats"))
    }

    @Test
    fun testToBuilder() {
        val original =
            ExperimentUser.builder()
                .userId("test-user")
                .deviceId("test-device")
                .country("US")
                .userProperty("premium", JsonPrimitive(true))
                .build()

        val modified =
            original.toBuilder()
                .country("CA")
                .userProperty("vip", JsonPrimitive(true))
                .build()

        // Original should be unchanged
        assertEquals("test-user", original.userId)
        assertEquals("US", original.country)
        assertEquals(1, original.userProperties?.size)

        // Modified should have changes
        assertEquals("test-user", modified.userId)
        assertEquals("CA", modified.country)
        assertEquals(2, modified.userProperties?.size)
    }
}
