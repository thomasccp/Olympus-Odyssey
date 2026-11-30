import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val localProperties = Properties().apply {
    val localPropertiesFile = rootProject.file("local.properties")
    if (localPropertiesFile.exists()) {
        localPropertiesFile.inputStream().use { load(it) }
    }
}

fun signingProp(name: String): String? =
    localProperties.getProperty(name) ?: System.getenv(name)

val hasReleaseSigning = listOf(
    "OLYMPUS_ODYSSEY_KEYSTORE_FILE",
    "OLYMPUS_ODYSSEY_KEYSTORE_PASSWORD",
    "OLYMPUS_ODYSSEY_KEY_ALIAS",
    "OLYMPUS_ODYSSEY_KEY_PASSWORD"
).all { !signingProp(it).isNullOrBlank() }

android {
    namespace = "com.example.greek_card_deck"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(signingProp("OLYMPUS_ODYSSEY_KEYSTORE_FILE")!!)
                storePassword = signingProp("OLYMPUS_ODYSSEY_KEYSTORE_PASSWORD")
                keyAlias = signingProp("OLYMPUS_ODYSSEY_KEY_ALIAS")
                keyPassword = signingProp("OLYMPUS_ODYSSEY_KEY_PASSWORD")
            }
        }
    }

    defaultConfig {
        applicationId = "com.liquid922.olympusodyssey"
        minSdk = 24
        targetSdk = 36
        versionCode = 9
        versionName = "1.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = true
            }
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
}

dependencies {

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.google.play.review)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}
