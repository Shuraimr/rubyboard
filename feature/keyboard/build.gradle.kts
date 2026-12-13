// Key area: layouts, keys, previews, long-press popups, shift, gestures (glide, space cursor, delete swipe), one-handed.
// Tuş alanı: düzenler, tuşlar, önizleme, uzun basma, büyük harf, hareketler (glide, boşluk imleci, silme kaydırması), tek el.
plugins {
    alias(libs.plugins.ruby.android.library)
    alias(libs.plugins.ruby.android.compose)
}

android {
    namespace = "com.shurai.rubyboard.feature.keyboard"
}

dependencies {
    api(projects.core.model)
    implementation(projects.core.designsystem)
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)
}
