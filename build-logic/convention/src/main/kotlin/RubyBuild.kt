// Shared build constants and helpers used by every convention plugin.
// Her ortak ayar eklentisinin kullandığı derleme sabitleri ve yardımcılar.

import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.kotlin.dsl.getByType

object RubyBuild {
    const val COMPILE_SDK = 37
    const val COMPILE_SDK_MINOR = 1
    const val TARGET_SDK = 36
    const val MIN_SDK = 31
    const val JDK = 21
    val JAVA_VERSION: JavaVersion = JavaVersion.VERSION_21
}

internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal fun VersionCatalog.lib(alias: String) = findLibrary(alias).get()

/**
 * JDK 21 toolchain. Kotlin (built-in or JVM) derives its jvmTarget from it, so we never set it twice.
 * Why findByType: Android plugins add the `java` extension through JavaBasePlugin; stay safe if not.
 *
 * JDK 21 araç zinciri. Kotlin (yerleşik ya da JVM) jvmTarget'ı buradan alır, iki kez ayarlamayız.
 * Neden findByType: Android eklentileri `java` uzantısını JavaBasePlugin ile ekler; eklemezse çökmeyelim.
 */
internal fun Project.configureJavaToolchain() {
    extensions.findByType(JavaPluginExtension::class.java)
        ?.toolchain
        ?.languageVersion
        ?.set(JavaLanguageVersion.of(RubyBuild.JDK))
}
