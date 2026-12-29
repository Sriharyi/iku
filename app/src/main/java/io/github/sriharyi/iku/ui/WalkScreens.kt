package io.github.sriharyi.iku.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.sriharyi.iku.R
import io.github.sriharyi.iku.data.Choices
import io.github.sriharyi.iku.logic.*
import io.github.sriharyi.iku.walk.*

@Composable
fun IntervalScreen(walk: Walk, onPause: () -> Unit, onResume: () -> Unit, onEnd: () -> Unit) {
    val now = rememberNow(walk) { (walk.progress(it).partLeftMs - 1) % 1000 + 1 }
    val progress = walk.progress(now)
    if (walk.isPaused) Paused(walk, progress, onResume, onEnd) else Walking(walk, progress, onPause)
}

@Composable
private fun Walking(walk: Walk, progress: Progress, onPause: () -> Unit) {
    val field = colors.field(progress.pace)
    val color = colors.onField(progress.pace)
    Screen(field) {
        BigWord(stringResource(progress.pace.label), color = color)
        Gap(4.dp)
        BigTime(clockText(progress.partLeftMs), color, field, spokenLeft(LocalResources.current, progress.partLeftMs))
        Gap(12.dp)
        val next = when (progress.next) {
            Pace.SLOW -> R.string.then_slow
            Pace.FAST -> R.string.then_fast
            null -> R.string.then_done
        }
        TwoTexts(stringResource(next), stringResource(R.string.left_in_total, clockText(progress.totalLeftMs)), color)
        val part = stringResource(R.string.part_of, progress.part, walk.parts)
        TrackBox(Modifier.weight(1f).padding(vertical = 20.dp).semantics { contentDescription = part }) {
            Track(walk.rounds, laps(walk, progress), color, color, color.copy(alpha = 0.2f), field, Modifier.fillMaxSize(), runner = true)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.round), style = Type.body, color = color)
                Text(stringResource(R.string.round_number, progress.round, walk.rounds), style = Type.big, color = color)
            }
        }
        HoldButton(
            stringResource(R.string.hold_to_pause), stringResource(R.string.keep_holding_to_pause),
            stringResource(R.string.pause), color, field, onPause,
        )
    }
}

private fun laps(walk: Walk, progress: Progress) = progress.walkedMs.toFloat() / (2 * walk.paceMs)

