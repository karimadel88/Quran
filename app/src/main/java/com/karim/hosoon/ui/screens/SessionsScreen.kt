package com.karim.hosoon.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.karim.hosoon.HosoonApp
import com.karim.hosoon.data.Actions
import com.karim.hosoon.data.GRADES
import com.karim.hosoon.data.QuranData
import com.karim.hosoon.data.SheikhSession
import com.karim.hosoon.data.ar
import com.karim.hosoon.data.pagesText
import com.karim.hosoon.today
import com.karim.hosoon.ui.EmptyState
import com.karim.hosoon.ui.LocalNav
import com.karim.hosoon.ui.PageField
import com.karim.hosoon.ui.Routes
import com.karim.hosoon.ui.ScreenScaffold
import com.karim.hosoon.ui.SectionTitle
import com.karim.hosoon.ui.Stepper
import com.karim.hosoon.ui.WithQuran
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate

private fun rangeText(q: QuranData, from: Int?, to: Int?): String? {
    val f = from ?: return null
    val t = to ?: f
    return "${pagesText((minOf(f, t)..maxOf(f, t)).toList())} (${q.pageSurahNames(minOf(f, t))})"
}

@Composable
fun SessionsScreen() {
    val nav = LocalNav.current
    ScreenScaffold(
        title = "الحلقات مع الشيخ",
        fab = {
            ExtendedFloatingActionButton(onClick = { nav.navigate(Routes.session(0)) }, icon = { Icon(Icons.Default.Add, null) }, text = { Text("حلقة جديدة") })
        },
    ) { pad ->
        WithQuran { q ->
            val snap = rememberAppSnapshot()
            val sessions = snap.sessions
            val settings = HosoonApp.instance.settings.flow.collectAsState().value
            val info = com.karim.hosoon.plan.Halaqa.info(settings, sessions, today())
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = pad.calculateTopPadding() + 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            if (settings.sheikhDays.isEmpty()) {
                                Text("حدد أيام الحلقة", style = MaterialTheme.typography.titleLarge)
                                Text("عشان التطبيق يفكّرك بيها ويقسّم الواجب على الأيام اللي قبلها.", style = MaterialTheme.typography.bodyMedium)
                                TextButton(onClick = { nav.navigate("settings") }) { Text("افتح الإعدادات") }
                            } else {
                                Text(
                                    when {
                                        info.isToday && !info.loggedToday -> "النهارده يوم الحلقة"
                                        info.nextDay != null -> "الحلقة الجاية: ${dayText(info.nextDay)}"
                                        else -> "الحلقات"
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                )
                                Text("أيامك: " + com.karim.hosoon.plan.WEEK_DAYS.filter { it.first in settings.sheikhDays }.joinToString("، ") { it.second } +
                                    (if (settings.sheikhName.isNotBlank()) " مع الشيخ ${settings.sheikhName}" else ""),
                                    style = MaterialTheme.typography.bodyMedium)
                                rangeText(q, info.assignmentNew.firstOrNull(), info.assignmentNew.lastOrNull())?.let { Text("هتسمّع: $it", style = MaterialTheme.typography.bodyMedium) }
                                rangeText(q, info.assignmentReview.firstOrNull(), info.assignmentReview.lastOrNull())?.let { Text("هتراجع: $it", style = MaterialTheme.typography.bodyMedium) }
                            }
                        }
                    }
                }
                if (sessions.isEmpty()) {
                    item { EmptyState("لسه مفيش حلقات.\nبعد كل حلقة سجّل سمّعت إيه، وتقدير الشيخ، والأخطاء، والواجب الجاي.") }
                } else {
                    item {
                        val attended = sessions.filter { it.attended }
                        val month = LocalDate.now().withDayOfMonth(1).toEpochDay()
                        val avg = attended.map { it.grade }.average().takeIf { !it.isNaN() }
                        Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest, shape = MaterialTheme.shapes.large) {
                            Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                                Stat(attended.size.ar(), "حلقة")
                                Stat(attended.count { it.day >= month }.ar(), "الشهر ده")
                                Stat(attended.sumOf { it.mistakes }.ar(), "خطأ")
                                Stat(avg?.let { GRADES[Math.round(it).toInt().coerceIn(0, 4)] } ?: "—", "متوسط التقدير")
                            }
                        }
                    }
                }
                items(sessions, key = { it.id }) { s -> SessionCard(q, s) { nav.navigate(Routes.session(s.id)) } }
            }
        }
    }
}

