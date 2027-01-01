package io.github.sriharyi.iku.ui

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.Layout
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
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.github.sriharyi.iku.R
import io.github.sriharyi.iku.walk.MIN_LOGGED_MS
import io.github.sriharyi.iku.walk.Pace
import io.github.sriharyi.iku.walk.Progress
import io.github.sriharyi.iku.walk.Walk
import io.github.sriharyi.iku.walk.WalkState
import io.github.sriharyi.iku.walk.Week
import kotlinx.coroutines.delay

private const val HOLD_MS = 1000
private const val HINT_MS = 2000L
private const val WIPE_MS = 600

@Composable
fun WalkingScreen(walk: Walk, onPause: () -> Unit) {
    val progress = walk.progress(rememberNow(walk))
    val wipe = rememberWipe(progress.part, walk.partMs - progress.partLeftMs)
    SystemBars(ikuColors.field(progress.pace))

    Box(Modifier.fillMaxSize()) {
        if (wipe < 1) {
            // The old pace, as it was a moment ago. The new one runs in over it.
            val before = walk.progressAfter(progress.part * walk.partMs - 1)
            WalkingFace(walk, before, onPause = {}, Modifier.clearAndSetSemantics {})
        }
        WalkingFace(
            walk, progress, onPause,
            Modifier.drawWithContent {
                if (wipe < 1) clipPath(lanes(size, wipe)) { this@drawWithContent.drawContent() } else drawContent()
            },
        )
    }
}

@Composable
private fun WalkingFace(walk: Walk, progress: Progress, onPause: () -> Unit, modifier: Modifier) {
    val field = ikuColors.field(progress.pace)
    TrackScreen(
        field = field,
        modifier = modifier,
        top = {
            BigWord(stringResource(progress.pace.label))
            BigTime(progress.partLeftMs, field.ink, field.color, Modifier.padding(top = 4.dp))
            val next = when (progress.next) {
                Pace.SLOW -> R.string.then_slow
                Pace.FAST -> R.string.then_fast
                null -> R.string.then_done
            }
            UnderTheTime(stringResource(next), progress.totalLeftMs)
        },
        track = {
            WalkTrack(walk, progress, field, ahead = 0.2f) {
                Text(stringResource(R.string.round), style = IkuText.body)
                Text(stringResource(R.string.round_numbers, progress.round, walk.rounds), style = IkuText.big)
            }
        },
        bottom = { HoldToPause(field, onPause) },
    )
}

