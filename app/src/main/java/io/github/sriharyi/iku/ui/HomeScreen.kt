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
fun HomeScreen(
    choices: Choices, weeks: Weeks, problem: PhoneProblem?, onProblem: () -> Unit,
    onLog: () -> Unit, onSettings: () -> Unit, onStart: () -> Unit,
) = Screen {
    val free = choices.kind == WalkKind.FREE
    Middle {
        Column {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(stringResource(R.string.log), onLog)
                TextButton(stringResource(R.string.settings), onSettings)
            }
            Gap(20.dp)
            WeekLines(weeks, choices)
        }
        Column(Modifier.padding(vertical = 20.dp)) {
            if (free) FreePicture() else RoundPicker(choices)
        }
        Column {
            if (problem != null) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(role = Role.Button, onClick = onProblem).padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(problem.text), style = Type.body, modifier = Modifier.weight(1f))
                    IconPicture(if (problem.inIku) Icon.NEXT else Icon.OUTSIDE, modifier = Modifier.padding(start = 12.dp))
                }
                Gap(8.dp)
            }
            Pick(
                WalkKind.entries, choices.kind, { choices.kind = it },
                fill = { colors.ink }, onFill = { colors.background }, modifier = Modifier.fillMaxWidth(), wide = true,
            ) { kind, color ->
                Text(stringResource(if (kind == WalkKind.FREE) R.string.free_walk else R.string.intervals), style = Type.body, color = color)
                if (kind == WalkKind.FREE) {
                    Text(stringResource(R.string.beta), style = Type.small, color = color.copy(alpha = 0.7f), modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }
    Gap(20.dp)
    MainButton(stringResource(R.string.start_walk), onStart)
}

@Composable
fun WeekLines(weeks: Weeks, choices: Choices) {
    val resources = LocalResources.current
    val text = weekText(resources, weeks)
    val minutes = plural(R.plurals.spoken_minutes, choices.minutes)
    val method = when {
        choices.kind == WalkKind.FREE -> stringResource(R.string.method_free)
        choices.first == Pace.SLOW -> stringResource(R.string.method_slow, minutes)
        else -> stringResource(R.string.method_fast, minutes)
    }
    Text(if (weeks.anyWalks) text.heading else stringResource(R.string.first_walk), style = Type.title)
    Gap(4.dp)
    Text(if (weeks.anyWalks) text.more else method, style = Type.body, color = colors.softInk)
    Gap(20.dp)
    Days(weeks.thisWeek, weeks.today)
}

@Composable
private fun RoundPicker(choices: Choices) {
    val first = choices.first
    TrackBox(Modifier.aspectRatio(TRACK_WIDE / TRACK_HIGH)) {
        Track(choices.rounds, choices.rounds.toFloat(), colors.mark(first), colors.mark(first.other), colors.quiet, colors.background, Modifier.fillMaxSize())
        Text(stringResource(first.label), style = Type.body, modifier = Modifier.align(Alignment.TopStart).offset(y = (-16).dp))
        Text(stringResource(first.other.label), style = Type.body, modifier = Modifier.align(Alignment.TopEnd).offset(y = (-16).dp))
        Stepper(
            choices.rounds, Walk.ROUNDS, { choices.rounds = it }, R.string.round_fewer, R.string.round_more,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(plural(R.plurals.rounds, choices.rounds), style = Type.label)
                Text(stringResource(R.string.minutes_short, choices.rounds * choices.minutes * 2), style = Type.small, color = colors.softInk)
            }
        }
    }
}

@Composable
private fun FreePicture() = Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
    FreeLanes(Modifier.fillMaxWidth().aspectRatio(364f / 150))
    Gap(20.dp)
    Text(stringResource(R.string.free_about), style = Type.label, textAlign = TextAlign.Center)
    Text(stringResource(R.string.free_about_more), style = Type.small, color = colors.softInk, textAlign = TextAlign.Center)
}

@Composable
fun Stepper(value: Int, range: IntRange, onValue: (Int) -> Unit, fewer: Int, more: Int, label: @Composable () -> Unit) =
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(Icon.MINUS, stringResource(fewer), { onValue(value - 1) }, enabled = value > range.first)
        label()
        IconButton(Icon.PLUS, stringResource(more), { onValue(value + 1) }, enabled = value < range.last)
    }
