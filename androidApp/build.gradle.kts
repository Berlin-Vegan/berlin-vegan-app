plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.playPublisher)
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
        // Google Play needs a higher number for each upload, so play.sh sets its own.
        versionCode = providers.gradleProperty("versionCode").map { it.toInt() }.getOrElse(38)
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
        // The release build for testers, until the real signing key is here.
        val beta = create("beta") {
            initWith(release)
            // The debug key does not fit the Play Store app, so the two live next to each other.
            applicationIdSuffix = ".beta"
            signingConfig = signingConfigs.getByName("debug")
        }
        // The same app for testers in Google Play. Its ID and its key come from play.sh, which only works on the computer
        // of the person who uploads. Without them, this build type does not exist.
        providers.environmentVariable("PLAY_APPLICATION_ID").orNull?.let { id ->
            create("play") {
                initWith(beta)
                signingConfig = signingConfigs.create("play") {
                    storeFile = file(providers.environmentVariable("PLAY_KEY_FILE").get())
                    storePassword = providers.environmentVariable("PLAY_KEY_PASSWORD").get()
                    keyAlias = providers.environmentVariable("PLAY_KEY_ALIAS").get()
                    keyPassword = storePassword
                }
            }
            androidComponents.onVariants(androidComponents.selector().withBuildType("play")) { it.applicationId.set(id) }
        }
    }
}

dependencies {
    implementation(project(":composeApp"))
}
