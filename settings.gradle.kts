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
        // Domestic mirror fallback (uncomment if Google Maven / Maven Central is slow):
        // maven { url = uri("https://maven.aliyun.com/repository/google") }
        // maven { url = uri("https://maven.aliyun.com/repository/public") }
    }
}

rootProject.name = "VoltDock"

include(":app")
include(":core:model")
include(":core:ui")
include(":core:sensor")
include(":core:data")
include(":feature:clocks")
include(":feature:standby")
include(":feature:settings")
