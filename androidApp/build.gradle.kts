plugins {
    alias(libs.plugins.androidApplication)
}

android {
    namespace = "org.berlinvegan.app.android"
    compileSdk {
        version = release(libs.versions.android.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
        }
    }

    defaultConfig {
        // Same ID as the current Play Store app, so the new app replaces it as an update.
        applicationId = "org.berlin_vegan.bvapp"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 38
        versionName = "4.0.0-beta"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildTypes {
        debug {
            // Lets a debug build live next to the installed Play Store app.
            applicationIdSuffix = ".debug"
        }
    }
}

dependencies {
    implementation(project(":composeApp"))
}
