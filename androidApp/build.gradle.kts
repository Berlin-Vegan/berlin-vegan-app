import com.github.triplet.gradle.androidpublisher.ResolutionStrategy

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.playPublisher)
}

// The ID of the app for testers in Google Play. Only play.sh sets it.
val playTestId = providers.environmentVariable("PLAY_APPLICATION_ID").orNull

// The key for the releases on GitHub. Only release.yml sets it.
val betaKeyFile = providers.environmentVariable("BETA_KEY_FILE").orNull

android {
    namespace = "org.berlinvegan.app.android"
    compileSdk {
        version = release(libs.versions.android.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
        }
    }

    defaultConfig {
        // Same ID as the current Play Store app, so the new app replaces it as an update.
        applicationId = playTestId ?: "org.berlin_vegan.bvapp"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 38
        versionName = "4.0.0-beta.1"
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
        val release = getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
        // The release build for testers, until the signing key of the Play Store app is here.
        val beta = create("beta") {
            initWith(release)
            // Its key does not fit the Play Store app, so the two live next to each other.
            applicationIdSuffix = ".beta"
            signingConfig = if (betaKeyFile == null) {
                signingConfigs.getByName("debug")
            } else {
                signingConfigs.create("beta") {
                    storeFile = file(betaKeyFile)
                    storePassword = providers.environmentVariable("BETA_KEY_PASSWORD").get()
                    keyAlias = "release"
                    keyPassword = storePassword
                }
            }
        }
        // The same app for testers in Google Play. Its ID and its key come from play.sh, which only works on the computer
        // of the person who uploads. Without them, this build type does not exist.
        if (playTestId != null) {
            create("play") {
                initWith(beta)
                applicationIdSuffix = null
                signingConfig = signingConfigs.create("play") {
                    storeFile = file(providers.environmentVariable("PLAY_KEY_FILE").get())
                    storePassword = providers.environmentVariable("PLAY_KEY_PASSWORD").get()
                    keyAlias = providers.environmentVariable("PLAY_KEY_ALIAS").get()
                    keyPassword = storePassword
                }
            }
        }
    }
}

// Google Play needs a higher number for each upload, so it says which one is free. Without a login, the one above counts.
if (providers.environmentVariable("ANDROID_PUBLISHER_CREDENTIALS").isPresent) {
    play { resolutionStrategy = ResolutionStrategy.AUTO }
}

dependencies {
    implementation(project(":composeApp"))
}
