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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.withStyle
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
import androidx.compose.ui.text.style.TextOverflow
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

/** Colors of a mushaf page. Night is a warm, low-glare palette for reading in the dark. */
data class MushafColors(
    val paper: Color, val ink: Color, val marker: Color, val frameOuter: Color, val frameInner: Color,
    val band: Color, val bandText: Color, val margin: Color, val selection: Color, val surround: Color,
)

val MushafDay = MushafColors(
    paper = Color(0xFFFFFEFA), ink = Color(0xFF17202B), marker = Color(0xFFB07A12), frameOuter = Saffron,
    frameInner = Turquoise.copy(alpha = 0.6f), band = Color(0xFFF8EACB), bandText = Color(0xFF1F3D63),
    margin = Color(0xFF55606C), selection = Color(0xFFF8EACB), surround = Color(0xFFF3F5F1),
)

val MushafNight = MushafColors(
    paper = Color(0xFF17140F), ink = Color(0xFFE8DEC6), marker = Color(0xFFC9993A), frameOuter = Color(0xFF8C6A28),
    frameInner = Color(0xFF3E5A57), band = Color(0xFF2A2318), bandText = Color(0xFFE2C27A),
    margin = Color(0xFF9C9180), selection = Color(0xFF3A3020), surround = Color(0xFF0E0C09),
)

