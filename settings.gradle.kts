pluginManagement {
    repositories {
        google()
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

rootProject.name = "wearos-sensor-kit"
include(":sensor-core", ":sensor-android", ":sensor-wear-health", ":store", ":sync", ":transport-net", ":pipeline", ":app")
