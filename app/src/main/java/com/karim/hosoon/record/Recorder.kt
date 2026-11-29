package com.karim.hosoon.record

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import java.io.File

data class Recording(val file: File, val page: Int, val createdAt: Long) {
    val id: String get() = file.name
}

object Recordings {
    private fun dir(context: Context) = File(context.filesDir, "recordings").apply { mkdirs() }

    fun list(context: Context, page: Int? = null): List<Recording> =
        dir(context).listFiles().orEmpty().mapNotNull { f ->
            val m = Regex("p(\\d+)_(\\d+)\\.m4a").matchEntire(f.name) ?: return@mapNotNull null
            Recording(f, m.groupValues[1].toInt(), m.groupValues[2].toLong())
        }.filter { page == null || it.page == page }.sortedByDescending { it.createdAt }

    fun newFile(context: Context, page: Int): File = File(dir(context), "p${page}_${System.currentTimeMillis()}.m4a")
}

class Recorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    var file: File? = null
        private set

    fun start(page: Int) {
        stop()
        val f = Recordings.newFile(context, page)
        val r = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(context) else @Suppress("DEPRECATION") MediaRecorder()
        r.setAudioSource(MediaRecorder.AudioSource.MIC)
        r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        r.setAudioEncodingBitRate(64000)
        r.setAudioSamplingRate(44100)
        r.setOutputFile(f.path)
        r.prepare()
        r.start()
        recorder = r
        file = f
    }

    /** Stops and returns the saved file, or null if nothing was recording. */
    fun stop(): File? {
        val r = recorder ?: return null
        recorder = null
        val ok = runCatching { r.stop() }.isSuccess
        r.release()
        val f = file
        file = null
        if (!ok) { f?.delete(); return null }
        return f
    }

    val isRecording: Boolean get() = recorder != null
}

/** Simple single-file player for recordings. */
class SimplePlayer {
    private var mp: MediaPlayer? = null
    var playingPath: String? = null
        private set

    fun play(file: File, onDone: () -> Unit) {
        stop()
        val p = MediaPlayer()
        p.setDataSource(file.path)
        p.setOnCompletionListener { stop(); onDone() }
        p.prepare()
        p.start()
        mp = p
        playingPath = file.path
    }

    fun stop() {
        mp?.let { runCatching { it.stop() }; it.release() }
        mp = null
        playingPath = null
    }
}
