package com.karim.hosoon.player

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** Downloads one-mp3-per-ayah recitations from everyayah.com and keeps them for offline use. */
object AudioCache {
    /** Always ASCII digits: String.format would use Arabic-Indic digits on an Arabic-locale phone (→ 404). */
    fun name(surah: Int, ayah: Int) = String.format(java.util.Locale.US, "%03d%03d.mp3", surah, ayah)

    fun file(context: Context, reciter: String, surah: Int, ayah: Int): File =
        File(context.filesDir, "audio/$reciter/${name(surah, ayah)}")

    suspend fun ensure(context: Context, reciter: String, surah: Int, ayah: Int): File = withContext(Dispatchers.IO) {
        val f = file(context, reciter, surah, ayah)
        if (f.exists() && f.length() > 0) return@withContext f
        f.parentFile?.mkdirs()
        val tmp = File(f.path + ".part")
        val conn = URL("https://everyayah.com/data/$reciter/${name(surah, ayah)}").openConnection() as HttpURLConnection
        conn.connectTimeout = 15000
        conn.readTimeout = 30000
        try {
            if (conn.responseCode != 200) error("HTTP ${conn.responseCode}")
            conn.inputStream.use { input -> tmp.outputStream().use { input.copyTo(it) } }
            if (!tmp.renameTo(f)) error("rename failed")
        } finally {
            conn.disconnect()
            tmp.delete()
        }
        f
    }

    fun sizeMb(context: Context): Double =
        File(context.filesDir, "audio").walkTopDown().filter { it.isFile }.sumOf { it.length() } / 1_048_576.0

    fun clear(context: Context) {
        File(context.filesDir, "audio").deleteRecursively()
    }
}
