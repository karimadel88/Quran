package com.karim.hosoon.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karim.hosoon.HosoonApp
import com.karim.hosoon.data.Actions
import com.karim.hosoon.data.DayLog
import com.karim.hosoon.data.GRADES
import com.karim.hosoon.data.QuranData
import com.karim.hosoon.data.ar
import com.karim.hosoon.data.pagesText
import com.karim.hosoon.motivation.ALL_DONE_LINES
import com.karim.hosoon.motivation.BADGES
import com.karim.hosoon.motivation.FORTRESS_CHEERS
import com.karim.hosoon.motivation.computeStats
import com.karim.hosoon.motivation.reminderOfDay
import com.karim.hosoon.motivation.reminderText
import com.karim.hosoon.plan.DailyPlan
import com.karim.hosoon.plan.Halaqa
import com.karim.hosoon.plan.HalaqaInfo
import com.karim.hosoon.plan.Planner
import com.karim.hosoon.plan.WEEK_DAYS
import com.karim.hosoon.plan.dayOfWeek
import com.karim.hosoon.today
import com.karim.hosoon.ui.Citadel
import com.karim.hosoon.ui.Limestone
import com.karim.hosoon.ui.LocalNav
import com.karim.hosoon.ui.Night
import com.karim.hosoon.ui.NightSoft
import com.karim.hosoon.ui.QuranFont
import com.karim.hosoon.ui.Routes
import com.karim.hosoon.ui.Saffron
import com.karim.hosoon.ui.TowerGlyph
import com.karim.hosoon.ui.Turquoise
import com.karim.hosoon.ui.WithQuran
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val AR = Locale("ar", "EG")

fun dayText(day: Long): String =
    LocalDate.ofEpochDay(day).format(DateTimeFormatter.ofPattern("EEEE d MMMM", AR))

fun hijriText(day: Long): String = runCatching {
    HijrahDate.from(LocalDate.ofEpochDay(day)).format(DateTimeFormatter.ofPattern("d MMMM y", AR)) + " هـ"
}.getOrDefault("")

fun playerRoute(q: QuranData, fromPage: Int, toPage: Int = fromPage): String {
    val r = q.pagesIndexRange(fromPage, toPage)
    return Routes.player(r.first, r.last)
}

@Composable
fun HomeScreen() {
    WithQuran { q -> HomeContent(q) }
}

