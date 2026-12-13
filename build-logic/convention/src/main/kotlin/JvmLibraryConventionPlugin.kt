// ruby.jvm.library: pure Kotlin/JVM module (no Android), e.g. core:model.
// ruby.jvm.library: saf Kotlin/JVM modülü (Android yok), örn. core:model.

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

class JvmLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("org.jetbrains.kotlin.jvm")
            configureJavaToolchain()
            dependencies {
                add("testImplementation", libs.lib("junit"))
            }
        }
    }
}
