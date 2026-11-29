package com.karim.hosoon.player

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.karim.hosoon.MainActivity
import com.karim.hosoon.R
import com.karim.hosoon.data.QuranRepository
import com.karim.hosoon.data.ar
import com.karim.hosoon.reminders.Reminders
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

data class RepeatRequest(
    /** Global ayah index range (inclusive). */
    val from: Int,
    val to: Int,
    val reciter: String,
    val repeatEach: Int,
    /** 0 = بدون توقف */
    val repeatRange: Int,
    val pauseMode: Int,
    val speed: Float,
)

data class PlayerState(
    val running: Boolean = false,
    val paused: Boolean = false,
    val loading: Boolean = false,
    val request: RepeatRequest? = null,
    val current: Int = -1,
    val eachCount: Int = 0,
    val rangeCount: Int = 0,
    val inGap: Boolean = false,
    val error: String? = null,
)

object PlayerBus {
    internal val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state

    fun start(context: Context, req: RepeatRequest) {
        _state.value = PlayerState(running = true, loading = true, request = req, current = req.from, eachCount = 1, rangeCount = 1)
        ContextCompat.startForegroundService(context, Intent(context, RepeatPlayerService::class.java).setAction(RepeatPlayerService.ACTION_START))
    }

    private fun send(context: Context, action: String) {
        if (!_state.value.running) return
        context.startService(Intent(context, RepeatPlayerService::class.java).setAction(action))
    }

    fun togglePause(context: Context) = send(context, RepeatPlayerService.ACTION_TOGGLE)
    fun stop(context: Context) = send(context, RepeatPlayerService.ACTION_STOP)
    fun next(context: Context) = send(context, RepeatPlayerService.ACTION_NEXT)
    fun prev(context: Context) = send(context, RepeatPlayerService.ACTION_PREV)
}

