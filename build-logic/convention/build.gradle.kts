// Convention plugins: shared SDK/JDK/Compose setup so module build files stay a few lines.
// Why compileOnly: the root build puts AGP on the classpath with the catalog version (apply false).
// Ortak ayar eklentileri: SDK/JDK/Compose ayarı tek yerde, modül derleme dosyaları birkaç satır kalır.
// Neden compileOnly: AGP'yi katalog sürümüyle sınıf yoluna kök derleme koyar (apply false).
plugins {
    `kotlin-dsl`
}

group = "com.shurai.ruby.buildlogic"

dependencies {
    compileOnly(libs.android.gradlePlugin)
}

gradlePlugin {
    plugins {
        register("androidApplication") {
            id = "ruby.android.application"
            implementationClass = "AndroidApplicationConventionPlugin"
        }
        register("androidLibrary") {
            id = "ruby.android.library"
            implementationClass = "AndroidLibraryConventionPlugin"
        }
        register("androidCompose") {
            id = "ruby.android.compose"
            implementationClass = "AndroidComposeConventionPlugin"
        }
        register("jvmLibrary") {
            id = "ruby.jvm.library"
            implementationClass = "JvmLibraryConventionPlugin"
        }
    }
}