@Composable
fun PausedScreen(walk: Walk, found: Boolean, onResume: () -> Unit, onEnd: () -> Unit) {
    // A paused walk gives the same answer whatever the time is.
    val progress = walk.progress(now = 0)
    val walkedMs = walk.elapsed(now = 0)
    val field = ikuColors.field(progress.pace)
    val plain = plainField
    SystemBars(plain)
    TrackScreen(
        field = plain,
        top = {
            BigWord(stringResource(R.string.paused))
            BigTime(
                progress.partLeftMs, plain.ink, plain.color,
                Modifier
                    .padding(top = 4.dp)
                    .fillMaxWidth(if (isShortPhone()) 0.65f else 1f),
            )
            UnderTheTime(
                stringResource(if (progress.pace == Pace.SLOW) R.string.of_slow_left else R.string.of_fast_left),
                progress.totalLeftMs,
            )
        },
        track = {
            Box(
                Modifier
                    .clip(CircleShape)
                    .background(field.color)
                    .clickable(role = Role.Button, onClick = onResume),
            ) {
                WalkTrack(walk, progress, field, ahead = 0.25f) {
                    Text(stringResource(R.string.resume), style = IkuText.big, color = field.ink)
                    Text(
                        stringResource(R.string.round_of, progress.round, walk.rounds),
                        style = IkuText.body,
                        color = field.ink,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        },
        bottom = {
            if (found) CenteredLine(stringResource(R.string.iku_was_stopped))
            CenteredLine(
                if (walkedMs < MIN_LOGGED_MS) {
                    stringResource(R.string.nothing_to_save)
                } else {
                    stringResource(R.string.ending_saves, minutesIn(walkedMs))
                },
            )
            SecondButton(stringResource(R.string.end_walk), Modifier.padding(top = 8.dp), onEnd)
        },
    )
}

/** After the last part, and after End walk. The walk is already saved, so leaving the app here keeps it. */
@Composable
fun DoneScreen(done: WalkState.Done, week: Week, onClose: () -> Unit) {
    val logged = done.logged
    val goalMet = done.note.goalMet
    val first = done.note.walk.first
    val coolDown = if (!logged.endedEarly && first.other == Pace.FAST) stringResource(R.string.cool_down) else null
    val minutes = stringResource(R.string.min, logged.walkedMinutes)
    val rounds = roundsText(logged)
    val lines = when {
        done.note.foundLater -> listOf(stringResource(R.string.iku_was_stopped))
        goalMet -> listOfNotNull(stringResource(R.string.minutes_and_rounds, minutes, rounds), coolDown)
        logged.endedEarly && logged.counts -> listOf(stringResource(R.string.ended_early_counts))
        logged.endedEarly -> listOf(stringResource(R.string.ended_early_too_short))
        else -> listOfNotNull(coolDown)
    }
    SystemBars(plainField)
    TrackScreen(
        field = plainField,
        top = {
            BigWord(
                stringResource(
                    when {
                        goalMet -> R.string.goal_met
                        logged.endedEarly -> R.string.walk_saved
                        else -> R.string.walk_done
                    },
                ),
            )
            if (lines.isNotEmpty()) Spacer(Modifier.height(4.dp))
            lines.forEach { Text(it, style = IkuText.label.copy(lineBreak = LineBreak.Heading)) }
        },
        track = {
            if (goalMet) {
                WeekCount(week.streak)
            } else {
                val colors = ikuColors
                Track(
                    logged.rounds,
                    laps = logged.rounds * logged.walkedMs.toFloat() / logged.plannedMs,
                    TrackColors(colors.mark(first), colors.mark(first.other), colors.quiet, colors.background),
                ) {
                    Words {
                        Text(minutes, style = IkuText.big)
                        Text(rounds, style = IkuText.small, color = colors.softInk)
                    }
                }
            }
        },
        below = {
            WeekHeading(week)
            WeekDays(week)
        },
        bottom = { MainButton(stringResource(R.string.done), Modifier.padding(top = 28.dp), onClose) },
    )
}

/** The number of weeks as big as the time on a walk, for the walk that met the weekly goal. */
@Composable
private fun WeekCount(weeks: Int) {
    val spoken = stringResource(R.string.streak, weeks)
    Row(
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier
            .fillMaxSize()
            .wrapContentSize(Alignment.CenterStart)
            .shrinkToFit()
            .clearAndSetSemantics { contentDescription = spoken },
    ) {
        BigNumber(weeks, 224.dp, gap = 12.dp, ikuColors.ink, ikuColors.background)
        Text(
            stringResource(R.string.week_streak_two_lines),
            style = IkuText.big,
            modifier = Modifier
                .align(Alignment.Bottom)
                .offset(y = 6.dp),
        )
    }
}

/** Slow, Fast, Paused, Walk done: as big as it can be on one line. TalkBack says it when it changes. */
@Composable
private fun BigWord(text: String) = BasicText(
    text,
    maxLines = 1,
    autoSize = TextAutoSize.StepBased(minFontSize = 40.sp, maxFontSize = IkuText.pace.fontSize),
    style = IkuText.pace.copy(color = LocalContentColor.current),
    modifier = Modifier
        // Lines up the letters with the numerals below.
        .offset(x = (-4).dp)
        .semantics {
            heading()
            liveRegion = LiveRegionMode.Polite
        },
)

/** What comes next and the total time left, on one line if there is room for both. */
@Composable
private fun UnderTheTime(words: String, totalLeftMs: Long) {
    val spoken = stringResource(R.string.total_left, spokenTime(LocalResources.current, totalLeftMs))
    Layout(
        modifier = Modifier.padding(top = 12.dp),
        content = {
            Text(words, style = IkuText.title)
            Text(
                stringResource(R.string.total_left, clockText(totalLeftMs)),
                style = IkuText.label.copy(fontFeatureSettings = "tnum"),
                modifier = Modifier.semantics { contentDescription = spoken },
            )
        },
    ) { (first, second), constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val a = first.measure(loose)
        val b = second.measure(loose)
        val width = constraints.maxWidth
        if (a.width + 16.dp.roundToPx() + b.width <= width) {
            val baseline = maxOf(a[FirstBaseline], b[FirstBaseline])
            val aTop = baseline - a[FirstBaseline]
            val bTop = baseline - b[FirstBaseline]
            layout(width, maxOf(aTop + a.height, bTop + b.height)) {
                a.place(0, aTop)
                b.place(width - b.width, bTop)
            }
        } else {
            layout(width, a.height + b.height) {
                a.place(0, 0)
                b.place(0, a.height)
            }
        }
    }
}

/** The track of a walk that is going on, with the walker on it. */
@Composable
private fun WalkTrack(
    walk: Walk,
    progress: Progress,
    field: Field,
    ahead: Float,
    words: @Composable () -> Unit,
) {
    val part = stringResource(R.string.spoken_part, progress.part + 1, walk.parts)
    Box(Modifier.semantics { contentDescription = part }) {
        Track(
            walk.rounds,
            progress.laps,
            TrackColors(
                field.ink, field.ink,
                ahead = field.ink.copy(alpha = ahead), background = field.color, runner = field.ink,
            ),
        ) {
            Words(words)
        }
    }
}

/** Words in the middle of the track, clear of its round ends. */
@Composable
private fun Words(content: @Composable () -> Unit) = Column(
    Modifier
        .fillMaxWidth(0.82f)
        .fillMaxHeight(0.78f)
        .wrapContentSize()
        .shrinkToFit(),
    horizontalAlignment = Alignment.CenterHorizontally,
) { content() }

/** Too short for the time and a whole Resume track together. Paused has the most to say of all screens. */
@Composable
private fun isShortPhone() =
    with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() } < 700.dp

@Composable
private fun CenteredLine(text: String) =
    Text(text, style = IkuText.body, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())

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

/**
 * How far the color of a new pace has run over the old one, from 0 to 1. It is 1 except just after the
 * pace changed in front of the walker.
 */
@Composable
private fun rememberWipe(part: Int, sinceChangeMs: Long): Float {
    var shown by remember { mutableIntStateOf(part) }
    val wipe = remember { Animatable(1f) }
    // Coming back to Iku in the middle of a part is not a change to show.
    val changedNow = part == shown + 1 && sinceChangeMs < 1000
    LaunchedEffect(part) {
        if (changedNow) {
            wipe.snapTo(0f)
            shown = part
            wipe.animateTo(1f, tween(WIPE_MS, easing = LinearEasing))
        } else {
            shown = part
        }
    }
    return if (changedNow) 0f else wipe.value
}

private val WipeEasing = CubicBezierEasing(0.2f, 0.7f, 0.2f, 1f)

/** When each step ends, and how far the three lanes are then. */
private val wipeSteps = listOf(
    0f to listOf(0f, 0f, 0f),
    0.4f to listOf(0.75f, 0.45f, 0.15f),
    0.7f to listOf(1f, 0.85f, 0.6f),
    1f to listOf(1f, 1f, 1f),
)

/** The three lanes that line up with the time, the track and the button. */
private fun lanes(size: Size, wipe: Float): Path {
    val next = wipeSteps.indexOfFirst { it.first > wipe }.coerceAtLeast(1)
    val (from, fromLanes) = wipeSteps[next - 1]
    val (to, toLanes) = wipeSteps[next]
    val share = WipeEasing.transform((wipe - from) / (to - from))
    val edges = listOf(0f, 0.455f, 0.83f, 1f)
    return Path().apply {
        for (lane in 0..2) {
            val right = size.width * lerp(fromLanes[lane], toLanes[lane], share)
            addRect(Rect(0f, size.height * edges[lane], right, size.height * edges[lane + 1]))
        }
    }
}

/**
 * Pauses only after a full hold, so a bump or a stray tap does nothing. TalkBack does not use this
 * gesture: its normal double tap runs the onClick below.
 */
@Composable
private fun HoldToPause(field: Field, onPause: () -> Unit) {
    var held by remember { mutableStateOf(false) }
    var letGoAt by remember { mutableLongStateOf(0) }
    var hint by remember { mutableStateOf(false) }
    val fill = remember { Animatable(0f) }
    val pause by rememberUpdatedState(onPause)
    val pauseLabel = stringResource(R.string.pause)
    val text = stringResource(if (hint) R.string.keep_holding else R.string.hold_to_pause)

    LaunchedEffect(held) {
        if (held) {
            // Follows the clock and not the phone's animation speed, so the button is full just when it pauses.
            val start = withFrameNanos { it }
            while (fill.value < 1) fill.snapTo(withFrameNanos { it - start } / (HOLD_MS * 1_000_000f))
        } else {
            fill.animateTo(0f, tween(150, easing = LinearEasing))
        }
    }
    LaunchedEffect(letGoAt) {
        if (letGoAt == 0L) return@LaunchedEffect
        hint = true
        delay(HINT_MS)
        hint = false
    }
    Box(
        modifier = Modifier
            .padding(top = 12.dp)
            .fillMaxWidth()
            .clip(CircleShape)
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
                    if (endedEarly) letGoAt = SystemClock.elapsedRealtime() else pause()
                }
            }
            .semantics(mergeDescendants = true) {
                role = Role.Button
                onClick(pauseLabel) { pause(); true }
            },
    ) {
        HoldLabel(text, Modifier.border(2.dp, field.ink, CircleShape), field)
        // The same button in reverse, uncovered from the left. The words change color with it.
        HoldLabel(
            text,
            Modifier
                .clearAndSetSemantics {}
                .drawWithContent {
                    clipRect(right = size.width * fill.value) { this@drawWithContent.drawContent() }
                }
                .background(field.ink),
            Field(field.ink, field.color),
        )
    }
}

@Composable
private fun HoldLabel(text: String, modifier: Modifier, field: Field) = Box(
    contentAlignment = Alignment.Center,
    modifier = modifier
        .fillMaxWidth()
        .heightIn(min = 80.dp)
        .padding(16.dp),
) {
    Text(text, style = IkuText.label, color = field.ink, textAlign = TextAlign.Center)
}
