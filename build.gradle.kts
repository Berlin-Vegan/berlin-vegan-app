import org.jetbrains.kotlin.gradle.targets.js.yarn.YarnPlugin
import org.jetbrains.kotlin.gradle.targets.js.yarn.YarnRootExtension

plugins {
    // Declared here so the versions live in one place; applied in the subprojects.
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.kotlinSerialization) apply false
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.playPublisher) apply false
    alias(libs.plugins.androidKotlinMultiplatformLibrary) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.aboutLibraries) apply false
}

// Ktor and the test tools of the Kotlin plugin ask for npm packages with known vulnerabilities. Remove an entry when
// they ask for a safe version themselves. Then run "./gradlew kotlinUpgradeYarnLock".
plugins.withType<YarnPlugin> {
    the<YarnRootExtension>().apply {
        resolution("ws", libs.versions.npm.ws.get())
        resolution("diff", libs.versions.npm.diff.get())
        resolution("serialize-javascript", libs.versions.npm.serialize.javascript.get())
        // Karma needs the old versions 3 and 7, which are not affected.
        resolution("**/mocha/glob", libs.versions.npm.glob.get())
        resolution("**/mocha/minimatch", libs.versions.npm.minimatch.get())
        resolution("**/karma-webpack/minimatch", libs.versions.npm.minimatch.get())
    }
}
