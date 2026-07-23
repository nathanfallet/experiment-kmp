package com.amplitude.experiment
import com.amplitude.experiment.http.ExperimentHttpClient
import com.amplitude.experiment.storage.InMemoryStorage
import com.amplitude.experiment.ExperimentUser
import com.amplitude.experiment.Variant
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ExperimentClientTest {
    private lateinit var storage: InMemoryStorage
    private lateinit var userProvider: TestUserProvider
    private lateinit var exposureProvider: TestExposureTrackingProvider

    @BeforeTest
    fun setup() {
        storage = InMemoryStorage()
        userProvider = TestUserProvider()
        exposureProvider = TestExposureTrackingProvider()
    }

    @Test
    fun testInitialVariants() =
        runTest {
            val initialVariants =
                mapOf(
                    "flag-1" to Variant(value = "on"),
                    "flag-2" to Variant(value = "control"),
                )

            val config =
                ExperimentConfig(
                    source = Source.INITIAL_VARIANTS,
                    initialVariants = initialVariants,
                )

            val client = createTestClient(config)
            client.start()

            assertEquals("on", client.variant("flag-1").value)
            assertEquals("control", client.variant("flag-2").value)
            assertEquals(Variant.EMPTY, client.variant("flag-3"))
        }

    @Test
    fun testFallbackVariant() =
        runTest {
            val config =
                ExperimentConfig(
                    fallbackVariant = Variant(value = "fallback"),
                )

            val client = createTestClient(config)
            client.start()

            assertEquals("fallback", client.variant("unknown-flag").value)
        }

    @Test
    fun testCustomFallback() =
        runTest {
            val config = ExperimentConfig()
            val client = createTestClient(config)
            client.start()

            val customFallback = Variant(value = "custom")
            assertEquals("custom", client.variant("unknown-flag", customFallback).value)
        }

    @Test
    fun testExposureTracking() =
        runTest {
            val config =
                ExperimentConfig(
                    automaticExposureTracking = true,
                    initialVariants =
                        mapOf(
                            "flag-1" to Variant(value = "on", expKey = "exp-1"),
                        ),
                    source = Source.INITIAL_VARIANTS,
                )

            val client = createTestClient(config)
            client.start()

            // First access should track exposure
            client.variant("flag-1")
            assertEquals(1, exposureProvider.exposures.size)
            assertEquals("flag-1", exposureProvider.exposures[0].flagKey)
            assertEquals("on", exposureProvider.exposures[0].variant)
            assertEquals("exp-1", exposureProvider.exposures[0].experimentKey)

            // Second access should not track again (cached)
            client.variant("flag-1")
            assertEquals(1, exposureProvider.exposures.size)
        }

    @Test
    fun testManualExposureTracking() =
        runTest {
            val config =
                ExperimentConfig(
                    automaticExposureTracking = false,
                    initialVariants =
                        mapOf(
                            "flag-1" to Variant(value = "on"),
                        ),
                    source = Source.INITIAL_VARIANTS,
                )

            val client = createTestClient(config)
            client.start()

            // Access variant - should not track
            client.variant("flag-1")
            assertEquals(0, exposureProvider.exposures.size)

            // Manual exposure tracking
            client.exposure("flag-1")
            assertEquals(1, exposureProvider.exposures.size)

            // Should not track again
            client.exposure("flag-1")
            assertEquals(1, exposureProvider.exposures.size)
        }

    @Test
    fun testGetAllVariants() =
        runTest {
            val initialVariants =
                mapOf(
                    "flag-1" to Variant(value = "on"),
                    "flag-2" to Variant(value = "off"),
                )

            val config =
                ExperimentConfig(
                    source = Source.INITIAL_VARIANTS,
                    initialVariants = initialVariants,
                )

            val client = createTestClient(config)
            client.start()

            val all = client.all()
            assertEquals(2, all.size)
            assertEquals("on", all["flag-1"]?.value)
            assertEquals("off", all["flag-2"]?.value)
        }

    @Test
    fun testClear() =
        runTest {
            val config =
                ExperimentConfig(
                    automaticExposureTracking = true,
                    initialVariants =
                        mapOf(
                            "flag-1" to Variant(value = "on"),
                        ),
                    source = Source.INITIAL_VARIANTS,
                )

            val client = createTestClient(config)
            client.start()

            // Access to track exposure
            client.variant("flag-1")
            assertEquals(1, exposureProvider.exposures.size)

            // Clear - variants map is cleared but initialVariants still accessible
            client.clear()
            // Initial variants are still accessible as fallback
            assertEquals("on", client.variant("flag-1").value)

            // Exposure should be tracked again after clear (exposure cache was cleared)
            client.variant("flag-1")
            assertEquals(2, exposureProvider.exposures.size)
        }

    @Test
    fun testUserManagement() =
        runTest {
            val user = ExperimentUser.builder().userId("test-user").build()

            val config = ExperimentConfig()
            val client = createTestClient(config)

            assertNull(client.getUser())

            client.setUser(user)
            assertNotNull(client.getUser())
            assertEquals("test-user", client.getUser()?.userId)
        }

    @Test
    fun testUserProvider() =
        runTest {
            val providedUser = ExperimentUser.builder().userId("provided-user").build()
            userProvider.user = providedUser

            val config =
                ExperimentConfig(
                    userProvider = userProvider,
                )

            val client = createTestClient(config)
            client.start()

            assertEquals("provided-user", client.getUser()?.userId)
        }

    @Test
    fun testStoragePersistence() =
        runTest {
            val config =
                ExperimentConfig(
                    source = Source.LOCAL_STORAGE,
                    initialVariants =
                        mapOf(
                            "flag-1" to Variant(value = "on"),
                        ),
                )

            // First client - start with initial variants
            val client1 = createTestClient(config)
            client1.start()
            assertEquals("on", client1.variant("flag-1").value)

            // Storage should have the variant
            val stored = storage.get("amplitude.experiment.variants")
            assertNotNull(stored)

            // Second client with same storage - should load from storage
            val client2 = createTestClient(config.copy(initialVariants = emptyMap()))
            client2.start()
            assertEquals("on", client2.variant("flag-1").value)
        }

    private fun createTestClient(config: ExperimentConfig): ExperimentClient {
        // Create a mock HTTP client that doesn't actually make requests
        val httpClient =
            ExperimentHttpClient(
                apiKey = "test-key",
                config = config,
            )

        return DefaultExperimentClient(
            apiKey = "test-key",
            config = config,
            storage = storage,
            httpClient = httpClient,
            userProvider = config.userProvider ?: userProvider,
            exposureTrackingProvider = config.exposureTrackingProvider ?: exposureProvider,
        )
    }

    private class TestUserProvider : ExperimentUserProvider {
        var user: ExperimentUser = ExperimentUser()

        override suspend fun getUser(): ExperimentUser = user
    }

    private class TestExposureTrackingProvider : ExposureTrackingProvider {
        val exposures = mutableListOf<Exposure>()

        override fun track(exposure: Exposure) {
            exposures.add(exposure)
        }
    }
}
