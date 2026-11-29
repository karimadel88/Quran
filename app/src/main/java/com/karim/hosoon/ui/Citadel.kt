package com.karim.hosoon.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karim.hosoon.data.ar

private val CourseLight = Color(0xFFE8E2D3)
private val CourseDark = Color(0xFFB7A584)
private val WallStone = Color(0xFF2A4264)
private val WallLine = Color(0xFF3A5478)
private val WindowDark = Color(0xFF0B1625)

/** Tower heights as a fraction of the drawing height, right to left (fortress 1 → 5). */
private val HEIGHTS = listOf(0.56f, 0.66f, 0.78f, 0.66f, 0.56f)

private fun towerPath(left: Float, top: Float, right: Float, ground: Float, merlon: Float): Path {
    val seg = (right - left) / 5f
    return Path().apply {
        moveTo(left, ground)
        lineTo(left, top - merlon)
        for (i in 0 until 5) {
            val x0 = left + i * seg
            val x1 = x0 + seg
            val up = i % 2 == 0
            lineTo(x0, if (up) top - merlon else top)
            lineTo(x1, if (up) top - merlon else top)
        }
        lineTo(right, ground)
        close()
    }
}

/**
 * The home-screen citadel: five towers, one per fortress. A finished fortress rises in
 * alternating (ablaq) stone courses and its window lights up. The streak flies on the middle tower.
 */
@Composable
fun Citadel(done: List<Boolean>, streak: Int, modifier: Modifier = Modifier, height: Dp = 176.dp) {
    val progress = done.mapIndexed { i, d ->
        animateFloatAsState(
            targetValue = if (d) 1f else 0.14f,
            animationSpec = tween(durationMillis = 900, delayMillis = i * 60, easing = FastOutSlowInEasing),
            label = "tower$i",
        ).value
    }
    val measurer = rememberTextMeasurer()
    Canvas(modifier.fillMaxWidth().height(height)) {
        val w = size.width
        val h = size.height
        val ground = h - 6.dp.toPx()
        val slot = w / 5f
        val towerW = slot * 0.56f
        val merlon = 7.dp.toPx()
        val course = 7.dp.toPx()
        fun cx(i: Int) = w - (i + 0.5f) * slot // fortress 1 on the right (RTL)

        // Curtain wall: always standing, the foundation the towers rise from.
        val wallTop = ground - h * 0.30f
        val wallPath = towerPath(cx(4), wallTop, cx(0), ground, merlon * 0.7f)
        drawPath(wallPath, WallStone)
        var y = ground - course
        while (y > wallTop) { drawLine(WallLine, Offset(cx(4), y), Offset(cx(0), y), 1.dp.toPx()); y -= course }
        // Gate
        val gateW = slot * 0.34f
        val gateH = h * 0.18f
        drawGate(Offset(w / 2f, ground), gateW, gateH)

        for (i in 0 until 5) {
            val left = cx(i) - towerW / 2f
            val right = cx(i) + towerW / 2f
            val top = ground - h * HEIGHTS[i]
            val path = towerPath(left, top, right, ground, merlon)
            val p = progress[i]
            // Base fill so the tower reads as a silhouette even when unbuilt.
            drawPath(path, Color(0xFF1A2D47))
            val fillTop = ground - p * (ground - top + merlon)
            clipPath(path) {
                var cy = ground
                var k = 0
                while (cy > fillTop) {
                    val ch = minOf(course, cy - fillTop)
                    drawRect(if (k % 2 == 0) CourseLight else CourseDark, Offset(left, cy - ch), Size(towerW, ch))
                    cy -= course; k++
                }
            }
            val built = p > 0.97f
            drawPath(
                path,
                if (built) CourseLight else Limestone.copy(alpha = 0.35f),
                style = Stroke(width = 1.4.dp.toPx(), pathEffect = if (built) null else PathEffect.dashPathEffect(floatArrayOf(6f, 6f))),
            )
            // Arched window
            val ww = towerW * 0.26f
            val wh = ww * 1.7f
            val wy = top + (ground - top) * 0.22f
            val lit = p > 0.85f
            if (lit) drawCircle(Brush.radialGradient(listOf(Saffron.copy(alpha = 0.55f), Color.Transparent), center = Offset(cx(i), wy + wh / 2), radius = ww * 2.4f), ww * 2.4f, Offset(cx(i), wy + wh / 2))
            drawArchWindow(Offset(cx(i), wy), ww, wh, if (lit) Saffron else WindowDark)
        }

        // Flag with the streak on the tallest tower.
        val fx = cx(2) + towerW * 0.18f
        val ftop = ground - h * HEIGHTS[2] - merlon
        val poleTop = ftop - 26.dp.toPx()
        drawLine(CourseLight, Offset(fx, ftop), Offset(fx, poleTop), 2.dp.toPx())
        val fw = 44.dp.toPx()
        val fh = 22.dp.toPx()
        val flag = Path().apply {
            moveTo(fx, poleTop); lineTo(fx - fw, poleTop); lineTo(fx - fw + 8.dp.toPx(), poleTop + fh / 2); lineTo(fx - fw, poleTop + fh); lineTo(fx, poleTop + fh); close()
        }
        drawPath(flag, if (streak > 0) Saffron else Limestone.copy(alpha = 0.5f))
        val label = measurer.measure(streak.ar(), TextStyle(fontFamily = DisplayFont, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Night))
        drawText(label, topLeft = Offset(fx - fw / 2f - label.size.width / 2f + 3.dp.toPx(), poleTop + fh / 2 - label.size.height / 2f))

        drawRect(Color(0xFF0C1828), Offset(0f, ground), Size(w, h - ground))
    }
}

private fun DrawScope.drawArchWindow(topCenter: Offset, w: Float, h: Float, color: Color) {
    val r = w / 2f
    val path = Path().apply {
        moveTo(topCenter.x - r, topCenter.y + h)
        lineTo(topCenter.x - r, topCenter.y + r)
        arcTo(Rect(topCenter.x - r, topCenter.y, topCenter.x + r, topCenter.y + w), 180f, 180f, false)
        lineTo(topCenter.x + r, topCenter.y + h)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.drawGate(bottomCenter: Offset, w: Float, h: Float) {
    drawArchWindow(Offset(bottomCenter.x, bottomCenter.y - h), w, h, WindowDark)
    drawRoundRect(Saffron.copy(alpha = 0.18f), Offset(bottomCenter.x - w / 2f, bottomCenter.y - h * 0.45f), Size(w, h * 0.45f), CornerRadius(2f))
}

/** A small tower glyph for list rows. */
@Composable
fun TowerGlyph(done: Boolean, modifier: Modifier = Modifier) {
    val color = if (done) Turquoise else Limestone
    Canvas(modifier.size(28.dp, 32.dp)) {
        val path = towerPath(size.width * 0.12f, size.height * 0.28f, size.width * 0.88f, size.height, 4.dp.toPx())
        if (done) drawPath(path, color) else drawPath(path, color, style = Stroke(1.6.dp.toPx()))
        drawArchWindow(Offset(size.width / 2, size.height * 0.42f), size.width * 0.22f, size.width * 0.36f, if (done) Saffron else color)
    }
}
