package com.karim.hosoon.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Castle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.karim.hosoon.data.ar
import com.karim.hosoon.motivation.BADGES
import com.karim.hosoon.motivation.BadgeKind
import com.karim.hosoon.motivation.computeStats
import com.karim.hosoon.today
import com.karim.hosoon.ui.Limestone
import com.karim.hosoon.ui.Night
import com.karim.hosoon.ui.Saffron
import com.karim.hosoon.ui.ScreenScaffold
import com.karim.hosoon.ui.WithQuran
import kotlin.math.cos
import kotlin.math.sin

private fun kindIcon(k: BadgeKind) = when (k) {
    BadgeKind.PAGES -> Icons.AutoMirrored.Filled.MenuBook
    BadgeKind.JUZ -> Icons.Default.Layers
    BadgeKind.STREAK -> Icons.Default.LocalFireDepartment
    BadgeKind.DAY -> Icons.Default.Castle
    BadgeKind.HALAQA -> Icons.Default.Groups
    BadgeKind.TEST -> Icons.Default.Quiz
    BadgeKind.HADITH -> Icons.Default.AutoStories
}

/** Eight-pointed star medal (khatam), filled saffron when earned. */
@Composable
fun BadgeMedal(kind: BadgeKind, earned: Boolean, modifier: Modifier = Modifier) {
    val outline = MaterialTheme.colorScheme.outline
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2, size.height / 2)
            val ro = size.minDimension / 2
            val ri = ro * 0.78f
            val star = Path().apply {
                for (i in 0 until 16) {
                    val r = if (i % 2 == 0) ro else ri
                    val a = Math.toRadians(i * 22.5 - 90).toFloat()
                    val p = Offset(c.x + r * cos(a), c.y + r * sin(a))
                    if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                }
                close()
            }
            if (earned) {
                drawPath(star, Saffron)
                drawCircle(Night, ro * 0.56f, c)
                drawCircle(Saffron, ro * 0.56f, c, style = Stroke(1.5.dp.toPx()))
            } else {
                drawPath(star, outline.copy(alpha = 0.12f))
                drawPath(star, outline.copy(alpha = 0.6f), style = Stroke(1.2.dp.toPx()))
            }
        }
        Icon(kindIcon(kind), null, Modifier.fillMaxSize(0.38f), tint = if (earned) Saffron else outline)
    }
}

@Composable
fun AchievementsScreen() {
    ScreenScaffold(title = "إنجازاتي", back = true) { pad ->
        WithQuran { q ->
            val snap = rememberAppSnapshot()
            val st = computeStats(q, snap.memorized, snap.logs, snap.sessions, snap.mistakes, snap.correctAnswers, today(), snap.hadiths.size)
            val earned = BADGES.count { it.earned(st) }
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = pad.calculateTopPadding() + 8.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item(span = { GridItemSpan(3) }) {
                    Surface(color = Night, shape = MaterialTheme.shapes.large) {
                        Column(Modifier.padding(18.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                BigStat(st.streak.ar(), "سلسلتك دلوقتي")
                                BigStat(st.bestStreak.ar(), "أطول سلسلة")
                                BigStat(st.activeDays.ar(), "يوم شغل")
                            }
                            Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                BigStat(st.memorized.ar(), "صفحة محفوظة")
                                BigStat(st.juzDone.ar(), "جزء كامل")
                                BigStat(st.fullDays.ar(), "يوم كامل")
                            }
                        }
                    }
                }
                item(span = { GridItemSpan(3) }) {
                    Text("الأوسمة: ${earned.ar()} من ${BADGES.size.ar()}", Modifier.padding(top = 6.dp),
                        style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                }
                items(BADGES) { b ->
                    val got = b.earned(st)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        BadgeMedal(b.kind, got, Modifier.size(64.dp))
                        Text(b.title, Modifier.padding(top = 6.dp), style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center,
                            color = if (got) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(b.desc, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (!got) {
                            LinearProgressIndicator(progress = { b.progress(st) }, modifier = Modifier.fillMaxWidth(0.7f).padding(top = 4.dp),
                                color = MaterialTheme.colorScheme.secondary, trackColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                            Text("${b.value(st).coerceAtMost(b.target).ar()}/${b.target.ar()}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BigStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = Saffron)
        Text(label, style = MaterialTheme.typography.labelMedium, color = Limestone)
    }
}

