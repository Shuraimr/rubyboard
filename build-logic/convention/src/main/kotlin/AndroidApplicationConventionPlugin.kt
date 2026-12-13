// ruby.android.application: Android app module with RUBY SDK/JDK defaults.
// AGP 9 has built-in Kotlin, so org.jetbrains.kotlin.android is deliberately NOT applied.
// ruby.android.application: RUBY SDK/JDK varsayılanlarıyla Android uygulama modülü.
// AGP 9'da Kotlin yerleşik; bu yüzden org.jetbrains.kotlin.android bilerek UYGULANMAZ.

import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.application")

            extensions.configure<ApplicationExtension> {
                compileSdk = RubyBuild.COMPILE_SDK
                // Compose 1.13 needs the 37.1 minor SDK (new APIs, no behaviour change).
                // Compose 1.13, 37.1 ara SDK sürümünü ister (yeni API, davranış değişikliği yok).
                compileSdkMinor = RubyBuild.COMPILE_SDK_MINOR
                defaultConfig {
                    minSdk = RubyBuild.MIN_SDK
                    targetSdk = RubyBuild.TARGET_SDK
                }
                compileOptions {
                    sourceCompatibility = RubyBuild.JAVA_VERSION
                    targetCompatibility = RubyBuild.JAVA_VERSION
                }
            }
            configureJavaToolchain()
        }
    }
}
