pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        maven { setUrl("https://nexus-external.vkteam.ru/repository/maven-tracer-public-exposed") }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        maven { setUrl("https://nexus-external.vkteam.ru/repository/maven-tracer-public-exposed") }
        mavenCentral()
    }
}

rootProject.name = "Fillin"
include(":app")
include(":fmdesignsystem")
