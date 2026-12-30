// Tune GX6 — native Kotlin audiofx, no third-party libraries (no AndroidX); Kotlin stdlib Apache-2.0, see THIRD-PARTY-LICENSES.md.
// Copyright (c) 2026 GeniusX6 (Adhip Pandey) — free, unlimited.
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.geniusx6.gx6sound"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.geniusx6.gx6sound"
        minSdk = 26          // Android 8.0+
        targetSdk = 34
        versionCode = 6
        versionName = "1.3.1"
    }

    // Two distribution flavours, same app:
    //  - github: in-app updater (checks GitHub Releases, downloads APK)
    //  - fdroid: updater compiled out (src/fdroid stubs, no network code),
    //    INTERNET + REQUEST_INSTALL_PACKAGES removed in the fdroid
    //    manifest overlay; updates come from F-Droid itself.
    flavorDimensions += "distribution"
    productFlavors {
        create("github") {
            dimension = "distribution"
            buildConfigField("boolean", "SELF_UPDATE_ENABLED", "true")
        }
        create("fdroid") {
            dimension = "distribution"
            buildConfigField("boolean", "SELF_UPDATE_ENABLED", "false")
        }
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    // Deliberately empty: native Views only, so the APK stays
    // small and there is nothing between the effect and the speaker.
}
