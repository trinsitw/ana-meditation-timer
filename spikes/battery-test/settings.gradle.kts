pluginManagement {
    repositories {
        google()
        // Maven Central through Google's mirror first: the default host gave intermittent 404s through this environment's proxy.
        maven("https://maven-central.storage-download.googleapis.com/maven2")
        maven("https://repo1.maven.org/maven2")
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        // Maven Central through Google's mirror first: the default host gave intermittent 404s through this environment's proxy.
        maven("https://maven-central.storage-download.googleapis.com/maven2")
        maven("https://repo1.maven.org/maven2")
    }
}
rootProject.name = "ana-battery-test"
include(":app")
