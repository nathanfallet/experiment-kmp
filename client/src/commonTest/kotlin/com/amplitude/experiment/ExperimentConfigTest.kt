package com.amplitude.experiment
import com.amplitude.experiment.ServerZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ExperimentConfigTest {
    @Test
    fun testDefaultConfig() {
        val config = ExperimentConfig()
        assertFalse(config.debug)
        assertEquals(Source.LOCAL_STORAGE, config.source)
        assertEquals(ServerZone.US, config.serverZone)
        assertEquals("https://api.lab.amplitude.com/", config.serverUrl)
        assertEquals(10_000, config.fetchTimeoutMillis)
        assertTrue(config.retryFetchOnFailure)
        assertTrue(config.automaticExposureTracking)
        assertTrue(config.fetchOnStart)
        assertFalse(config.pollOnStart)
    }

    @Test
    fun testBuilderWithCustomValues() {
        val config =
            ExperimentConfig.builder()
                .debug(true)
                .serverZone(ServerZone.EU)
                .fetchTimeoutMillis(5000)
                .retryFetchOnFailure(false)
                .automaticExposureTracking(false)
                .fetchOnStart(false)
                .build()

        assertTrue(config.debug)
        assertEquals(ServerZone.EU, config.serverZone)
        assertEquals("https://api.lab.eu.amplitude.com/", config.serverUrl)
        assertEquals(5000, config.fetchTimeoutMillis)
        assertFalse(config.retryFetchOnFailure)
        assertFalse(config.automaticExposureTracking)
        assertFalse(config.fetchOnStart)
    }

    @Test
    fun testCustomServerUrl() {
        val config =
            ExperimentConfig.builder()
                .serverZone(ServerZone.US)
                .serverUrl("https://custom.amplitude.com")
                .build()

        assertEquals("https://custom.amplitude.com", config.serverUrl)
    }

    @Test
    fun testToBuilder() {
        val original =
            ExperimentConfig.builder()
                .debug(true)
                .fetchTimeoutMillis(5000)
                .build()

        val modified =
            original.toBuilder()
                .fetchTimeoutMillis(3000)
                .build()

        // Original should be unchanged
        assertEquals(5000, original.fetchTimeoutMillis)

        // Modified should have changes
        assertTrue(modified.debug)
        assertEquals(3000, modified.fetchTimeoutMillis)
    }
}
