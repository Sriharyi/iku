package io.github.sriharyi.iku.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.sriharyi.iku.R

/** The numerals 0 to 9. Each is one line, in a box of 104 by 224. */
private val numerals = listOf(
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

private const val WIDTH = 368f
private const val HEIGHT = 224f

/** The time left, as wide as it can be. Every numeral has the same width, so nothing shifts. */
@Composable
fun BigTime(leftMs: Long, ink: Color, background: Color, modifier: Modifier = Modifier) {
    val seconds = wholeSeconds(leftMs)
    val spoken = stringResource(R.string.spoken_left, spokenTime(LocalResources.current, leftMs))
    Canvas(
        modifier
            .fillMaxWidth()
            .aspectRatio(WIDTH / HEIGHT)
            .clearAndSetSemantics { contentDescription = spoken },
    ) {
        scale(size.width / WIDTH, pivot = Offset.Zero) {
            numeral(seconds / 60, 0f, ink, background)
            drawCircle(ink, 13f, Offset(126f, 74f))
            drawCircle(ink, 13f, Offset(126f, 150f))
            numeral(seconds % 60 / 10, 148f, ink, background)
            numeral(seconds % 10, 264f, ink, background)
        }
    }
}

/**
 * A whole number, as high as [height]. Below 120 it has two lanes instead of three, which stay clear when
 * small. TalkBack doesn't read it, so the words next to it have to.
 */
@Composable
fun BigNumber(number: Int, height: Dp, gap: Dp, ink: Color, background: Color) {
    val digits = number.toString().map(Char::digitToInt)
    val width = height * (104f / HEIGHT)
    Canvas(Modifier.size(width * digits.size + gap * (digits.size - 1), height)) {
        scale(size.height / HEIGHT, pivot = Offset.Zero) {
            val step = 104f + gap / height * HEIGHT
            digits.forEachIndexed { i, digit ->
                numeral(digit, i * step, ink, background, if (height < 120.dp) twoLanes else threeLanes)
            }
        }
    }
}

// How wide each line is that is drawn over the one before it, in turn in the ink and in the background.
private val threeLanes = listOf(34f, 14f, 8.5f)
private val twoLanes = listOf(34f, 6f)

private fun DrawScope.numeral(
    digit: Int,
    x: Float,
    ink: Color,
    background: Color,
    lines: List<Float> = threeLanes,
) = translate(left = x) {
    val path = numerals[digit]
    lines.forEachIndexed { i, width ->
        val color = if (i % 2 == 0) ink else background
        drawPath(path, color, style = Stroke(width, cap = StrokeCap.Butt, join = StrokeJoin.Miter))
    }
}
