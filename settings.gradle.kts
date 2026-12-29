rootProject.name = "berlin-vegan-app"

pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        // Only for rrule-kmp, which is not on Maven Central.
        maven("https://jitpack.io") {
            content {
                includeGroup("com.github.yannallain.rrule-kmp")
            }
        }
    }
}

include(":shared")
include(":composeApp")
include(":androidApp")
