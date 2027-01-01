package io.github.sriharyi.iku.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import kotlin.math.roundToInt

// The track is drawn in a box of 364 by 272. The middle, where the words are, is 220 by 128.
const val TRACK_WIDTH = 364f
const val TRACK_HEIGHT = 272f
private const val EDGE = 72f
private const val MIDDLE_RADIUS = 64f
private const val CENTER_X = 182f
private const val CENTER_Y = 136f
private const val HALF_STRAIGHT = 46f

@Immutable
data class TrackColors(
    /** The half that the walk starts on, which is always the left one. */
    val first: Color,
    val second: Color,
    /** Lanes that are not walked yet. */
    val ahead: Color,
    /** What is behind the track. The two short lines across it have this color. */
    val background: Color,
    /** A dot where the walker is now, or null for none. */
    val runner: Color? = null,
)

/** The walk, seen from above: one lap is one round, and the inner lane is the first. */
@Composable
fun Track(rounds: Int, laps: Float, colors: TrackColors, inside: @Composable () -> Unit) {
    val halves = remember(rounds) { halfLaps(rounds) }
    Box {
        Canvas(Modifier.fillMaxSize()) {
            scale(size.width / TRACK_WIDTH, pivot = Offset.Zero) { track(rounds, laps, colors, halves) }
        }
        Box(Modifier.middleOfTrack(), contentAlignment = Alignment.Center) { inside() }
    }
}

/** Three lanes that nobody has walked on yet. */
@Composable
fun EmptyTrack(inside: @Composable () -> Unit) {
    val quiet = ikuColors.quiet
    Box {
        Canvas(Modifier.fillMaxSize()) {
            scale(size.width / TRACK_WIDTH, pivot = Offset.Zero) {
                for (lane in 0..2) {
                    val edge = 12f + lane * 24
                    drawRoundRect(
                        quiet,
                        topLeft = Offset(edge, edge),
                        size = Size(TRACK_WIDTH - 2 * edge, TRACK_HEIGHT - 2 * edge),
                        cornerRadius = CornerRadius(TRACK_HEIGHT / 2 - edge),
                        style = Stroke(21f),
                    )
                }
            }
        }
        Box(Modifier.middleOfTrack(), contentAlignment = Alignment.Center) { inside() }
    }
}

private fun DrawScope.track(rounds: Int, laps: Float, colors: TrackColors, halves: List<PathMeasure>) {
    val pitch = EDGE / rounds
    val lane = Stroke(pitch - 3)
    val walked = laps * 2
    halves.forEachIndexed { i, half ->
        val part = (walked - i).coerceIn(0f, 1f)
        if (part < 1) drawPath(half.part(1f), colors.ahead, style = lane)
        if (part > 0) drawPath(half.part(part), if (i % 2 == 0) colors.first else colors.second, style = lane)
    }
    drawLine(colors.background, Offset(CENTER_X, 0f), Offset(CENTER_X, EDGE), strokeWidth = 4f)
    drawLine(colors.background, Offset(CENTER_X, TRACK_HEIGHT - EDGE), Offset(CENTER_X, TRACK_HEIGHT), strokeWidth = 4f)
    if (colors.runner != null) {
        val i = walked.toInt().coerceAtMost(halves.lastIndex)
        val at = halves[i].run { getPosition(length * (walked - i).coerceIn(0f, 1f)) }
        val radius = (pitch / 2 + 4).coerceIn(13f, 20f)
        drawCircle(colors.runner, radius, at)
        drawCircle(colors.background, radius, at, style = Stroke(4f))
    }
}

private fun PathMeasure.part(share: Float) = Path().also { getSegment(0f, length * share, it, true) }

/** Every half lap in the order it is walked: from the top down the left side, then up the right side. */
private fun halfLaps(rounds: Int): List<PathMeasure> = (0 until rounds).flatMap { lane ->
    val r = MIDDLE_RADIUS + (lane + 0.5f) * EDGE / rounds
    val left = CENTER_X - HALF_STRAIGHT
    val right = CENTER_X + HALF_STRAIGHT
    listOf(
        Path().apply {
            moveTo(CENTER_X, CENTER_Y - r)
            lineTo(left, CENTER_Y - r)
            arcTo(Rect(Offset(left, CENTER_Y), r), 270f, -180f, forceMoveTo = false)
            lineTo(CENTER_X, CENTER_Y + r)
        },
        Path().apply {
            moveTo(CENTER_X, CENTER_Y + r)
            lineTo(right, CENTER_Y + r)
            arcTo(Rect(Offset(right, CENTER_Y), r), 90f, -180f, forceMoveTo = false)
            lineTo(CENTER_X, CENTER_Y - r)
        },
    ).map { half -> PathMeasure().apply { setPath(half, false) } }
}

private fun Modifier.middleOfTrack() = layout { measurable, constraints ->
    val edge = (constraints.maxWidth * EDGE / TRACK_WIDTH).roundToInt()
    val placeable = measurable.measure(
        Constraints.fixed(constraints.maxWidth - 2 * edge, constraints.maxHeight - 2 * edge),
    )
    layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(edge, edge) }
}

/** Draws words smaller if they would not fit, which happens with large text or on a small phone. */
fun Modifier.shrinkToFit() = layout { measurable, constraints ->
    val placeable = measurable.measure(Constraints())
    val scale = minOf(
        1f,
        constraints.maxWidth.toFloat() / placeable.width,
        constraints.maxHeight.toFloat() / placeable.height,
    )
    val width = (placeable.width * scale).roundToInt()
    val height = (placeable.height * scale).roundToInt()
    layout(width, height) {
        placeable.placeWithLayer((width - placeable.width) / 2, (height - placeable.height) / 2) {
            scaleX = scale
            scaleY = scale
        }
    }
}
