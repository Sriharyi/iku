package io.github.sriharyi.iku.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.sriharyi.iku.R
import io.github.sriharyi.iku.walk.Pace

private const val WIDTH = 364f
private const val HEIGHT = 330f

/** Once, on Android 13 and later: shows what notifications are for before Android asks about them. */
@Composable
fun FirstOpenScreen(onAllow: () -> Unit, onLater: () -> Unit) {
    SystemBars(plainField)
    TrackScreen(
        field = plainField,
        pictureHeight = HEIGHT / WIDTH,
        top = {
            Text(
                stringResource(R.string.first_open_title),
                style = IkuText.big,
                modifier = Modifier
                    .padding(top = 16.dp)
                    .semantics { heading() },
            )
            Text(
                stringResource(R.string.first_open_text),
                style = IkuText.body,
                color = ikuColors.softInk,
                modifier = Modifier.padding(top = 12.dp),
            )
        },
        track = { LockScreen() },
        bottom = {
            MainButton(stringResource(R.string.allow_notifications), Modifier.padding(top = 20.dp), onAllow)
            QuietButton(stringResource(R.string.not_now), Modifier.fillMaxWidth(), onClick = onLater)
        },
    )
}

/** A picture of a phone that is locked. Like any picture, it gets bigger with the screen and not with the text. */
@Composable
private fun LockScreen() {
    val spoken = stringResource(R.string.spoken_lock_screen)
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .clearAndSetSemantics { contentDescription = spoken },
    ) {
        val density = Density(constraints.maxWidth / WIDTH, fontScale = 1f)
        CompositionLocalProvider(LocalDensity provides density) {
            Box(Modifier.requiredSize(WIDTH.dp, HEIGHT.dp)) {
                Lanes()
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 100.dp),
                ) {
                    Icon(IkuIcons.Lock, null, tint = ikuColors.ink)
                    Text("7:21", style = phoneText(56, 64), color = ikuColors.ink)
                }
                Timer(Modifier.align(Alignment.BottomCenter))
            }
        }
    }
}

@Composable
private fun Lanes() {
    val colors = ikuColors
    Canvas(Modifier.fillMaxSize()) {
        val middle = WIDTH / 2
        for (radius in listOf(170f, 146f, 122f)) {
            for (pace in Pace.entries) {
                val slow = pace == Pace.SLOW
                val lane = Path().apply {
                    arcTo(Rect(Offset(middle, middle), radius), 270f, if (slow) -90f else 90f, forceMoveTo = true)
                    lineTo(if (slow) middle - radius else middle + radius, 290f)
                }
                lane.transform(Matrix().apply { scale(density, density) })
                drawPath(lane, colors.mark(pace), style = Stroke(21.dp.toPx()))
            }
        }
        drawRect(colors.background, Offset((middle - 2).dp.toPx(), 0f), Size(4.dp.toPx(), 72.dp.toPx()))
    }
}

/** The timer as Android would show it, in the phone's own font. */
@Composable
private fun Timer(modifier: Modifier) {
    val colors = ikuColors
    val card = if (isSystemInDarkTheme()) darkCard else lightCard
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .drawBehind {
                // An edge around the card keeps it apart from the lanes.
                val edge = 6.dp.toPx()
                drawRoundRect(
                    colors.background,
                    topLeft = Offset(-edge, -edge),
                    size = Size(size.width + 2 * edge, size.height + 2 * edge),
                    cornerRadius = CornerRadius(34.dp.toPx()),
                )
            }
            .background(card.color, RoundedCornerShape(28.dp))
            .padding(16.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .background(colors.fastMark, CircleShape),
        ) {
            val ink = colors.markField(Pace.FAST).ink
            Canvas(Modifier.size(23.dp, 16.dp)) {
                val line = 5.75.dp.toPx()
                drawRoundRect(
                    ink,
                    topLeft = Offset(line / 2, line / 2),
                    size = Size(size.width - line, size.height - line),
                    cornerRadius = CornerRadius((size.height - line) / 2),
                    style = Stroke(line),
                )
            }
        }
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.app_name), style = phoneText(12, 16), color = card.ink.copy(alpha = 0.72f))
            Text(
                stringResource(R.string.note_left, stringResource(R.string.fast), "2:05"),
                style = phoneText(18, 24).copy(fontWeight = FontWeight.Medium),
                color = card.ink,
            )
            Text(
                stringResource(R.string.note_then_slow, 2, 3),
                style = phoneText(14, 20),
                color = card.ink.copy(alpha = 0.72f),
            )
            Bar(card)
        }
    }
}

/** Six parts for three rounds. The walker is in the fourth. */
@Composable
private fun Bar(card: Field) {
    val colors = ikuColors
    Canvas(
        Modifier
            .padding(top = 10.dp)
            .fillMaxWidth()
            .height(20.dp),
    ) {
        val gap = 4.dp.toPx()
        val part = (size.width - 5 * gap) / 6
        val walked = 3 + 55f / 180
        val top = 6.dp.toPx()
        val round = CornerRadius(4.dp.toPx())
        for (i in 0..5) {
            val color = colors.mark(if (i % 2 == 0) Pace.SLOW else Pace.FAST)
            val at = Offset(i * (part + gap), top)
            val done = (walked - i).coerceIn(0f, 1f)
            drawRoundRect(color, at, Size(part, 8.dp.toPx()), round, alpha = 0.35f)
            drawRoundRect(color, at, Size(part * done, 8.dp.toPx()), round)
        }
        val dot = Offset(3 * (part + gap) + part * (walked - 3), size.height / 2)
        drawCircle(card.color, 10.5.dp.toPx(), dot)
        drawCircle(card.ink, 7.5.dp.toPx(), dot)
    }
}

private val lightCard = Field(Color(0xFFF2F2F2), Color.Black)
private val darkCard = Field(Color(0xFF222222), Color.White)

private fun phoneText(size: Int, line: Int) = TextStyle(fontSize = size.sp, lineHeight = line.sp)
