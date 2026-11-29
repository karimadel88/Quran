package com.karim.hosoon.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karim.hosoon.HosoonApp
import com.karim.hosoon.data.Hadith
import com.karim.hosoon.data.HadithData
import com.karim.hosoon.data.HadithRepository
import com.karim.hosoon.data.MemorizedHadith
import com.karim.hosoon.data.ar
import com.karim.hosoon.data.firstLetter
import com.karim.hosoon.data.hasContent
import com.karim.hosoon.today
import com.karim.hosoon.ui.EmptyState
import com.karim.hosoon.ui.LocalNav
import com.karim.hosoon.ui.QuranFont
import com.karim.hosoon.ui.ScreenScaffold
import com.karim.hosoon.ui.Turquoise
import kotlinx.coroutines.launch

/** Today's hadith: the first one not memorized yet, or the one memorized today. */
fun todaysHadith(d: HadithData, memorized: List<MemorizedHadith>, t: Long): Pair<Hadith?, Boolean> {
    val doneToday = memorized.filter { it.day == t }.maxByOrNull { it.position }
    if (doneToday != null) return d.hadiths.getOrNull(doneToday.position) to true
    val ids = memorized.map { it.id }.toSet()
    return d.hadiths.firstOrNull { it.id !in ids } to false
}

