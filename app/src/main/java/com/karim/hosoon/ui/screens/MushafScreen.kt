package com.karim.hosoon.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karim.hosoon.HosoonApp
import com.karim.hosoon.data.Actions
import com.karim.hosoon.data.Ayah
import com.karim.hosoon.data.MISTAKE_TYPES
import com.karim.hosoon.data.Mistake
import com.karim.hosoon.data.PAGE_COUNT
import com.karim.hosoon.data.QuranData
import com.karim.hosoon.data.ar
import com.karim.hosoon.ui.LocalNav
import com.karim.hosoon.ui.QuranFont
import com.karim.hosoon.ui.Routes
import com.karim.hosoon.ui.ScreenScaffold
import com.karim.hosoon.ui.SurahPickerDialog
import com.karim.hosoon.ui.WithQuran
import kotlinx.coroutines.launch

@Composable
fun MushafScreen(pageArg: Int) {
    WithQuran { q -> Mushaf(q, pageArg) }
}

@Composable
private fun Mushaf(q: QuranData, pageArg: Int) {
    val nav = LocalNav.current
    val repo = HosoonApp.instance.settings
    val s by repo.flow.collectAsState()
    val scope = rememberCoroutineScope()
    val snap = rememberAppSnapshot()
    val initial = (if (pageArg in 1..PAGE_COUNT) pageArg else s.lastPage) - 1
    val pager = rememberPagerState(initialPage = initial) { PAGE_COUNT }
    val page = pager.currentPage + 1
    var selected by remember { mutableStateOf<Ayah?>(null) }
    var showGoto by remember { mutableStateOf(false) }

    LaunchedEffect(page) { repo.update { it.copy(lastPage = page) } }

    val memorized = page in snap.memorizedSet
    val first = q.page(page).first()
    ScreenScaffold(
        title = q.pageSurahNames(page),
        subtitle = "صفحة ${page.ar()} • الجزء ${first.juz.ar()} • الحزب ${first.hizb.ar()}" + if (memorized) " • محفوظة ✓" else "",
        back = nav.previousBackStackEntry != null && pageArg > 0,
        actions = {
            IconButton(onClick = { showGoto = true }) { Icon(Icons.Default.Search, "روح لـ") }
            IconButton(onClick = { nav.navigate(Routes.hide(page)) }) { Icon(Icons.Default.VisibilityOff, "إخفاء") }
            IconButton(onClick = { nav.navigate(Routes.record(page)) }) { Icon(Icons.Default.Mic, "تسجيل") }
            IconButton(onClick = { scope.launch { Actions.setMemorized(listOf(page), !memorized, day = 0L) } }) {
                Icon(if (memorized) Icons.Default.Bookmark else Icons.Default.BookmarkBorder, "محفوظة")
            }
        },
    ) { pad ->
        HorizontalPager(pager, Modifier.fillMaxSize().padding(pad), beyondViewportPageCount = 1) { idx ->
            val p = idx + 1
            PageContent(
                q, p, s.fontSize,
                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 6.dp),
                words = mistakeWords(snap.mistakes.filter { it.page == p }),
                highlight = setOfNotNull(selected?.index),
                onTapAyah = { selected = it },
            )
        }
    }

    selected?.let { a ->
        AyahSheet(q, a, snap.mistakes.filter { it.surah == a.surah && it.ayah == a.ayah }, onDismiss = { selected = null })
    }

    if (showGoto) GotoDialog(q, onDismiss = { showGoto = false }) { p ->
        showGoto = false
        scope.launch { pager.scrollToPage(p - 1) }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AyahSheet(q: QuranData, a: Ayah, mistakes: List<Mistake>, onDismiss: () -> Unit) {
    val nav = LocalNav.current
    val scope = rememberCoroutineScope()
    var addingMistake by remember { mutableStateOf(false) }
    var word by remember { mutableIntStateOf(-1) }
    var type by remember { mutableIntStateOf(0) }
    var note by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp).verticalScroll(rememberScrollState())) {
            Text(q.ayahLabel(a), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(a.text, style = TextStyle(fontFamily = QuranFont, fontSize = 22.sp, lineHeight = 42.sp), modifier = Modifier.padding(vertical = 8.dp))
            if (!addingMistake) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ActionChip("استمع من هنا", Icons.Default.Headphones) { onDismiss(); nav.navigate(Routes.player(a.index, q.page(a.page).last().index) + "&listen=1") }
                    ActionChip("كرر الآية", Icons.Default.Repeat) { onDismiss(); nav.navigate(Routes.player(a.index, a.index)) }
                    ActionChip("كرر لآخر الصفحة", Icons.Default.Repeat) { onDismiss(); nav.navigate(Routes.player(a.index, q.page(a.page).last().index)) }
                    ActionChip("سجّل خطأ", Icons.Default.Warning) { addingMistake = true }
                }
                if (mistakes.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text("أخطاء متسجلة", fontWeight = FontWeight.Bold)
                    mistakes.forEach { m -> MistakeRow(a, m) }
                }
            } else {
                Text("اختار الكلمة (أو سيبها للآية كلها):", style = MaterialTheme.typography.bodyMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    a.words.forEachIndexed { i, w ->
                        FilterChip(selected = word == i, onClick = { word = if (word == i) -1 else i },
                            label = { Text(w, style = TextStyle(fontFamily = QuranFont, fontSize = 18.sp)) })
                    }
                }
                Text("نوع الخطأ:", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    MISTAKE_TYPES.forEachIndexed { i, t -> FilterChip(selected = type == i, onClick = { type = i }, label = { Text(t) }) }
                }
                OutlinedTextField(note, { note = it }, label = { Text("ملاحظة (اختياري)") }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        scope.launch {
                            HosoonApp.instance.db.mistakes().insert(
                                Mistake(surah = a.surah, ayah = a.ayah, page = a.page, wordIndex = word, type = type, note = note.trim(), createdAt = System.currentTimeMillis())
                            )
                            addingMistake = false; word = -1; note = ""
                        }
                    }) { Text("احفظ الخطأ") }
                    OutlinedButton(onClick = { addingMistake = false }) { Text("إلغاء") }
                }
            }
        }
    }
}

