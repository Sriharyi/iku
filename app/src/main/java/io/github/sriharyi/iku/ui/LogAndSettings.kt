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
fun LogScreen(walks: List<SavedWalk>, weeks: Weeks, onOpen: (SavedWalk) -> Unit, onDelete: (SavedWalk) -> Unit, onBack: () -> Unit) = Screen {
    val context = LocalContext.current
    TopBar(stringResource(R.string.log), onBack)
    if (walks.isEmpty()) {
        Middle {
            Gap(0.dp)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                TrackBox(Modifier.aspectRatio(TRACK_WIDE / TRACK_HIGH)) {
                    Track(3, 0f, colors.quiet, colors.quiet, colors.quiet, colors.quiet, Modifier.fillMaxSize())
                    Text(stringResource(R.string.no_walks_yet), style = Type.label)
                }
                Gap(28.dp)
                Text(stringResource(R.string.log_about), style = Type.body, color = colors.softInk, textAlign = TextAlign.Center)
            }
            Gap(0.dp)
        }
        return@Screen
    }
    LazyColumn(Modifier.weight(1f)) {
        item {
            if (weeks.streak > 0) {
                Row(verticalAlignment = Alignment.Bottom) {
                    BigNumber(weeks.streak, 96.dp, gap = 17f)
                    Text(stringResource(R.string.streak_words), style = Type.title, modifier = Modifier.padding(start = 12.dp))
                }
                if (weeks.onPause) {
                    Text(stringResource(R.string.on_pause_more, daysToPickUp(LocalResources.current, weeks)), style = Type.small, color = colors.softInk)
                }
                Gap(20.dp)
            }
            val week = weeks.thisWeek
            Text(stringResource(R.string.this_week), style = Type.small, color = colors.softInk)
            Text(durationText(context, week.walkedMs), style = Type.big)
            Text(
                listOfNotNull(week.distanceM?.let { distanceText(context, it) }, plural(R.plurals.walks, week.walks)).joinToString(", "),
                style = Type.body,
            )
            Gap(12.dp)
            Days(week, weeks.today)
            Gap(20.dp)
        }
        items(weeks.all.drop(1).take(7), key = { it.monday }) { week ->
            Row(Modifier.fillMaxWidth().heightIn(min = 32.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(shortDayText(week.monday), style = Type.small, modifier = Modifier.width(80.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    week.days.forEach { DayMark(it, false, Modifier.size(20.dp, 15.dp), 5.dp, 2.dp) }
                }
                Text(
                    when {
                        week.met -> stringResource(R.string.week_number, week.number ?: 0)
                        week.onPause -> stringResource(R.string.on_pause)
                        else -> stringResource(R.string.done_of_goal, week.daysDone, week.goal)
                    },
                    style = Type.small, color = colors.softInk, textAlign = TextAlign.End, modifier = Modifier.weight(1f),
                )
            }
        }
        item {
            Gap(20.dp)
            Text(stringResource(R.string.walks_title), style = Type.label)
            Gap(8.dp)
        }
        items(walks, key = { it.id }) { walk ->
            RowLine()
            Row(
                Modifier.fillMaxWidth().heightIn(min = 68.dp).clickable { onOpen(walk) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val time = timeText(context, walk.startedClock)
                Column(Modifier.weight(1f)) {
                    Text(dayText(walk.day), style = Type.body)
                    Text(
                        if (walk.kind == WalkKind.FREE) stringResource(R.string.time_free_walk, time) else time,
                        style = Type.small, color = colors.softInk,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(durationText(context, walk.walkedMs), style = Type.body)
                    val more = if (walk.kind == WalkKind.INTERVAL) roundsText(walk) else walk.distanceM?.let { distanceText(context, it) }
                    if (more != null) Text(more, style = Type.small, color = colors.softInk)
                }
                IconButton(Icon.DELETE, stringResource(R.string.spoken_delete, dayText(walk.day), time), { onDelete(walk) }, color = colors.softInk)
            }
        }
        item { Gap(80.dp) }
    }
}

@Composable
fun DetailScreen(walk: SavedWalk, route: Route, onDelete: () -> Unit, onBack: () -> Unit) = Screen {
    val context = LocalContext.current
    TopBar(dayText(walk.day), onBack)
    Middle {
        Column {
            if (route.isNotEmpty()) RoutePicture(route, Modifier.fillMaxWidth().height(280.dp))
            val missing = stringResource(R.string.not_measured)
            val rows = buildList {
                add(R.string.walking_time to durationText(context, walk.walkedMs))
                add(R.string.full_time to durationText(context, walk.fullMs))
                if (walk.kind == WalkKind.INTERVAL) {
                    add(R.string.rounds_title to stringResource(R.string.done_of_goal, walk.roundsDone, walk.rounds))
                } else {
                    add(R.string.distance to (walk.distanceM?.let { distanceText(context, it) } ?: missing))
                    walk.secondsPerKm?.let { add(R.string.pace to stringResource(R.string.per_km, paceText(it))) }
                    walk.kmPerHour?.let { add(R.string.speed to speedText(context, it)) }
                }
            }
            rows.forEach { (name, value) ->
                Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(name), style = Type.body, color = colors.softInk, modifier = Modifier.weight(1f))
                    Text(value, style = Type.body)
                }
                RowLine()
            }
        }
    }
    LineButton(stringResource(R.string.delete_walk), onDelete)
}

@Composable
fun SettingsScreen(
    choices: Choices, styles: List<BuzzStyle>, style: BuzzStyle, onGoal: (Int) -> Unit, onTry: (Signal) -> Unit, onPrivacy: () -> Unit, onBack: () -> Unit,
) = Screen {
    val context = LocalContext.current
    TopBar(stringResource(R.string.settings), onBack)
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
        SettingRow(R.string.weekly_goal, stringResource(R.string.weekly_goal_about)) {
            Stepper(choices.goal, Choices.GOALS, onGoal, R.string.day_fewer, R.string.day_more) {
                Text(plural(R.plurals.days, choices.goal), style = Type.label)
            }
        }
        SettingRow(R.string.minutes_each, stringResource(R.string.minutes_each_about, durationText(context, choices.minutes * 120_000L))) {
            Stepper(choices.minutes, Walk.MINUTES, { choices.minutes = it }, R.string.minute_fewer, R.string.minute_more) {
                Text(stringResource(R.string.minutes_short, choices.minutes), style = Type.label)
            }
        }
        SettingRow(R.string.start_with) {
            Pick(Pace.entries, choices.first, { choices.first = it }, fill = { colors.mark(it) }, onFill = { colors.onMark(it) }) { pace, color ->
                Text(stringResource(pace.label), style = Type.body, color = color)
            }
        }
        SwitchRow(R.string.vibration, choices.vibration) { choices.vibration = it }
        SwitchRow(R.string.sound, choices.sound) { choices.sound = it }
        Gap(20.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TryCard(Pace.SLOW, stringResource(style.text.slow), Modifier.weight(1f)) { onTry(Signal.SLOW) }
            TryCard(Pace.FAST, stringResource(style.text.fast), Modifier.weight(1f)) { onTry(Signal.FAST) }
        }
        Gap(28.dp)
        Text(stringResource(R.string.buzz_style), style = Type.label)
        styles.forEach { option ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 56.dp).selectable(option == style, role = Role.RadioButton) {
                    choices.style = option
                    onTry(Signal.FAST)
                },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Centered(Modifier.size(24.dp).border(2.dp, if (option == style) colors.ink else colors.outline, CircleShape)) {
                    if (option == style) Box(Modifier.size(12.dp).background(colors.ink, CircleShape))
                }
                Text(stringResource(option.text.name), style = Type.body, modifier = Modifier.padding(start = 12.dp))
            }
            RowLine()
        }
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(role = Role.Button, onClick = onPrivacy),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.privacy_policy), style = Type.body, modifier = Modifier.weight(1f))
            IconPicture(Icon.OUTSIDE)
        }
        Gap(12.dp)
        Text(stringResource(R.string.not_medical), style = Type.small, color = colors.softInk)
    }
}

