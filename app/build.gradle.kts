import dev.zacsweers.metro.gradle.ExperimentalMetroGradleApi
import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kotlinx.kover)
    alias(libs.plugins.metro)
    alias(libs.plugins.kotlinter)
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
}

// Preserve existing keystore.properties / CI env var / debug fallback signing setup
val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties()
if (keystorePropertiesFile.exists()) {
    keystoreProperties.load(FileInputStream(keystorePropertiesFile))
}

android {
    namespace = "com.hossainkhan.vision"
    compileSdk {
        version = release(libs.versions.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.compileSdkMinor.get().toInt()
        }
    }

    defaultConfig {
        applicationId = "com.hossainkhan.vision"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()

        // Existing Play Store release was versionCode 19 / 2.1.0
        versionCode = 20
        versionName = "2.2.0"

        // Authority for MuzeiArtProvider and MuzeiArtDocumentsProvider (must not change!)
        val hkVisionAuthorityValue = "com.hossainkhan.vision"
        manifestPlaceholders["hkVisionAuthority"] = hkVisionAuthorityValue
        buildConfigField("String", "HK_VISION_MUZEI_PROVIDER_AUTHORITY", "\"$hkVisionAuthorityValue\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        getByName("debug") {
            storeFile = file("../keystore/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        create("release") {
            val envKeystoreFile = System.getenv("KEYSTORE_FILE")?.let { rootProject.file(it) }
            val propStoreFile =
                keystoreProperties.getProperty("storeFile")?.let { path ->
                    rootProject.file(path).takeIf { it.exists() } ?: file(path)
                }
            storeFile = envKeystoreFile ?: propStoreFile ?: file("../keystore/debug.keystore")
            storePassword = System.getenv("KEYSTORE_PASSWORD")
                ?: keystoreProperties.getProperty("storePassword")
                ?: "android"
            keyAlias = System.getenv("KEY_ALIAS")
                ?: keystoreProperties.getProperty("keyAlias")
                ?: "androiddebugkey"
            keyPassword = System.getenv("KEY_PASSWORD")
                ?: keystoreProperties.getProperty("keyPassword")
                ?: storePassword
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    lint {
        // metrox-android uses MetroAppComponentFactory to constructor-inject Activities.
        disable += "Instantiatable"
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
        allWarningsAsErrors.set(true)
    }
}

kover {
    reports {
        filters {
            excludes {
                androidGeneratedClasses()
                classes(
                    "*$$$*",
                    "*_Factory*",
                    "*Factory$*",
                    "*JsonAdapter*",
                    "*Serializer*",
                    "*Circuit*",
                    "*.ui.theme.*",
                    "*ScreenKt*",
                    "*ViewKt*",
                    "*ContentKt*",
                    "*ComponentsKt*",
                    "*BottomSheetKt*",
                    "*OverlayKt*",
                    "*PreviewKt*",
                    "*ComposableSingletons*",
                    "*.di.*",
                    "*Activity*",
                    "*Application*",
                )
                annotatedBy(
                    "androidx.compose.runtime.Composable",
                    "androidx.compose.runtime.ComposableTarget",
                    "androidx.compose.ui.tooling.preview.Preview",
                    "*Composable",
                    "*Preview",
                    "javax.annotation.processing.Generated",
                )
            }
        }
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.browser)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material3.adaptive)
    implementation(libs.androidx.material3.adaptive.layout)
    implementation(libs.androidx.material3.adaptive.navigation)
    implementation(libs.androidx.material3.adaptive.navigation.suite)
    implementation(libs.androidx.palette.ktx)
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.text.google.fonts)
    implementation(libs.androidx.ui.tooling.preview)

    // Circuit
    implementation(libs.circuit.foundation)
    implementation(libs.circuit.overlay)
    implementation(libs.circuit.serialization)
    implementation(libs.circuit.sharedelements)
    implementation(libs.circuitx.gestureNav)
    implementation(libs.circuitx.overlays)

    // Coil 3
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)

    // Firebase
    implementation(libs.firebase.crashlytics)

    // Haze (frosted glass blur)
    implementation(libs.haze)
    implementation(libs.haze.blur)
    implementation(libs.haze.blur.materials)

    // Metro DI
    implementation(libs.metrox.android)

    // Muzei Plugin API (must stay intact for existing Muzei users)
    implementation(libs.muzei.api)

    // Telephoto (sub-sampled zoomable photography viewer & peek overlay)
    implementation(libs.telephoto.zoomable.image.coil3)
    implementation(libs.telephoto.zoomable.peek.overlay)

    // Persistence & Background Work
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work)

    // Networking & Serialization
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging.interceptor)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.kotlinx.serialization)
    implementation(libs.kotlinx.serialization.json)

    // Testing
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.ui.test.junit4)
    androidTestImplementation(libs.truth)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    debugImplementation(libs.androidx.ui.test.manifest)
    debugImplementation(libs.androidx.ui.tooling)
    testImplementation(libs.junit)
    testImplementation(libs.truth)
    testImplementation(libs.circuit.test)
    testImplementation(libs.kotlinx.coroutines.test)
}

@OptIn(ExperimentalMetroGradleApi::class)
metro {
    generateContributionProviders.set(true)
    enableCircuitCodegen.set(true)
}
