package com.karim.hosoon.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karim.hosoon.HosoonApp
import com.karim.hosoon.data.QuranData
import com.karim.hosoon.data.ar
import com.karim.hosoon.player.PlayerBus
import com.karim.hosoon.player.RepeatRequest
import com.karim.hosoon.ui.PageField
import com.karim.hosoon.ui.QuranFont
import com.karim.hosoon.ui.ScreenScaffold
import com.karim.hosoon.ui.SectionTitle
import com.karim.hosoon.ui.Stepper
import com.karim.hosoon.ui.SurahPickerDialog
import com.karim.hosoon.ui.WithQuran
import com.karim.hosoon.ui.LocalNav

@Composable
fun PlayerScreen(fromArg: Int, toArg: Int, listen: Boolean) {
    val nav = LocalNav.current
    ScreenScaffold(title = if (listen) "الاستماع" else "التكرار", back = nav.previousBackStackEntry != null && fromArg >= 0) { pad ->
        WithQuran { q ->
            Column(Modifier.padding(pad).padding(horizontal = 16.dp).verticalScroll(rememberScrollState())) {
                PlayerContent(q, fromArg, toArg, listen)
            }
        }
    }
}

@Composable
private fun ToggleRow(title: String, desc: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        androidx.compose.material3.Switch(checked, onChange)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayerContent(q: QuranData, fromArg: Int, toArg: Int, listen: Boolean) {
    val context = LocalContext.current
    val repo = HosoonApp.instance.settings
    val s by repo.flow.collectAsState()
    val st by PlayerBus.state.collectAsState()

    // Initial range: from arguments, else the running request, else the last opened page.
    val init = remember {
        when {
            fromArg in q.ayahs.indices -> fromArg to toArg.coerceIn(fromArg, q.ayahs.lastIndex)
            st.request != null -> st.request!!.from to st.request!!.to
            else -> q.pagesIndexRange(s.lastPage, s.lastPage).let { it.first to it.last }
        }
    }
    val a0 = q.ayahs[init.first]
    val a1 = q.ayahs[init.second]
    var surahMode by remember { mutableStateOf(a0.surah == a1.surah) }
    var fromPage by remember { mutableStateOf<Int?>(a0.page) }
    var toPage by remember { mutableStateOf<Int?>(a1.page) }
    var surah by remember { mutableIntStateOf(a0.surah) }
    var fromAyah by remember { mutableIntStateOf(a0.ayah) }
    var toAyah by remember { mutableIntStateOf(if (a1.surah == a0.surah) a1.ayah else q.surah(a0.surah).ayahCount) }
    var pickSurah by remember { mutableStateOf(false) }

    var each by remember { mutableIntStateOf(s.repeatEach.coerceAtLeast(2)) }
    var range by remember { mutableIntStateOf(if (s.repeatRange == 1) 3 else s.repeatRange) }
    var pause by remember { mutableIntStateOf(if (s.pauseMode == 0) 1 else s.pauseMode) }
    var eachOn by remember { mutableStateOf(!listen && (s.repeatEach > 1 || (s.repeatRange == 1 && s.pauseMode == 0))) }
    var rangeOn by remember { mutableStateOf(!listen && s.repeatRange != 1) }
    var pauseOn by remember { mutableStateOf(!listen && s.pauseMode != 0) }
    var speed by remember { mutableFloatStateOf(s.speed) }

    fun currentRange(): IntRange? = if (surahMode) {
        val a = q.ayah(surah, minOf(fromAyah, toAyah)).index
        val b = q.ayah(surah, maxOf(fromAyah, toAyah)).index
        a..b
    } else {
        val f = fromPage ?: return null
        val t = toPage ?: f
        q.pagesIndexRange(f, t)
    }

    // Now playing
    if (st.running || st.error != null) {
        val cur = st.current.takeIf { it in q.ayahs.indices }?.let { q.ayahs[it] }
        Card(Modifier.fillMaxWidth().padding(top = 12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (cur != null) {
                    Text(q.ayahLabel(cur), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(cur.text, style = TextStyle(fontFamily = QuranFont, fontSize = (s.fontSize + 2).sp, lineHeight = ((s.fontSize + 2) * 2).sp),
                        textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 8.dp))
                }
                st.request?.let { r ->
                    val total = if (r.repeatRange == 0) "∞" else r.repeatRange.ar()
                    Text("تكرار الآية ${st.eachCount.ar()} من ${r.repeatEach.ar()}   •   الدورة ${st.rangeCount.ar()} من $total")
                    val done = (st.current - r.from).coerceAtLeast(0)
                    LinearProgressIndicator(progress = { (done + 1f) / (r.to - r.from + 1) }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                }
                when {
                    st.error != null -> Text(st.error!!, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp))
                    st.loading -> Text("بيحمّل الصوت…", style = MaterialTheme.typography.bodySmall)
                    st.inGap -> Text("🗣️ دورك… ردّد الآية", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                }
                if (st.running) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                    IconButton(onClick = { PlayerBus.prev(context) }) { Icon(Icons.Default.SkipNext, "السابقة") }
                    FilledIconButton(onClick = { PlayerBus.togglePause(context) }, modifier = Modifier.size(56.dp)) {
                        Icon(if (st.paused) Icons.Default.PlayArrow else Icons.Default.Pause, "تشغيل/إيقاف")
                    }
                    IconButton(onClick = { PlayerBus.next(context) }) { Icon(Icons.Default.SkipPrevious, "التالية") }
                    IconButton(onClick = { PlayerBus.stop(context) }) { Icon(Icons.Default.Stop, "إنهاء") }
                }
            }
        }
    }

    SectionTitle("المقطع")
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        SegmentedButton(selected = surahMode, onClick = { surahMode = true }, shape = SegmentedButtonDefaults.itemShape(0, 2)) { Text("سورة وآيات") }
        SegmentedButton(selected = !surahMode, onClick = { surahMode = false }, shape = SegmentedButtonDefaults.itemShape(1, 2)) { Text("صفحات") }
    }
    Spacer(Modifier.height(8.dp))
    if (surahMode) {
        OutlinedButton(onClick = { pickSurah = true }, modifier = Modifier.fillMaxWidth()) { Text("سورة ${q.surah(surah).name}") }
        val count = q.surah(surah).ayahCount
        Stepper("من آية", fromAyah, 1..count, { fromAyah = it; if (toAyah < it) toAyah = it })
        Stepper("إلى آية", toAyah, 1..count, { toAyah = it; if (fromAyah > it) fromAyah = it })
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PageField("من صفحة", fromPage, q, Modifier.weight(1f)) { fromPage = it }
            PageField("إلى صفحة", toPage, q, Modifier.weight(1f)) { toPage = it }
        }
    }
    if (pickSurah) SurahPickerDialog(q, onDismiss = { pickSurah = false }) {
        surah = it; fromAyah = 1; toAyah = q.surah(it).ayahCount; pickSurah = false
    }

    SectionTitle("التكرار")
    Text(
        if (!eachOn && !rangeOn && !pauseOn) "كله مقفول: هتسمع المقطع مرة واحدة بس." else "شغّل اللي محتاجه بس.",
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    ToggleRow("كرر كل آية", "الآية تتعاد كذا مرة قبل اللي بعدها", eachOn) { eachOn = it }
    if (eachOn) Stepper("عدد مرات الآية", each, 2..50, { each = it })
    ToggleRow("كرر المقطع كله", "بعد آخر آية يرجع من الأول", rangeOn) { rangeOn = it }
    if (rangeOn) Stepper("عدد مرات المقطع", range, 0..50, { range = it }, display = { if (it == 0) "∞" else it.ar() })
    ToggleRow("وقفة للترديد", "سكوت بعد كل آية عشان ترددها ورا القارئ", pauseOn) { pauseOn = it }
    if (pauseOn) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(1 to "بطول الآية", 2 to "ضعف الآية").forEach { (v, l) -> FilterChip(selected = pause == v, onClick = { pause = v }, label = { Text(l) }) }
    }
    Text("السرعة:", Modifier.padding(top = 6.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(0.75f, 1f, 1.25f, 1.5f).forEach { v ->
            FilterChip(selected = speed == v, onClick = { speed = v }, label = { Text("×" + v.toString().removeSuffix(".0").map { c -> if (c.isDigit()) "٠١٢٣٤٥٦٧٨٩"[c - '0'] else if (c == '.') '٫' else c }.joinToString("")) })
        }
    }
    Spacer(Modifier.height(8.dp))
    ReciterDropdown(s.reciter) { id -> repo.update { it.copy(reciter = id) } }

    val r = currentRange()
    if (r != null) {
        Text("${(r.last - r.first + 1).ar()} آية: من ${q.ayahLabel(q.ayahs[r.first])} إلى ${q.ayahLabel(q.ayahs[r.last])}",
            style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
    }
    Button(
        onClick = {
            val rr = currentRange() ?: return@Button
            val e = if (eachOn) each else 1
            val r = if (rangeOn) range else 1
            val p = if (pauseOn) pause else 0
            if (!listen) repo.update { it.copy(repeatEach = e, repeatRange = r, pauseMode = p, speed = speed) }
            else repo.update { it.copy(speed = speed) }
            PlayerBus.start(context, RepeatRequest(rr.first, rr.last, repo.value.reciter, e, r, p, speed))
        },
        enabled = r != null,
        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp).height(52.dp),
    ) {
        Icon(Icons.Default.PlayArrow, null)
        Text(if (st.running) "ابدأ من جديد" else if (eachOn || rangeOn || pauseOn) "ابدأ التكرار" else "ابدأ الاستماع", style = MaterialTheme.typography.titleMedium)
    }
    Text(
        "أول مرة الصوت بيتحمّل من النت، وبعد كدا بيشتغل من غير نت. التكرار بيكمّل والشاشة مقفولة.",
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 24.dp),
    )
}
