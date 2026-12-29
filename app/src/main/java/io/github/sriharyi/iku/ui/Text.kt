package io.github.sriharyi.iku.ui

import android.content.Context
import android.content.res.Resources
import android.text.format.DateFormat
import androidx.annotation.StringRes
import io.github.sriharyi.iku.R
import io.github.sriharyi.iku.logic.BuzzStyle
import io.github.sriharyi.iku.logic.Motion
import io.github.sriharyi.iku.logic.Pace
import io.github.sriharyi.iku.logic.Weeks
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Date
import java.util.Locale

@get:StringRes
val Pace.label: Int
    get() = if (this == Pace.SLOW) R.string.slow else R.string.fast

@get:StringRes
val Motion.label: Int
    get() = when (this) {
        Motion.WALKING -> R.string.walking
        Motion.RESTING -> R.string.resting
        Motion.RIDING -> R.string.riding
    }

/** A buzz style in words: its name, then what its two signals feel like. */
class StyleText(@get:StringRes val name: Int, @get:StringRes val slow: Int, @get:StringRes val fast: Int)

val BuzzStyle.text: StyleText
    get() = when (this) {
        BuzzStyle.SIMPLE -> StyleText(R.string.style_simple, R.string.style_simple_slow, R.string.style_simple_fast)
        BuzzStyle.FOOTSTEPS ->
            StyleText(R.string.style_footsteps, R.string.style_footsteps_slow, R.string.style_footsteps_fast)
        BuzzStyle.HEARTBEAT ->
            StyleText(R.string.style_heartbeat, R.string.style_heartbeat_slow, R.string.style_heartbeat_fast)
        BuzzStyle.GEARS -> StyleText(R.string.style_gears, R.string.style_gears_slow, R.string.style_gears_fast)
        BuzzStyle.WAVES -> StyleText(R.string.style_waves, R.string.style_waves_slow, R.string.style_waves_fast)
    }

/** Rounded up, so a part counts from 3:00 down to 0:01 and never sits on 0:00. */
private fun secondsLeft(ms: Long) = (ms + 999) / 1000

/** Time left. */
fun clockText(ms: Long): String = clock(secondsLeft(ms))

/** Time gone by, so rounded down. */
fun elapsedText(ms: Long): String = clock(ms / 1000)

private fun clock(seconds: Long): String {
    val hours = seconds / 3600
    val minutes = seconds / 60 % 60
    return if (hours > 0) {
        String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds % 60)
    } else {
        String.format(Locale.ROOT, "%d:%02d", minutes, seconds % 60)
    }
}

fun minutesText(context: Context, ms: Long): String = durationText(context, ms)

/** Whole minutes, such as "18 min" or "1 h 24 min". */
fun durationText(context: Context, ms: Long): String {
    val minutes = (ms / 60_000).toInt()
    return when {
        minutes < 60 -> context.getString(R.string.minutes_short, minutes)
        minutes % 60 == 0 -> context.getString(R.string.hours_short, minutes / 60)
        else -> context.getString(R.string.hours_minutes_short, minutes / 60, minutes % 60)
    }
}

fun distanceText(context: Context, metres: Double): String =
    context.getString(R.string.kilometres, String.format(Locale.getDefault(), "%.2f", metres / 1000))

/** Minutes and seconds for one kilometre. */
fun paceText(secondsPerKm: Double): String = clockOfMinutes(secondsPerKm.toLong())

private fun clockOfMinutes(seconds: Long) = String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60)

fun speedText(context: Context, kmPerHour: Double): String =
    context.getString(R.string.km_per_hour, String.format(Locale.getDefault(), "%.1f", kmPerHour))

fun timeText(context: Context, clockMs: Long): String = DateFormat.getTimeFormat(context).format(Date(clockMs))

/** Such as "Thu 14 Jan", in the order of the phone's language. */
fun dayText(day: Long): String = formatDay(day, "EEEdMMM")

/** Such as "14 Jan". */
fun shortDayText(day: Long): String = formatDay(day, "dMMM")

private fun formatDay(day: Long, skeleton: String): String {
    val locale = Locale.getDefault()
    val pattern = DateFormat.getBestDateTimePattern(locale, skeleton)
    return LocalDate.ofEpochDay(day).format(DateTimeFormatter.ofPattern(pattern, locale))
}

/** Monday first. */
fun dayLetters(): List<String> = DayOfWeek.entries.map { it.getDisplayName(TextStyle.NARROW, Locale.getDefault()) }

fun dayName(day: Long): String =
    LocalDate.ofEpochDay(day).dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())

/** A time in words, for TalkBack. */
private fun spokenTime(resources: Resources, seconds: Long): String {
    fun part(plural: Int, count: Int) = resources.getQuantityString(plural, count, count).takeIf { count > 0 }
    val hours = (seconds / 3600).toInt()
    val minutes = (seconds / 60 % 60).toInt()
    val rest = (seconds % 60).toInt()
    return listOfNotNull(
        part(R.plurals.spoken_hours, hours),
        part(R.plurals.spoken_minutes, minutes),
        part(R.plurals.spoken_seconds, rest),
    ).joinToString(" ").ifEmpty { resources.getQuantityString(R.plurals.spoken_seconds, 0, 0) }
}

fun spokenLeft(resources: Resources, ms: Long) =
    resources.getString(R.string.spoken_left, spokenTime(resources, secondsLeft(ms)))

fun spokenWalked(resources: Resources, ms: Long) =
    resources.getString(R.string.spoken_walked, spokenTime(resources, ms / 1000))

/** The week in two lines: how far it is, and what the streak is doing. */
class WeekText(val heading: String, val more: String)

fun weekText(resources: Resources, weeks: Weeks): WeekText {
    val week = weeks.thisWeek
    val goal = resources.getQuantityString(R.plurals.days, week.goal, week.goal)
    val heading = if (week.daysDone > week.goal) {
        resources.getString(R.string.days_this_week, resources.getQuantityString(R.plurals.days, week.daysDone, week.daysDone))
    } else {
        resources.getString(R.string.days_of_goal, week.daysDone, goal)
    }
    val more = when {
        weeks.streak == 0 -> resources.getQuantityString(R.plurals.starts_streak, week.goal, week.goal)
        weeks.onPause -> resources.getString(R.string.week_streak_paused, weeks.streak, daysToPickUp(resources, weeks))
        else -> resources.getString(R.string.week_streak, weeks.streak)
    }
    return WeekText(heading, more)
}

fun daysToPickUp(resources: Resources, weeks: Weeks): String =
    resources.getQuantityString(R.plurals.days_to_pick_up, weeks.daysToGo, weeks.daysToGo)
