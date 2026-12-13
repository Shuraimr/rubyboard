// Root settings: repositories, convention plugins (build-logic) and the module list.
// Kök ayarlar: depolar, ortak ayar eklentileri (build-logic) ve modül listesi.
pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        // Plugin markers (kotlin-dsl) may only be on the portal.
        // Eklenti işaretçileri (kotlin-dsl) yalnızca portalda olabilir.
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

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

rootProject.name = "rubyboard"

include(":app")
include(":core:designsystem")
