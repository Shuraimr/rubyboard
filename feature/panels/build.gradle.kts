// Top strip (toolbar, suggestions, clipboard offer) and panels: emoji, clipboard, text editing, languages.
// Üst şerit (araç çubuğu, öneriler, pano önerisi) ve paneller: emoji, pano, metin düzenleme, diller.
plugins {
    alias(libs.plugins.ruby.android.library)
    alias(libs.plugins.ruby.android.compose)
}

android {
    namespace = "com.shurai.rubyboard.feature.panels"
}

dependencies {
    api(projects.core.model)
    implementation(projects.core.designsystem)
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)
}
