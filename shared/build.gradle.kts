import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Data and logic without any UI, so that an iOS app with SwiftUI can use them too.

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.androidKotlinMultiplatformLibrary)
}

kotlin {
    android {
        namespace = "org.berlinvegan.app.shared"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()

        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }

        // Runs commonTest as JVM unit tests.
        withHostTest {}
    }

    js {
        useEsModules()
        browser()
    }

    // Linux can compile for iOS, but only a Mac can build the framework and run the tests.
    iosArm64()
    iosSimulatorArm64()
    // The simulator on Macs with an Intel processor.
    iosX64()

    sourceSets {
        commonMain.dependencies {
            // Their types are part of the functions and classes that the apps use.
            api(libs.kotlinx.datetime)
            api(libs.ktor.client.core)
            implementation(libs.kotlinx.serialization.json)
            // Reads the HTML of the articles.
            implementation(libs.ksoup)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
        }
        androidMain.dependencies {
            // Calculates recurring events. It is a Java library, so the browser and iOS use other ones.
            implementation(libs.lib.recur)
        }
        iosMain.dependencies {
            // Calculates recurring events.
            implementation(libs.rrule.kmp)
        }
        jsMain.dependencies {
            // Calculates recurring events and writes calendar files. Thunderbird uses it too.
            npm("ical.js", libs.versions.ical.js.get())
            // The time zones for kotlinx-datetime.
            npm("@js-joda/timezone", libs.versions.js.joda.timezone.get())
        }
    }
}

// UpdateCalendarsTest reads this script. Otherwise Gradle would not run the test again after a change.
tasks.withType<Test>().configureEach {
    inputs.file("../web/update-calendars.sh").withPathSensitivity(PathSensitivity.RELATIVE)
}
