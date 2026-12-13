// RUBY design tokens shared with ruby-launcher: colours, corners, Inter type, theme.
// ruby-launcher ile ortak RUBY tasarım token'ları: renkler, köşeler, Inter yazı tipi, tema.
plugins {
    alias(libs.plugins.ruby.android.library)
    alias(libs.plugins.ruby.android.compose)
}

android {
    namespace = "com.shurai.rubyboard.core.designsystem"
}

dependencies {
    api(projects.core.model)
    implementation(libs.androidx.core.ktx)
}