@Composable
fun MistakeRow(a: Ayah?, m: Mistake) {
    val scope = rememberCoroutineScope()
    val db = HosoonApp.instance.db
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            val w = if (a != null && m.wordIndex in a.words.indices) "«${a.words[m.wordIndex]}» — " else ""
            Text("$w${MISTAKE_TYPES.getOrElse(m.type) { "" }}" + if (m.resolved) " (اتصلّح ✓)" else "",
                style = TextStyle(fontFamily = if (w.isNotEmpty()) QuranFont else null, fontSize = 16.sp))
            if (m.note.isNotBlank()) Text(m.note, style = MaterialTheme.typography.bodySmall)
        }
        TextButton(onClick = { scope.launch { db.mistakes().upsert(m.copy(resolved = !m.resolved)) } }) { Text(if (m.resolved) "رجّعه" else "اتصلّح") }
        IconButton(onClick = { scope.launch { db.mistakes().delete(m) } }) { Icon(Icons.Default.Delete, "حذف") }
    }
    HorizontalDivider()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GotoDialog(q: QuranData, onDismiss: () -> Unit, onPage: (Int) -> Unit) {
    var text by remember { mutableStateOf("") }
    var surahs by remember { mutableStateOf(false) }
    if (surahs) {
        SurahPickerDialog(q, onDismiss = { surahs = false }) { onPage(q.surahStartPage(it)) }
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("روح لـ") },
        text = {
            Column {
                OutlinedTextField(text, { text = it.filter(Char::isDigit).take(3) }, label = { Text("رقم الصفحة (١-٦٠٤)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                TextButton(onClick = { surahs = true }) { Text("أو اختار سورة") }
                Text("أو الجزء:", style = MaterialTheme.typography.bodySmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    (1..30).forEach { j ->
                        TextButton(onClick = { onPage(q.juzStartPage(j)) }, contentPadding = androidx.compose.foundation.layout.PaddingValues(4.dp)) { Text(j.ar()) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { text.toIntOrNull()?.takeIf { it in 1..PAGE_COUNT }?.let(onPage) }) { Text("روح") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } },
    )
}