private val FORTRESS_NAMES = listOf("القراءة", "التحضير", "القريب", "البعيد", "الجديد")

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeContent(q: QuranData) {
    val nav = LocalNav.current
    val scope = rememberCoroutineScope()
    val repo = HosoonApp.instance.settings
    val settings by repo.flow.collectAsState()
    val snap = rememberAppSnapshot()
    val t = today()
    val halaqa = Halaqa.info(settings, snap.sessions, t)
    val plan = Planner.plan(q, settings, snap.memorized, t, snap.mistakes, snap.tests, halaqa)
    val log = snap.todayLog
    val streak = Planner.streak(snap.logs, t)
    val done = listOf(log.reading, log.prepWeekly || log.prepNightly, log.nearReview || plan.near.isEmpty(), log.farReview || plan.far.isEmpty(), log.newMemo)
    val snackbar = remember { SnackbarHostState() }
    var expanded by rememberSaveable { mutableIntStateOf(if (!log.newMemo) 5 else 0) }

    fun cheer(fortress: Int, nowDone: Boolean) {
        if (!nowDone) return
        scope.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar(FORTRESS_CHEERS[fortress]!!.random()) }
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(contentPadding = PaddingValues(bottom = 28.dp)) {
            item { NightHeader(q, settings.userName, t, done, streak, nav::navigate) }

            item { HalaqaPanel(q, halaqa, t, plan) }

            if (settings.hadithEnabled) item { DailyHadithBlock(snap, t) }

            item {
                SectionHeading("ورد النهارده", trailing = "${done.count { it }.ar()} من ٥")
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
                ) {
                    Column {
                        FortressRows(q, plan, log, done, expanded, { expanded = if (expanded == it) 0 else it }, scope, ::cheer)
                    }
                }
            }

            item { DailyReminderBlock(q, t) }

            item { WeekStrip(snap.logs, settings.sheikhDays, t) }

            if (plan.weakPages.isNotEmpty()) item {
                SectionHeading("محتاجة تركيز")
                Column(Modifier.padding(horizontal = 16.dp)) {
                    Text("صفحات فيها أخطاء من الحلقة أو الاختبارات. راجعها قبل البعيد.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        plan.weakPages.take(24).forEach { p ->
                            AssistChip(onClick = { nav.navigate(Routes.mushaf(p)) }, label = { Text("ص ${p.ar()}") },
                                colors = AssistChipDefaults.assistChipColors(containerColor = MaterialTheme.colorScheme.errorContainer))
                        }
                        AssistChip(onClick = { nav.navigate("mistakes") }, label = { Text("كل أخطائي") })
                    }
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(16.dp)) { data ->
            Snackbar(containerColor = Night, contentColor = Color.White, shape = MaterialTheme.shapes.medium) {
                Text(data.visuals.message, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }

    Celebrations(q, settings, snap, log, streak, t)
}

@Composable
private fun NightHeader(q: QuranData, name: String, t: Long, done: List<Boolean>, streak: Int, navigate: (String) -> Unit) {
    val hour = LocalTime.now().hour
    val greeting = when (hour) {
        in 3..11 -> "صباح الخير"
        in 12..16 -> "نهارك سعيد"
        else -> "مساء الخير"
    } + if (name.isNotBlank()) " يا $name" else ""
    val count = done.count { it }
    Column(
        Modifier.fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Night, NightSoft)))
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(top = 8.dp, bottom = 14.dp),
    ) {
        Row(Modifier.padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(greeting, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                Text("${dayText(t)} • ${hijriText(t)}", style = MaterialTheme.typography.bodySmall, color = Limestone)
            }
            IconButton(onClick = { navigate("achievements") }) { Icon(Icons.Default.EmojiEvents, "إنجازاتي", tint = Saffron) }
            IconButton(onClick = { navigate("settings") }) { Icon(Icons.Default.Settings, "الإعدادات", tint = Limestone) }
        }
        Spacer(Modifier.height(18.dp))
        Citadel(done, streak, Modifier.padding(horizontal = 8.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
            FORTRESS_NAMES.forEachIndexed { i, n ->
                Text(n, Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall,
                    color = if (done[i]) Saffron else Limestone.copy(alpha = 0.7f))
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            when {
                count == 5 -> "القلعة كاملة النهارده، ما شاء الله"
                count == 0 && streak > 0 -> "سلسلتك ${streak.ar()} يوم. ابدأ بحصن واحد عشان متتكسرش"
                count == 0 -> "ابدأ ببرج واحد، والباقي هيمشي"
                else -> "${count.ar()} من ٥ حصون اتبنت. فاضل ${(5 - count).ar()}"
            },
            Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
        )
    }
}

@Composable
private fun SectionHeading(text: String, trailing: String? = null) {
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 10.dp), verticalAlignment = Alignment.Bottom) {
        Text(text, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        if (trailing != null) Text(trailing, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HalaqaPanel(q: QuranData, h: HalaqaInfo, t: Long, plan: DailyPlan) {
    val nav = LocalNav.current
    val showToday = h.isToday && !h.loggedToday
    val title: String
    val body = mutableListOf<String>()
    when {
        showToday -> title = "النهارده يوم الحلقة"
        h.loggedToday -> title = "سجّلت حلقة النهارده" + (h.latest?.takeIf { it.attended }?.let { " — ${GRADES[it.grade.coerceIn(0, 4)]}" } ?: "")
        h.isTomorrow -> title = "بكرة الحلقة"
        h.nextDay != null -> title = "الحلقة الجاية ${dayText(h.nextDay)}"
        else -> return
    }
    if (h.assignmentNew.isNotEmpty()) body += "تسميع: ${pagesText(h.assignmentNew)} — ${q.pageSurahNames(h.assignmentNew.first())}"
    if (h.assignmentReview.isNotEmpty()) body += "مراجعة: ${pagesText(h.assignmentReview)}"
    if (body.isEmpty() && !h.loggedToday) body += "سجّل الحلقة بعد ما تخلص عشان الواجب الجاي يظهر هنا."
    val urgent = showToday || h.isTomorrow
    Surface(
        color = if (urgent) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp).fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onTertiaryContainer)
            body.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
            if (plan.fromAssignment && !h.loggedToday) {
                Text(
                    if (plan.assignmentDone) "حفظت واجب الحلقة كله، فاضل تراجعه." else "الحفظ الجديد متقسم على الأيام اللي قبل الحلقة.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            val all = (h.assignmentNew + h.assignmentReview).distinct().sorted()
            FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (all.isNotEmpty() && !h.loggedToday) {
                    QuietChip("راجع الواجب", Icons.AutoMirrored.Filled.MenuBook) { nav.navigate(Routes.mushaf(all.first())) }
                    QuietChip("اختبرني فيه", Icons.Default.Quiz) { nav.navigate(Routes.quiz(0, all.first(), all.last())) }
                }
                if (showToday) QuietChip("سجّل الحلقة", Icons.Default.Check) { nav.navigate(Routes.session(0)) }
            }
        }
    }
}

@Composable
private fun FortressRows(
    q: QuranData,
    plan: DailyPlan,
    log: DayLog,
    done: List<Boolean>,
    expanded: Int,
    onExpand: (Int) -> Unit,
    scope: kotlinx.coroutines.CoroutineScope,
    cheer: (Int, Boolean) -> Unit,
) {
    val nav = LocalNav.current
    val first = plan.newPages.firstOrNull()
    val newDetail = when {
        plan.assignmentDone && plan.newDoneToday.isEmpty() -> "خلصت واجب الحلقة"
        first == null -> "مفيش صفحات جديدة"
        else -> "${pagesText(plan.newPages)} • ${q.pageSurahNames(first)}"
    }
    val nightly = plan.prepNightly.firstOrNull()

    // ١ القراءة
    FortressRow(1, "القراءة والاستماع", "الحزب ${plan.readingHizbs.joinToString("، ") { it.ar() }} • ${pagesText(plan.readingPages.toList())}",
        "حزب كل يوم قراءة أو استماع، فتختم كل شهرين ولسانك يتعود.", done[0], expanded == 1, { onExpand(1) },
        onToggle = { v -> scope.launch { Actions.setReadingDone(v) }; cheer(1, v) }) {
        QuietChip("اقرأ", Icons.AutoMirrored.Filled.MenuBook) { nav.navigate(Routes.mushaf(plan.readingPages.first)) }
        QuietChip("اسمع", Icons.Default.Headphones) { nav.navigate(playerRoute(q, plan.readingPages.first, plan.readingPages.last) + "&listen=1") }
    }
    RowDivider()
    // ٢ التحضير
    FortressRow(2, "التحضير", if (nightly != null) "بكرة: ${pagesText(plan.prepNightly)} • ${q.pageSurahNames(nightly)}" else "الأسبوع الجاي: ${pagesText(plan.prepWeekly)}",
        "بالليل اسمع ورد بكرة واقرأه ربع ساعة. ومرة في الأسبوع اقرأ صفحات الأسبوع الجاي (${pagesText(plan.prepWeekly)}).",
        done[1], expanded == 2, { onExpand(2) },
        onToggle = { v -> scope.launch { Actions.updateDay { it.copy(prepNightly = v) } }; cheer(2, v) }) {
        if (nightly != null) {
            QuietChip("اسمع ورد بكرة", Icons.Default.Headphones) { nav.navigate(playerRoute(q, nightly, plan.prepNightly.last())) }
            QuietChip("اقرأه", Icons.AutoMirrored.Filled.MenuBook) { nav.navigate(Routes.mushaf(nightly)) }
        }
        QuietChip(if (log.prepWeekly) "الأسبوعي ✓" else "خلصت الأسبوعي", Icons.Default.Check) { scope.launch { Actions.updateDay { it.copy(prepWeekly = !log.prepWeekly) } } }
    }
    RowDivider()
    // ٣ القريب
    FortressRow(3, "مراجعة القريب", if (plan.near.isEmpty()) "هيبدأ لما تحفظ أول صفحة" else pagesText(plan.near),
        "آخر صفحات حفظتها، كل يوم، عشان الجديد يثبت.", done[2], expanded == 3, { onExpand(3) },
        enabled = plan.near.isNotEmpty(),
        onToggle = { v -> scope.launch { Actions.updateDay { it.copy(nearReview = v) } }; cheer(3, v) }) {
        if (plan.near.isNotEmpty()) {
            QuietChip("راجع", Icons.AutoMirrored.Filled.MenuBook) { nav.navigate(Routes.mushaf(plan.near.first())) }
            QuietChip("اختبرني", Icons.Default.Quiz) { nav.navigate(Routes.quiz(0, plan.near.min(), plan.near.max())) }
            QuietChip("اسمع", Icons.Default.Headphones) { nav.navigate(playerRoute(q, plan.near.min(), plan.near.max()) + "&listen=1") }
        }
    }
    RowDivider()
    // ٤ البعيد
    FortressRow(4, "مراجعة البعيد", if (plan.far.isEmpty()) "هيبدأ لما محفوظك يكبر" else pagesText(plan.far),
        "المحفوظ القديم متقسم على أيام الدورة، فبتراجعه كله كل دورة.", done[3], expanded == 4, { onExpand(4) },
        enabled = plan.far.isNotEmpty(),
        onToggle = { v -> scope.launch { Actions.updateDay { it.copy(farReview = v) } }; cheer(4, v) }) {
        if (plan.far.isNotEmpty()) {
            QuietChip("راجع", Icons.AutoMirrored.Filled.MenuBook) { nav.navigate(Routes.mushaf(plan.far.first())) }
            QuietChip("اختبرني", Icons.Default.Quiz) { nav.navigate(Routes.quiz(0, plan.far.min(), plan.far.max())) }
        }
    }
    RowDivider()
    // ٥ الجديد
    FortressRow(5, "الحفظ الجديد" + if (plan.fromAssignment) " • من واجب الشيخ" else "", newDetail,
        "ربع ساعة على الأقل. كرر كل آية لحد ما تثبت، وبعدين اربطها باللي قبلها.", done[4], expanded == 5, { onExpand(5) },
        onToggle = { v -> scope.launch { Actions.updateDay { it.copy(newMemo = v) } }; cheer(5, v) }) {
        if (first != null) {
            QuietChip("كرر", Icons.Default.Repeat) { nav.navigate(playerRoute(q, first, plan.newPages.last())) }
            QuietChip("اقرأ", Icons.AutoMirrored.Filled.MenuBook) { nav.navigate(Routes.mushaf(first)) }
            QuietChip("سجّل", Icons.Default.Mic) { nav.navigate(Routes.record(first)) }
            QuietChip("إخفاء تدريجي", Icons.Default.VisibilityOff) { nav.navigate(Routes.hide(first)) }
            val pending = plan.newPages.filter { p -> plan.newDoneToday.none { it == p } }
            if (pending.isNotEmpty()) Button(onClick = {
                scope.launch { Actions.setMemorized(pending, true); Actions.updateDay { it.copy(newMemo = true) } }
                cheer(5, true)
            }) { Text("حفظتها") }
        }
    }
}

@Composable
private fun RowDivider() = HorizontalDivider(Modifier.padding(start = 64.dp, end = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FortressRow(
    number: Int,
    title: String,
    detail: String,
    hint: String,
    done: Boolean,
    expanded: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true,
    onToggle: (Boolean) -> Unit,
    actions: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.width(36.dp)) { TowerGlyph(done) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("${number.ar()}. $title", style = MaterialTheme.typography.titleMedium,
                    color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
                Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = if (expanded) 4 else 1)
            }
            CheckStone(done, enabled) { onToggle(!done) }
        }
        AnimatedVisibility(expanded) {
            Column(Modifier.padding(start = 48.dp, top = 8.dp)) {
                Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) { actions() }
            }
        }
    }
}

