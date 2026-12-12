pluginManagement {
    repositories {
        // Optional offline mirror (used when building without direct network
        // access to Maven). In Android Studio this is unset and the normal
        // Google / Maven Central repositories below are used.
        System.getenv("NIMBUS_LOCAL_MAVEN")?.takeIf { it.isNotBlank() }?.let {
            maven { url = uri(it) }
        }
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        System.getenv("NIMBUS_LOCAL_MAVEN")?.takeIf { it.isNotBlank() }?.let {
            maven { url = uri(it) }
        }
        google()
        mavenCentral()
    }
}
rootProject.name = "NimbusWeather"
include(":app")
