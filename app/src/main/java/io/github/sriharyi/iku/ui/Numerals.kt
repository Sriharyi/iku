package io.github.sriharyi.iku.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Each numeral is one line in a box of 104 by 224. Drawing it three times in turn makes the lanes.
private const val WIDE = 104f
private const val HIGH = 224f

private val paths: List<Path> = listOf(
    "M 17 52 A 35 35 0 0 1 87 52 V 172 A 35 35 0 0 1 17 172 Z",
    "M 18 17 H 36 A 32 32 0 0 1 68 49 V 224",
    "M 17 70 V 52 A 35 35 0 0 1 87 52 V 77 A 35 35 0 0 1 52 112 A 35 35 0 0 0 17 147 V 207 H 104",
    "M 17 70 V 52 A 35 35 0 0 1 87 52 V 77 A 35 35 0 0 1 52 112 H 34 M 52 112 A 35 35 0 0 1 87 147 V 172 A 35 35 0 0 1 17 172 V 154",
    "M 17 0 V 118 A 35 35 0 0 0 52 153 H 104 M 76 80 V 224",
    "M 100 17 H 17 V 95 H 52 A 35 35 0 0 1 87 130 V 172 A 35 35 0 0 1 17 172 V 154",
    "M 87 70 V 52 A 35 35 0 0 0 17 52 V 172 A 35 35 0 0 0 87 172 V 130 A 35 35 0 0 0 17 130",
    "M 0 17 H 87 V 82 C 87 142 46 142 46 224",
    "M 17 52 A 35 35 0 0 1 87 52 V 77 A 35 35 0 0 1 17 77 Z M 17 147 A 35 35 0 0 1 87 147 V 172 A 35 35 0 0 1 17 172 Z",
    "M 17 154 V 172 A 35 35 0 0 0 87 172 V 52 A 35 35 0 0 0 17 52 V 94 A 35 35 0 0 0 87 94",
).map { PathParser().parsePathString(it).toPath() }

/** The time, such as "2:05", drawn in lanes as wide as the screen. */
@Composable
fun BigTime(text: String, color: Color, field: Color, spoken: String, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxWidth().semantics { contentDescription = spoken }) {
        val places = places(text, gap = 12f)
        val scale = maxWidth / places.last().end.dp
        Box(Modifier.size(maxWidth, HIGH.dp * scale)) {
            Canvas(Modifier.matchParentSize()) { lanes(places, size.height / HIGH, lanes = 3, color, field) }
        }
    }
}

/** A number, such as the weeks in a streak, [height] high. */
@Composable
fun BigNumber(number: Int, height: Dp, gap: Float, modifier: Modifier = Modifier) {
    val places = places(number.toString(), gap)
    val ink = colors.ink
    val background = colors.background
    Canvas(modifier.size(height * (places.last().end / HIGH), height)) {
        // Three lanes would run together when small.
        lanes(places, size.height / HIGH, lanes = if (height < 120.dp) 2 else 3, ink, background)
    }
}

private class Place(val char: Char, val start: Float, val end: Float)

private fun places(text: String, gap: Float): List<Place> {
    val places = mutableListOf<Place>()
    var x = 0f
    text.forEachIndexed { i, char ->
        if (char == ':') {
            // The dots stand in the middle of a gap of 44.
            places += Place(char, x - gap + 22, x - gap + 22)
            x += 44 - gap
        } else {
            places += Place(char, x, x + WIDE)
            x += WIDE + if (i < text.lastIndex) gap else 0f
        }
    }
    return places
}

private fun DrawScope.lanes(places: List<Place>, scale: Float, lanes: Int, color: Color, field: Color) {
    val strokes = if (lanes == 3) listOf(34f to color, 14f to field, 8.5f to color) else listOf(34f to color, 6f to field)
    scale(scale, scale, pivot = Offset.Zero) {
        places.forEach { place ->
            translate(left = place.start) {
                if (place.char == ':') {
                    drawCircle(color, 13f, Offset(0f, 74f))
                    drawCircle(color, 13f, Offset(0f, 150f))
                } else {
                    val path = paths[place.char.digitToInt()]
                    strokes.forEach { (width, tint) ->
                        drawPath(path, tint, style = Stroke(width, cap = StrokeCap.Butt, join = StrokeJoin.Miter, miter = 10f))
                    }
                }
            }
        }
    }
}

private val meander = PathParser().parsePathString(
    "M 0 125 H 96 A 36 36 0 0 0 132 89 V 61 A 36 36 0 0 1 204 61 V 89 A 36 36 0 0 0 276 89 V 53 A 36 36 0 0 1 312 17 H 364",
).toPath()

/** Lanes that leave the track and go their own way: the picture of a free walk. It is 364 by 150. */
@Composable
fun FreeLanes(modifier: Modifier = Modifier) {
    val ink = colors.ink
    val background = colors.background
    Canvas(modifier) {
        val scale = size.width / 364
        scale(scale, scale, pivot = Offset.Zero) {
            listOf(34f to ink, 14f to background, 8.5f to ink).forEach { (width, tint) ->
                drawPath(meander, tint, style = Stroke(width))
            }
        }
    }
}

@Composable
internal fun Centered(modifier: Modifier = Modifier, content: @Composable () -> Unit) =
    Box(modifier, contentAlignment = Alignment.Center) { content() }