@Composable
private fun CheckStone(done: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val shape = CircleShape
    Box(
        Modifier.size(40.dp).clip(shape)
            .then(if (done) Modifier.background(Turquoise) else Modifier.border(1.6.dp, MaterialTheme.colorScheme.outline, shape))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (done) Icon(Icons.Default.Check, "خلص", tint = Color.White)
    }
}

@Composable
fun QuietChip(label: String, icon: ImageVector, onClick: () -> Unit) {
    AssistChip(
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = { Icon(icon, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.secondary) },
        border = AssistChipDefaults.assistChipBorder(true, borderColor = MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(50),
    )
}

/** Kept for other screens. */
@Composable
fun ActionChip(label: String, icon: ImageVector, onClick: () -> Unit) = QuietChip(label, icon, onClick)

@Composable
private fun DailyHadithBlock(snap: AppSnapshot, t: Long) {
    val nav = LocalNav.current
    val d = com.karim.hosoon.data.HadithRepository.data.collectAsState().value ?: return
    val (h, doneToday) = todaysHadith(d, snap.hadiths, t)
    Surface(
        onClick = { nav.navigate("hadith?pos=${h?.order ?: -1}") },
        color = Color.Transparent,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp).fillMaxWidth(),
    ) {
        Column(Modifier.background(Brush.verticalGradient(listOf(NightSoft, Night))).padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("حديث اليوم", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, color = Saffron)
                Text("${snap.hadiths.size.ar()} من ${d.hadiths.size.ar()}", style = MaterialTheme.typography.labelMedium, color = Limestone)
            }
            if (h == null) {
                Text("ما شاء الله، حفظت كل الأحاديث. راجعها من قايمة الأحاديث.", style = MaterialTheme.typography.bodyLarge, color = Color.White)
                return@Column
            }
            Text(
                "صحيح البخاري ${h.bukhari.ar()}" + (h.categories.firstOrNull()?.let { " • $it" } ?: ""),
                style = MaterialTheme.typography.labelMedium, color = Limestone,
            )
            Text(
                "«${h.title}»",
                Modifier.padding(vertical = 10.dp),
                style = TextStyle(fontFamily = QuranFont, fontSize = 24.sp, lineHeight = 46.sp),
                color = Color.White, maxLines = 4,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (doneToday) {
                    Icon(Icons.Default.Check, null, tint = Saffron)
                    Text("  حفظته النهارده. راجعه بالليل، وبكرة حديث جديد.", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = Limestone)
                } else {
                    Text("اقرأ الشرح واحفظه بالإخفاء التدريجي.", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = Limestone)
                    Button(
                        onClick = { nav.navigate("hadith?pos=${h.order}") },
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = Saffron, contentColor = Night),
                    ) { Text("احفظه") }
                }
            }
        }
    }
}

