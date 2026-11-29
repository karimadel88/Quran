package com.karim.hosoon.ui.screens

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.karim.hosoon.HosoonApp
import com.karim.hosoon.data.Actions
import com.karim.hosoon.data.PAGE_COUNT
import com.karim.hosoon.data.QuranData
import com.karim.hosoon.data.ar
import com.karim.hosoon.data.pagesText
import com.karim.hosoon.plan.Planner
import com.karim.hosoon.today
import com.karim.hosoon.ui.LocalNav
import com.karim.hosoon.ui.Routes
import com.karim.hosoon.ui.ScreenScaffold
import com.karim.hosoon.ui.WithQuran
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

fun dayText(day: Long): String =
    LocalDate.ofEpochDay(day).format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale("ar", "EG")))

fun playerRoute(q: QuranData, fromPage: Int, toPage: Int = fromPage): String {
    val r = q.pagesIndexRange(fromPage, toPage)
    return Routes.player(r.first, r.last)
}

@Composable
fun HomeScreen() {
    val nav = LocalNav.current
    ScreenScaffold(
        title = "الحصون الخمسة",
        subtitle = dayText(today()),
        actions = {
            IconButton(onClick = { nav.navigate("memorized") }) { Icon(Icons.Default.Bookmarks, "المحفوظ") }
            IconButton(onClick = { nav.navigate("settings") }) { Icon(Icons.Default.Settings, "الإعدادات") }
        },
    ) { pad ->
        WithQuran { q -> HomeContent(q, pad) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeContent(q: QuranData, pad: PaddingValues) {
    val nav = LocalNav.current
    val scope = rememberCoroutineScope()
    val settings by HosoonApp.instance.settings.flow.collectAsState()
    val snap = rememberAppSnapshot()
    val t = today()
    val plan = Planner.plan(q, settings, snap.memorized, t, snap.mistakes, snap.tests)
    val log = snap.todayLog
    val streak = Planner.streak(snap.logs, t)

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = pad.calculateTopPadding() + 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("حافظ ${plan.memorizedCount.ar()} من ${PAGE_COUNT.ar()} صفحة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("≈ ${(plan.memorizedCount / 20.0).let { "%.1f".format(Locale("ar"), it) }} جزء", style = MaterialTheme.typography.bodyMedium)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("🔥 ${streak.ar()}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("يوم متواصل", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(progress = { plan.memorizedCount / PAGE_COUNT.toFloat() }, modifier = Modifier.fillMaxWidth().height(8.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("إنجاز النهارده: ${log.doneCount.ar()} من ٥ حصون", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        val next = snap.sessions.firstOrNull()
        if (next != null && (next.nextNewFrom != null || next.nextReviewFrom != null)) {
            item {
                Card(
                    onClick = { nav.navigate(Routes.session(next.id)) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("👳 الحلقة الجاية" + (next.nextDay?.let { " — ${dayText(it)}" } ?: ""), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        next.nextNewFrom?.let { f ->
                            val to = next.nextNewTo ?: f
                            Text("تسميع جديد: ${pagesText((f..to).toList())} (${q.pageSurahNames(f)})")
                        }
                        next.nextReviewFrom?.let { f ->
                            val to = next.nextReviewTo ?: f
                            Text("مراجعة: ${pagesText((minOf(f, to)..maxOf(f, to)).toList())}")
                        }
                    }
                }
            }
        }

        if (plan.finishedQuran && plan.newDoneToday.isEmpty()) {
            item {
                Card { Text("🎉 ما شاء الله! خلصت حفظ المصحف كله. ركّز دلوقتي على المراجعة.", Modifier.padding(16.dp), style = MaterialTheme.typography.titleMedium) }
            }
        }

        // ٥ — الحفظ الجديد (أهم كارت فوق)
        item {
            val first = plan.newPages.firstOrNull()
            FortressCard(
                number = 5, title = "الحفظ الجديد",
                hint = "ربع ساعة على الأقل مع تكرار كتير. كرر كل آية لحد ما تثبت، وبعدين اربطها باللي قبلها.",
                body = if (first == null) "مفيش صفحات جديدة" else "${pagesText(plan.newPages)} — ${q.pageSurahNames(first)}",
                checks = listOf(Check("خلصت ورد الحفظ", log.newMemo) { v -> scope.launch { Actions.updateDay { it.copy(newMemo = v) } } }),
            ) {
                if (first != null) {
                    ActionChip("كرر", Icons.Default.Repeat) { nav.navigate(playerRoute(q, first, plan.newPages.last())) }
                    ActionChip("اقرأ", Icons.AutoMirrored.Filled.MenuBook) { nav.navigate(Routes.mushaf(first)) }
                    ActionChip("سجّل", Icons.Default.Mic) { nav.navigate(Routes.record(first)) }
                    ActionChip("إخفاء تدريجي", Icons.Default.VisibilityOff) { nav.navigate(Routes.hide(first)) }
                    val pending = plan.newPages.filter { it !in snap.memorizedSet }
                    if (pending.isNotEmpty()) {
                        Button(onClick = {
                            scope.launch {
                                Actions.setMemorized(pending, true)
                                Actions.updateDay { it.copy(newMemo = true) }
                            }
                        }) {
                            Icon(Icons.Default.Check, null); Spacer(Modifier.width(4.dp)); Text("حفظتها")
                        }
                    }
                }
            }
        }

        // ١ — القراءة والاستماع
        item {
            FortressCard(
                number = 1, title = "القراءة والاستماع",
                hint = "حزب كل يوم قراءة أو استماع، عشان لسانك وودنك يتعودوا على القرآن (ختمة كل شهرين).",
                body = "الحزب ${plan.readingHizbs.joinToString("، ") { it.ar() }} — ${pagesText(plan.readingPages.toList())}",
                checks = listOf(Check("قريت / سمعت الحزب", log.reading) { v -> scope.launch { Actions.setReadingDone(v) } }),
            ) {
                ActionChip("اقرأ", Icons.AutoMirrored.Filled.MenuBook) { nav.navigate(Routes.mushaf(plan.readingPages.first)) }
                ActionChip("اسمع", Icons.Default.Headphones) { nav.navigate(playerRoute(q, plan.readingPages.first, plan.readingPages.last) + "&listen=1") }
            }
        }

        // ٢ — التحضير
        item {
            val nightly = plan.prepNightly.firstOrNull()
            FortressCard(
                number = 2, title = "التحضير",
                hint = "أسبوعي: اقرأ صفحات الأسبوع الجاي مرة. ليلي: اسمع ورد بكرة قبل النوم واقرأه ربع ساعة.",
                body = buildString {
                    append("الأسبوع الجاي: ${pagesText(plan.prepWeekly)}")
                    if (nightly != null) append("\nبكرة: ${pagesText(plan.prepNightly)} — ${q.pageSurahNames(nightly)}")
                },
                checks = listOf(
                    Check("التحضير الأسبوعي", log.prepWeekly) { v -> scope.launch { Actions.updateDay { it.copy(prepWeekly = v) } } },
                    Check("التحضير الليلي", log.prepNightly) { v -> scope.launch { Actions.updateDay { it.copy(prepNightly = v) } } },
                ),
            ) {
                if (nightly != null) {
                    ActionChip("اسمع ورد بكرة", Icons.Default.Headphones) { nav.navigate(playerRoute(q, nightly, plan.prepNightly.last())) }
                    ActionChip("اقرأه", Icons.AutoMirrored.Filled.MenuBook) { nav.navigate(Routes.mushaf(nightly)) }
                }
            }
        }

        // ٣ — مراجعة القريب
        item {
            val f = plan.near.firstOrNull()
            FortressCard(
                number = 3, title = "مراجعة القريب",
                hint = "آخر ${settings.nearCount.ar()} صفحة قبل الحفظ الجديد، كل يوم.",
                body = if (f == null) "لسه مفيش محفوظ قديم" else pagesText(plan.near),
                checks = listOf(Check("راجعت القريب", log.nearReview) { v -> scope.launch { Actions.updateDay { it.copy(nearReview = v) } } }),
            ) {
                if (f != null) {
                    ActionChip("راجع", Icons.AutoMirrored.Filled.MenuBook) { nav.navigate(Routes.mushaf(f)) }
                    ActionChip("اختبرني", Icons.Default.Quiz) { nav.navigate(Routes.quiz(0, plan.near.min(), plan.near.max())) }
                    ActionChip("اسمع", Icons.Default.Headphones) { nav.navigate(playerRoute(q, plan.near.min(), plan.near.max()) + "&listen=1") }
                }
            }
        }

        // ٤ — مراجعة البعيد
        item {
            val f = plan.far.firstOrNull()
            FortressCard(
                number = 4, title = "مراجعة البعيد",
                hint = "كل المحفوظ القديم متقسم على ${settings.farCycleDays.ar()} أيام، فتراجعه كله كل دورة.",
                body = if (f == null) "هيظهر هنا لما محفوظك يعدّي ${settings.nearCount.ar()} صفحة" else pagesText(plan.far),
                checks = listOf(Check("راجعت البعيد", log.farReview) { v -> scope.launch { Actions.updateDay { it.copy(farReview = v) } } }),
            ) {
                if (f != null) {
                    ActionChip("راجع", Icons.AutoMirrored.Filled.MenuBook) { nav.navigate(Routes.mushaf(f)) }
                    ActionChip("اختبرني", Icons.Default.Quiz) { nav.navigate(Routes.quiz(0, plan.far.min(), plan.far.max())) }
                }
            }
        }

        if (plan.weakPages.isNotEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("⚠️ صفحات محتاجة تركيز", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Text("فيها أخطاء من الحلقة أو الاختبارات", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            plan.weakPages.take(30).forEach { p ->
                                AssistChip(onClick = { nav.navigate(Routes.mushaf(p)) }, label = { Text("ص ${p.ar()}") })
                            }
                        }
                        Row {
                            ActionChip("أخطائي", Icons.Default.Quiz) { nav.navigate("mistakes") }
                        }
                    }
                }
            }
        }
    }
}

class Check(val label: String, val checked: Boolean, val onChange: (Boolean) -> Unit)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FortressCard(
    number: Int,
    title: String,
    hint: String,
    body: String,
    checks: List<Check>,
    actions: @Composable () -> Unit,
) {
    val done = checks.all { it.checked }
    Card(colors = CardDefaults.cardColors(containerColor = if (done) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary, modifier = Modifier.size(34.dp)) {
                    Column(verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                        if (done) Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.onPrimary)
                        else Text(number.ar(), color = MaterialTheme.colorScheme.onSecondary, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("الحصن ${number.ar()}: $title", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(body, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.Center) { actions() }
            checks.forEach { c ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = c.checked, onCheckedChange = c.onChange)
                    Text(c.label)
                }
            }
        }
    }
}

@Composable
fun ActionChip(label: String, icon: ImageVector, onClick: () -> Unit) {
    AssistChip(onClick = onClick, label = { Text(label) }, leadingIcon = { Icon(icon, null, Modifier.size(18.dp)) })
}
