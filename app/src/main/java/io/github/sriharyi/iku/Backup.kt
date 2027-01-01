package io.github.sriharyi.iku

import io.github.sriharyi.iku.walk.GOALS
import io.github.sriharyi.iku.walk.LoggedWalk
import io.github.sriharyi.iku.walk.MINUTE_MS
import io.github.sriharyi.iku.walk.MIN_LOGGED_MS
import io.github.sriharyi.iku.walk.PACE_MINUTES
import io.github.sriharyi.iku.walk.ROUNDS
import io.github.sriharyi.iku.walk.WeekResult
import io.github.sriharyi.iku.walk.monday
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** Everything that Save a copy puts in its file. */
data class Backup(
    val walks: List<LoggedWalk>,
    val weeks: List<WeekResult>,
    /** As text, by the name of each choice. */
    val choices: Map<String, String>,
)

/** What a file turned out to be. */
sealed interface ReadBackup {
    data class Good(val backup: Backup) : ReadBackup
    data object NotIku : ReadBackup
    data object Newer : ReadBackup
}

private const val APP = "Iku"

/** Raise it only if this version of Iku could not read the file. Later versions must still read 1. */
private const val VERSION = 1

private val LONGEST_MS = ROUNDS.last * 2 * PACE_MINUTES.last * MINUTE_MS

fun Backup.encode(): String = JSONObject()
    .put("app", APP)
    .put("version", VERSION)
    .put(
        "walks",
        JSONArray(
            walks.map {
                JSONObject()
                    .put("started", it.startedAt)
                    .put("day", it.day.toString())
                    .put("walkedMs", it.walkedMs)
                    .put("plannedMs", it.plannedMs)
                    .put("rounds", it.rounds)
                    .put("roundsDone", it.roundsDone)
            },
        ),
    )
    .put(
        "weeks",
        JSONArray(
            weeks.map {
                JSONObject().put("monday", it.monday.toString()).put("goal", it.goal).put("met", it.met)
            },
        ),
    )
    .put("choices", JSONObject(choices))
    .toString(2)

/** Checks the whole file before it returns any of it, so a damaged one can't be half restored. */
fun readBackup(text: String): ReadBackup = runCatching {
    val json = JSONObject(text)
    require(json.getString("app") == APP)
    if (json.getInt("version") > VERSION) return ReadBackup.Newer
    require(json.getInt("version") >= 1)
    val walks = json.getJSONArray("walks").objects().map {
        LoggedWalk(
            startedAt = it.getLong("started"),
            day = LocalDate.parse(it.getString("day")),
            walkedMs = it.getLong("walkedMs"),
            plannedMs = it.getLong("plannedMs"),
            rounds = it.getInt("rounds"),
            roundsDone = it.getInt("roundsDone"),
        ).also { walk ->
            require(walk.startedAt > 0 && walk.day.year in 1970..9999)
            require(walk.plannedMs in MIN_LOGGED_MS..LONGEST_MS && walk.walkedMs in MIN_LOGGED_MS..walk.plannedMs)
            require(walk.rounds in ROUNDS && walk.roundsDone in 0..walk.rounds)
        }
    }
    val weeks = json.getJSONArray("weeks").objects().map {
        WeekResult(LocalDate.parse(it.getString("monday")), it.getInt("goal"), it.getBoolean("met")).also { week ->
            require(week.monday == week.monday.monday() && week.monday.year in 1970..9999 && week.goal in GOALS)
        }
    }
    val choices = json.getJSONObject("choices").let { all -> all.keys().asSequence().associateWith(all::getString) }
    require(Choice.ALL.all { choice -> choices[choice.key]?.let(choice::accepts) ?: true })
    ReadBackup.Good(Backup(walks.distinctBy { it.startedAt }, weeks.distinctBy { it.monday }, choices))
}.getOrDefault(ReadBackup.NotIku)

private fun JSONArray.objects() = List(length()) { getJSONObject(it) }

/**
 * What the phone has once this copy is added to it. The same start time means the same walk, and a week
 * counts as met if either side says so. Nothing is removed.
 */
fun Backup.addedTo(
    walksHere: List<LoggedWalk>,
    weeksHere: List<WeekResult>,
): Pair<List<LoggedWalk>, List<WeekResult>> {
    val met = weeks.filter { it.met }.map { it.monday }.toSet()
    return Pair(
        (walksHere + walks).distinctBy { it.startedAt },
        (weeksHere + weeks).distinctBy { it.monday }
            .map { it.copy(met = it.met || it.monday in met) }
            .sortedBy { it.monday },
    )
}
