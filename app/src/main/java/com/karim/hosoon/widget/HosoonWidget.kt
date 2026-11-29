package com.karim.hosoon.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.karim.hosoon.MainActivity
import com.karim.hosoon.R
import com.karim.hosoon.data.ar
import com.karim.hosoon.data.pagesText
import com.karim.hosoon.reminders.TodaySummary
import com.karim.hosoon.ui.screens.dayText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Home-screen widget: today's five fortresses, the streak, new pages and the next session. */
class HosoonWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try { render(context, manager, ids) } finally { pending.finish() }
        }
    }

    companion object {
        private val CHIPS = intArrayOf(R.id.w_f1, R.id.w_f2, R.id.w_f3, R.id.w_f4, R.id.w_f5)

        /** Re-renders every placed widget (call after the user's progress changes). */
        suspend fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, HosoonWidget::class.java))
            if (ids.isNotEmpty()) render(context, manager, ids)
        }

        fun refresh(context: Context) {
            CoroutineScope(Dispatchers.IO).launch { runCatching { updateAll(context.applicationContext) } }
        }

        suspend fun render(context: Context, manager: AppWidgetManager, ids: IntArray) {
            manager.updateAppWidget(ids, buildViews(context))
        }

        suspend fun buildViews(context: Context): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_hosoon)
            val open = PendingIntent.getActivity(
                context, 77, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            views.setOnClickPendingIntent(R.id.widget_root, open)
            val t = runCatching { TodaySummary.load(context) }.getOrNull()
            if (t == null) {
                views.setTextViewText(R.id.w_streak, "")
                views.setTextViewText(R.id.w_new, "افتح التطبيق وابدأ خطتك")
                views.setTextViewText(R.id.w_sub, "")
            } else {
                val count = t.done.count { it }
                views.setTextViewText(R.id.w_title, if (count == 5) "القلعة كاملة النهارده" else "${count.ar()} من ٥ حصون")
                views.setTextViewText(R.id.w_streak, "🔥 ${t.streak.ar()}")
                t.done.forEachIndexed { i, d ->
                    views.setInt(CHIPS[i], "setBackgroundResource", if (d) R.drawable.widget_chip_done else R.drawable.widget_chip_todo)
                    views.setTextColor(CHIPS[i], if (d) 0xFFFFFFFF.toInt() else 0xFFD9D3C4.toInt())
                }
                val first = t.plan.newPages.firstOrNull()
                views.setTextViewText(
                    R.id.w_new,
                    when {
                        t.plan.assignmentDone && t.plan.newDoneToday.isEmpty() -> "الجديد: خلصت واجب الحلقة، راجعه"
                        first == null -> "الجديد: ركّز النهارده على المراجعة"
                        else -> "الجديد: ${pagesText(t.plan.newPages)} • ${t.quran.pageSurahNames(first)}" + if (t.done[4]) " ✓" else ""
                    },
                )
                val h = t.halaqa
                views.setTextViewText(
                    R.id.w_sub,
                    when {
                        h.isToday && !h.loggedToday -> "النهارده يوم الحلقة" + if (t.assignmentText.isNotBlank()) " • ${t.assignmentText}" else ""
                        h.isTomorrow -> "بكرة الحلقة" + if (t.assignmentText.isNotBlank()) " • ${t.assignmentText}" else ""
                        h.nextDay != null -> "الحلقة الجاية: ${dayText(h.nextDay)}"
                        else -> "القريب: ${pagesText(t.plan.near)}"
                    },
                )
            }
            return views
        }
    }
}
