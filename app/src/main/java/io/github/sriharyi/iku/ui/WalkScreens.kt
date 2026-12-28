package io.github.sriharyi.iku.ui

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.github.sriharyi.iku.R
import io.github.sriharyi.iku.walk.LoggedWalk
import io.github.sriharyi.iku.walk.PART_MS
import io.github.sriharyi.iku.walk.Pace
import io.github.sriharyi.iku.walk.Walk
import kotlinx.coroutines.delay

private const val HOLD_MS = 700

@Composable
fun WalkingScreen(walk: Walk, onPause: () -> Unit) {
    val progress = walk.progress(rememberNow(walk))
    val colors = paceColors(progress.pace)
    val resources = LocalResources.current

    ScreenFrame(
        background = colors.background,
        buttons = { HoldToPause(colors, onPause) },
    ) {
        Text(
            stringResource(progress.pace.label),
            style = MaterialTheme.typography.displayLarge,
            fontWeight = FontWeight.Bold,
            color = colors.ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics {
                heading()
                liveRegion = LiveRegionMode.Polite
            },
        )
        TimeRing(
            left = progress.partLeftMs,
            colors = colors,
            spoken = stringResource(R.string.spoken_part_left, spokenTime(resources, progress.partLeftMs)),
        )
        Text(
            stringResource(R.string.round_of, progress.round, walk.length.rounds),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            color = colors.ink,
            textAlign = TextAlign.Center,
        )
        val spokenTotal = stringResource(R.string.spoken_total_left, spokenTime(resources, progress.totalLeftMs))
        Text(
            stringResource(R.string.total_left, clockText(progress.totalLeftMs)),
            style = MaterialTheme.typography.titleLarge,
            color = colors.ink,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(top = 4.dp)
                .semantics { contentDescription = spokenTotal },
        )
    }
}

@Composable
fun PausedScreen(walk: Walk, onResume: () -> Unit, onEnd: () -> Unit) {
    // A paused walk gives the same answer whatever the time is.
    val progress = walk.progress(now = 0)
    val colors = MaterialTheme.colorScheme
    val pace = stringResource(progress.pace.label)
    val spoken = stringResource(
        R.string.paused_in, pace, spokenTime(LocalResources.current, progress.partLeftMs),
    )

    ScreenFrame(
        background = colors.background,
        buttons = {
            MainButton(stringResource(R.string.keep_walking), onResume)
            QuietButton(stringResource(R.string.end_walk), onEnd)
        },
    ) {
        BigTitle(stringResource(R.string.paused))
        Text(
            stringResource(R.string.paused_in, pace, clockText(progress.partLeftMs)),
            style = MaterialTheme.typography.headlineSmall,
            color = colors.onBackground,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(top = 16.dp)
                .semantics { contentDescription = spoken },
        )
        Text(
            stringResource(R.string.round_of, progress.round, walk.length.rounds),
            style = MaterialTheme.typography.titleLarge,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
fun DoneScreen(walk: Walk, onClose: () -> Unit) = ScreenFrame(
    background = MaterialTheme.colorScheme.background,
    buttons = { MainButton(stringResource(R.string.close), onClose) },
) {
    BigTitle(stringResource(R.string.walk_done))
    Text(
        stringResource(
            R.string.done_summary,
            pluralStringResource(R.plurals.rounds, walk.length.rounds, walk.length.rounds),
            stringResource(R.string.length_minutes, walk.length.minutes),
        ),
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = 16.dp),
    )
    if (walk.last == Pace.FAST) {
        Text(
            stringResource(R.string.done_cool_down),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 24.dp),
        )
    }
    SavedNote()
}

/** After End walk. The walk is already saved, so leaving the app here keeps it. */
@Composable
fun EndedEarlyScreen(logged: LoggedWalk, onKeep: () -> Unit, onDelete: () -> Unit) = ScreenFrame(
    background = MaterialTheme.colorScheme.background,
    buttons = {
        MainButton(stringResource(R.string.keep_walk), onKeep)
        QuietButton(stringResource(R.string.delete_walk), onDelete)
    },
) {
    BigTitle(stringResource(R.string.walk_ended))
    Text(
        stringResource(R.string.minutes_of, logged.walkedMinutes, logged.plannedMinutes),
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = 16.dp),
    )
    SavedNote()
}

