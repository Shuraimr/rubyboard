// build-logic settings: shares the root version catalog so plugin code uses the same versions.
// build-logic ayarları: kök sürüm kataloğunu paylaşır ki eklenti kodu aynı sürümleri kullansın.
pluginManagement {
    repositories {
        gradlePluginPortal()
        google()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    versionCatalogs {
        create("libs") {
            from(files("../gradle/libs.versions.toml"))
        }
    }
}

rootProject.name = "build-logic"
include(":convention")
