package com.karim.hosoon.ui.screens

import android.app.TimePickerDialog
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
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.karim.hosoon.data.JUZ_COUNT
import com.karim.hosoon.data.RECITERS
import com.karim.hosoon.data.Settings
import com.karim.hosoon.data.ar
import com.karim.hosoon.player.AudioCache
import com.karim.hosoon.reminders.Reminders
import com.karim.hosoon.ui.LocalNav
import com.karim.hosoon.ui.ScreenScaffold
import com.karim.hosoon.ui.SectionTitle
import com.karim.hosoon.ui.Stepper
import com.karim.hosoon.ui.WithQuran
import com.karim.hosoon.ui.minutesText
import kotlinx.coroutines.launch

@Composable
fun SetupScreen() {
    val nav = LocalNav.current
    val repo = HosoonApp.instance.settings
    val s by repo.flow.collectAsState()
    ScreenScaffold(title = "أهلاً بيك 🌿") { pad ->
        Column(Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState())) {
            Text("التطبيق ده ماشي بطريقة «الحصون الخمسة» للدكتور سعيد حمزة:", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            listOf(
                "١. القراءة والاستماع: حزب كل يوم",
                "٢. التحضير: أسبوعي وليلي قبل الحفظ",
                "٣. مراجعة القريب: آخر ٢٠ صفحة كل يوم",
                "٤. مراجعة البعيد: باقي المحفوظ على مدار الأسبوع",
                "٥. الحفظ الجديد: صفحة كل يوم مع التكرار",
            ).forEach { Text(it, Modifier.padding(vertical = 2.dp)) }
            OutlinedTextField(
                s.userName, { v -> repo.update { it.copy(userName = v) } },
                label = { Text("اسمك (عشان نناديك بيه)") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            )
            SectionTitle("هتبدأ الحفظ منين؟")
            DirectionPicker(s) { d -> repo.update { it.copy(direction = d) } }
            SectionTitle("الورد اليومي")
            Stepper("صفحات الحفظ الجديد كل يوم", s.newPagesPerDay, 1..5, { v -> repo.update { it.copy(newPagesPerDay = v) } })
            OutlinedTextField(
                s.sheikhName, { v -> repo.update { it.copy(sheikhName = v) } },
                label = { Text("اسم الشيخ / المحفّظ (اختياري)") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            SectionTitle("بتسمّع للشيخ إمتى؟")
            Text("اختار أيام الحلقة. التطبيق هيفكّرك بيها ويقسّم واجب الشيخ على الأيام اللي قبلها.", style = MaterialTheme.typography.bodyMedium)
            SheikhDaysPicker(s.sheikhDays) { d -> repo.update { it.copy(sheikhDays = d) } }
            SectionTitle("حافظ حاجة قبل كدا؟")
            Text("علّم الأجزاء أو الصفحات اللي حافظها عشان تدخل في المراجعة.", style = MaterialTheme.typography.bodyMedium)
            OutlinedButton(onClick = { nav.navigate("memorized") }, modifier = Modifier.padding(top = 8.dp)) { Text("حدد المحفوظ") }
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = {
                    repo.update { it.copy(onboarded = true) }
                    nav.navigate("home") { popUpTo("setup") { inclusive = true } }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text("يلا نبدأ بإذن الله", style = MaterialTheme.typography.titleMedium) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SheikhDaysPicker(days: Set<Int>, onChange: (Set<Int>) -> Unit) {
    FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        com.karim.hosoon.plan.WEEK_DAYS.forEach { (iso, name) ->
            FilterChip(selected = iso in days, onClick = { onChange(if (iso in days) days - iso else days + iso) }, label = { Text(name) })
        }
    }
}

@Composable
private fun DirectionPicker(s: Settings, onChange: (Int) -> Unit) {
    listOf(1 to "من جزء عمّ ورجوعًا (عمّ ← تبارك ← ...)", 0 to "من الفاتحة والبقرة للآخر").forEach { (v, label) ->
        Row(Modifier.fillMaxWidth().clickable { onChange(v) }, verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = s.direction == v, onClick = { onChange(v) })
            Text(label)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MemorizedScreen() {
    val scope = rememberCoroutineScope()
    val s by HosoonApp.instance.settings.flow.collectAsState()
    ScreenScaffold(title = "المحفوظ", back = true) { pad ->
        WithQuran { q ->
            val snap = rememberAppSnapshot()
            val juzs = if (s.direction == 1) (JUZ_COUNT downTo 1).toList() else (1..JUZ_COUNT).toList()
            var expanded by remember { mutableIntStateOf(-1) }
            LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = pad.calculateTopPadding() + 8.dp, bottom = 24.dp)) {
                item {
                    Text(
                        "اللي بتعلمه هنا بيتحسب «محفوظ قديم» ويدخل في المراجعة على طول. الحفظ الجديد بتعلمه من الشاشة الرئيسية.",
                        style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
                items(juzs) { j ->
                    val pages = remember(j) { q.pagesOfJuz(j) }
                    val done = pages.count { it in snap.memorizedSet }
                    Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Column(Modifier.padding(12.dp)) {
                            Row(Modifier.fillMaxWidth().clickable { expanded = if (expanded == j) -1 else j }, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("الجزء ${j.ar()}", fontWeight = FontWeight.Bold)
                                    Text(q.pageSurahNames(pages.first()).substringBefore(" - ") + " …", style = MaterialTheme.typography.bodySmall)
                                }
                                Text("${done.ar()}/${pages.size.ar()}")
                                Icon(if (expanded == j) Icons.Default.ExpandLess else Icons.Default.ExpandMore, null)
                            }
                            LinearProgressIndicator(progress = { done / pages.size.toFloat() }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
                            if (expanded == j) {
                                Row {
                                    TextButton(onClick = { scope.launch { Actions.setMemorized(pages, true, day = 0L) } }) { Text("علّم الجزء كله") }
                                    TextButton(onClick = { scope.launch { Actions.setMemorized(pages, false) } }) { Text("شيل الكل") }
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    pages.forEach { p ->
                                        val on = p in snap.memorizedSet
                                        FilterChip(
                                            selected = on,
                                            onClick = { scope.launch { Actions.setMemorized(listOf(p), !on, day = 0L) } },
                                            label = { Text(p.ar()) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val repo = HosoonApp.instance.settings
    val s by repo.flow.collectAsState()
    var cacheMb by remember { mutableStateOf(AudioCache.sizeMb(context)) }
    fun upd(f: (Settings) -> Settings) {
        repo.update(f)
        Reminders.schedule(context, repo.value)
    }
    fun pickTime(current: Int, onPick: (Int) -> Unit) {
        val m = if (current < 0) 21 * 60 else current
        TimePickerDialog(context, { _, h, min -> onPick(h * 60 + min) }, m / 60, m % 60, false).show()
    }
    ScreenScaffold(title = "الإعدادات", back = true) { pad ->
        Column(Modifier.padding(pad).padding(horizontal = 16.dp).verticalScroll(rememberScrollState())) {
            OutlinedTextField(
                s.userName, { v -> upd { it.copy(userName = v) } },
                label = { Text("اسمك") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
            SectionTitle("الحلقة مع الشيخ")
            OutlinedTextField(
                s.sheikhName, { v -> upd { it.copy(sheikhName = v) } },
                label = { Text("اسم الشيخ") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            Text("أيام الحلقة:", Modifier.padding(top = 8.dp))
            SheikhDaysPicker(s.sheikhDays) { d -> upd { it.copy(sheikhDays = d) } }
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("الحفظ الجديد يمشي على واجب الشيخ")
                    Text("بيقسّم صفحات الواجب على الأيام اللي قبل الحلقة", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                androidx.compose.material3.Switch(s.followAssignment, { v -> upd { it.copy(followAssignment = v) } })
            }

            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("حديث كل يوم للحفظ")
                    Text("من صحيح البخاري بترتيبه، مع الشرح (موسوعة الأحاديث النبوية)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                androidx.compose.material3.Switch(s.hadithEnabled, { v -> upd { it.copy(hadithEnabled = v) } })
            }

            SectionTitle("خطة الحفظ")
            DirectionPicker(s) { d -> upd { it.copy(direction = d) } }
            Stepper("صفحات الحفظ الجديد كل يوم", s.newPagesPerDay, 1..5, { v -> upd { it.copy(newPagesPerDay = v) } })
            Stepper("صفحات مراجعة القريب", s.nearCount, 5..40, { v -> upd { it.copy(nearCount = v) } })
            Stepper("دورة مراجعة البعيد (أيام)", s.farCycleDays, 2..30, { v -> upd { it.copy(farCycleDays = v) } })
            Stepper("أحزاب القراءة كل يوم", s.readingHizbsPerDay, 1..6, { v -> upd { it.copy(readingHizbsPerDay = v) } })
            Stepper("مكانك في القراءة (الحزب)", s.readingHizb, 1..60, { v -> upd { it.copy(readingHizb = v, readingAdvancedDay = -1) } })

            SectionTitle("التكرار والصوت")
            ReciterDropdown(s.reciter) { id -> upd { it.copy(reciter = id) } }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                Text("الصوت المحفوظ على الموبايل: ${"%.1f".format(cacheMb)} م.ب", Modifier.weight(1f))
                TextButton(onClick = { AudioCache.clear(context); cacheMb = 0.0 }) { Text("امسح") }
            }

            SectionTitle("التذكيرات")
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("تذكير الصبح بالورد", Modifier.weight(1f))
                TextButton(onClick = { pickTime(s.morningReminder) { v -> upd { it.copy(morningReminder = v) } } }) { Text(minutesText(s.morningReminder)) }
                TextButton(onClick = { upd { it.copy(morningReminder = -1) } }) { Text("اقفل") }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("تذكير التحضير الليلي", Modifier.weight(1f))
                TextButton(onClick = { pickTime(s.nightReminder) { v -> upd { it.copy(nightReminder = v) } } }) { Text(minutesText(s.nightReminder)) }
                TextButton(onClick = { upd { it.copy(nightReminder = -1) } }) { Text("اقفل") }
            }

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("متكسرش السلسلة (لو لسه مبدأتش)", Modifier.weight(1f))
                TextButton(onClick = { pickTime(s.streakReminder) { v -> upd { it.copy(streakReminder = v) } } }) { Text(minutesText(s.streakReminder)) }
                TextButton(onClick = { upd { it.copy(streakReminder = -1) } }) { Text("اقفل") }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("تذكير الحلقة (ليلتها والصبح)", Modifier.weight(1f))
                androidx.compose.material3.Switch(s.halaqaReminder, { v -> upd { it.copy(halaqaReminder = v) } })
            }

            SectionTitle("المصحف")
            Text("شكل الصفحة:")
            listOf(0 to "صفحات المصحف (١٥ سطر زي المطبوع)", 1 to "نص متصل (تقدر تكبّر الخط)").forEach { (v, label) ->
                Row(Modifier.fillMaxWidth().clickable { upd { it.copy(mushafLayout = v) } }, verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = s.mushafLayout == v, onClick = { upd { it.copy(mushafLayout = v) } })
                    Text(label)
                }
            }
            if (s.mushafLayout == 1) Stepper("حجم خط المصحف", s.fontSize, 16..40, { v -> upd { it.copy(fontSize = v) } })

            SectionTitle("عام")
            HorizontalDivider(Modifier.padding(vertical = 16.dp))
            Text(
                "نص المصحف: الرسم العثماني من مشروع تنزيل، وتقسيم صفحات مصحف المدينة. الخطوط: أميري قرآن، ريم كوفي، IBM Plex Sans Arabic. الصوت: everyayah.com.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReciterDropdown(selected: String, onPick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = open, onExpandedChange = { open = it }) {
        OutlinedTextField(
            value = RECITERS.firstOrNull { it.id == selected }?.name ?: "",
            onValueChange = {}, readOnly = true, label = { Text("القارئ") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(open) },
            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            RECITERS.forEach { r ->
                DropdownMenuItem(text = { Text(r.name) }, onClick = { onPick(r.id); open = false })
            }
        }
    }
}
