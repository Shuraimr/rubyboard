// Persistence: settings (DataStore), clipboard history, learned words, emoji recents. Files stay on the phone.
// Kalıcılık: ayarlar (DataStore), pano geçmişi, öğrenilen kelimeler, son emojiler. Dosyalar telefonda kalır.
plugins {
    alias(libs.plugins.ruby.android.library)
}

android {
    namespace = "com.shurai.rubyboard.core.data"
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    api(projects.core.model)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)
    testImplementation(libs.robolectric)
    testImplementation(libs.kotlinx.coroutines.test)
}
