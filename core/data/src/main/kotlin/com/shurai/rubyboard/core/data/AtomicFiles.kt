// Crash-safe small-file writes: write a temp file, fsync, then rename over the target.
// Why: a keyboard can be killed at any moment; a half-written JSON would lose the whole history.
// Çökmeye dayanıklı küçük dosya yazımı: geçici dosyaya yaz, fsync, sonra hedefin üstüne yeniden adlandır.
// Neden: klavye her an öldürülebilir; yarım yazılmış bir JSON bütün geçmişi kaybettirir.
package com.shurai.rubyboard.core.data

import java.io.File
import java.io.FileOutputStream
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

internal fun File.writeTextAtomically(text: String) {
    val dir = absoluteFile.parentFile
    dir?.mkdirs()
    val tmp = File(dir, "$name.tmp")
    FileOutputStream(tmp).use { out ->
        out.write(text.toByteArray(Charsets.UTF_8))
        out.fd.sync()
    }
    try {
        Files.move(tmp.toPath(), toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
    } catch (_: AtomicMoveNotSupportedException) {
        Files.move(tmp.toPath(), toPath(), StandardCopyOption.REPLACE_EXISTING)
    }
}

/** Null when missing or unreadable. / Yoksa ya da okunamazsa null. */
internal fun File.readTextOrNull(): String? =
    try {
        if (isFile) readText(Charsets.UTF_8) else null
    } catch (_: Exception) {
        null
    }

/**
 * Keeps an unparsable file aside instead of silently overwriting it, so data can still be rescued.
 * Ayrıştırılamayan dosyayı sessizce ezmek yerine kenara koyar; veri hâlâ kurtarılabilsin.
 */
internal fun File.quarantine() {
    try {
        renameTo(File(absoluteFile.parentFile, "$name.bad"))
    } catch (_: Exception) {
    }
}
