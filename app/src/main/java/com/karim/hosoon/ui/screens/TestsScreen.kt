package com.karim.hosoon.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.collectAsState
import com.karim.hosoon.HosoonApp
import com.karim.hosoon.data.Ayah
import com.karim.hosoon.data.Mistake
import com.karim.hosoon.data.PAGE_COUNT
import com.karim.hosoon.data.QuranData
import com.karim.hosoon.data.TestResult
import com.karim.hosoon.data.ar
import com.karim.hosoon.data.firstLetter
import com.karim.hosoon.ui.EmptyState
import com.karim.hosoon.ui.LocalNav
import com.karim.hosoon.ui.PageField
import com.karim.hosoon.ui.QuranFont
import com.karim.hosoon.ui.Routes
import com.karim.hosoon.ui.ScreenScaffold
import com.karim.hosoon.ui.SectionTitle
import com.karim.hosoon.ui.WithQuran
import kotlinx.coroutines.launch

const val KIND_COMPLETE = 0
const val KIND_NEXT = 1
const val KIND_SURAH = 2
const val KIND_PAGE = 3
const val KIND_HIDE = 4

private val QUIZ_KINDS = listOf(
    Triple(KIND_COMPLETE, "كمّل الآية", "يظهر لك أول الآية وأنت تكمّلها من حفظك"),
    Triple(KIND_NEXT, "إيه الآية اللي بعدها؟", "عشان تربط الآيات ببعض"),
    Triple(KIND_SURAH, "الآية دي في أنهي سورة؟", "مفيد جدًا للمتشابهات"),
    Triple(KIND_PAGE, "الآية دي في صفحة كام؟", "عشان تثبّت مكان الآية في المصحف"),
)

