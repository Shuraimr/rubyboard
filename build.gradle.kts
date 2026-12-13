// Root build: puts every Gradle plugin on the classpath once, with one version, without applying it.
// Why: convention plugins in build-logic apply them by id; the root decides the versions (KGP = compose plugin).
// Kök derleme: her Gradle eklentisini tek sürümle sınıf yoluna koyar, uygulamaz.
// Neden: build-logic'teki eklentiler bunları kimlikle uygular; sürümü kök belirler (KGP = compose eklentisi).
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
}
