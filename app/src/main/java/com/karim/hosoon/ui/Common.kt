package com.karim.hosoon.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.karim.hosoon.data.PAGE_COUNT
import com.karim.hosoon.data.QuranData
import com.karim.hosoon.data.QuranRepository
import com.karim.hosoon.data.ar

val LocalNav = staticCompositionLocalOf<NavHostController> { error("no nav") }

/** Shows a spinner until the Quran text is loaded. */
@Composable
fun WithQuran(content: @Composable (QuranData) -> Unit) {
    val q by QuranRepository.data.collectAsState()
    val data = q
    if (data == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
    } else content(data)
}

@Composable
fun Stepper(label: String, value: Int, range: IntRange, onChange: (Int) -> Unit, display: (Int) -> String = { it.ar() }) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        FilledTonalIconButton(onClick = { if (value > range.first) onChange(value - 1) }) { Icon(Icons.Default.Remove, "أقل") }
        Text(display(value), Modifier.width(56.dp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        FilledTonalIconButton(onClick = { if (value < range.last) onChange(value + 1) }) { Icon(Icons.Default.Add, "أكثر") }
    }
}

/** A text field for a page number (1..604) that shows the surah names under it. */
@Composable
fun PageField(label: String, value: Int?, q: QuranData, modifier: Modifier = Modifier, onChange: (Int?) -> Unit) {
    var text by remember(value) { mutableStateOf(value?.toString() ?: "") }
    OutlinedTextField(
        value = text,
        onValueChange = { t ->
            text = t.filter { it.isDigit() }.take(3)
            onChange(text.toIntOrNull()?.takeIf { it in 1..PAGE_COUNT })
        },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        supportingText = { value?.let { Text(q.pageSurahNames(it), maxLines = 1) } },
        modifier = modifier,
    )
}

@Composable
fun SurahPickerDialog(q: QuranData, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    var filter by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } },
        title = { Text("اختار السورة") },
        text = {
            Column {
                OutlinedTextField(filter, { filter = it }, label = { Text("بحث") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(q.surahs.filter { filter.isBlank() || it.name.contains(filter.trim()) || it.number.toString() == filter.trim() }) { s ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onPick(s.number) }.padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(s.number.ar(), Modifier.width(36.dp), color = MaterialTheme.colorScheme.primary)
                            Text(s.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                            Text("${s.type} • ${s.ayahCount.ar()} آية", style = MaterialTheme.typography.bodySmall)
                        }
                        HorizontalDivider()
                    }
                }
            }
        },
    )
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.padding(top = 20.dp, bottom = 8.dp), style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.primary)
}

@Composable
fun EmptyState(text: String) {
    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

fun minutesText(m: Int): String = if (m < 0) "مقفول" else {
    val h = m / 60
    val h12 = if (h % 12 == 0) 12 else h % 12
    "${h12.ar()}:${(m % 60).toString().padStart(2, '0').map { "٠١٢٣٤٥٦٧٨٩"[it - '0'] }.joinToString("")} ${if (h < 12) "ص" else "م"}"
}

val ArrangementSmall = Arrangement.spacedBy(8.dp)

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ScreenScaffold(
    title: String,
    back: Boolean = false,
    subtitle: String? = null,
    actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {},
    fab: @Composable () -> Unit = {},
    content: @Composable (androidx.compose.foundation.layout.PaddingValues) -> Unit,
) {
    val nav = LocalNav.current
    androidx.compose.material3.Scaffold(
        topBar = {
            androidx.compose.material3.TopAppBar(
                title = {
                    Column {
                        Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 1)
                        if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                },
                navigationIcon = {
                    if (back) androidx.compose.material3.IconButton(onClick = { nav.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "رجوع")
                    }
                },
                actions = actions,
                colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    titleContentColor = MaterialTheme.colorScheme.primary,
                    navigationIconContentColor = MaterialTheme.colorScheme.primary,
                    actionIconContentColor = MaterialTheme.colorScheme.secondary,
                ),
            )
        },
        floatingActionButton = fab,
        content = content,
    )
}
