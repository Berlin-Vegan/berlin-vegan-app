plugins {
    // Declared here so the versions live in one place; applied in the subprojects.
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.kotlinSerialization) apply false
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidLint) apply false
    alias(libs.plugins.playPublisher) apply false
    alias(libs.plugins.androidKotlinMultiplatformLibrary) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.aboutLibraries) apply false
}

val ktlint = configurations.create("ktlint")

dependencies {
    ktlint(libs.ktlint.cli) {
        attributes {
            attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(Bundling.EXTERNAL))
        }
    }
}

// The rules are in .editorconfig.
fun registerKtlint(name: String, about: String, vararg options: String) = tasks.register<JavaExec>(name) {
    description = about
    classpath = ktlint
    mainClass = "com.pinterest.ktlint.Main"
    args("--relative", *options, "*.kts", "*/*.kts", "*/src/**/*.kt")
    // ktlint changes its own libraries at run time.
    jvmArgs("--add-opens=java.base/java.lang=ALL-UNNAMED")
}

registerKtlint("ktlintCheck", "Checks the format of the Kotlin code")
registerKtlint("ktlintFormat", "Formats the Kotlin code", "--format")
