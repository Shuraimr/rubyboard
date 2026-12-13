// Settings screens (Figma A01–A12) and the setup wizard.
// Ayar ekranları (Figma A01–A12) ve kurulum sihirbazı.
plugins {
    alias(libs.plugins.ruby.android.library)
    alias(libs.plugins.ruby.android.compose)
}

android {
    namespace = "com.shurai.rubyboard.feature.settings"
}

dependencies {
    api(projects.core.model)
    implementation(projects.core.designsystem)
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)
}

dependencies {
    implementation(libs.androidx.activity.compose)
}
