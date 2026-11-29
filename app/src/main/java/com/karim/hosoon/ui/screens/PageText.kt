package com.karim.hosoon.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karim.hosoon.data.Ayah
import com.karim.hosoon.data.Mistake
import com.karim.hosoon.data.PageLine
import com.karim.hosoon.data.QuranData
import com.karim.hosoon.data.ar
import com.karim.hosoon.ui.Danger
import com.karim.hosoon.ui.QuranFont
import com.karim.hosoon.ui.Saffron
import com.karim.hosoon.ui.Turquoise

private val AyahGold = Color(0xFFB07A12)
private val PaperLight = Color(0xFFFFFEFA)
private val PaperDark = Color(0xFF131D2B)

const val BASMALA = "بِسۡمِ ٱللَّهِ ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ"

/** How a single word is drawn: its text and an optional style. */
typealias WordRender = (ayah: Ayah, index: Int, word: String) -> Pair<String, SpanStyle?>

val PlainWords: WordRender = { _, _, w -> w to null }

fun mistakeWords(mistakes: List<Mistake>): WordRender {
    val set = mistakes.filter { !it.resolved }.map { Triple(it.surah, it.ayah, it.wordIndex) }.toSet()
    return { a, i, w ->
        if (Triple(a.surah, a.ayah, i) in set || Triple(a.surah, a.ayah, -1) in set)
            w to SpanStyle(color = Danger, textDecoration = TextDecoration.Underline)
        else w to null
    }
}

/** Width of an ayah-end medallion relative to the font size. */
private const val MARKER_EM = 1.05f

/** The ayah-end medallion: a small double circle with the ayah number inside, as in the printed mushaf. */
@Composable
private fun AyahMarker(n: Int, fs: androidx.compose.ui.unit.TextUnit, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val d = with(density) { (fs * MARKER_EM).toDp() }
    Box(
        modifier.size(d).drawBehind {
            drawCircle(AyahGold, radius = size.minDimension / 2 - 1.dp.toPx(), style = androidx.compose.ui.graphics.drawscope.Stroke(1.2.dp.toPx()))
            drawCircle(AyahGold.copy(alpha = 0.45f), radius = size.minDimension / 2 - 3.dp.toPx(), style = androidx.compose.ui.graphics.drawscope.Stroke(0.6.dp.toPx()))
        },
        contentAlignment = Alignment.Center,
    ) {
        val digits = n.ar()
        Text(
            digits,
            style = TextStyle(fontFamily = com.karim.hosoon.ui.PlexFont, fontSize = fs * (if (digits.length >= 3) 0.34f else 0.42f), lineHeight = fs * 0.5f),
            color = AyahGold, maxLines = 1, softWrap = false,
        )
    }
}

/**
 * One page of the Madani mushaf: the same 15 lines as the printed page, each line justified to
 * the page width, inside a framed "paper" page. Taps on any word select its ayah.
 */
