// Shared contracts between modules: settings, keyboard state, key actions, suggestion engine API. Pure Kotlin.
// Modüller arası ortak sözleşmeler: ayarlar, klavye durumu, tuş eylemleri, öneri motoru API'si. Saf Kotlin.
plugins {
    alias(libs.plugins.ruby.jvm.library)
}

dependencies {
    api(libs.kotlinx.coroutines.core)
}
