package com.karim.hosoon.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.karim.hosoon.HosoonApp
import com.karim.hosoon.data.DayLog
import com.karim.hosoon.data.MemorizedPage
import com.karim.hosoon.data.Mistake
import com.karim.hosoon.data.SheikhSession
import com.karim.hosoon.data.TestResult
import com.karim.hosoon.today

class AppSnapshot(
    val memorized: List<MemorizedPage>,
    val todayLog: DayLog,
    val logs: List<DayLog>,
    val mistakes: List<Mistake>,
    val tests: List<TestResult>,
    val sessions: List<SheikhSession>,
    val correctAnswers: Int,
    val hadiths: List<com.karim.hosoon.data.MemorizedHadith> = emptyList(),
) {
    val memorizedSet: Set<Int> = memorized.map { it.page }.toSet()
}

@Composable
fun rememberAppSnapshot(): AppSnapshot {
    val db = HosoonApp.instance.db
    val t = today()
    val memorizedFlow = remember { db.memorized().observeAll() }
    val todayFlow = remember(t) { db.dayLog().observe(t) }
    val logsFlow = remember(t) { db.dayLog().observeSince(t - 400) }
    val mistakesFlow = remember { db.mistakes().observeAll() }
    val testsFlow = remember(t) { db.tests().observeSince(System.currentTimeMillis() - 14L * 24 * 3600 * 1000) }
    val sessionsFlow = remember { db.sessions().observeAll() }
    val memorized by memorizedFlow.collectAsState(emptyList())
    val todayLog by todayFlow.collectAsState(null)
    val logs by logsFlow.collectAsState(emptyList())
    val mistakes by mistakesFlow.collectAsState(emptyList())
    val tests by testsFlow.collectAsState(emptyList())
    val sessions by sessionsFlow.collectAsState(emptyList())
    val correctFlow = remember { db.tests().observeCorrectCount() }
    val correct by correctFlow.collectAsState(0)
    val hadithFlow = remember { db.hadiths().observeAll() }
    val hadiths by hadithFlow.collectAsState(emptyList())
    return AppSnapshot(memorized, todayLog ?: DayLog(t), logs, mistakes, tests, sessions, correct, hadiths)
}
