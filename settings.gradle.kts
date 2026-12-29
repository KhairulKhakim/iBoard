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

rootProject.name = "iBoard"
include(":app")
include(":keyboard")
include(":keyboard-ui")
include(":keyboard-engine")
include(":suggestion-engine")
include(":gesture-engine")
include(":emoji")
include(":clipboard")
include(":settings")
include(":themes")
include(":privacy")
