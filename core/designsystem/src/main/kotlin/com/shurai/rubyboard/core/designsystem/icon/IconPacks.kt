// Icon packs (Figma T5-5): turns a pack's official path data into a cached ImageVector and tracks the active pack.
// Simge paketleri (Figma T5-5): paketin resmî yol verisini önbelleğe alınan ImageVector'a çevirir, etkin paketi izler.
package com.shurai.rubyboard.core.designsystem.icon

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import com.shurai.rubyboard.core.model.IconPack

/**
 * The pack chosen in settings, provided by RubyTheme. Composables that pick icons themselves should read this.
 * Ayarlarda seçilen paket; RubyTheme verir. Simgeyi kendisi seçen composable'lar bunu okumalı.
 */
val LocalIconPack = staticCompositionLocalOf { IconPack.MATERIAL_ROUNDED }

/**
 * Mirror of the active pack as snapshot state. Why: KeyboardIcons/PanelIcons are plain (non-composable) properties
 * that feature modules also call from ordinary functions and lambdas; reading snapshot state there is still tracked
 * when it happens during composition, so a pack change recomposes every key and panel without changing their code.
 *
 * Etkin paketin anlık görüntü (snapshot) durumu olarak kopyası. Neden: KeyboardIcons/PanelIcons, özellik modüllerinin
 * sıradan fonksiyon ve lambdalardan da çağırdığı düz (composable olmayan) özellikler; kompozisyon sırasında okunan
 * snapshot durumu yine izlenir, böylece paket değişince her tuş ve panel kodları değişmeden yeniden çizilir.
 */
internal object ActiveIconPack {
    var pack: IconPack by mutableStateOf(IconPack.MATERIAL_ROUNDED)

    /**
     * Writes without subscribing the caller, so two themes with different packs (e.g. during a settings change)
     * never recompose each other in a loop. / Çağıranı abone etmeden yazar; farklı paketli iki tema döngüye girmez.
     */
    fun set(value: IconPack) {
        val now = Snapshot.withoutReadObservation { pack }
        if (now != value) pack = value
    }
}

/** Explicit, pack-addressed icons (settings previews, tests). / Pakete göre açık simgeler (ayar önizlemeleri, testler). */
object IconPacks {
    private val cache: Array<Array<ImageVector?>> =
        Array(IconPack.entries.size) { arrayOfNulls(RubyGlyph.entries.size) }

    /** The icon for [glyph] in [pack]; built once and cached. / [pack] paketindeki [glyph] simgesi; bir kez kurulur. */
    fun icon(pack: IconPack, glyph: RubyGlyph): ImageVector {
        val row = cache[pack.ordinal]
        return row[glyph.ordinal] ?: build(pack, glyph).also { row[glyph.ordinal] = it }
    }

    /** The icon for [glyph] in the active pack (tracked state). / Etkin paketteki simge (izlenen durum). */
    fun active(glyph: RubyGlyph): ImageVector = icon(ActiveIconPack.pack, glyph)

    /** Licence of each pack, as shown in settings. / Her paketin lisansı, ayarlarda gösterildiği gibi. */
    fun licence(pack: IconPack): String = when (pack) {
        IconPack.MATERIAL_ROUNDED, IconPack.MATERIAL_SHARP -> "Apache-2.0"
        IconPack.LUCIDE -> "ISC"
        IconPack.PHOSPHOR -> "MIT"
    }

    private fun build(pack: IconPack, glyph: RubyGlyph): ImageVector {
        val name = "${pack.name}.${glyph.name}"
        // The black paint is a placeholder: Icon() tints the whole vector with the theme colour.
        // Siyah boya yer tutucu: Icon() tüm vektörü tema rengiyle boyar.
        val black = SolidColor(Color.Black)
        return when (pack) {
            // Material Symbols are drawn on a 960 grid with y running from -960 to 0, so shift the group down.
            // Material Symbols 960'lık ızgarada, y -960..0 aralığında çizilir; bu yüzden grup aşağı kaydırılır.
            IconPack.MATERIAL_ROUNDED, IconPack.MATERIAL_SHARP -> {
                val d = if (pack == IconPack.MATERIAL_ROUNDED) materialRoundedPath(glyph) else materialSharpPath(glyph)
                builder(name, 960f)
                    .addGroup(translationY = 960f)
                    .addPath(nodes(d), fill = black)
                    .clearGroup()
                    .build()
            }
            // Lucide is stroke-only: 1.5 dp round strokes as in the design; solid states also fill the outline.
            // Lucide yalnız çizgi: tasarımdaki gibi 1,5 dp yuvarlak çizgi; dolu durumlar ayrıca içini doldurur.
            IconPack.LUCIDE -> builder(name, 24f)
                .addPath(
                    nodes(lucidePath(glyph)),
                    fill = if (glyph in LUCIDE_FILLED) black else null,
                    stroke = black,
                    strokeLineWidth = LUCIDE_STROKE,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
                .build()
            IconPack.PHOSPHOR -> builder(name, 256f).addPath(nodes(phosphorPath(glyph)), fill = black).build()
        }
    }

    private fun builder(name: String, viewport: Float) = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = viewport,
        viewportHeight = viewport,
    )

    private fun nodes(d: String) = PathParser().parsePathString(d).toNodes()

    private const val LUCIDE_STROKE = 1.5f
}

/** The icon for [glyph] in the pack of the surrounding RubyTheme. / Çevreleyen RubyTheme paketindeki simge. */
@Composable
@ReadOnlyComposable
fun rubyIcon(glyph: RubyGlyph): ImageVector = IconPacks.icon(LocalIconPack.current, glyph)