@Composable
fun TestsScreen() {
    val nav = LocalNav.current
    ScreenScaffold(title = "اختبر نفسك") { pad ->
        WithQuran { q ->
            val snap = rememberAppSnapshot()
            var allMemorized by rememberSaveable { mutableStateOf(true) }
            var from by rememberSaveable { mutableStateOf<Int?>(null) }
            var to by rememberSaveable { mutableStateOf<Int?>(null) }
            val f = if (allMemorized) 0 else (from ?: 0)
            val t = if (allMemorized) 0 else (to ?: from ?: 0)
            val ready = if (allMemorized) snap.memorized.isNotEmpty() else from != null
            val recent = snap.tests
            Column(Modifier.padding(pad).padding(horizontal = 16.dp).verticalScroll(rememberScrollState())) {
                if (recent.isNotEmpty()) {
                    Card(Modifier.fillMaxWidth().padding(top = 12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                        val pct = recent.count { it.correct } * 100 / recent.size
                        Text("آخر أسبوعين: ${recent.size.ar()} سؤال • نسبة الصح ${pct.ar()}٪", Modifier.padding(16.dp), fontWeight = FontWeight.Bold)
                    }
                }
                SectionTitle("هتختبر نفسك في إيه؟")
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    SegmentedButton(allMemorized, { allMemorized = true }, SegmentedButtonDefaults.itemShape(0, 2)) { Text("كل المحفوظ") }
                    SegmentedButton(!allMemorized, { allMemorized = false }, SegmentedButtonDefaults.itemShape(1, 2)) { Text("صفحات معينة") }
                }
                if (!allMemorized) Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PageField("من صفحة", from, q, Modifier.weight(1f)) { from = it }
                    PageField("إلى صفحة", to, q, Modifier.weight(1f)) { to = it }
                }
                if (allMemorized && snap.memorized.isEmpty()) {
                    Text("لسه معلّمتش صفحات محفوظة. علّمها من «المحفوظ» أو اختار صفحات معينة.", color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp))
                }
                SectionTitle("الاختبارات")
                val icons = listOf(Icons.Default.Edit, Icons.Default.FormatListNumbered, Icons.Default.Layers, Icons.Default.FindInPage)
                QUIZ_KINDS.forEachIndexed { i, (kind, title, desc) ->
                    TestCard(title, desc, icons[i], enabled = ready) { nav.navigate(Routes.quiz(kind, f, t)) }
                }
                TestCard("الإخفاء التدريجي", "الصفحة بتختفي كلمة كلمة لحد ما تسمّعها من غير ما تبص", Icons.Default.VisibilityOff, enabled = true) {
                    val p = if (!allMemorized && from != null) from!! else snap.memorized.maxByOrNull { it.memorizedAt }?.page ?: HosoonApp.instance.settings.value.lastPage
                    nav.navigate(Routes.hide(p))
                }
                TestCard("أخطائي", "راجع الكلمات اللي غلطت فيها عند الشيخ أو في الاختبارات", Icons.Default.Report, enabled = true) { nav.navigate("mistakes") }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun TestCard(title: String, desc: String, icon: ImageVector, enabled: Boolean, onClick: () -> Unit) {
    Card(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text(desc, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

private data class Question(
    val ayah: Ayah,
    val context: String?,
    val prompt: String,
    val reveal: String,
    /** Null = self graded. */
    val options: List<String>?,
    val answer: String,
)

private fun preview(text: String, n: Int = 7): String {
    val w = text.split(' ')
    return if (w.size <= n) text else w.take(n).joinToString(" ") + " …"
}

private fun buildQuestions(q: QuranData, kind: Int, pages: Set<Int>, count: Int = 10): List<Question> {
    val pool = q.ayahs.filter { it.page in pages }
    if (pool.isEmpty()) return emptyList()
    val rnd = java.util.Random()
    val out = mutableListOf<Question>()
    val candidates = when (kind) {
        KIND_COMPLETE -> pool.filter { it.words.size >= 4 }.ifEmpty { pool }
        KIND_NEXT -> pool.filter { it.ayah < q.surah(it.surah).ayahCount }
        else -> pool
    }.shuffled(rnd)
    for (a in candidates.take(count)) {
        out += when (kind) {
            KIND_COMPLETE -> {
                val k = (a.words.size / 3).coerceIn(1, maxOf(1, a.words.size - 1))
                val ctx = if (a.ayah > 1) preview(q.ayah(a.surah, a.ayah - 1).text, 10) else null
                Question(a, ctx, a.words.take(k).joinToString(" ") + " …", a.text, null, a.text)
            }
            KIND_NEXT -> {
                val next = q.ayah(a.surah, a.ayah + 1)
                val answer = preview(next.text)
                val others = (q.surahAyahs(a.surah).filter { it.index != next.index && it.index != a.index }.shuffled(rnd) + pool.shuffled(rnd))
                    .map { preview(it.text) }.filter { it != answer }.distinct().take(3)
                Question(a, null, a.text, next.text, (others + answer).shuffled(rnd), answer)
            }
            KIND_SURAH -> {
                val answer = q.surah(a.surah).name
                val near = (pool.map { it.surah }.distinct() + listOf(a.surah - 2, a.surah - 1, a.surah + 1, a.surah + 2, (1..114).random()))
                    .filter { it in 1..114 && it != a.surah }.distinct().shuffled(rnd).take(3).map { q.surah(it).name }
                Question(a, null, a.text, q.ayahLabel(a), (near + answer).shuffled(rnd), answer)
            }
            else -> {
                val answer = a.page.ar()
                val opts = listOf(-2, -1, 1, 2, 3).map { a.page + it }.filter { it in 1..PAGE_COUNT }.shuffled(rnd).take(3).map { it.ar() }
                Question(a, null, a.text, "صفحة ${a.page.ar()} — ${q.ayahLabel(a)}", (opts + answer).shuffled(rnd), answer)
            }
        }
    }
    return out
}

@Composable
fun QuizScreen(kind: Int, from: Int, to: Int) {
    val title = QUIZ_KINDS.firstOrNull { it.first == kind }?.second ?: "اختبار"
    ScreenScaffold(title = title, back = true) { pad ->
        WithQuran { q ->
            val snap = rememberAppSnapshot()
            val pages = remember(snap.memorizedSet.size) {
                if (from in 1..PAGE_COUNT) (minOf(from, to.takeIf { it > 0 } ?: from)..maxOf(from, to)).toSet() else snap.memorizedSet
            }
            Column(Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState())) {
                QuizBody(q, kind, pages)
            }
        }
    }
}

@Composable
private fun QuizBody(q: QuranData, kind: Int, pages: Set<Int>) {
    val nav = LocalNav.current
    val scope = rememberCoroutineScope()
    val db = HosoonApp.instance.db
    val fontSize = HosoonApp.instance.settings.flow.collectAsState().value.fontSize
    var round by remember { mutableIntStateOf(0) }
    val questions = remember(round, pages) { buildQuestions(q, kind, pages) }
    var i by remember(round) { mutableIntStateOf(0) }
    var picked by remember(round, i) { mutableStateOf<String?>(null) }
    var revealed by remember(round, i) { mutableStateOf(false) }
    var flagged by remember(round, i) { mutableStateOf(false) }
    val results = remember(round) { mutableStateListOf<TestResult>() }

    if (questions.isEmpty()) { EmptyState("مفيش آيات كفاية في النطاق ده"); return }

    fun answer(correct: Boolean) {
        val a = questions[i].ayah
        results += TestResult(at = System.currentTimeMillis(), kind = kind, page = a.page, surah = a.surah, ayah = a.ayah, correct = correct)
    }
    fun next() {
        if (i == questions.lastIndex) {
            val toSave = results.toList()
            scope.launch { db.tests().insertAll(toSave) }
        }
        i++
    }

    if (i >= questions.size) {
        val score = results.count { it.correct }
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (score * 10 >= questions.size * 8) "🌟" else "💪", style = MaterialTheme.typography.displayMedium)
            Text("${score.ar()} من ${questions.size.ar()}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(if (score == questions.size) "ما شاء الله، تبارك الله!" else "الصفحات اللي غلطت فيها هتظهر في «محتاجة تركيز»", textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
            Button(onClick = { round++ }) { Text("اختبار تاني") }
            TextButton(onClick = { nav.popBackStack() }) { Text("رجوع") }
        }
        return
    }

    val qu = questions[i]
    LinearProgressIndicator(progress = { (i + 1f) / questions.size }, modifier = Modifier.fillMaxWidth())
    Text("سؤال ${(i + 1).ar()} من ${questions.size.ar()}", Modifier.padding(vertical = 8.dp), style = MaterialTheme.typography.bodySmall)
    val quran = TextStyle(fontFamily = QuranFont, fontSize = fontSize.sp, lineHeight = (fontSize * 2).sp)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            qu.context?.let { Text("بعد قوله تعالى: $it", style = quran.copy(fontSize = (fontSize - 6).sp, lineHeight = ((fontSize - 6) * 2).sp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            Text(qu.prompt, style = quran)
        }
    }
    Spacer(Modifier.height(12.dp))

    val opts = qu.options
    if (opts != null) {
        opts.forEach { o ->
            val isAnswer = o == qu.answer
            val colors = when {
                picked == null -> ButtonDefaults.outlinedButtonColors()
                isAnswer -> ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                o == picked -> ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                else -> ButtonDefaults.outlinedButtonColors()
            }
            OutlinedButton(
                onClick = { if (picked == null) { picked = o; answer(isAnswer) } },
                colors = colors,
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            ) {
                Text(o, style = if (kind == KIND_NEXT) quran.copy(fontSize = (fontSize - 4).sp, lineHeight = ((fontSize - 4) * 1.8).sp) else MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
        }
        if (picked != null) {
            Text(qu.reveal, Modifier.padding(top = 8.dp), style = if (kind == KIND_NEXT) quran else MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
            QuizFooter(picked != qu.answer, flagged, onFlag = { flagged = true; scope.launch { flagMistake(qu.ayah) } }, onNext = { next() })
        }
    } else {
        if (!revealed) {
            Button(onClick = { revealed = true }, modifier = Modifier.fillMaxWidth().height(50.dp)) { Text("اظهر الإجابة") }
        } else {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Text(qu.reveal, Modifier.padding(16.dp), style = quran)
            }
            if (picked == null) {
                Text("كمّلتها صح؟", Modifier.padding(top = 12.dp), fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { picked = qu.answer; answer(true); next() }, modifier = Modifier.weight(1f)) { Text("صح ✓") }
                    OutlinedButton(onClick = { picked = "x"; answer(false) }, modifier = Modifier.weight(1f)) { Text("غلطت ✗") }
                }
            } else {
                QuizFooter(true, flagged, onFlag = { flagged = true; scope.launch { flagMistake(qu.ayah) } }, onNext = { next() })
            }
        }
    }
}

@Composable
private fun QuizFooter(wrong: Boolean, flagged: Boolean, onFlag: () -> Unit, onNext: () -> Unit) {
    Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Button(onClick = onNext, modifier = Modifier.weight(1f)) { Text("التالي") }
        if (wrong) TextButton(onClick = onFlag, enabled = !flagged) { Text(if (flagged) "اتسجلت ✓" else "سجّلها في أخطائي") }
    }
}

private suspend fun flagMistake(a: Ayah) {
    HosoonApp.instance.db.mistakes().insert(
        Mistake(surah = a.surah, ayah = a.ayah, page = a.page, wordIndex = -1, type = 0, note = "من الاختبار", createdAt = System.currentTimeMillis())
    )
}

private const val HIDDEN = "ـــــ"

@Composable
fun HideTestScreen(pageArg: Int) {
    var page by rememberSaveable { mutableIntStateOf(pageArg.coerceIn(1, PAGE_COUNT)) }
    var level by rememberSaveable { mutableIntStateOf(1) }
    val revealed = remember(page) { mutableStateListOf<Int>() }
    val scope = rememberCoroutineScope()
    val nav = LocalNav.current
    val s = HosoonApp.instance.settings.flow.collectAsState().value
    var saved by remember(page) { mutableStateOf(false) }
    ScreenScaffold(
        title = "الإخفاء التدريجي",
        subtitle = "صفحة ${page.ar()}",
        back = true,
        actions = {
            IconButton(onClick = { if (page > 1) page-- }) { Icon(Icons.AutoMirrored.Filled.ArrowForward, "الصفحة اللي قبل") }
            IconButton(onClick = { if (page < PAGE_COUNT) page++ }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "الصفحة اللي بعد") }
        },
    ) { pad ->
        WithQuran { q ->
            val faded = MaterialTheme.colorScheme.outline
            val render: (Ayah, Int, String) -> Pair<String, SpanStyle?> = { a, i, w ->
                if (a.index in revealed || level == 0) w to null
                else when (level) {
                    1 -> if (i % 2 == 1) HIDDEN to SpanStyle(color = faded) else w to null
                    2 -> (firstLetter(w) + "ـــ") to SpanStyle(color = faded)
                    else -> HIDDEN to SpanStyle(color = faded)
                }
            }
            Column(Modifier.padding(pad)) {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                    listOf("كاملة", "نص الكلمات", "أول حرف", "مخفية").forEachIndexed { i, l ->
                        SegmentedButton(level == i, { level = i; revealed.clear() }, SegmentedButtonDefaults.itemShape(i, 4)) { Text(l, style = MaterialTheme.typography.labelSmall) }
                    }
                }
                Text("دوس على أي آية عشان تكشفها", Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.bodySmall)
                LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(14.dp)) {
                    item {
                        PageContent(q, page, s.fontSize, words = render, onTapAyah = { a ->
                            if (a.index in revealed) revealed.remove(a.index) else revealed.add(a.index)
                        })
                    }
                }
                Card(Modifier.fillMaxWidth().padding(12.dp)) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(if (saved) "اتسجّل ✓" else "سمّعتها إزاي؟", Modifier.weight(1f), fontWeight = FontWeight.Bold)
                        fun save(ok: Boolean) {
                            saved = true
                            val a = q.page(page).first()
                            scope.launch { HosoonApp.instance.db.tests().insertAll(listOf(TestResult(at = System.currentTimeMillis(), kind = KIND_HIDE, page = page, surah = a.surah, ayah = a.ayah, correct = ok))) }
                        }
                        Button(onClick = { save(true) }, enabled = !saved) { Text("تمام") }
                        OutlinedButton(onClick = { save(false) }, enabled = !saved) { Text("محتاجة شغل") }
                        IconButton(onClick = { nav.navigate(Routes.mushaf(page)) }) { Icon(Icons.Default.MenuBook, "المصحف") }
                    }
                }
            }
        }
    }
}