@Composable
private fun SettingRow(title: Int, about: String? = null, control: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 68.dp).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(title), style = Type.body)
            if (about != null) Text(about, style = Type.small, color = colors.softInk)
        }
        control()
    }
    RowLine()
}

@Composable
private fun SwitchRow(title: Int, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).toggleable(on, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(title), style = Type.body, modifier = Modifier.weight(1f))
        Box(
            Modifier.size(52.dp, 32.dp).clip(CircleShape)
                .background(if (on) colors.ink else Color.Transparent)
                .border(2.dp, if (on) colors.ink else colors.outline, CircleShape).padding(6.dp),
            contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
        ) { Box(Modifier.size(20.dp).background(if (on) colors.background else colors.outline, CircleShape)) }
    }
    RowLine()
}

@Composable
private fun TryCard(pace: Pace, about: String, modifier: Modifier, onClick: () -> Unit) = Column(modifier) {
    Box(
        Modifier.fillMaxWidth().heightIn(min = 72.dp).clip(RoundedCornerShape(28.dp)).background(colors.mark(pace))
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(stringResource(if (pace == Pace.SLOW) R.string.try_slow else R.string.try_fast), style = Type.label, color = colors.onMark(pace)) }
    Gap(4.dp)
    Text(about, style = Type.small, color = colors.softInk)
}