class RepeatPlayerService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var job: Job? = null
    private var player: MediaPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private val paused = MutableStateFlow(false)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                goForeground()
                val st = PlayerBus._state.value
                val req = st.request ?: return stopAll()
                acquireWakeLock()
                paused.value = false
                launchLoop(req, req.from, 1)
            }
            ACTION_TOGGLE -> {
                paused.value = !paused.value
                player?.let { if (paused.value) it.pause() else it.start() }
                update { it.copy(paused = paused.value) }
            }
            ACTION_NEXT, ACTION_PREV -> {
                val st = PlayerBus._state.value
                val req = st.request ?: return START_NOT_STICKY
                val target = (st.current + if (intent.action == ACTION_NEXT) 1 else -1).coerceIn(req.from, req.to)
                paused.value = false
                launchLoop(req, target, st.rangeCount.coerceAtLeast(1))
            }
            ACTION_STOP -> return stopAll()
            else -> return stopAll()
        }
        return START_NOT_STICKY
    }

    private fun launchLoop(req: RepeatRequest, startAt: Int, startCycle: Int) {
        job?.cancel()
        releasePlayer()
        job = scope.launch {
            try {
                runLoop(req, startAt, startCycle)
                stopAll()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                update { it.copy(loading = false, error = "تعذّر تشغيل الصوت. اتأكد من الإنترنت (أول مرة بس) — ${e.message ?: ""}") }
                releasePlayer()
                ServiceCompat.stopForeground(this@RepeatPlayerService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                update { it.copy(running = false) }
                releaseWakeLock()
                stopSelf()
            }
        }
    }

    private suspend fun runLoop(req: RepeatRequest, startAt: Int, startCycle: Int) {
        val q = QuranRepository.data.filterNotNull().first()
        var cycle = startCycle
        var first = startAt
        while (req.repeatRange == 0 || cycle <= req.repeatRange) {
            for (i in first..req.to) {
                val a = q.ayahs[i]
                update { it.copy(current = i, eachCount = 1, rangeCount = cycle, loading = true, inGap = false, error = null) }
                refreshNotification()
                val file = AudioCache.ensure(this, req.reciter, a.surah, a.ayah)
                // Prefetch the next ayah while this one plays.
                if (i < req.to) q.ayahs[i + 1].let { n -> scope.launch { runCatching { AudioCache.ensure(this@RepeatPlayerService, req.reciter, n.surah, n.ayah) } } }
                if (a.ayah == 1 && a.surah != 1 && a.surah != 9) {
                    val basmala = AudioCache.ensure(this, req.reciter, 1, 1)
                    update { it.copy(loading = false) }
                    play(basmala, req.speed)
                }
                update { it.copy(loading = false) }
                for (r in 1..req.repeatEach.coerceAtLeast(1)) {
                    update { it.copy(eachCount = r, inGap = false) }
                    refreshNotification()
                    val dur = play(file, req.speed)
                    val gap = when (req.pauseMode) { 1 -> dur; 2 -> dur * 2; else -> 0L }
                    if (gap > 0) {
                        update { it.copy(inGap = true) }
                        pausableDelay((gap / req.speed).toLong())
                    }
                }
            }
            first = req.from
            cycle++
        }
    }

    private suspend fun awaitResumed() {
        if (paused.value) paused.first { !it }
    }

    private suspend fun pausableDelay(ms: Long) {
        var left = ms
        while (left > 0 && scope.isActive) {
            awaitResumed()
            val step = minOf(100L, left)
            delay(step)
            left -= step
        }
    }

    /** Plays a file to the end and returns its duration in ms. */
    private suspend fun play(file: java.io.File, speed: Float): Long {
        awaitResumed()
        releasePlayer()
        return suspendCancellableCoroutine { cont ->
            val mp = MediaPlayer()
            player = mp
            mp.setAudioAttributes(
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
            )
            mp.setWakeMode(applicationContext, PowerManager.PARTIAL_WAKE_LOCK)
            mp.setDataSource(file.path)
            mp.prepare()
            val duration = mp.duration.toLong().coerceAtLeast(0)
            mp.setOnCompletionListener {
                if (cont.isActive) cont.resume(duration)
            }
            mp.setOnErrorListener { _, _, _ ->
                if (cont.isActive) cont.resume(duration)
                true
            }
            if (speed != 1f) mp.playbackParams = mp.playbackParams.setSpeed(speed)
            if (!mp.isPlaying) mp.start()
            cont.invokeOnCancellation { releasePlayer() }
        }
    }

    private fun releasePlayer() {
        player?.let { runCatching { it.stop() }; it.release() }
        player = null
    }

    private fun update(f: (PlayerState) -> PlayerState) {
        PlayerBus._state.value = f(PlayerBus._state.value)
    }

    private fun stopAll(): Int {
        job?.cancel()
        releasePlayer()
        update { it.copy(running = false, paused = false, loading = false, inGap = false) }
        releaseWakeLock()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
        return START_NOT_STICKY
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "hosoon:repeat").apply { acquire(3 * 60 * 60 * 1000L) }
    }

    private fun releaseWakeLock() {
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
    }

    private fun buildNotification(): Notification {
        val st = PlayerBus._state.value
        val q = QuranRepository.data.value
        val title = if (q != null && st.current >= 0) q.ayahLabel(q.ayahs[st.current]) else "التكرار"
        val req = st.request
        val text = if (req != null) {
            val total = if (req.repeatRange == 0) "∞" else req.repeatRange.ar()
            "التكرار ${st.eachCount.ar()}/${req.repeatEach.ar()} • الدورة ${st.rangeCount.ar()}/$total"
        } else ""
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java).putExtra("open", "player"),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        fun action(a: String, req: Int) = PendingIntent.getService(
            this, req, Intent(this, RepeatPlayerService::class.java).setAction(a), PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, Reminders.CHANNEL_PLAYER)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .addAction(0, if (st.paused) "استكمال" else "إيقاف مؤقت", action(ACTION_TOGGLE, 1))
            .addAction(0, "إنهاء", action(ACTION_STOP, 2))
            .build()
    }

    private fun goForeground() {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0
        ServiceCompat.startForeground(this, NOTIF_ID, buildNotification(), type)
    }

    private fun refreshNotification() {
        runCatching {
            androidx.core.app.NotificationManagerCompat.from(this).notify(NOTIF_ID, buildNotification())
        }
    }

    override fun onDestroy() {
        releasePlayer()
        releaseWakeLock()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "start"
        const val ACTION_TOGGLE = "toggle"
        const val ACTION_STOP = "stop"
        const val ACTION_NEXT = "next"
        const val ACTION_PREV = "prev"
        private const val NOTIF_ID = 42
    }
}
