package com.karim.hosoon.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.karim.hosoon.HosoonApp
import com.karim.hosoon.MainActivity
import com.karim.hosoon.R
import com.karim.hosoon.data.QuranRepository
import com.karim.hosoon.data.Settings
import com.karim.hosoon.data.ar
import com.karim.hosoon.data.pagesText
import com.karim.hosoon.plan.Halaqa
import com.karim.hosoon.plan.Planner
import com.karim.hosoon.today
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

object Reminders {
    const val CHANNEL_PLAYER = "player"
    const val CHANNEL_REMINDERS = "reminders"
    const val KIND_MORNING = 1
    const val KIND_NIGHT = 2
    const val KIND_STREAK = 3

    fun createChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL_PLAYER, "مشغل التكرار", NotificationManager.IMPORTANCE_LOW))
        nm.createNotificationChannel(NotificationChannel(CHANNEL_REMINDERS, "تذكيرات الورد والحلقة", NotificationManager.IMPORTANCE_DEFAULT))
    }

    fun schedule(context: Context, s: Settings) {
        set(context, KIND_MORNING, s.morningReminder)
        set(context, KIND_NIGHT, s.nightReminder)
        set(context, KIND_STREAK, s.streakReminder)
    }

    private fun set(context: Context, kind: Int, minutes: Int) {
        val am = context.getSystemService(AlarmManager::class.java)
        val pi = PendingIntent.getBroadcast(
            context, kind, Intent(context, ReminderReceiver::class.java).putExtra("kind", kind),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        am.cancel(pi)
        if (minutes < 0) return
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, minutes / 60)
            set(Calendar.MINUTE, minutes % 60)
            set(Calendar.SECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }
        am.setInexactRepeating(AlarmManager.RTC_WAKEUP, cal.timeInMillis, AlarmManager.INTERVAL_DAY, pi)
    }

    /** Builds the message for a reminder from today's real plan; null means "don't notify". */
    suspend fun message(context: Context, kind: Int): Pair<String, String>? {
        val today = TodaySummary.load(context) ?: return null
        val s = today.settings
        val q = today.quran
        val h = today.halaqa
        val plan = today.plan
        val log = today.log
        val streak = today.streak
        val name = if (s.userName.isNotBlank()) " يا ${s.userName}" else ""
        val assignment = today.assignmentText
        return when (kind) {
            KIND_MORNING -> when {
                s.halaqaReminder && h.isToday && !h.loggedToday ->
                    "النهارده يوم الحلقة$name" to (if (assignment.isNotBlank()) "راجع الواجب قبلها: $assignment" else "راجع اللي هتسمّعه، وسجّل الحلقة بعدها في التطبيق.")
                else -> {
                    val newPart = plan.newPages.firstOrNull()?.let { "الجديد: ${pagesText(plan.newPages)} (${q.pageSurahNames(it)})" } ?: "ركّز النهارده على المراجعة"
                    "صباح الخير$name، القلعة مستنياك" to "$newPart • القريب: ${pagesText(plan.near)}"
                }
            }
            KIND_NIGHT -> when {
                s.halaqaReminder && h.isTomorrow && !(h.isToday && !h.loggedToday) ->
                    "بكرة الحلقة" to (if (assignment.isNotBlank()) "سمّع لنفسك الواجب مرة قبل ما تنام: $assignment" else "سمّع لنفسك اللي هتقوله للشيخ مرة قبل ما تنام.")
                log?.prepNightly == true -> null
                else -> plan.prepNightly.firstOrNull()?.let { p ->
                    "التحضير الليلي" to "اسمع ${pagesText(plan.prepNightly)} (${q.pageSurahNames(p)}) قبل النوم واقرأها ربع ساعة. بكرة هتتحفظ أسرع."
                }
            }
            KIND_STREAK -> when {
                log?.active == true -> null
                streak > 0 -> "متكسرش السلسلة 🔥 ${streak.ar()} يوم" to "لسه فاضل وقت. مراجعة القريب لوحدها تحافظ على السلسلة."
                else -> "حصن واحد بس النهارده" to "ربع ساعة مع القرآن تبدأ بيها سلسلة جديدة."
            }
            else -> null
        }
    }

    fun post(context: Context, kind: Int, title: String, text: String) {
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val open = PendingIntent.getActivity(
            context, 10 + kind, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(0xFF1F3D63.toInt())
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(100 + kind, n) }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val kind = intent.getIntExtra("kind", Reminders.KIND_MORNING)
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                Reminders.message(context, kind)?.let { (title, text) -> Reminders.post(context, kind, title, text) }
                // A new day may have started: keep the home-screen widget current.
                com.karim.hosoon.widget.HosoonWidget.updateAll(context)
            } finally {
                pending.finish()
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            Reminders.schedule(context, (context.applicationContext as HosoonApp).settings.value)
        }
    }
}

/** Everything about "today" that reminders and the widget need, computed outside the UI. */
class TodaySummary(
    val settings: Settings,
    val quran: com.karim.hosoon.data.QuranData,
    val plan: com.karim.hosoon.plan.DailyPlan,
    val halaqa: com.karim.hosoon.plan.HalaqaInfo,
    val log: com.karim.hosoon.data.DayLog?,
    val streak: Int,
    val done: List<Boolean>,
) {
    val assignmentText: String = buildList {
        if (halaqa.assignmentNew.isNotEmpty()) add("تسميع ${pagesText(halaqa.assignmentNew)}")
        if (halaqa.assignmentReview.isNotEmpty()) add("مراجعة ${pagesText(halaqa.assignmentReview)}")
    }.joinToString(" • ")

    companion object {
        suspend fun load(context: Context): TodaySummary? {
            val app = context.applicationContext as HosoonApp
            val s = app.settings.value
            if (!s.onboarded) return null
            QuranRepository.load(context)
            val q = QuranRepository.data.value ?: return null
            val db = app.db
            val t = today()
            val memorized = db.memorized().observeAll().first()
            val sessions = db.sessions().observeAll().first()
            val logs = db.dayLog().observeSince(t - 400).first()
            val log = logs.firstOrNull { it.day == t }
            val h = Halaqa.info(s, sessions, t)
            val plan = Planner.plan(q, s, memorized, t, emptyList(), emptyList(), h)
            val done = listOf(
                log?.reading == true,
                log?.prepWeekly == true || log?.prepNightly == true,
                log?.nearReview == true || plan.near.isEmpty(),
                log?.farReview == true || plan.far.isEmpty(),
                log?.newMemo == true,
            )
            return TodaySummary(s, q, plan, h, log, Planner.streak(logs, t), done)
        }
    }
}
