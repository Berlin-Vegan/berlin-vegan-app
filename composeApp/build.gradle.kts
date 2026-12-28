import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.androidKotlinMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.aboutLibraries)
}

kotlin {
    android {
        namespace = "org.berlinvegan.app"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()

        // Packages the files from composeResources into the Android library.
        androidResources {
            enable = true
        }

        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }

        // Runs commonTest as JVM unit tests.
        withHostTest {}

        // UI tests on a device or emulator. They are a separate app and leave the installed app alone.
        withDeviceTest {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }

    // The web preview. MapLibre Compose needs ES modules, and it does not support Wasm yet.
    js {
        useEsModules()
        browser {
            commonWebpackConfig {
                outputFileName = "berlin-vegan.js"
            }
        }
        binaries.executable()
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.material3)
            implementation(libs.compose.resources)
            implementation(libs.androidx.lifecycle.viewmodel.compose)
            implementation(libs.androidx.lifecycle.runtime.compose)
            implementation(libs.androidx.navigation.compose)
            implementation(libs.androidx.navigationevent.compose)
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.ktor.client.core)
            // Reads the HTML of the articles.
            implementation(libs.ksoup)
            implementation(libs.coil.compose)
            implementation(libs.zoomable)
            implementation(libs.aboutlibraries.compose)
            implementation(libs.maplibre.compose)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
        }
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation(libs.ktor.client.okhttp)
            // Loads the photos. With Ktor, Coil would sometimes keep a photo in its cache that was only loaded in part,
            // because the user left the page. It would then stay gray.
            implementation(libs.coil.network.okhttp)
            // Calculates recurring events. It is a Java library, so the browser uses ical.js and iOS will need another one.
            implementation(libs.lib.recur)
            // The map engine. OpenGL also runs on older phones without usable Vulkan drivers.
            runtimeOnly(libs.maplibre.compose.runtime.opengl.android)
        }
        jsMain.dependencies {
            implementation(libs.ktor.client.js)
            // Loads the photos. The browser has its own cache, so Ktor is fine here.
            implementation(libs.coil.network.ktor)
            // Calculates recurring events and writes calendar files. Thunderbird uses it too.
            npm("ical.js", libs.versions.ical.js.get())
            // The time zones for kotlinx-datetime.
            npm("@js-joda/timezone", libs.versions.js.joda.timezone.get())
        }
        getByName("androidDeviceTest").dependencies {
            implementation(libs.androidx.test.runner)
            implementation(libs.androidx.test.uiautomator)
            implementation(libs.ktor.client.mock)
        }
    }
}

// UpdateCalendarsTest reads this script. Otherwise Gradle would not run the test again after a change.
tasks.withType<Test>().configureEach {
    inputs.file("../web/update-calendars.sh").withPathSensitivity(PathSensitivity.RELATIVE)
}

compose.resources {
    packageOfResClass = "org.berlinvegan.app.resources"
}

// "make licenses" writes the list of the libraries in the app with their licenses.
aboutLibraries {
    // The map style is no library, but its license must be part of the app too.
    collect { configPath = file("licenses") }
    export {
        // The list belongs to the Android app. The web preview has other libraries.
        variant = "android"
        outputFile = file("src/commonMain/composeResources/files/libraries.json")
        prettyPrint = true
        // Fewer changes after an update. The address of some websites still contains the version.
        excludeFields.addAll("Library.artifactVersion", "funding")
    }
}
