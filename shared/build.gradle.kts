import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Data and logic without any UI, for Android.

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.androidKotlinMultiplatformLibrary)
    alias(libs.plugins.androidLint)
}

kotlin {
    compilerOptions {
        allWarningsAsErrors = true
    }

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
        getByName("androidHostTest").dependencies {
            // RealDataTest loads the data in the same way as the app.
            implementation(libs.ktor.client.okhttp)
        }
        androidMain.dependencies {
            // Calculates recurring events. It is a Java library.
            implementation(libs.lib.recur)
        }
    }
}

// The tests read these files. Otherwise Gradle would not run them again after a change.
tasks.withType<AbstractTestTask>().configureEach {
    inputs.dir("../testdata").withPathSensitivity(PathSensitivity.RELATIVE)
}