/** On one line if they fit, else below each other. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TwoTexts(first: String, second: String, color: Color) = FlowRow(
    Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically,
) {
    Text(first, style = Type.title, color = color)
    Text(second, style = Type.labelNumbers, color = color)
}

@Composable
private fun Paused(walk: Walk, progress: Progress, onResume: () -> Unit, onEnd: () -> Unit) = Screen {
    val field = colors.field(progress.pace)
    val color = colors.onField(progress.pace)
    Middle {
        Column {
            BigWord(stringResource(R.string.paused))
            Gap(4.dp)
            BigTime(clockText(progress.partLeftMs), colors.ink, colors.background, spokenLeft(LocalResources.current, progress.partLeftMs))
            Gap(12.dp)
            TwoTexts(
                stringResource(if (progress.pace == Pace.SLOW) R.string.of_slow_left else R.string.of_fast_left),
                stringResource(R.string.left_in_total, clockText(progress.totalLeftMs)), colors.ink,
            )
        }
        TrackBox(
            Modifier.padding(vertical = 20.dp).aspectRatio(TRACK_WIDE / TRACK_HIGH)
                .clip(RoundedCornerShape(136.dp)).clickable(role = Role.Button, onClick = onResume),
        ) {
            Track(walk.rounds, laps(walk, progress), color, color, color.copy(alpha = 0.25f), field, Modifier.fillMaxSize(), fill = field, runner = true)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.resume), style = Type.big, color = color)
                Text(stringResource(R.string.round_of, progress.round, walk.rounds), style = Type.body, color = color)
            }
        }
        Text(
            if (progress.walkedMs < MIN_SAVED_MS) stringResource(R.string.nothing_to_save)
            else stringResource(R.string.ending_saves, durationText(LocalContext.current, progress.walkedMs)),
            style = Type.body, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
        )
    }
    Gap(8.dp)
    LineButton(stringResource(R.string.end_walk), onEnd)
}

@Composable
fun FreeScreen(state: WalkState.Free, onFinish: (Long?) -> Unit) {
    val now = rememberNow(state) { 1000 - state.statsAt(it).fullMs % 1000 }
    val stats = state.statsAt(now)
    var asking by remember { mutableStateOf(false) }
    val trims = ForgottenWalk.offersTrim(stats)
    if (asking && trims) return StoppedScreen(state, stats, onFinish) { asking = false }
    if (asking && ForgottenWalk.asksLength(stats)) return LengthScreen(stats, onFinish) { asking = false }

    val context = LocalContext.current
    Screen {
        BigWord(stringResource(stats.motion.label))
        Gap(4.dp)
        BigTime(elapsedText(stats.walkedMs), colors.ink, colors.background, spokenWalked(LocalResources.current, stats.walkedMs))
        Gap(12.dp)
        TwoTexts(
            stats.distanceM?.let { distanceText(context, it) } ?: "",
            stringResource(R.string.in_all, elapsedText(stats.fullMs)), colors.ink,
        )
        val pace = stats.secondsPerKm
        if (pace != null) {
            Text(
                stringResource(R.string.per_km, paceText(pace)) + ", " + speedText(context, 3600 / pace),
                style = Type.body, color = colors.softInk,
            )
        }
        val text = when {
            state.gps == GpsState.NOT_ALLOWED -> R.string.without_gps
            state.gps == GpsState.PHONE_OFF -> R.string.gps_is_off
            stats.motion == Motion.RIDING -> R.string.riding_text
            stats.motion == Motion.RESTING -> R.string.resting_text
            stats.distanceM == null -> R.string.looking_for_gps
            !stats.hasGps -> R.string.lost_gps
            else -> null
        }
        if (text != null) Text(stringResource(text), style = Type.body, modifier = Modifier.padding(top = 8.dp))
        val spoken = stringResource(R.string.spoken_route)
        RoutePicture(state.route, Modifier.weight(1f).fillMaxWidth().padding(vertical = 12.dp).semantics { contentDescription = spoken }, walkerAtEnd = true)
        HoldButton(
            stringResource(R.string.hold_to_finish), stringResource(R.string.keep_holding_to_finish),
            stringResource(R.string.finish), colors.ink, colors.background,
        ) { if (trims || ForgottenWalk.asksLength(stats)) asking = true else onFinish(null) }
    }
}

/** For a walker who forgot to finish: end it where the walking stopped, or now. */
@Composable
private fun StoppedScreen(state: WalkState.Free, stats: FreeStats, onFinish: (Long?) -> Unit, onBack: () -> Unit) = Screen {
    val context = LocalContext.current
    val stoppedAt = timeText(context, state.startedClock + stats.lastWalkedAt)
    Middle {
        Column {
            Gap(16.dp)
            Text(stringResource(R.string.when_stopped), style = Type.big)
            Gap(12.dp)
            Text(
                stringResource(if (stats.motion == Motion.RIDING) R.string.when_stopped_riding else R.string.when_stopped_still, stoppedAt),
                style = Type.body, color = colors.softInk,
            )
        }
    }
    MainButton(stringResource(R.string.end_at, stoppedAt, durationText(context, stats.lastWalkedAt)), { onFinish(stats.lastWalkedAt) })
    Gap(12.dp)
    LineButton(stringResource(R.string.end_now, durationText(context, stats.fullMs)), { onFinish(null) })
    Gap(8.dp)
    TextButton(stringResource(R.string.keep_walking), onBack, Modifier.fillMaxWidth())
}

