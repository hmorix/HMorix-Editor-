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

rootProject.name = "HmorixEditor"

include(":app")
include(":core:model")
include(":core:designsystem")
include(":core:data")
include(":feature:projects")
include(":feature:media")
include(":feature:branding")
include(":feature:timeline")
include(":feature:audio")
include(":feature:editor")
include(":feature:export")
