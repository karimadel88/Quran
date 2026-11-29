package com.karim.hosoon.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaMetadataRetriever
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.karim.hosoon.HosoonApp
import com.karim.hosoon.data.PAGE_COUNT
import com.karim.hosoon.data.ar
import com.karim.hosoon.player.PlayerBus
import com.karim.hosoon.record.Recorder
import com.karim.hosoon.record.Recording
import com.karim.hosoon.record.Recordings
import com.karim.hosoon.record.SimplePlayer
import com.karim.hosoon.ui.EmptyState
import com.karim.hosoon.ui.LocalNav
import com.karim.hosoon.ui.ScreenScaffold
import com.karim.hosoon.ui.WithQuran
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun durationText(ms: Long): String {
    val s = ms / 1000
    return "${(s / 60).ar()}:${(s % 60).toInt().ar().padStart(2, '٠')}"
}

@Composable
fun RecordScreen(pageArg: Int) {
    val context = LocalContext.current
    val nav = LocalNav.current
    val page = pageArg.coerceIn(1, PAGE_COUNT)
    val recorder = remember { Recorder(context) }
    val player = remember { SimplePlayer() }
    var recording by remember { mutableStateOf(false) }
    var startedAt by remember { mutableLongStateOf(0L) }
    var elapsed by remember { mutableLongStateOf(0L) }
    var playing by remember { mutableStateOf<String?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    var hideText by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    val list = remember(refresh) { Recordings.list(context, page) }
    val s = HosoonApp.instance.settings.flow.collectAsState().value

    DisposableEffect(Unit) { onDispose { recorder.stop(); player.stop() } }
    LaunchedEffect(recording) {
        while (recording) { elapsed = System.currentTimeMillis() - startedAt; delay(250) }
    }

    fun startRec() {
        error = null
        PlayerBus.stop(context)
        player.stop(); playing = null
        runCatching { recorder.start(page) }
            .onSuccess { recording = true; startedAt = System.currentTimeMillis() }
            .onFailure { error = "مقدرتش أبدأ التسجيل: ${it.message}" }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) startRec() else error = "محتاج إذن الميكروفون عشان أسجّل"
    }

    ScreenScaffold(
        title = "سجّل تسميعك",
        subtitle = "صفحة ${page.ar()}",
        back = true,
        actions = {
            IconButton(onClick = { hideText = !hideText }) { Icon(if (hideText) Icons.Default.Visibility else Icons.Default.VisibilityOff, "النص") }
        },
    ) { pad ->
        WithQuran { q ->
            Column(Modifier.padding(pad)) {
                LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(14.dp)) {
                    item {
                        if (hideText) Text(
                            "النص مخفي عشان تسمّع من حفظك 🙈\n${q.pageSurahNames(page)} — أول الصفحة: ${q.page(page).first().words.take(3).joinToString(" ")} …",
                            style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(8.dp),
                        ) else PageContent(q, page, s.fontSize)
                    }
                    item { HorizontalDivider(Modifier.padding(vertical = 8.dp)) }
                    item { Text("تسجيلاتك للصفحة دي", fontWeight = FontWeight.Bold) }
                    if (list.isEmpty()) item { EmptyState("لسه مسجّلتش. سجّل نفسك وبعدين قارن بصوت القارئ.") }
                    items(list, key = { it.id }) { r ->
                        RecordingRow(r, playing == r.file.path,
                            onPlay = {
                                if (playing == r.file.path) { player.stop(); playing = null }
                                else { player.play(r.file) { playing = null }; playing = r.file.path }
                            },
                            onDelete = { if (playing == r.file.path) player.stop(); r.file.delete(); refresh++ },
                        )
                    }
                }
                Card(Modifier.fillMaxWidth().padding(12.dp)) {
                    Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                        if (recording) Text("🔴 بيسجّل… ${durationText(elapsed)}", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Button(
                                onClick = {
                                    if (recording) { recorder.stop(); recording = false; refresh++ }
                                    else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) startRec()
                                    else permission.launch(Manifest.permission.RECORD_AUDIO)
                                },
                                colors = if (recording) ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error) else ButtonDefaults.buttonColors(),
                                modifier = Modifier.weight(1f).height(52.dp),
                            ) {
                                Icon(if (recording) Icons.Default.Stop else Icons.Default.Mic, null)
                                Text(if (recording) "  وقّف" else "  سجّل")
                            }
                            Button(onClick = { nav.navigate(playerRoute(q, page) + "&listen=1") }, modifier = Modifier.height(52.dp)) {
                                Icon(Icons.Default.Headphones, null); Text("  القارئ")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecordingRow(r: Recording, isPlaying: Boolean, onPlay: () -> Unit, onDelete: () -> Unit) {
    val duration = remember(r.id) {
        runCatching {
            MediaMetadataRetriever().run {
                setDataSource(r.file.path)
                val d = extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLong() ?: 0L
                release(); d
            }
        }.getOrDefault(0L)
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPlay) { Icon(if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow, "تشغيل", Modifier.size(28.dp)) }
        Column(Modifier.weight(1f)) {
            Text(SimpleDateFormat("EEEE d MMM • h:mm a", Locale("ar", "EG")).format(Date(r.createdAt)))
            Text(durationText(duration), style = MaterialTheme.typography.bodySmall)
        }
        IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, "حذف") }
    }
}
