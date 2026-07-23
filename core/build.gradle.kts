import com.vanniktech.maven.publish.KotlinMultiplatform

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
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

    // JVM target (primary target for now)
    jvm {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.fromTarget(libs.versions.jvmTarget.get()))
        }
    }

    // Native targets (for server-side)
    linuxX64()

    // iOS targets (evaluation-core now publishes iOS artifacts via the fork)
    iosX64()
    iosArm64()
    iosSimulatorArm64()

    // Source sets
    sourceSets {
        val commonMain by getting {
            dependencies {
                api(libs.evaluation.core)
                implementation(libs.kotlinx.coroutines.core)
                implementation(libs.kotlinx.serialization.json)
            }
        }

        val commonTest by getting {
            dependencies {
                implementation(libs.kotlin.test)
            }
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
}

android {
    namespace = "com.amplitude.experiment.core"
    compileSdk = libs.versions.androidCompileSdk.get().toInt()

    defaultConfig {
        minSdk = libs.versions.androidMinSdk.get().toInt()
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
}

// Maven Publishing
mavenPublishing {
    coordinates(artifactId = "experiment-kmp-core")

    pom {
        name.set("Amplitude Experiment KMP Core")
        description.set("Shared evaluation engine for Amplitude Experiment KMP")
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
