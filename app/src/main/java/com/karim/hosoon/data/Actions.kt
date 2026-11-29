package com.karim.hosoon.data

import com.karim.hosoon.HosoonApp
import com.karim.hosoon.today

/** Small write helpers shared by screens. */
object Actions {
    private val db get() = HosoonApp.instance.db

    suspend fun setMemorized(pages: List<Int>, memorized: Boolean, day: Long = today()) {
        if (memorized) db.memorized().insertAll(pages.map { MemorizedPage(it, System.currentTimeMillis(), day) })
        else db.memorized().deletePages(pages)
        com.karim.hosoon.widget.HosoonWidget.refresh(HosoonApp.instance)
    }

    suspend fun updateDay(day: Long = today(), f: (DayLog) -> DayLog) {
        val cur = db.dayLog().get(day) ?: DayLog(day)
        db.dayLog().upsert(f(cur))
        com.karim.hosoon.widget.HosoonWidget.refresh(HosoonApp.instance)
    }

    /** Marks the reading fortress done/undone and moves the reading position. */
    suspend fun setReadingDone(done: Boolean) {
        val repo = HosoonApp.instance.settings
        val t = today()
        repo.update { s ->
            when {
                done && s.readingAdvancedDay != t ->
                    s.copy(readingHizb = com.karim.hosoon.plan.Planner.wrapHizb(s.readingHizb + s.readingHizbsPerDay), readingAdvancedDay = t)
                !done && s.readingAdvancedDay == t ->
                    s.copy(readingHizb = com.karim.hosoon.plan.Planner.wrapHizb(s.readingHizb - s.readingHizbsPerDay), readingAdvancedDay = -1)
                else -> s
            }
        }
        updateDay(t) { it.copy(reading = done) }
    }
}
