// Key area: layouts, keys, previews, long-press popups, shift, gestures (glide, space cursor, delete swipe), one-handed.
// Tuş alanı: düzenler, tuşlar, önizleme, uzun basma, büyük harf, hareketler (glide, boşluk imleci, silme kaydırması), tek el.
plugins {
    alias(libs.plugins.ruby.android.library)
    alias(libs.plugins.ruby.android.compose)
}

android {
    namespace = "com.shurai.rubyboard.feature.keyboard"
    // The local JDK's C2 compiler crashes (SIGSEGV in loop opts) on these tests now and then; C1 only keeps them stable.
    // Yerel JDK'nın C2 derleyicisi bu testlerde ara sıra çöküyor (döngü iyileştirmede SIGSEGV); yalnız C1 kararlı tutar.
    testOptions.unitTests.all { it.jvmArgs("-XX:TieredStopAtLevel=1") }
}

dependencies {
    api(projects.core.model)
    implementation(projects.core.designsystem)
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)
}
