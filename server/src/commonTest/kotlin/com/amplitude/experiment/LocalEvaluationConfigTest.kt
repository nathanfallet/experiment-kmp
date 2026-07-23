package com.amplitude.experiment

import com.amplitude.experiment.ServerZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LocalEvaluationConfigTest {
    @Test
    fun testDefaultConfig() {
        val config = LocalEvaluationConfig()
        assertFalse(config.debug)
        assertEquals(ServerZone.US, config.serverZone)
        assertEquals("https://api.lab.amplitude.com", config.serverUrl)
        assertEquals(10000, config.flagConfigPollerTimeoutMillis)
        assertEquals(30000, config.flagConfigPollerIntervalMillis)
        assertEquals(10000, config.cohortSyncTimeoutMillis)
        assertEquals(5, config.cohortSyncMaxConcurrency)
    }

    @Test
    fun testBuilderWithCustomValues() {
        val config =
            LocalEvaluationConfig.builder()
                .debug(true)
                .serverZone(ServerZone.EU)
                .flagConfigPollerTimeoutMillis(5000)
                .flagConfigPollerIntervalMillis(60000)
                .cohortSyncTimeoutMillis(20000)
                .cohortSyncMaxConcurrency(10)
                .build()

        assertTrue(config.debug)
        assertEquals(ServerZone.EU, config.serverZone)
        assertEquals("https://api.lab.eu.amplitude.com", config.serverUrl)
        assertEquals(5000, config.flagConfigPollerTimeoutMillis)
        assertEquals(60000, config.flagConfigPollerIntervalMillis)
        assertEquals(20000, config.cohortSyncTimeoutMillis)
        assertEquals(10, config.cohortSyncMaxConcurrency)
    }

    @Test
    fun testCustomServerUrl() {
        val config =
            LocalEvaluationConfig.builder()
                .serverZone(ServerZone.US)
                .serverUrl("https://custom.amplitude.com")
                .build()

        assertEquals("https://custom.amplitude.com", config.serverUrl)
    }

    @Test
    fun testToBuilder() {
        val original =
            LocalEvaluationConfig.builder()
                .debug(true)
                .flagConfigPollerTimeoutMillis(5000)
                .build()

        val modified =
            original.toBuilder()
                .flagConfigPollerTimeoutMillis(3000)
                .build()

        // Original should be unchanged
        assertEquals(5000, original.flagConfigPollerTimeoutMillis)

        // Modified should have changes
        assertTrue(modified.debug)
        assertEquals(3000, modified.flagConfigPollerTimeoutMillis)
    }

    @Test
    fun testDisablePolling() {
        val config =
            LocalEvaluationConfig.builder()
                .flagConfigPollerIntervalMillis(0)
                .build()

        assertEquals(0, config.flagConfigPollerIntervalMillis)
    }
}
