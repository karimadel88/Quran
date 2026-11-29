package com.karim.hosoon.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karim.hosoon.data.Ayah
import com.karim.hosoon.data.Mistake
import com.karim.hosoon.data.QuranData
import com.karim.hosoon.data.ar
import com.karim.hosoon.ui.Danger
import com.karim.hosoon.ui.Gold
import com.karim.hosoon.ui.QuranFont

private val AyahGold = androidx.compose.ui.graphics.Color(0xFFB07A12)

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

/** Renders one mushaf page: surah headers, basmala and tappable ayahs. */
@Composable
fun PageContent(
    q: QuranData,
    page: Int,
    fontSize: Int,
    modifier: Modifier = Modifier,
    words: WordRender = PlainWords,
    highlight: Set<Int> = emptySet(),
    onTapAyah: (Ayah) -> Unit = {},
) {
    val ayahs = q.page(page)
    // Split the page into blocks at surah starts.
    val blocks = remember(page) {
        val out = mutableListOf<Pair<Int?, MutableList<Ayah>>>()
        for (a in ayahs) {
            if (a.ayah == 1 || out.isEmpty()) out += (if (a.ayah == 1) a.surah else null) to mutableListOf()
            out.last().second += a
        }
        out
    }
    Column(modifier) {
        blocks.forEach { (surahStart, list) ->
            if (surahStart != null) {
                SurahHeader(q.surah(surahStart).name)
                if (surahStart != 1 && surahStart != 9) {
                    Text(BASMALA, Modifier.fillMaxWidth().padding(vertical = 4.dp), textAlign = TextAlign.Center,
                        style = TextStyle(fontFamily = QuranFont, fontSize = fontSize.sp, lineHeight = (fontSize * 1.9).sp))
                }
            }
            AyahParagraph(list, fontSize, words, highlight, onTapAyah)
        }
    }
}

@Composable
fun SurahHeader(name: String) {
    Box(
        Modifier.fillMaxWidth().padding(vertical = 8.dp)
            .background(MaterialTheme.colorScheme.tertiaryContainer, RoundedCornerShape(10.dp))
            .border(1.dp, Gold, RoundedCornerShape(10.dp))
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text("سُورَةُ $name", style = TextStyle(fontFamily = QuranFont, fontSize = 22.sp), color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
fun AyahParagraph(
    ayahs: List<Ayah>,
    fontSize: Int,
    words: WordRender,
    highlight: Set<Int>,
    onTapAyah: (Ayah) -> Unit,
) {
    val hl = MaterialTheme.colorScheme.secondaryContainer
    val text: AnnotatedString = buildAnnotatedString {
        ayahs.forEach { a ->
            val start = length
            val bg = if (a.index in highlight) hl else Color.Unspecified
            withStyle(SpanStyle(background = bg)) {
                a.words.forEachIndexed { i, w ->
                    val (t, style) = words(a, i, w)
                    if (style != null) withStyle(style) { append(t) } else append(t)
                    append(' ')
                }
                withStyle(SpanStyle(color = AyahGold)) { append("﴿${a.ayah.ar()}﴾") }
            }
            append(' ')
            addStringAnnotation("a", a.index.toString(), start, length)
        }
    }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    Text(
        text,
        style = TextStyle(fontFamily = QuranFont, fontSize = fontSize.sp, lineHeight = (fontSize * 2.0).sp, textAlign = TextAlign.Justify),
        color = MaterialTheme.colorScheme.onSurface,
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