@Composable
private fun LengthScreen(stats: FreeStats, onFinish: (Long?) -> Unit, onBack: () -> Unit) = Screen {
    val most = (stats.fullMs / 300_000).toInt()
    var fives by remember { mutableIntStateOf(most) }
    val length = durationText(LocalContext.current, fives * 300_000L)
    Middle {
        Column {
            Gap(16.dp)
            Text(stringResource(R.string.how_long), style = Type.big)
            Gap(12.dp)
            Text(stringResource(R.string.how_long_text), style = Type.body, color = colors.softInk)
        }
        Centered(Modifier.fillMaxWidth()) {
            Stepper(fives, 1..most, { fives = it }, R.string.less_time, R.string.more_time) { Text(length, style = Type.big) }
        }
        Gap(0.dp)
    }
    MainButton(stringResource(R.string.save_time, length), { onFinish(fives * 300_000L) })
    Gap(8.dp)
    TextButton(stringResource(R.string.keep_walking), onBack, Modifier.fillMaxWidth())
}

@Composable
fun LocationScreen(blocked: Boolean, onAllow: () -> Unit, onWithout: () -> Unit, onBack: () -> Unit) = Screen {
    TopBar(stringResource(R.string.free_walk), onBack)
    Middle {
        Column {
            Text(stringResource(R.string.location_title), style = Type.big)
            Gap(12.dp)
            Text(stringResource(R.string.location_text), style = Type.body, color = colors.softInk)
            Gap(12.dp)
            Text(stringResource(R.string.location_precise), style = Type.body)
        }
    }
    MainButton(stringResource(if (blocked) R.string.location_open_settings else R.string.location_allow), onAllow)
    Gap(8.dp)
    TextButton(stringResource(R.string.location_without), onWithout, Modifier.fillMaxWidth())
}

@Composable
fun DoneScreen(done: WalkState.Done, route: Route, weeks: Weeks, choices: Choices, onDone: () -> Unit) = Screen {
    val context = LocalContext.current
    val walk = done.walk
    val coolDown = walk.kind == WalkKind.INTERVAL && !walk.endedEarly && walk.first == Pace.SLOW
    Middle {
        Column {
            BigWord(stringResource(if (done.goalMet) R.string.goal_met else if (walk.endedEarly) R.string.walk_saved else R.string.walk_done))
            Gap(4.dp)
            val line = when {
                coolDown -> R.string.cool_down
                walk.kind == WalkKind.FREE -> if (walk.countsForDay) null else R.string.free_too_short
                !walk.endedEarly -> null
                walk.countsForDay -> R.string.early_counts
                else -> R.string.early_too_short
            }
            if (line != null) Text(stringResource(line), style = Type.label)
        }
        if (walk.kind == WalkKind.INTERVAL) {
            TrackBox(Modifier.padding(vertical = 20.dp).aspectRatio(TRACK_WIDE / TRACK_HIGH)) {
                Track(
                    walk.rounds, walk.walkedMs.toFloat() / (2 * walk.paceMs), colors.mark(walk.first), colors.mark(walk.first.other),
                    colors.quiet, colors.background, Modifier.fillMaxSize(),
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(durationText(context, walk.walkedMs), style = Type.big)
                    Text(roundsText(walk), style = Type.small, color = colors.softInk)
                }
            }
        } else {
            Column(Modifier.padding(vertical = 20.dp)) {
                if (route.isNotEmpty()) RoutePicture(route, Modifier.fillMaxWidth().height(220.dp))
                Gap(12.dp)
                Text(durationText(context, walk.walkedMs), style = Type.big)
                FreeNumbers(walk)
            }
        }
        Column { WeekLines(weeks, choices) }
    }
    Gap(28.dp)
    MainButton(stringResource(R.string.done), onDone)
}

@Composable
fun roundsText(walk: SavedWalk): String = when {
    !walk.endedEarly -> plural(R.plurals.rounds, walk.rounds)
    walk.roundsDone > 0 -> plural(R.plurals.full_rounds, walk.roundsDone)
    else -> stringResource(R.string.part_of_a_round)
}

@Composable
fun FreeNumbers(walk: SavedWalk) {
    val context = LocalContext.current
    val distance = walk.distanceM?.let { distanceText(context, it) }
    val pace = walk.secondsPerKm?.let { stringResource(R.string.per_km, paceText(it)) }
    val speed = walk.kmPerHour?.let { speedText(context, it) }
    Text(
        listOfNotNull(distance, pace, speed, stringResource(R.string.in_all, durationText(context, walk.fullMs))).joinToString(", "),
        style = Type.body, color = colors.softInk,
    )
}
