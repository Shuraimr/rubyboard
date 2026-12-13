// ruby.android.library: Android library module with RUBY SDK/JDK defaults (built-in Kotlin).
// ruby.android.library: RUBY SDK/JDK varsayılanlarıyla Android kütüphane modülü (yerleşik Kotlin).

import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.library")

            extensions.configure<LibraryExtension> {
                compileSdk = RubyBuild.COMPILE_SDK
                // Compose 1.13 needs the 37.1 minor SDK (new APIs, no behaviour change).
                // Compose 1.13, 37.1 ara SDK sürümünü ister (yeni API, davranış değişikliği yok).
                compileSdkMinor = RubyBuild.COMPILE_SDK_MINOR
                defaultConfig {
                    minSdk = RubyBuild.MIN_SDK
                }
                compileOptions {
                    sourceCompatibility = RubyBuild.JAVA_VERSION
                    targetCompatibility = RubyBuild.JAVA_VERSION
                }
            }
            configureJavaToolchain()

            dependencies {
                add("testImplementation", libs.lib("junit"))
            }
        }
    }
}
