// Settings state holder shared by all screens: the stored value plus an optimistic/live overlay.
// Why an overlay: toggles must flip instantly and sliders (corners, height) must re-theme the page while dragging,
// but DataStore should be written only once per change, not on every drag frame.
//
// Tüm ekranların paylaştığı ayar durumu: saklanan değer ve üstünde iyimser/canlı bir katman.
// Neden katman: anahtarlar anında dönmeli, kaydırıcılar (köşe, yükseklik) sürüklerken sayfayı yeniden
// temalandırmalı; ama DataStore her sürükleme karesinde değil, değişiklik başına bir kez yazılmalı.
package com.shurai.rubyboard.feature.settings

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.shurai.rubyboard.core.model.KeyboardSettings
import com.shurai.rubyboard.core.model.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Whether the keyboard is enabled in Android settings and selected as the current input method.
 * The app re-reads this on resume and passes a new value; the setup wizard follows it.
 *
 * Klavye Android ayarlarında etkin mi ve geçerli giriş yöntemi olarak seçili mi.
 * Uygulama devam ederken yeniden okur ve yeni değer verir; kurulum sihirbazı bunu izler.
 */
data class SetupStatus(
    val imeEnabled: Boolean,
    val imeSelected: Boolean,
) {
    val complete: Boolean get() = imeEnabled && imeSelected
}

@Stable
internal class SettingsController(
    private val repository: SettingsRepository,
    private val scope: CoroutineScope,
) {
    /** Last value read from the store; null until the first emission. / Depodan okunan son değer; ilk gelene dek null. */
    var stored: KeyboardSettings? by mutableStateOf(null)
        private set

    private var overlay: KeyboardSettings? by mutableStateOf(null)

    // Writes in flight and whether a drag preview is showing; while neither, the store wins, so changes made by
    // the keyboard itself (e.g. language switch) show up. / Süren yazmalar ve sürükleme önizlemesi; ikisi de yokken
    // depo kazanır, böylece klavyenin kendi yaptığı değişiklikler (ör. dil değişimi) görünür.
    private var pending = 0
    private var previewing = false

    /** What the UI shows. / Arayüzün gösterdiği. */
    val current: KeyboardSettings get() = overlay ?: stored ?: KeyboardSettings()

    val loaded: Boolean get() = stored != null

    /** Called for every store emission; drops the overlay once the store caught up. / Depo yetişince katmanı bırakır. */
    fun onStored(value: KeyboardSettings) {
        stored = value
        if (overlay == value || (pending == 0 && !previewing)) overlay = null
    }

    /** Shows a value without saving it (slider drag). / Kaydetmeden gösterir (kaydırıcı sürükleme). */
    fun preview(transform: (KeyboardSettings) -> KeyboardSettings) {
        previewing = true
        overlay = transform(current)
    }

    /** Shows and saves a change. / Değişikliği gösterir ve kaydeder. */
    fun set(transform: (KeyboardSettings) -> KeyboardSettings) {
        previewing = false
        overlay = transform(current)
        pending++
        scope.launch {
            try {
                repository.update(transform)
            } finally {
                pending--
            }
        }
    }
}
