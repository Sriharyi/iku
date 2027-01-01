package io.github.sriharyi.iku.ui

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.sriharyi.iku.R
import io.github.sriharyi.iku.walk.LoggedWalk
import io.github.sriharyi.iku.walk.Week
import io.github.sriharyi.iku.walk.WeekLine
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Date

const val WEEKS_IN_LOG = 8

/** The streak, the last weeks and every walk, newest first. */
@Composable
fun LogScreen(
    week: Week,
    lines: List<WeekLine>,
    walks: List<LoggedWalk>,
    onDelete: (LoggedWalk) -> Unit,
    onUndo: (LoggedWalk) -> Unit,
    onBack: () -> Unit,
) {
    var deleted by remember { mutableStateOf<LoggedWalk?>(null) }
    HideMessage(deleted, hasButton = true) { deleted = null }
    val title = stringResource(R.string.log)

    SystemBars(plainField)
    Box(Modifier.fillMaxSize()) {
        // The weeks stay when every walk was deleted, so there is something to show as long as there is a streak.
        if (walks.isEmpty() && week.streak == 0) {
            NoWalksScreen(title, stringResource(R.string.log_empty), onBack)
        } else {
            Screen(plainField, top = { TopBar(title, onBack) }) { room ->
                Walks(week, lines, walks, room) { walk ->
                    onDelete(walk)
                    deleted = walk
                }
            }
        }
        deleted?.let { walk ->
            MessageBar(
                stringResource(R.string.walk_deleted),
                Modifier
                    .align(Alignment.BottomCenter)
                    .safeDrawingPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .widthIn(max = 480.dp),
            ) {
                QuietButton(
                    stringResource(R.string.undo),
                    color = ikuColors.background,
                    decoration = TextDecoration.Underline,
                ) {
                    onUndo(walk)
                    deleted = null
                }
            }
        }
    }
}

/** The list only builds the rows that are on screen, as it can get long. */
@Composable
private fun Walks(
    week: Week,
    lines: List<WeekLine>,
    walks: List<LoggedWalk>,
    modifier: Modifier,
    onDelete: (LoggedWalk) -> Unit,
) = BoxWithConstraints(modifier) {
    val columns = weekColumns(maxWidth - 48.dp)
    LazyColumn(
        // The bottom leaves room for the bar with Undo.
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 80.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item { Streak(week) }
        item { DayLetters(columns) }
        items(lines, key = { it.monday.toString() }) { WeekRow(it, week.today, columns) }
        item {
            Text(
                stringResource(R.string.walks),
                style = IkuText.label,
                modifier = Modifier
                    .padding(top = 28.dp, bottom = 4.dp)
                    .semantics { heading() },
            )
        }
        items(walks, key = { it.startedAt }) { WalkRow(it, week.today) { onDelete(it) } }
    }
}