@Composable
fun WithHadith(content: @Composable (HadithData) -> Unit) {
    val d by HadithRepository.data.collectAsState()
    val data = d
    if (data == null) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() } else content(data)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HadithScreen(posArg: Int) {
    val nav = LocalNav.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = HosoonApp.instance.db
    WithHadith { d ->
        val snap = rememberAppSnapshot()
        val t = today()
        val startPos = remember(d) { if (posArg in d.hadiths.indices) posArg else -1 }
        val today = todaysHadith(d, snap.hadiths, t).first
        var pos by rememberSaveable { mutableIntStateOf(startPos) }
        if (pos < 0 && today != null) pos = today.order
        val h = d.hadiths.getOrNull(pos.coerceAtLeast(0)) ?: return@WithHadith
        val memo = snap.hadiths.firstOrNull { it.id == h.id }
        var level by remember(h.id) { mutableIntStateOf(0) }
        var tab by remember(h.id) { mutableIntStateOf(0) }
        var showIsnad by rememberSaveable { mutableStateOf(false) }

        ScreenScaffold(
            title = "حديث للحفظ",
            subtitle = "الحديث ${(h.order + 1).ar()} من ${d.hadiths.size.ar()} • صحيح البخاري ${h.bukhari.ar()}",
            back = true,
            actions = {
                IconButton(onClick = { if (pos > 0) pos-- }) { Icon(Icons.AutoMirrored.Filled.ArrowForward, "الحديث اللي قبل") }
                IconButton(onClick = { if (pos < d.hadiths.lastIndex) pos++ }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "الحديث اللي بعد") }
                IconButton(onClick = { nav.navigate("hadiths") }) { Icon(Icons.AutoMirrored.Filled.List, "كل الأحاديث") }
            },
        ) { pad ->
            Column(Modifier.padding(pad).padding(horizontal = 16.dp).verticalScroll(rememberScrollState())) {
                if (h.categories.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    h.categories.forEach { Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary) }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest, shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp).clickable { level = 0 },
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("نص صحيح البخاري، حديث رقم ${h.bukhari.ar()}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                        if (showIsnad && h.isnad.isNotEmpty()) Text(
                            h.isnad, Modifier.padding(top = 6.dp),
                            style = TextStyle(fontFamily = QuranFont, fontSize = 17.sp, lineHeight = 32.sp), color = MaterialTheme.colorScheme.outline,
                        )
                        Text(hiddenText(h, level), Modifier.padding(top = 6.dp), style = TextStyle(fontFamily = QuranFont, fontSize = 22.sp, lineHeight = 44.sp), color = MaterialTheme.colorScheme.onSurface)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(h.grade, Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                            if (h.isnad.isNotEmpty()) TextButton(onClick = { showIsnad = !showIsnad }) { Text(if (showIsnad) "اخفي السند" else "اعرض السند كامل") }
                        }
                    }
                }
                Text("احفظه بالإخفاء التدريجي:", Modifier.padding(top = 12.dp, bottom = 4.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    listOf("كامل", "نص الكلمات", "أول حرف", "مخفي").forEachIndexed { i, l ->
                        SegmentedButton(level == i, { level = i }, SegmentedButtonDefaults.itemShape(i, 4)) { Text(l, style = MaterialTheme.typography.labelSmall) }
                    }
                }
                Row(Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (memo == null) {
                        Button(onClick = {
                            scope.launch { db.hadiths().upsert(MemorizedHadith(h.id, h.order, t, System.currentTimeMillis())) }
                        }, modifier = Modifier.weight(1f).height(50.dp)) { Icon(Icons.Default.Check, null); Spacer(Modifier.width(6.dp)); Text("حفظته") }
                    } else {
                        Text("محفوظ ✓ ${if (memo.day == t) "النهارده" else ""}", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = Turquoise)
                        TextButton(onClick = { scope.launch { db.hadiths().delete(h.id) } }) { Text("شيله من المحفوظ") }
                    }
                }

                val sections = buildList {
                    add("الشرح" to h.explanation)
                    if (h.meanings.hasContent()) add("معاني الكلمات" to h.meanings)
                    if (h.benefits.hasContent()) add("الفوائد" to h.benefits)
                    add("التخريج" to buildString {
                        append("رقمه في صحيح البخاري: ${h.bukhari.ar()}")
                        if (h.numberVerifiedBy == "search") append("\nالموسوعة كاتبة رقم ${h.citedNums.joinToString("، ") { it.ar() }}، ولما طابقنا النص لقيناه في البخاري برقم ${h.bukhari.ar()}.")
                        else append("، واتأكدنا إن نص البخاري بالرقم ده هو نفس الحديث.")
                        append("\n\n${h.takhrij}\n\nمراجع الموسوعة:\n${h.reference}")
                    })
                }
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    sections.forEachIndexed { i, (name, _) ->
                        SegmentedButton(tab == i, { tab = i }, SegmentedButtonDefaults.itemShape(i, sections.size)) { Text(name, style = MaterialTheme.typography.labelSmall) }
                    }
                }
                val (name, body) = sections[tab.coerceIn(sections.indices)]
                Column(Modifier.padding(vertical = 12.dp)) {
                    if (name == "الفوائد") {
                        body.split('\n').filter { it.isNotBlank() }.forEach { line ->
                            Row(Modifier.padding(vertical = 4.dp)) {
                                Text("◆", Modifier.padding(top = 2.dp, end = 8.dp), color = MaterialTheme.colorScheme.tertiary, style = MaterialTheme.typography.labelSmall)
                                Text(line.trim(), style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    } else if (name == "الشرح") {
                        Text("الشرح من «موسوعة الأحاديث النبوية» على لفظها:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(h.encText, Modifier.padding(vertical = 6.dp), style = TextStyle(fontFamily = QuranFont, fontSize = 17.sp, lineHeight = 32.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(body.trim(), style = MaterialTheme.typography.bodyLarge)
                    } else {
                        Text(body.trim(), style = MaterialTheme.typography.bodyLarge)
                    }
                }
                HorizontalDivider()
                Text(
                    "نص الحديث: ${d.textSource}.\nالشرح ومعاني الكلمات والفوائد: ${d.source}، الإصدار ${d.version}، منقولين من غير تعديل.",
                    Modifier.padding(top = 10.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(h.link))) } }) { Text("افتح الحديث في الموسوعة") }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

private fun hiddenText(h: Hadith, level: Int) = buildAnnotatedString {
    val faded = SpanStyle(color = androidx.compose.ui.graphics.Color(0xFF9AA39E))
    h.words.forEachIndexed { i, w ->
        when {
            level == 0 || w.none { Character.isLetter(it) } -> append(w)
            level == 1 && i % 2 == 0 -> append(w)
            level == 2 -> withStyle(faded) { append(firstLetter(w) + "ـــ") }
            else -> withStyle(faded) { append("ـــــ") }
        }
        append(' ')
    }
}

@Composable
fun HadithListScreen() {
    val nav = LocalNav.current
    ScreenScaffold(title = "أحاديث البخاري", back = true) { pad ->
        WithHadith { d ->
            val snap = rememberAppSnapshot()
            val memo = snap.hadiths.associateBy { it.id }
            var onlyMemorized by rememberSaveable { mutableStateOf(false) }
            val list = if (onlyMemorized) d.hadiths.filter { it.id in memo } else d.hadiths
            LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = pad.calculateTopPadding() + 8.dp, bottom = 24.dp)) {
                item {
                    Text("حفظت ${memo.size.ar()} من ${d.hadiths.size.ar()} حديث، مرتبين بترتيب صحيح البخاري.", style = MaterialTheme.typography.bodyMedium)
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                        SegmentedButton(!onlyMemorized, { onlyMemorized = false }, SegmentedButtonDefaults.itemShape(0, 2)) { Text("الكل") }
                        SegmentedButton(onlyMemorized, { onlyMemorized = true }, SegmentedButtonDefaults.itemShape(1, 2)) { Text("المحفوظ للمراجعة") }
                    }
                    if (onlyMemorized && memo.isEmpty()) EmptyState("لسه محفظتش أحاديث. ابدأ بحديث النهارده.")
                }
                items(list, key = { it.id }) { h ->
                    Row(
                        Modifier.fillMaxWidth().clickable { nav.navigate("hadith?pos=${h.order}") }.padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text((h.order + 1).ar(), Modifier.width(40.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.outline)
                        Column(Modifier.weight(1f)) {
                            Text(h.title, style = MaterialTheme.typography.bodyLarge, maxLines = 2)
                            Text("البخاري ${h.bukhari.ar()}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (h.id in memo) Icon(Icons.Default.Check, "محفوظ", tint = Turquoise, modifier = Modifier.size(20.dp))
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}