@Composable
private fun SavedNote() = Text(
    stringResource(R.string.saved_in_log),
    style = MaterialTheme.typography.bodyLarge,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    textAlign = TextAlign.Center,
    modifier = Modifier.padding(top = 24.dp),
)

@Composable
private fun BigTitle(text: String) = Text(
    text,
    style = MaterialTheme.typography.displayMedium,
    fontWeight = FontWeight.Bold,
    color = MaterialTheme.colorScheme.onBackground,
    textAlign = TextAlign.Center,
    modifier = Modifier.semantics {
        heading()
        liveRegion = LiveRegionMode.Polite
    },
)

/** The time, refreshed as each second of the walk turns over and only while the screen is showing. */
@Composable
private fun rememberNow(walk: Walk): Long {
    var now by remember(walk) { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(walk, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                now = SystemClock.elapsedRealtime()
                delay(1000 - walk.elapsed(now) % 1000)
            }
        }
    }
    return now
}

/** The time left in this part, inside a ring that empties. */
@Composable
private fun TimeRing(left: Long, colors: PaceColors, spoken: String) {
    val screenHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .padding(vertical = 24.dp)
            .widthIn(max = minOf(300.dp, screenHeight * 0.4f))
            .fillMaxWidth()
            .aspectRatio(1f)
            .clearAndSetSemantics { contentDescription = spoken },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val width = 16.dp.toPx()
            val topLeft = Offset(width / 2, width / 2)
            val arc = Size(size.width - width, size.height - width)
            val stroke = Stroke(width, cap = StrokeCap.Round)
            drawArc(colors.track, 0f, 360f, false, topLeft, arc, style = stroke)
            drawArc(colors.ring, -90f, 360f * left / PART_MS, false, topLeft, arc, style = stroke)
        }
        BasicText(
            clockText(left),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 32.sp, maxFontSize = 88.sp),
            style = TextStyle(
                color = colors.ink,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
                textAlign = TextAlign.Center,
            ),
            modifier = Modifier.padding(horizontal = 40.dp),
        )
    }
}

/**
 * Pauses only after a full hold, so a bump or a stray tap does nothing. TalkBack does not use this
 * gesture: its normal double tap runs the onClick below.
 */
@Composable
private fun HoldToPause(colors: PaceColors, onPause: () -> Unit) {
    var held by remember { mutableStateOf(false) }
    val fill = remember { Animatable(0f) }
    val pause by rememberUpdatedState(onPause)
    val pauseLabel = stringResource(R.string.pause)

    LaunchedEffect(held) {
        if (held) {
            fill.animateTo(1f, tween(HOLD_MS, easing = LinearEasing))
        } else {
            fill.animateTo(0f, tween(150))
        }
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clip(ButtonShape)
            .drawBehind { drawRect(colors.track, size = Size(size.width * fill.value, size.height)) }
            .border(2.dp, colors.ring, ButtonShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown()
                    held = true
                    // Lifting early, or sliding off the button, ends the wait before the time is up.
                    val endedEarly = withTimeoutOrNull(HOLD_MS.toLong()) {
                        waitForUpOrCancellation()
                        true
                    } ?: false
                    held = false
                    if (!endedEarly) pause()
                }
            }
            .semantics(mergeDescendants = true) {
                role = Role.Button
                onClick(pauseLabel) { pause(); true }
            }
            .padding(16.dp),
    ) {
        Text(
            stringResource(R.string.hold_to_pause),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = colors.ink,
            textAlign = TextAlign.Center,
        )
    }
}