@Composable
private fun Streak(week: Week) = Column(Modifier.padding(bottom = 12.dp)) {
    if (week.streak == 0) {
        Text(pluralStringResource(R.plurals.starts_a_streak, week.goal, week.goal), style = IkuText.body)
        return@Column
    }
    BigCount(week.streak, stringResource(R.string.week_streak), stringResource(R.string.streak, week.streak))
    if (week.onPause) {
        Text(
            stringResource(
                R.string.on_pause_more,
                pluralStringResource(R.plurals.more_days, week.daysToGo, week.daysToGo),
            ),
            style = IkuText.small,
            color = ikuColors.softInk,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

/** A number in two lanes with a word next to it. */
@Composable
fun BigCount(count: Int, word: String, spoken: String) = Row(
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.Bottom,
    modifier = Modifier.clearAndSetSemantics { contentDescription = spoken },
) {
    BigNumber(count, 96.dp, gap = 8.dp, ikuColors.ink, ikuColors.background)
    // The letters stand on the same line as the numerals.
    Text(word, style = IkuText.title, modifier = Modifier.offset(y = 7.dp))
}

/** How wide the three parts of a week are. With large text or on a narrow phone it takes two lines. */
@Immutable
private data class WeekColumns(val label: Dp, val days: Dp, val note: Dp, val twoLines: Boolean) {
    /** How wide one day is. Its letter above is just as wide, so they stay in line. */
    val day get() = 24.dp.coerceAtMost(days / 7 - 2.dp)
}

@Composable
private fun weekColumns(width: Dp): WeekColumns {
    val textSize = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val label = 86.dp * textSize
    val note = 74.dp * textSize
    val days = minOf(198.dp, width - label - note)
    return if (days < 150.dp) {
        WeekColumns(width / 2, width, width / 2, twoLines = true)
    } else {
        WeekColumns(label, days, width - label - days, twoLines = false)
    }
}

@Composable
private fun DayLetters(columns: WeekColumns) {
    val locale = LocalConfiguration.current.locales[0]
    Row(Modifier.clearAndSetSemantics {}) {
        if (!columns.twoLines) Spacer(Modifier.width(columns.label))
        Row(Modifier.width(columns.days), Arrangement.SpaceBetween) {
            DayOfWeek.entries.forEach { day ->
                Text(
                    day.getDisplayName(TextStyle.NARROW, locale),
                    style = IkuText.small,
                    color = ikuColors.softInk,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(columns.day),
                )
            }
        }
    }
}

@Composable
private fun WeekRow(line: WeekLine, today: LocalDate, columns: WeekColumns) {
    val isThisWeek = today < line.monday.plusWeeks(1)
    val label = if (isThisWeek) stringResource(R.string.this_week) else dateText(line.monday, "dMMM")
    val note = when (val note = line.note) {
        is WeekLine.Note.Met -> stringResource(R.string.week_number, note.streak)
        is WeekLine.Note.Days -> stringResource(R.string.round_numbers, note.walked, note.goal)
        WeekLine.Note.OnPause -> stringResource(R.string.on_pause)
        WeekLine.Note.None -> ""
    }
    val spoken = listOf(label, spokenDays(line.walkedOn), note).filter(String::isNotEmpty).joinToString(", ")

    val name = @Composable { Text(label, Modifier.width(columns.label), style = IkuText.small) }
    val days = @Composable {
        Row(Modifier.width(columns.days), Arrangement.SpaceBetween) {
            DayOfWeek.entries.forEach { day ->
                DayMark(
                    day in line.walkedOn,
                    isThisWeek && day == today.dayOfWeek,
                    thick = 6.dp,
                    Modifier.size(columns.day, 17.dp),
                )
            }
        }
    }
    val end = @Composable {
        Text(
            note,
            Modifier.width(columns.note),
            style = IkuText.small,
            color = ikuColors.softInk,
            textAlign = TextAlign.End,
        )
    }
    val modifier = Modifier.clearAndSetSemantics { contentDescription = spoken }
    if (columns.twoLines) {
        Column(modifier.padding(bottom = 12.dp), Arrangement.spacedBy(4.dp)) {
            Row { name(); end() }
            days()
        }
    } else {
        Row(modifier.heightIn(min = 30.dp), verticalAlignment = Alignment.CenterVertically) { name(); days(); end() }
    }
}

@Composable
private fun WalkRow(walk: LoggedWalk, today: LocalDate, onDelete: () -> Unit) = Column {
    val day = dayText(walk.day, today, "EEE")
    val time = DateFormat.getTimeFormat(LocalContext.current).format(Date(walk.startedAt))
    Line()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .heightIn(min = 67.dp)
            .padding(vertical = 4.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(day, style = IkuText.body)
            Text(time, style = IkuText.small, color = ikuColors.softInk)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(stringResource(R.string.min, walk.walkedMinutes), style = IkuText.body)
            Text(roundsText(walk), style = IkuText.small, color = ikuColors.softInk)
        }
        SmallButton(
            IkuIcons.Delete,
            stringResource(R.string.delete_spoken, day, time),
            Modifier
                .padding(start = 8.dp)
                .offset(x = 12.dp),
            tint = ikuColors.softInk,
            onClick = onDelete,
        )
    }
}
