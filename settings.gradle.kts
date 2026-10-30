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
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "X431Pro3S"

// Modules
include(":app")
include(":core:common")
include(":core:designsystem")
include(":core:database")
include(":core:network")
include(":domain")
include(":data")
include(":hardware")
include(":diagnostic")
include(":security")
include(":feature:dashboard")
include(":feature:vehicle")
include(":feature:diagnosis")
include(":feature:ecu")
include(":feature:dtc")
include(":feature:livedata")
include(":feature:freeze_frame")
include(":feature:actuation")
include(":feature:special_functions")
include(":feature:vin_scanner")
include(":feature:bluetooth")
include(":feature:reports")
include(":feature:history")
include(":feature:settings")
