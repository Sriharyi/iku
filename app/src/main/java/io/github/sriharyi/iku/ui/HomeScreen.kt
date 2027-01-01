package io.github.sriharyi.iku.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.sriharyi.iku.R
import io.github.sriharyi.iku.walk.Pace
import io.github.sriharyi.iku.walk.ROUNDS
import io.github.sriharyi.iku.walk.WEEKLY_GOAL
import io.github.sriharyi.iku.walk.Week
import java.time.DayOfWeek
import java.time.format.TextStyle

@Composable
fun HomeScreen(
    week: Week,
    /** True until a walk is saved. */
    isFirstWalk: Boolean,
    rounds: Int,
    paceMinutes: Int,
    first: Pace,
    @StringRes blocker: Int?,
    onRounds: (Int) -> Unit,
    onLog: () -> Unit,
    onStart: () -> Unit,
    onSettings: () -> Unit,
) {
    SystemBars(plainField)
    TrackScreen(
        field = plainField,
        top = {
            Text(
                stringResource(R.string.app_name),
                style = IkuText.body,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .wrapContentHeight(),
            )
            if (isFirstWalk) FirstWalk(paceMinutes, first) else WeekHeading(week, Modifier.padding(top = 20.dp))
            WeekDays(week)
        },
        gapAbove = 36.dp,
        // Any smaller, and minus and plus would be hard to hit. Home may scroll instead.
        smallestTrack = 0.9f,
        track = {
            Box {
                val colors = ikuColors
                Track(
                    rounds,
                    laps = rounds.toFloat(),
                    TrackColors(colors.mark(first), colors.mark(first.other), colors.quiet, colors.background),
                ) {
                    RoundsPicker(rounds, paceMinutes, onRounds)
                }
                PaceName(first, Alignment.TopStart)
                PaceName(first.other, Alignment.TopEnd)
            }
        },
        bottom = {
            if (blocker != null) {
                Text(
                    stringResource(blocker),
                    style = IkuText.body,
                    modifier = Modifier
                        .heightIn(min = 56.dp)
                        .wrapContentHeight()
                        .padding(vertical = 8.dp),
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(top = 20.dp),
            ) {
                RoundButton(IkuIcons.Log, stringResource(R.string.log), onLog)
                MainButton(stringResource(R.string.start_walk), Modifier.weight(1f), onStart)
                RoundButton(IkuIcons.Settings, stringResource(R.string.settings), onSettings)
            }
        },
    )
}

@Composable
private fun FirstWalk(paceMinutes: Int, first: Pace) {
    val minutes = pluralStringResource(R.plurals.minutes, paceMinutes, paceMinutes)
    val method = if (first == Pace.SLOW) R.string.method_slow_first else R.string.method_fast_first
    Text(
        stringResource(R.string.first_walk),
        style = IkuText.title,
        modifier = Modifier
            .padding(top = 20.dp)
            .semantics { heading() },
    )
    Text(
        stringResource(method, minutes),
        style = IkuText.body,
        color = ikuColors.softInk,
        modifier = Modifier.padding(top = 4.dp),
    )
}

/** How the week is going, in words. */
@Composable
fun WeekHeading(week: Week, modifier: Modifier = Modifier) {
    val days = week.walkedOn.size
    Text(
        if (days > WEEKLY_GOAL) {
            stringResource(R.string.days_this_week, days)
        } else {
            stringResource(R.string.days_of_goal, days, WEEKLY_GOAL)
        },
        style = IkuText.title,
        modifier = modifier.semantics { heading() },
    )
}

/** The seven days, Monday first. A day that counts is a thick lane, and today is darker than the rest. */
@Composable
fun WeekDays(week: Week) {
    val colors = ikuColors
    val locale = LocalConfiguration.current.locales[0]
    fun name(day: DayOfWeek) = day.getDisplayName(TextStyle.FULL, locale)
    val today = week.today.dayOfWeek
    val spoken = if (week.walkedOn.isEmpty()) {
        stringResource(R.string.spoken_week_empty, name(today))
    } else {
        stringResource(R.string.spoken_week, week.walkedOn.sorted().joinToString { name(it) }, name(today))
    }
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .padding(top = 20.dp)
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = spoken },
    ) {
        DayOfWeek.entries.forEach { day ->
            val walked = day in week.walkedOn
            val marked = walked || day == today
            val line: Dp = if (walked) 9.dp else if (marked) 2.dp else 1.dp
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .widthIn(max = 40.dp),
            ) {
                Canvas(
                    Modifier
                        .fillMaxWidth()
                        .height(28.dp),
                ) {
                    val width = line.toPx()
                    drawRoundRect(
                        if (marked) colors.ink else colors.outline,
                        topLeft = Offset(width / 2, width / 2),
                        size = Size(size.width - width, size.height - width),
                        cornerRadius = CornerRadius((size.height - width) / 2),
                        style = Stroke(width),
                    )
                }
                Text(
                    day.getDisplayName(TextStyle.NARROW, locale),
                    style = IkuText.small,
                    color = if (marked) colors.ink else colors.softInk,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun RoundsPicker(rounds: Int, paceMinutes: Int, onRounds: (Int) -> Unit) = Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center,
    modifier = Modifier.fillMaxSize(),
) {
    SmallButton(IkuIcons.Minus, stringResource(R.string.round_fewer), rounds > ROUNDS.first) { onRounds(rounds - 1) }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .weight(1f, fill = false)
            .widthIn(min = 96.dp)
            .shrinkToFit()
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
    ) {
        Text(pluralStringResource(R.plurals.rounds, rounds, rounds), style = IkuText.label)
        Text(
            stringResource(R.string.min, rounds * 2 * paceMinutes),
            style = IkuText.small,
            color = ikuColors.softInk,
        )
    }
    SmallButton(IkuIcons.Plus, stringResource(R.string.round_more), rounds < ROUNDS.last) { onRounds(rounds + 1) }
}

/** The name of a pace, above its corner of the track and a little into its height. */
@Composable
private fun BoxScope.PaceName(pace: Pace, corner: Alignment) = Text(
    stringResource(pace.label),
    style = IkuText.body,
    modifier = Modifier
        .align(corner)
        .layout { measurable, constraints ->
            val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
            layout(placeable.width, 0) { placeable.place(0, 12.dp.roundToPx() - placeable.height) }
        },
)
