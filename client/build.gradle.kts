import com.vanniktech.maven.publish.KotlinMultiplatform

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.cocoapods)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.mavenPublish)
}

kotlin {
    // Explicit API mode
    explicitApi()

    // Android target
    androidTarget {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.fromTarget(libs.versions.jvmTarget.get()))
        }
        publishLibraryVariants("release")
    }

    // JVM target
    jvm {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.fromTarget(libs.versions.jvmTarget.get()))
        }
    }

    // iOS targets (evaluation-core now publishes iOS artifacts via the fork)
    iosX64()
    iosArm64()
    iosSimulatorArm64()

    // The Amplitude Analytics connector (used by initializeWithAmplitudeAnalytics on iOS)
    // is an @objc CocoaPod; expose it to Kotlin/Native via cinterop.
    cocoapods {
        summary = "Amplitude Experiment KMP Client"
        homepage = "https://github.com/nathanfallet/experiment-kmp"
        ios.deploymentTarget = libs.versions.iosDeploymentTarget.get()

        framework {
            baseName = "ExperimentKMPClient"
            isStatic = true
        }

        pod("AnalyticsConnector") {
            version = "~> 1.3.0"
        }
    }

    // Source sets
    sourceSets {
        val commonMain by getting {
            dependencies {
                api(project(":core"))
                implementation(libs.kotlinx.coroutines.core)
                implementation(libs.kotlinx.serialization.json)
                implementation(libs.ktor.client.core)
                implementation(libs.ktor.client.content.negotiation)
                implementation(libs.ktor.serialization.kotlinx.json)
            }
        }

        val commonTest by getting {
            dependencies {
                implementation(libs.kotlin.test)
                implementation(libs.kotlinx.coroutines.test)
            }
        }

        val androidMain by getting {
            dependencies {
                implementation(libs.kotlinx.coroutines.android)
                implementation(libs.ktor.client.cio)
                // Shared analytics connector singleton used by the Amplitude Analytics SDK,
                // for initializeWithAmplitudeAnalytics identity sync + exposure forwarding.
                implementation(libs.amplitude.analytics.connector)
            }
        }

        val jvmMain by getting {
            dependencies {
                implementation(libs.ktor.client.cio)
            }
        }

        val androidUnitTest by getting {
            dependencies {
                implementation(libs.mockk)
                implementation(libs.junit.jupiter)
                implementation(libs.junit.jupiter.api)
                implementation(libs.robolectric)
                implementation(libs.test.core)
                implementation(libs.test.ext.junit)
            }
        }

        // iosMain / iosTest are provided by the default Kotlin hierarchy template
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
    }

    // Compiler options
    targets.all {
        compilations.all {
            compilerOptions.configure {
                freeCompilerArgs.add("-Xexpect-actual-classes")
            }
        }
    }

    // iOS source sets require ExperimentalForeignApi
    sourceSets.all {
        languageSettings.apply {
            if (name.lowercase().startsWith("ios")) {
                optIn("kotlinx.cinterop.ExperimentalForeignApi")
            }
        }
    }
}

android {
    namespace = "com.amplitude.experiment.client"
    compileSdk = libs.versions.androidCompileSdk.get().toInt()

    defaultConfig {
        minSdk = libs.versions.androidMinSdk.get().toInt()
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }

    testOptions {
        targetSdk = libs.versions.androidTargetSdk.get().toInt()
        unitTests.isIncludeAndroidResources = true
        unitTests.isReturnDefaultValues = true
    }

    lint {
        targetSdk = libs.versions.androidTargetSdk.get().toInt()
    }
}

// Maven Publishing
mavenPublishing {
    coordinates(artifactId = "experiment-kmp-client")

    pom {
        name.set("Amplitude Experiment KMP Client")
        description.set("Amplitude Experiment Client SDK for Kotlin Multiplatform")
        url.set(project.findProperty("POM_URL")?.toString() ?: "")
    }

    configure(
        KotlinMultiplatform(
            sourcesJar = true,
        ),
    )
}

// JUnit 5 support for tests
tasks.withType<Test> {
    useJUnitPlatform()
    testLogging {
        events("passed", "skipped", "failed")
        showStandardStreams = true
    }
}
