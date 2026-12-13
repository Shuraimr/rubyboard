// On-device dictionary engine: prefix suggestions, autocorrect, next word, glide decoding, learning. Pure Kotlin.
// Cihazda sözlük motoru: önek önerileri, otomatik düzeltme, sonraki kelime, kaydırma çözümü, öğrenme. Saf Kotlin.
plugins {
    alias(libs.plugins.ruby.jvm.library)
}

dependencies {
    api(projects.core.model)
}
