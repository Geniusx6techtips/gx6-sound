// GX6 Sound. Copyright (c) 2026 GeniusX6 (Adhip Pandey) — free, unlimited.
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
rootProject.name = "GX6Sound"
include(":app")
