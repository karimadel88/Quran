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
import com.karim.hosoon.data.Settings
import java.util.Calendar

object Reminders {
    const val CHANNEL_PLAYER = "player"
    const val CHANNEL_REMINDERS = "reminders"
    const val KIND_MORNING = 1
    const val KIND_NIGHT = 2

    fun createChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL_PLAYER, "مشغل التكرار", NotificationManager.IMPORTANCE_LOW))
        nm.createNotificationChannel(NotificationChannel(CHANNEL_REMINDERS, "تذكيرات الورد", NotificationManager.IMPORTANCE_DEFAULT))
    }

    fun schedule(context: Context, s: Settings) {
        set(context, KIND_MORNING, s.morningReminder)
        set(context, KIND_NIGHT, s.nightReminder)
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

    fun notify(context: Context, kind: Int) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
            android.os.Build.VERSION.SDK_INT >= 33
        ) return
        val (title, text) = when (kind) {
            KIND_NIGHT -> "التحضير الليلي 🌙" to "اسمع ورد بكرة قبل ما تنام واقرأه ربع ساعة من المصحف."
            else -> "ورد النهارده جاهز ☀️" to "الحفظ الجديد ومراجعة القريب والبعيد مستنيينك."
        }
        val open = PendingIntent.getActivity(
            context, 10 + kind, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_notification)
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
        Reminders.notify(context, intent.getIntExtra("kind", Reminders.KIND_MORNING))
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            Reminders.schedule(context, (context.applicationContext as HosoonApp).settings.value)
        }
    }
}
