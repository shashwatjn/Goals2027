package com.shashwat.goals2027

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val BgC = Color(0xFF0B0F1A)
val SurfaceC = Color(0xFF141A2B)
val CardC = Color(0xFF1A2236)
val TrackC = Color(0xFF26304A)
val Amber = Color(0xFFF5A524)
val TextC = Color(0xFFEDEFF5)
val MutedC = Color(0xFF8A93A8)
val GreenC = Color(0xFF3DDC97)
val RedC = Color(0xFFFF6B6B)
val BlueC = Color(0xFF5B8CFF)

fun statusColor(kind: Int): Color = when (kind) {
    1 -> GreenC
    2 -> RedC
    3 -> Amber
    else -> MutedC
}

@Composable
fun GCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(CardC, RoundedCornerShape(20.dp))
            .padding(16.dp),
        content = content
    )
}

@Composable
fun Chip(text: String, color: Color) {
    Box(
        Modifier
            .background(color.copy(alpha = 0.18f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(text, color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun ProgressBar(p: Float, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(8.dp)
            .background(TrackC, RoundedCornerShape(50))
    ) {
        Box(
            Modifier
                .fillMaxWidth(p.coerceIn(0f, 1f))
                .height(8.dp)
                .background(color, RoundedCornerShape(50))
        )
    }
}

@Composable
fun DoubleRing(outer: Float, inner: Float, size: Dp = 120.dp) {
    Canvas(Modifier.size(size)) {
        val w = 11.dp.toPx()
        val gap = w * 1.5f
        val outerSize = Size(this.size.width - w, this.size.height - w)
        drawArc(
            color = TrackC, startAngle = -90f, sweepAngle = 360f, useCenter = false,
            topLeft = Offset(w / 2, w / 2), size = outerSize, style = Stroke(w)
        )
        drawArc(
            color = Amber, startAngle = -90f, sweepAngle = 360f * outer.coerceIn(0f, 1f), useCenter = false,
            topLeft = Offset(w / 2, w / 2), size = outerSize, style = Stroke(w, cap = StrokeCap.Round)
        )
        val innerSize = Size(this.size.width - w - 2 * gap, this.size.height - w - 2 * gap)
        val off = Offset(w / 2 + gap, w / 2 + gap)
        drawArc(
            color = TrackC, startAngle = -90f, sweepAngle = 360f, useCenter = false,
            topLeft = off, size = innerSize, style = Stroke(w)
        )
        drawArc(
            color = GreenC, startAngle = -90f, sweepAngle = 360f * inner.coerceIn(0f, 1f), useCenter = false,
            topLeft = off, size = innerSize, style = Stroke(w, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun LineChart(values: List<Double>, target: Double?, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().height(140.dp)) {
        if (values.isEmpty()) return@Canvas
        val all = values + listOfNotNull(target)
        val mn = all.minOrNull() ?: 0.0
        val mx = all.maxOrNull() ?: 1.0
        val range = if (mx - mn > 0) mx - mn else 1.0
        val h = size.height.toDouble()
        fun y(v: Double): Float = (h - ((v - mn) / range * h * 0.8 + h * 0.1)).toFloat()
        if (target != null) {
            drawLine(
                color = MutedC, start = Offset(0f, y(target)), end = Offset(size.width, y(target)),
                strokeWidth = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 12f))
            )
        }
        val n = values.size
        fun x(i: Int): Float = if (n == 1) size.width / 2f else i * (size.width / (n - 1))
        for (i in 0 until n - 1) {
            drawLine(
                color = color, start = Offset(x(i), y(values[i])), end = Offset(x(i + 1), y(values[i + 1])),
                strokeWidth = 6f, cap = StrokeCap.Round
            )
        }
        for (i in 0 until n) {
            drawCircle(color = color, radius = 8f, center = Offset(x(i), y(values[i])))
        }
    }
}

@Composable
fun BarChart(values: List<Double?>, target: Double, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().height(120.dp)) {
        val logged = values.filterNotNull()
        val peak = (logged.maxOrNull() ?: target).coerceAtLeast(target)
        val low = (logged.minOrNull() ?: 0.0).coerceAtMost(0.0)
        val range = if (peak - low > 0) peak - low else 1.0
        val h = size.height.toDouble()
        fun y(v: Double): Float = (h - ((v - low) / range * h * 0.9 + h * 0.05)).toFloat()
        val n = values.size
        val slot = size.width / n
        val bw = slot * 0.6f
        drawLine(
            color = MutedC, start = Offset(0f, y(target)), end = Offset(size.width, y(target)),
            strokeWidth = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 12f))
        )
        for (i in 0 until n) {
            val v = values[i] ?: continue
            val top = y(maxOf(v, 0.0))
            val bottom = y(minOf(v, 0.0))
            drawRect(
                color = if (v >= target) GreenC else if (v >= 0) Amber else RedC,
                topLeft = Offset(i * slot + (slot - bw) / 2f, top),
                size = Size(bw, (bottom - top).coerceAtLeast(3f))
            )
        }
    }
}