/** Resolves the mushaf palette: 0 = automatic (dark phone theme, or between 7 pm and 5 am), 1 = day, 2 = night. */
@Composable
fun mushafColors(mode: Int): MushafColors {
    val systemDark = isSystemInDarkTheme()
    val hour = java.time.LocalTime.now().hour
    val night = when (mode) {
        1 -> false
        2 -> true
        else -> systemDark || hour >= 19 || hour < 5
    }
    return if (night) MushafNight else MushafDay
}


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
private fun AyahMarker(n: Int, fs: androidx.compose.ui.unit.TextUnit, color: Color, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val d = with(density) { (fs * MARKER_EM).toDp() }
    Box(
        modifier.size(d).drawBehind {
            drawCircle(color, radius = size.minDimension / 2 - 1.dp.toPx(), style = androidx.compose.ui.graphics.drawscope.Stroke(1.2.dp.toPx()))
            drawCircle(color.copy(alpha = 0.45f), radius = size.minDimension / 2 - 3.dp.toPx(), style = androidx.compose.ui.graphics.drawscope.Stroke(0.6.dp.toPx()))
        },
        contentAlignment = Alignment.Center,
    ) {
        val digits = n.ar()
        Text(
            digits,
            style = TextStyle(fontFamily = com.karim.hosoon.ui.PlexFont, fontSize = fs * (if (digits.length >= 3) 0.34f else 0.42f), lineHeight = fs * 0.5f),
            color = color, maxLines = 1, softWrap = false,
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
    colors: MushafColors = if (isSystemInDarkTheme()) MushafNight else MushafDay,
    onTapAyah: (Ayah) -> Unit = {},
) {
    val settings = com.karim.hosoon.HosoonApp.instance.settings.flow.collectAsState().value
    if (settings.mushafLayout == 1) {
        FlowingPage(q, page, settings.fontSize, modifier, words, highlight, colors, onTapAyah)
        return
    }
    val first = q.page(page).first()
    BoxWithConstraints(modifier.fillMaxWidth()) {
        // Inside a scrolling parent the height is unbounded: use the printed page's proportions.
        val pageHeight: Dp = if (constraints.hasBoundedHeight) maxHeight else maxWidth * 1.55f
        Column(
            Modifier.fillMaxWidth().height(pageHeight)
                .background(colors.paper, RoundedCornerShape(6.dp))
                .border(1.5.dp, colors.frameOuter, RoundedCornerShape(6.dp))
                .padding(3.dp)
                .border(0.8.dp, colors.frameInner, RoundedCornerShape(4.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp)) {
                Text(q.pageSurahNames(page), Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = colors.margin)
                Text("الجزء ${first.juz.ar()}", style = MaterialTheme.typography.labelSmall, color = colors.margin)
            }
            MushafLines(q, page, Modifier.weight(1f).fillMaxWidth(), words, highlight, colors, onTapAyah)
            Text(page.ar(), Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelMedium, color = colors.marker)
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
    colors: MushafColors,
    onTapAyah: (Ayah) -> Unit,
) {
    val lines = remember(page) { q.pageLines(page) }
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val ink = colors.ink
    val selBg = colors.selection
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
        val style = TextStyle(
            fontFamily = QuranFont, fontSize = fs, lineHeight = fs * 1.9f, color = ink,
            lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center, androidx.compose.ui.text.style.LineHeightStyle.Trim.None),
        )
        val scale = fs.value / base.value

        Column(Modifier.fillMaxSize(), verticalArrangement = if (special) Arrangement.Center else Arrangement.Top) {
            lines.forEachIndexed { i, line ->
                Box(Modifier.fillMaxWidth().height(lineH), contentAlignment = Alignment.Center) {
                    when (line) {
                        is PageLine.Header -> SurahBand(q.surah(line.surah).name, fs, colors)
                        PageLine.Basmala -> Text(BASMALA, style = style, textAlign = TextAlign.Center, maxLines = 1, softWrap = false, overflow = TextOverflow.Visible)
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
                                        maxLines = 1, softWrap = false, overflow = TextOverflow.Visible,
                                        modifier = tap.then(if (selected) Modifier.background(selBg, RoundedCornerShape(4.dp)) else Modifier),
                                    )
                                    if (w.endsAyah) AyahMarker(w.ayah.ayah, fs, colors.marker, tap.then(if (selected) Modifier.background(selBg, RoundedCornerShape(50)) else Modifier))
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
private fun SurahBand(name: String, fs: androidx.compose.ui.unit.TextUnit, colors: MushafColors = MushafDay, fill: Boolean = true) {
    Box(
        Modifier.fillMaxWidth().then(if (fill) Modifier.fillMaxHeight(0.86f) else Modifier.padding(vertical = 2.dp))
            .background(colors.band, RoundedCornerShape(50))
            .border(1.dp, colors.frameOuter, RoundedCornerShape(50)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "سُورَةُ $name",
            style = TextStyle(
                fontFamily = QuranFont, fontSize = fs * 0.82f, lineHeight = fs * 1.4f,
                lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center, androidx.compose.ui.text.style.LineHeightStyle.Trim.None),
            ),
            color = colors.bandText, maxLines = 1, softWrap = false, overflow = TextOverflow.Visible,
        )
    }
}

/** Kept for the ayah sheet and other single-ayah views. */
@Composable
fun SurahHeader(name: String) = SurahBand(name, 24.sp, fill = false)

/** The earlier continuous-text view: ayahs flow as paragraphs, scrolling vertically. */
@Composable
private fun FlowingPage(
    q: QuranData,
    page: Int,
    fontSize: Int,
    modifier: Modifier,
    words: WordRender,
    highlight: Set<Int>,
    colors: MushafColors,
    onTapAyah: (Ayah) -> Unit,
) {
    val ayahs = q.page(page)
    val blocks = remember(page) {
        val out = mutableListOf<Pair<Int?, MutableList<Ayah>>>()
        for (a in ayahs) {
            if (a.ayah == 1 || out.isEmpty()) out += (if (a.ayah == 1) a.surah else null) to mutableListOf()
            out.last().second += a
        }
        out
    }
    Column(
        modifier.background(colors.paper, RoundedCornerShape(6.dp))
            .border(1.dp, colors.frameOuter, RoundedCornerShape(6.dp))
            .verticalScroll(androidx.compose.foundation.rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        blocks.forEach { (surahStart, list) ->
            if (surahStart != null) {
                SurahBand(q.surah(surahStart).name, (fontSize + 2).sp, colors, fill = false)
                if (surahStart != 1 && surahStart != 9) {
                    Text(BASMALA, Modifier.fillMaxWidth().padding(vertical = 4.dp), textAlign = TextAlign.Center, color = colors.ink,
                        style = TextStyle(fontFamily = QuranFont, fontSize = fontSize.sp, lineHeight = (fontSize * 1.9).sp))
                }
            }
            FlowingParagraph(list, fontSize, words, highlight, colors, onTapAyah)
        }
        Text(page.ar(), Modifier.fillMaxWidth().padding(12.dp), textAlign = TextAlign.Center, color = colors.marker, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun FlowingParagraph(
    ayahs: List<Ayah>,
    fontSize: Int,
    words: WordRender,
    highlight: Set<Int>,
    colors: MushafColors,
    onTapAyah: (Ayah) -> Unit,
) {
    val text = androidx.compose.ui.text.buildAnnotatedString {
        ayahs.forEach { a ->
            val start = length
            val bg = if (a.index in highlight) colors.selection else Color.Unspecified
            withStyle(SpanStyle(background = bg)) {
                a.words.forEachIndexed { i, w ->
                    val (t, style) = words(a, i, w)
                    if (style != null) withStyle(style) { append(t) } else append(t)
                    append(' ')
                }
                withStyle(SpanStyle(color = colors.marker)) { append("﴿${a.ayah.ar()}﴾") }
            }
            append(' ')
            addStringAnnotation("a", a.index.toString(), start, length)
        }
    }
    var layout by remember { androidx.compose.runtime.mutableStateOf<androidx.compose.ui.text.TextLayoutResult?>(null) }
    Text(
        text,
        style = TextStyle(fontFamily = QuranFont, fontSize = fontSize.sp, lineHeight = (fontSize * 2.0).sp, textAlign = TextAlign.Justify),
        color = colors.ink,
        onTextLayout = { layout = it },
        modifier = Modifier.fillMaxWidth().pointerInput(ayahs) {
            detectTapGestures { pos ->
                val l = layout ?: return@detectTapGestures
                val off = l.getOffsetForPosition(pos)
                val idx = text.getStringAnnotations("a", off, off).firstOrNull()?.item?.toIntOrNull() ?: return@detectTapGestures
                ayahs.firstOrNull { it.index == idx }?.let(onTapAyah)
            }
        },
    )
}
