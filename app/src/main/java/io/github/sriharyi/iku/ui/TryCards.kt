package io.github.sriharyi.iku.ui

import android.animation.ValueAnimator
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import io.github.sriharyi.iku.R
import io.github.sriharyi.iku.walk.BuzzStyle
import io.github.sriharyi.iku.walk.CuePlayer
import io.github.sriharyi.iku.walk.Cues
import io.github.sriharyi.iku.walk.Pace
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val BETWEEN_MS = 700L

/** Plays the cues so that the walker can try them, and keeps the pictures in step. */
@Stable
class Sampler(private val player: CuePlayer, private val scope: CoroutineScope) {
    private var job: Job? = null

    /** How much of each picture is filled, from 0 to 1. A picture that is not here is whole. */
    private var filled by mutableStateOf(emptyMap<Pace, Float>())

    fun filled(pace: Pace) = filled[pace] ?: 1f

    /** Stops what was playing, then plays these one after the other. */
    fun play(cues: Cues, vararg paces: Pace) {
        stop()
        job = scope.launch {
            // With animations off in the phone's settings, the pictures stay as they are.
            val moves = ValueAnimator.areAnimatorsEnabled()
            if (moves) filled = paces.associateWith { 0f }
            val style = player.usable(cues.style)
            // The whole width of a picture is as long as the longer pattern of the two.
            val longestMs = Pace.entries.maxOf { style.pattern(it.signal).lengthMs }
            paces.forEachIndexed { i, pace ->
                if (i > 0) delay(BETWEEN_MS)
                val lengthMs = player.play(pace.signal, cues)
                if (moves) {
                    val start = withFrameNanos { it }
                    var ms = 0f
                    while (ms < lengthMs) {
                        filled = filled + (pace to ms / longestMs)
                        ms = withFrameNanos { it - start } / 1_000_000f
                    }
                    filled = filled - pace
                } else {
                    delay(lengthMs)
                }
            }
        }
    }

    fun stop() {
        job?.cancel()
        player.stop()
        filled = emptyMap()
    }
}

/** A [Sampler] that stops when its screen goes away. */
@Composable
fun rememberSampler(player: CuePlayer): Sampler {
    val scope = rememberCoroutineScope()
    val sampler = remember(player) { Sampler(player, scope) }
    DisposableEffect(sampler) { onDispose(sampler::stop) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { sampler.stop() }
    return sampler
}

/** Try Slow and Try Fast, side by side, with what they feel like below. */
@Composable
fun TryCards(cues: Cues, sampler: Sampler, modifier: Modifier = Modifier) = Row(
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    modifier = modifier,
) {
    Pace.entries.forEach { pace -> TryCard(pace, cues, sampler) }
}

@Composable
private fun RowScope.TryCard(pace: Pace, cues: Cues, sampler: Sampler) = Column(Modifier.weight(1f)) {
    val slow = pace == Pace.SLOW
    val mark = ikuColors.markField(pace)
    val spoken = stringResource(if (slow) R.string.spoken_try_slow else R.string.spoken_try_fast)
    Surface(
        onClick = { sampler.play(cues, pace) },
        shape = RoundedCornerShape(28.dp),
        color = mark.color,
        contentColor = mark.ink,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = spoken },
    ) {
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .heightIn(min = 120.dp)
                .padding(16.dp),
        ) {
            BuzzPicture(cues.style, pace, mark.ink, 116.dp) { sampler.filled(pace) }
            Text(
                stringResource(if (slow) R.string.try_slow else R.string.try_fast),
                style = IkuText.label,
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
    }
    val feel = stringResource(if (slow) cues.style.text.slow else cues.style.text.fast)
    val text = when {
        !cues.sound -> feel
        !slow -> stringResource(R.string.with_rising_tones, feel)
        cues.style.pattern(pace.signal).buzzes.size == 1 -> stringResource(R.string.with_low_tone, feel)
        else -> stringResource(R.string.with_low_tones, feel)
    }
    Text(
        text,
        style = IkuText.small.copy(lineBreak = LineBreak.Heading),
        color = ikuColors.softInk,
        modifier = Modifier.padding(top = 8.dp),
    )
}

/** The pattern as a picture. What is not [filled] yet is faint. */
@Composable
fun BuzzPicture(style: BuzzStyle, pace: Pace, ink: Color, width: Dp, filled: () -> Float = { 1f }) {
    val text = style.text
    val path = remember(style, pace) {
        PathParser().parsePathString(if (pace == Pace.SLOW) text.slowPicture else text.fastPicture).toPath()
    }
    Canvas(Modifier.size(width, width * (40f / 116f))) {
        val line = Stroke(10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        scale(size.width / 116f, pivot = Offset.Zero) {
            val share = filled()
            if (share < 1) drawPath(path, ink, alpha = 0.25f, style = line)
            clipRect(left = -5f, top = -5f, right = if (share < 1) 116f * share else 121f, bottom = 45f) {
                drawPath(path, ink, style = line)
            }
        }
    }
}
