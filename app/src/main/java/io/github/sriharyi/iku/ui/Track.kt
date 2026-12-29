package io.github.sriharyi.iku.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.dp
import io.github.sriharyi.iku.logic.Flat
import io.github.sriharyi.iku.logic.Route

const val TRACK_WIDE = 364f
const val TRACK_HIGH = 272f

/** Fits the track, or anything of the same shape, into the room there is. */
@Composable
fun TrackBox(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val width = minOf(maxWidth, maxHeight * (TRACK_WIDE / TRACK_HIGH))
        Box(Modifier.size(width, width * (TRACK_HIGH / TRACK_WIDE)), contentAlignment = Alignment.Center, content = content)
    }
}

/**
 * The running track. One lap is one round, in its own lane, and lane 0 is the inner one. A lap starts at the
 * top and runs to the left, so the pace that starts the walk always has the left half.
 */
@Composable
fun Track(
    rounds: Int,
    /** How many laps are walked, such as 1.5. */
    laps: Float,
    left: Color,
    right: Color,
    ahead: Color,
    field: Color,
    modifier: Modifier = Modifier,
    /** Fills the whole track, for the one that is a button. */
    fill: Color? = null,
    runner: Boolean = false,
) {
    Canvas(modifier) {
        val scale = size.width / TRACK_WIDE
        scale(scale, scale, pivot = Offset.Zero) {
            if (fill != null) drawRoundRect(fill, size = Size(TRACK_WIDE, TRACK_HIGH), cornerRadius = CornerRadius(136f))
            val apart = 72f / rounds
            val stroke = Stroke(apart - 3)
            var place: Offset? = null
            for (lane in 0 until rounds) {
                val measure = PathMeasure().apply { setPath(lap(64 + (lane + 0.5f) * apart), false) }
                val length = measure.length
                fun part(from: Float, to: Float, color: Color) {
                    if (to <= from) return
                    val path = Path()
                    measure.getSegment(from * length, to * length, path, true)
                    drawPath(path, color, style = stroke)
                }
                val done = (laps - lane).coerceIn(0f, 1f)
                part(done, 1f, ahead)
                part(0f, minOf(done, 0.5f), left)
                part(0.5f, done, right)
                if (laps >= lane && (laps < lane + 1 || lane == rounds - 1)) place = measure.getPosition(done * length)
            }
            val cut = fill ?: field
            drawLine(cut, Offset(182f, 0f), Offset(182f, 72f), 4f)
            drawLine(cut, Offset(182f, 200f), Offset(182f, 272f), 4f)
            place?.takeIf { runner }?.let {
                val radius = (apart / 2 + 4).coerceIn(13f, 20f)
                drawCircle(cut, radius, it)
                drawCircle(left, radius - 4, it)
            }
        }
    }
}

private fun lap(r: Float) = Path().apply {
    moveTo(182f, 136 - r)
    lineTo(136f, 136 - r)
    arcTo(Rect(Offset(136f, 136f), r), -90f, -180f, false)
    lineTo(228f, 136 + r)
    arcTo(Rect(Offset(228f, 136f), r), 90f, -180f, false)
    lineTo(182f, 136 - r)
}

/** The way a free walk went, north up, as large as it fits. */
@Composable
fun RoutePicture(route: Route, modifier: Modifier = Modifier, walkerAtEnd: Boolean = false) {
    val ink = colors.ink
    val background = colors.background
    Canvas(modifier.clipToBounds()) { drawRoute(route, ink, background, walkerAtEnd) }
}

private fun DrawScope.drawRoute(route: Route, ink: Color, background: Color, walkerAtEnd: Boolean) {
    val start = route.firstOrNull()?.firstOrNull() ?: return
    val flat = Flat(start)
    val lines = route.map { line -> line.map { Offset(flat.x(it.lon).toFloat(), -flat.y(it.lat).toFloat()) } }
    val all = lines.flatten()
    val left = all.minOf { it.x }
    val top = all.minOf { it.y }
    val wide = all.maxOf { it.x } - left
    val high = all.maxOf { it.y } - top
    val edge = 14.dp.toPx()
    // A walk of a few steps stays small instead of filling the picture.
    val scale = minOf((size.width - 2 * edge) / maxOf(wide, 60f), (size.height - 2 * edge) / maxOf(high, 60f))
    val shift = Offset((size.width - wide * scale) / 2, (size.height - high * scale) / 2)
    fun at(point: Offset) = Offset((point.x - left) * scale, (point.y - top) * scale) + shift

    lines.forEach { line ->
        val path = Path().apply {
            line.forEachIndexed { i, point -> at(point).let { if (i == 0) moveTo(it.x, it.y) else lineTo(it.x, it.y) } }
        }
        drawPath(path, ink, style = Stroke(6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
    // An open ring where it began, a full dot where it ended.
    val from = at(all.first())
    val to = at(all.last())
    drawCircle(background, 10.dp.toPx(), from)
    drawCircle(ink, 7.5.dp.toPx(), from, style = Stroke(3.dp.toPx()))
    val radius = if (walkerAtEnd) 13.dp.toPx() else 10.dp.toPx()
    drawCircle(background, radius, to)
    drawCircle(ink, radius - 4.dp.toPx(), to)
}