@Composable
fun PageContent(
    q: QuranData,
    page: Int,
    @Suppress("UNUSED_PARAMETER") fontSize: Int,
    modifier: Modifier = Modifier,
    words: WordRender = PlainWords,
    highlight: Set<Int> = emptySet(),
    onTapAyah: (Ayah) -> Unit = {},
) {
    val dark = isSystemInDarkTheme()
    val paper = if (dark) PaperDark else PaperLight
    val first = q.page(page).first()
    BoxWithConstraints(modifier.fillMaxWidth()) {
        // Inside a scrolling parent the height is unbounded: use the printed page's proportions.
        val pageHeight: Dp = if (constraints.hasBoundedHeight) maxHeight else maxWidth * 1.55f
        Column(
            Modifier.fillMaxWidth().height(pageHeight)
                .background(paper, RoundedCornerShape(6.dp))
                .border(1.5.dp, Saffron, RoundedCornerShape(6.dp))
                .padding(3.dp)
                .border(0.8.dp, Turquoise.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp)) {
                Text(q.pageSurahNames(page), Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("الجزء ${first.juz.ar()}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            MushafLines(q, page, Modifier.weight(1f).fillMaxWidth(), words, highlight, onTapAyah)
            Text(page.ar(), Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelMedium, color = AyahGold)
        }
    }
}

@Composable
private fun MushafLines(
    q: QuranData,
    page: Int,
    modifier: Modifier,
    words: WordRender,
    highlight: Set<Int>,
    onTapAyah: (Ayah) -> Unit,
) {
    val lines = remember(page) { q.pageLines(page) }
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val ink = MaterialTheme.colorScheme.onSurface
    val selBg = MaterialTheme.colorScheme.tertiaryContainer
    val special = page <= 2
    BoxWithConstraints(modifier) {
        val slots = if (special) 15 else lines.size.coerceAtLeast(15)
        val lineH = maxHeight / slots
        val availW = with(density) { maxWidth.toPx() }
        // Font size so the widest line just fits the page width, capped by the line height.
        val base = 20.sp
        val widths = remember(page, availW) {
            lines.map { l ->
                if (l !is PageLine.Words) 0f else {
                    val text = measurer.measure(l.words.joinToString(" ") { it.text }, TextStyle(fontFamily = QuranFont, fontSize = base)).size.width.toFloat()
                    val markers = l.words.count { it.endsAyah } * with(density) { (base * MARKER_EM).toPx() + (base * 0.3f).toPx() }
                    text + markers
                }
            }
        }
        val widest = (widths.maxOrNull() ?: 1f).coerceAtLeast(1f)
        val byWidth = base.value * (availW * 0.96f) / widest
        val byHeight = with(density) { (lineH * 0.50f).toSp().value }
        val fs = minOf(byWidth, byHeight, if (special) 26f else 40f).sp
        val style = TextStyle(fontFamily = QuranFont, fontSize = fs, lineHeight = fs * 1.2f, color = ink)
        val scale = fs.value / base.value

        Column(Modifier.fillMaxSize(), verticalArrangement = if (special) Arrangement.Center else Arrangement.Top) {
            lines.forEachIndexed { i, line ->
                Box(Modifier.fillMaxWidth().height(lineH), contentAlignment = Alignment.Center) {
                    when (line) {
                        is PageLine.Header -> SurahBand(q.surah(line.surah).name, fs)
                        PageLine.Basmala -> Text(BASMALA, style = style, textAlign = TextAlign.Center)
                        is PageLine.Words -> {
                            val natural = widths[i] * scale
                            val justify = !special && natural > availW * 0.72f
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = if (justify) Arrangement.SpaceBetween else Arrangement.spacedBy(with(density) { (fs * 0.28f).toDp() }, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                line.words.forEach { w ->
                                    val (txt, st) = words(w.ayah, w.index, w.text)
                                    val selected = w.ayah.index in highlight
                                    val tap = Modifier.clickable(remember { MutableInteractionSource() }, null) { onTapAyah(w.ayah) }
                                    Text(
                                        txt,
                                        style = style.merge(st?.let { TextStyle(color = it.color, textDecoration = it.textDecoration) } ?: TextStyle()),
                                        maxLines = 1, softWrap = false,
                                        modifier = tap.then(if (selected) Modifier.background(selBg, RoundedCornerShape(4.dp)) else Modifier),
                                    )
                                    if (w.endsAyah) AyahMarker(w.ayah.ayah, fs, tap.then(if (selected) Modifier.background(selBg, RoundedCornerShape(50)) else Modifier))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SurahBand(name: String, fs: androidx.compose.ui.unit.TextUnit) {
    Box(
        Modifier.fillMaxWidth().padding(vertical = 2.dp)
            .background(MaterialTheme.colorScheme.tertiaryContainer, RoundedCornerShape(50))
            .border(1.dp, Saffron, RoundedCornerShape(50)),
        contentAlignment = Alignment.Center,
    ) {
        Text("سُورَةُ $name", style = TextStyle(fontFamily = QuranFont, fontSize = fs * 0.95f), color = MaterialTheme.colorScheme.primary)
    }
}

/** Kept for the ayah sheet and other single-ayah views. */
@Composable
fun SurahHeader(name: String) = SurahBand(name, 22.sp)
