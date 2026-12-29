package io.github.sriharyi.iku.logic

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** Everything a backup file holds. */
data class Backup(
    val walks: List<Pair<SavedWalk, Route>>,
    val weeks: List<WeekResult>,
    val choices: Map<String, String>,
)

class BadBackup(val newer: Boolean = false, cause: Throwable? = null) : Exception(cause)

private const val APP = "Iku"
private const val VERSION = 1

fun Backup.toJson(): String = JSONObject()
    .put("app", APP)
    .put("version", VERSION)
    .put("walks", JSONArray(walks.map { (walk, route) ->
        JSONObject()
            .put("id", walk.id)
            .put("kind", walk.kind.name)
            .put("started", walk.startedClock)
            .put("day", walk.day)
            .put("walkedMs", walk.walkedMs)
            .put("fullMs", walk.fullMs)
            .put("rounds", walk.rounds)
            .put("roundsDone", walk.roundsDone)
            .put("paceMs", walk.paceMs)
            .put("first", walk.first.name)
            .put("measuredMs", walk.measuredMs)
            .apply { walk.distanceM?.let { put("distanceM", it) } }
            .put("route", route.encode())
    }))
    .put("weeks", JSONArray(weeks.map {
        JSONObject().put("monday", it.monday).put("goal", it.goal).put("met", it.met)
    }))
    .put("choices", JSONObject(choices))
    .toString(1)

/** Checks the whole file before returning any of it, so a damaged one can't be half imported. */
fun readBackup(text: String): Backup {
    try {
        val json = JSONObject(text)
        if (json.optString("app") != APP) throw BadBackup()
        if (json.getInt("version") > VERSION) throw BadBackup(newer = true)
        val walks = json.getJSONArray("walks").objects().map { walk ->
            val saved = SavedWalk(
                id = walk.getString("id"),
                kind = WalkKind.valueOf(walk.getString("kind")),
                startedClock = walk.getLong("started"),
                day = walk.getLong("day"),
                walkedMs = walk.getLong("walkedMs"),
                fullMs = walk.getLong("fullMs"),
                rounds = walk.getInt("rounds"),
                roundsDone = walk.getInt("roundsDone"),
                paceMs = walk.getLong("paceMs"),
                first = Pace.valueOf(walk.getString("first")),
                distanceM = if (walk.has("distanceM")) walk.getDouble("distanceM") else null,
                measuredMs = walk.getLong("measuredMs"),
            )
            require(saved.id.isNotBlank() && saved.day in 0..100_000 && saved.walkedMs in 0..saved.fullMs)
            require(saved.fullMs <= 366L * 24 * 3_600_000 && saved.rounds in 0..100 && saved.roundsDone in 0..saved.rounds)
            require(saved.paceMs >= 0 && saved.measuredMs in 0..saved.walkedMs)
            require(saved.distanceM.let { it == null || (it.isFinite() && it >= 0) })
            saved to decodeRoute(walk.getString("route"))
        }
        val weeks = json.getJSONArray("weeks").objects().map {
            WeekResult(it.getLong("monday"), it.getInt("goal"), it.getBoolean("met"))
                .also { week -> require(week.goal in 1..7 && mondayOf(week.monday) == week.monday && week.monday in 0..100_000) }
        }
        val choices = json.getJSONObject("choices").let { all -> all.keys().asSequence().associateWith { all.getString(it) } }
        return Backup(walks, weeks, choices)
    } catch (e: JSONException) {
        throw BadBackup(cause = e)
    } catch (e: IllegalArgumentException) {
        throw BadBackup(cause = e)
    }
}

private fun JSONArray.objects() = List(length()) { getJSONObject(it) }
