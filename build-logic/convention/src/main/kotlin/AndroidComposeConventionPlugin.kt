// ruby.android.compose: turns on Compose for an app or library module and adds the BOM-managed UI libraries.
// Why withPlugin: works whichever order the Android plugin and this one are applied in.
// ruby.android.compose: uygulama ya da kütüphane modülünde Compose'u açar, BOM yönetimli arayüz kütüphanelerini ekler.
// Neden withPlugin: Android eklentisi ile bu eklenti hangi sırayla uygulanırsa uygulansın çalışır.

import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

class AndroidComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("org.jetbrains.kotlin.plugin.compose")

            pluginManager.withPlugin("com.android.application") {
                extensions.configure<ApplicationExtension> {
                    buildFeatures { compose = true }
                }
                addComposeDependencies()
            }
            pluginManager.withPlugin("com.android.library") {
                extensions.configure<LibraryExtension> {
                    buildFeatures { compose = true }
                }
                addComposeDependencies()
            }
        }
    }

    private fun Project.addComposeDependencies() {
        val catalog = libs
        dependencies {
            add("implementation", platform(catalog.lib("androidx-compose-bom")))
            add("implementation", catalog.lib("androidx-compose-ui"))
            add("implementation", catalog.lib("androidx-compose-foundation"))
            add("implementation", catalog.lib("androidx-compose-material3"))
            add("implementation", catalog.lib("androidx-compose-ui-tooling-preview"))
            add("implementation", catalog.lib("androidx-lifecycle-runtime-compose"))
        }
    }
}