@Composable
fun MistakesScreen() {
    val nav = LocalNav.current
    ScreenScaffold(title = "أخطائي", back = true) { pad ->
        WithQuran { q ->
            val snap = rememberAppSnapshot()
            var showAll by rememberSaveable { mutableStateOf(false) }
            var cards by rememberSaveable { mutableStateOf(false) }
            val list = snap.mistakes.filter { showAll || !it.resolved }
            Column(Modifier.padding(pad)) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SingleChoiceSegmentedButtonRow(Modifier.weight(1f)) {
                        SegmentedButton(!showAll, { showAll = false }, SegmentedButtonDefaults.itemShape(0, 2)) { Text("محتاجة شغل") }
                        SegmentedButton(showAll, { showAll = true }, SegmentedButtonDefaults.itemShape(1, 2)) { Text("الكل") }
                    }
                }
                if (list.isEmpty()) { EmptyState("مفيش أخطاء 👌\nسجّل أخطائك من المصحف: دوس على الآية ← «سجّل خطأ»."); return@Column }
                if (!cards) {
                    Button(onClick = { cards = true }, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)) { Text("راجعهم كبطاقات") }
                    LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(list.size) { idx ->
                            val m = list[idx]
                            val a = q.ayah(m.surah, m.ayah)
                            Card(onClick = { nav.navigate(Routes.mushaf(m.page)) }) {
                                Column(Modifier.padding(12.dp)) {
                                    Text("${q.ayahLabel(a)} • ص ${m.page.ar()}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    Text(markWord(a, m.wordIndex), style = TextStyle(fontFamily = QuranFont, fontSize = 20.sp, lineHeight = 38.sp))
                                    MistakeRow(a, m)
                                }
                            }
                        }
                    }
                } else {
                    MistakeCards(q, list.filter { !it.resolved }) { cards = false }
                }
            }
        }
    }
}

