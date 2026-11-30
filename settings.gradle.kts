pluginManagement {
    repositories {
        google()
        // Maven Central through Google's mirror first: the default host gave intermittent 404s through the build
        // environment's proxy. CI resolves the same artifacts from the same mirror.
        maven("https://maven-central.storage-download.googleapis.com/maven2")
        maven("https://repo1.maven.org/maven2")
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        maven("https://maven-central.storage-download.googleapis.com/maven2")
        maven("https://repo1.maven.org/maven2")
    }
}
rootProject.name = "ana"
include(":core", ":app")