@Composable
private fun Stat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun SessionCard(q: QuranData, s: SheikhSession, onClick: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(dayText(s.day), fontWeight = FontWeight.Bold)
                    if (s.sheikh.isNotBlank()) Text("الشيخ ${s.sheikh}", style = MaterialTheme.typography.bodySmall)
                }
                Text(if (s.attended) GRADES[s.grade.coerceIn(0, 4)] else "غياب",
                    color = if (!s.attended || s.grade >= 3) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold)
            }
            if (s.attended) {
                rangeText(q, s.newFrom, s.newTo)?.let { Text("سمّعت جديد: $it") }
                rangeText(q, s.reviewFrom, s.reviewTo)?.let { Text("مراجعة: $it") }
                Text("أخطاء: ${s.mistakes.ar()} • تنبيهات: ${s.hints.ar()}", style = MaterialTheme.typography.bodySmall)
            }
            if (s.notes.isNotBlank()) Text("📝 ${s.notes}", style = MaterialTheme.typography.bodySmall)
            val nn = rangeText(q, s.nextNewFrom, s.nextNewTo)
            val nr = rangeText(q, s.nextReviewFrom, s.nextReviewTo)
            if (nn != null || nr != null) {
                Spacer(Modifier.height(6.dp))
                Text("الواجب الجاي:", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                nn?.let { Text("جديد: $it") }
                nr?.let { Text("مراجعة: $it") }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SessionEditScreen(id: Long) {
    val nav = LocalNav.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = HosoonApp.instance.db
    var s by remember { mutableStateOf<SheikhSession?>(null) }
    var markMemorized by remember { mutableStateOf(true) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(id) {
        s = if (id != 0L) db.sessions().get(id) else {
            // Prefill from the previous session's assignment.
            val prev = db.sessions().observeAll().first().firstOrNull()
            val st = HosoonApp.instance.settings.value
            SheikhSession(
                nextDay = com.karim.hosoon.plan.Halaqa.nextDay(st, today(), includeFrom = false),
                day = today(),
                sheikh = prev?.sheikh?.takeIf { it.isNotBlank() } ?: HosoonApp.instance.settings.value.sheikhName,
                newFrom = prev?.nextNewFrom, newTo = prev?.nextNewTo,
                reviewFrom = prev?.nextReviewFrom, reviewTo = prev?.nextReviewTo,
            )
        }
    }

    ScreenScaffold(
        title = if (id == 0L) "حلقة جديدة" else "تعديل الحلقة",
        back = true,
        actions = { if (id != 0L) IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Default.Delete, "حذف") } },
    ) { pad ->
        val cur = s
        if (cur == null) return@ScreenScaffold
        WithQuran { q ->
            fun upd(f: (SheikhSession) -> SheikhSession) { s = f(s!!) }
            Column(Modifier.padding(pad).padding(horizontal = 16.dp).verticalScroll(rememberScrollState())) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                    Text("التاريخ:", Modifier.weight(1f))
                    TextButton(onClick = {
                        val d = LocalDate.ofEpochDay(cur.day)
                        DatePickerDialog(context, { _, y, m, dd -> upd { it.copy(day = LocalDate.of(y, m + 1, dd).toEpochDay()) } }, d.year, d.monthValue - 1, d.dayOfMonth).show()
                    }) { Text(dayText(cur.day)) }
                }
                OutlinedTextField(cur.sheikh, { v -> upd { it.copy(sheikh = v) } }, label = { Text("اسم الشيخ") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                    Text("حضرت الحلقة", Modifier.weight(1f))
                    Switch(cur.attended, { v -> upd { it.copy(attended = v) } })
                }

                if (cur.attended) {
                    SectionTitle("سمّعت إيه النهارده")
                    Text("الحفظ الجديد (صفحات):")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PageField("من", cur.newFrom, q, Modifier.weight(1f)) { v -> upd { it.copy(newFrom = v) } }
                        PageField("إلى", cur.newTo, q, Modifier.weight(1f)) { v -> upd { it.copy(newTo = v) } }
                    }
                    Text("المراجعة (صفحات):")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PageField("من", cur.reviewFrom, q, Modifier.weight(1f)) { v -> upd { it.copy(reviewFrom = v) } }
                        PageField("إلى", cur.reviewTo, q, Modifier.weight(1f)) { v -> upd { it.copy(reviewTo = v) } }
                    }
                    SectionTitle("تقييم الشيخ")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GRADES.forEachIndexed { i, g -> FilterChip(selected = cur.grade == i, onClick = { upd { it.copy(grade = i) } }, label = { Text(g) }) }
                    }
                    Stepper("عدد الأخطاء", cur.mistakes, 0..99, { v -> upd { it.copy(mistakes = v) } })
                    Stepper("عدد التنبيهات (الفتح عليك)", cur.hints, 0..99, { v -> upd { it.copy(hints = v) } })
                    Text("💡 تقدر تعلّم مكان الغلطة بالظبط: افتح المصحف، دوس على الآية ← «سجّل خطأ».", style = MaterialTheme.typography.bodySmall)
                    if (cur.newFrom != null) Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(markMemorized, { markMemorized = it })
                        Text("علّم صفحات الجديد «محفوظة» لو مش إعادة")
                    }
                }
                OutlinedTextField(cur.notes, { v -> upd { it.copy(notes = v) } }, label = { Text("ملاحظات الشيخ") }, minLines = 2, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))

                SectionTitle("الواجب للحلقة الجاية")
                Text("هتسمّع جديد (صفحات):")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PageField("من", cur.nextNewFrom, q, Modifier.weight(1f)) { v -> upd { it.copy(nextNewFrom = v) } }
                    PageField("إلى", cur.nextNewTo, q, Modifier.weight(1f)) { v -> upd { it.copy(nextNewTo = v) } }
                }
                Text("هتراجع (صفحات):")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PageField("من", cur.nextReviewFrom, q, Modifier.weight(1f)) { v -> upd { it.copy(nextReviewFrom = v) } }
                    PageField("إلى", cur.nextReviewTo, q, Modifier.weight(1f)) { v -> upd { it.copy(nextReviewTo = v) } }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("ميعاد الحلقة الجاية:", Modifier.weight(1f))
                    TextButton(onClick = {
                        val d = cur.nextDay?.let { LocalDate.ofEpochDay(it) } ?: LocalDate.ofEpochDay(cur.day).plusDays(7)
                        DatePickerDialog(context, { _, y, m, dd -> upd { it.copy(nextDay = LocalDate.of(y, m + 1, dd).toEpochDay()) } }, d.year, d.monthValue - 1, d.dayOfMonth).show()
                    }) { Text(cur.nextDay?.let { dayText(it) } ?: "حدد") }
                }

                Row(Modifier.padding(vertical = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        scope.launch {
                            val toSave = s!!
                            db.sessions().upsert(toSave)
                            com.karim.hosoon.widget.HosoonWidget.refresh(context)
                            val nf = toSave.newFrom
                            if (toSave.attended && markMemorized && nf != null && toSave.grade < 4) {
                                val nt = toSave.newTo ?: nf
                                Actions.setMemorized((minOf(nf, nt)..maxOf(nf, nt)).toList(), true, day = toSave.day - 1)
                            }
                            nav.popBackStack()
                        }
                    }, modifier = Modifier.weight(1f).height(50.dp)) { Text("احفظ") }
                    OutlinedButton(onClick = { nav.popBackStack() }, modifier = Modifier.height(50.dp)) { Text("إلغاء") }
                }
            }
        }
    }

    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("تمسح الحلقة دي؟") },
        confirmButton = { TextButton(onClick = { scope.launch { s?.let { db.sessions().delete(it) }; nav.popBackStack() } }) { Text("امسح") } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("لأ") } },
    )
}