fun markWord(a: Ayah, wordIndex: Int): androidx.compose.ui.text.AnnotatedString =
    androidx.compose.ui.text.buildAnnotatedString {
        a.words.forEachIndexed { i, w ->
            if (i == wordIndex || wordIndex == -1) pushStyle(SpanStyle(color = com.karim.hosoon.ui.Danger))
            append(w)
            if (i == wordIndex || wordIndex == -1) pop()
            append(' ')
        }
    }

@Composable
private fun MistakeCards(q: QuranData, current: List<Mistake>, onDone: () -> Unit) {
    val scope = rememberCoroutineScope()
    val list = remember { current.shuffled() }
    var i by remember { mutableIntStateOf(0) }
    var shown by remember(i) { mutableStateOf(false) }
    if (i >= list.size) {
        Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("خلصت البطاقات 👏", style = MaterialTheme.typography.headlineSmall)
            Button(onClick = onDone) { Text("رجوع للقايمة") }
        }
        return
    }
    val m = list[i]
    val a = q.ayah(m.surah, m.ayah)
    Column(Modifier.padding(16.dp).verticalScroll(rememberScrollState())) {
        Text("بطاقة ${(i + 1).ar()} من ${list.size.ar()} • ${q.ayahLabel(a)}", style = MaterialTheme.typography.bodySmall)
        Card(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            val text = if (shown) markWord(a, m.wordIndex) else androidx.compose.ui.text.buildAnnotatedString {
                a.words.forEachIndexed { idx, w -> append(if (idx == m.wordIndex || (m.wordIndex == -1 && idx >= a.words.size / 3)) HIDDEN else w); append(' ') }
            }
            Text(text, Modifier.padding(16.dp), style = TextStyle(fontFamily = QuranFont, fontSize = 24.sp, lineHeight = 46.sp))
        }
        if (m.note.isNotBlank()) Text("📝 ${m.note}", style = MaterialTheme.typography.bodySmall)
        if (!shown) Button(onClick = { shown = true }, modifier = Modifier.fillMaxWidth()) { Text("اكشف") }
        else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { scope.launch { HosoonApp.instance.db.mistakes().upsert(m.copy(resolved = true)) }; i++ }, modifier = Modifier.weight(1f)) { Text("اتعلمتها ✓") }
            OutlinedButton(onClick = { i++ }, modifier = Modifier.weight(1f)) { Text("لسه") }
        }
    }
}