@Composable
private fun DailyReminderBlock(q: QuranData, t: Long) {
    val r = reminderOfDay(t)
    val (text, source) = reminderText(q, r)
    val note = when (r) {
        is com.karim.hosoon.motivation.Reminder.AyahRef -> r.note
        is com.karim.hosoon.motivation.Reminder.Hadith -> r.note
    }
    SectionHeading("زاد اليوم")
    Row(Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Min)) {
        Box(Modifier.width(3.dp).fillMaxHeight().background(Saffron))
        Column(Modifier.padding(start = 14.dp)) {
            Text(text, style = TextStyle(fontFamily = QuranFont, fontSize = 22.sp, lineHeight = 42.sp), color = MaterialTheme.colorScheme.onSurface)
            Text(source, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
            Text(note, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun WeekStrip(logs: List<DayLog>, sheikhDays: Set<Int>, t: Long) {
    // Week starts on Saturday.
    val offset = (dayOfWeek(t) - 6 + 7) % 7
    val start = t - offset
    val byDay = logs.associateBy { it.day }
    SectionHeading("الأسبوع ده")
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        WEEK_DAYS.forEachIndexed { i, (iso, name) ->
            val d = start + i
            val count = byDay[d]?.doneCount ?: 0
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(name.take(3).let { if (name == "الاتنين") "اتنين" else it }, style = MaterialTheme.typography.labelSmall,
                    color = if (d == t) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                Box(Modifier.padding(top = 4.dp).size(38.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        progress = { count / 5f }, modifier = Modifier.size(36.dp), strokeWidth = 4.dp,
                        color = Turquoise, trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    )
                    Text(LocalDate.ofEpochDay(d).dayOfMonth.ar(), style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (d == t) FontWeight.Bold else FontWeight.Normal,
                        color = if (d > t) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface)
                }
                Box(Modifier.padding(top = 3.dp).size(6.dp).clip(CircleShape).background(if (iso in sheikhDays) Saffron else Color.Transparent))
            }
        }
    }
    if (sheikhDays.isNotEmpty()) Row(Modifier.padding(start = 20.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(Saffron))
        Text("  أيام الحلقة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Celebrations(q: QuranData, s: com.karim.hosoon.data.Settings, snap: AppSnapshot, log: DayLog, streak: Int, t: Long) {
    val repo = HosoonApp.instance.settings
    if (log.doneCount >= 5 && s.celebratedDay != t) {
        CelebrationDialog(
            title = "القلعة كاملة",
            line = remember(t) { ALL_DONE_LINES.random() },
            streak = streak,
            onDismiss = { repo.update { it.copy(celebratedDay = t) } },
        )
        return
    }
    if (!s.onboarded) return
    val stats = computeStats(q, snap.memorized, snap.logs, snap.sessions, snap.mistakes, snap.correctAnswers, t, snap.hadiths.size)
    val fresh = BADGES.filter { it.earned(stats) && it.id !in s.seenBadges }
    if (fresh.isNotEmpty()) {
        BadgeDialog(fresh) { repo.update { it.copy(seenBadges = it.seenBadges + fresh.map { b -> b.id }) } }
    }
}

@Composable
private fun CelebrationDialog(title: String, line: String, streak: Int, onDismiss: () -> Unit) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = Night) {
            Column(Modifier.padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Citadel(List(5) { true }, streak, Modifier.padding(horizontal = 12.dp), height = 150.dp)
                Text(title, Modifier.padding(top = 16.dp), style = MaterialTheme.typography.headlineMedium, color = Saffron)
                Text(line, Modifier.padding(horizontal = 24.dp, vertical = 8.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge, color = Color.White)
                if (streak > 1) Text("سلسلتك: ${streak.ar()} يوم", style = MaterialTheme.typography.labelLarge, color = Limestone)
                Button(onClick = onDismiss, modifier = Modifier.padding(top = 16.dp)) { Text("الحمد لله") }
            }
        }
    }
}

@Composable
private fun BadgeDialog(badges: List<com.karim.hosoon.motivation.Badge>, onDismiss: () -> Unit) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerLowest) {
            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (badges.size == 1) "وسام جديد" else "${badges.size.ar()} أوسمة جديدة", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(12.dp))
                badges.take(6).forEach { b ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        BadgeMedal(b.kind, true, Modifier.size(48.dp))
                        Column(Modifier.padding(start = 12.dp)) {
                            Text(b.title, style = MaterialTheme.typography.titleMedium)
                            Text(b.desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Button(onClick = onDismiss, modifier = Modifier.padding(top = 12.dp)) { Text("كمّل") }
            }
        }
    }
}
