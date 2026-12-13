// Off-main-thread decoding of the keyboard background picture for the Appearance preview and thumbnail.
// Why sampled: the copied photo can be 12+ MP; a preview needs ~1/4 of that, and a full decode would cost ~50 MB.
//
// Görünüm önizlemesi ve küçük resmi için klavye arka plan resminin ana iş parçacığı dışında çözülmesi.
// Neden örneklemeli: kopyalanan fotoğraf 12+ MP olabilir; önizlemeye onun ~1/4'ü yeter, tam çözme ~50 MB tutar.
package com.shurai.rubyboard.feature.settings.ui

import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.shurai.rubyboard.feature.settings.logic.SettingsRules
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Decode result: still loading, decoded, or unreadable. / Çözme sonucu: yükleniyor, çözüldü ya da okunamadı. */
internal sealed interface BackgroundBitmap {
    data object Loading : BackgroundBitmap
    data object Missing : BackgroundBitmap
    data class Ready(val bitmap: ImageBitmap) : BackgroundBitmap
}

/**
 * Decodes [path] on [Dispatchers.IO], sampled down to roughly [reqWidth]×[reqHeight]. A null path gives Missing.
 * [path]'i [Dispatchers.IO] üzerinde, kabaca [reqWidth]×[reqHeight] boyutuna örnekleyerek çözer. null yol Missing verir.
 */
@Composable
internal fun rememberBackgroundBitmap(path: String?, reqWidth: Int = 1080, reqHeight: Int = 720): State<BackgroundBitmap> =
    produceState<BackgroundBitmap>(BackgroundBitmap.Loading, path, reqWidth, reqHeight) {
        value = if (path.isNullOrBlank()) BackgroundBitmap.Missing else withContext(Dispatchers.IO) { decode(path, reqWidth, reqHeight) }
    }

private fun decode(path: String, reqWidth: Int, reqHeight: Int): BackgroundBitmap {
    val file = File(path)
    if (!file.canRead()) return BackgroundBitmap.Missing
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = SettingsRules.sampleSize(bounds.outWidth, bounds.outHeight, reqWidth, reqHeight)
        }
        BitmapFactory.decodeFile(path, opts)?.let { BackgroundBitmap.Ready(it.asImageBitmap()) } ?: BackgroundBitmap.Missing
    } catch (_: OutOfMemoryError) {
        BackgroundBitmap.Missing
    }
}
