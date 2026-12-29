package io.github.sriharyi.iku.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import io.github.sriharyi.iku.logic.Backup
import io.github.sriharyi.iku.logic.Fix
import io.github.sriharyi.iku.logic.Pace
import io.github.sriharyi.iku.logic.Route
import io.github.sriharyi.iku.logic.SavedWalk
import io.github.sriharyi.iku.logic.Walk
import io.github.sriharyi.iku.logic.WalkKind
import io.github.sriharyi.iku.logic.WeekResult
import io.github.sriharyi.iku.logic.decodeRoute
import io.github.sriharyi.iku.logic.encode

/** The walk that is on right now, as it was last seen. There is never more than one. */
sealed interface ActiveWalk {
    val id: String

    /** Which start of the phone the times belong to. They mean nothing after a restart. */
    val boot: Int

    /** When it was last known to be running, by the clock that never jumps. */
    val seenAt: Long

    data class Interval(val walk: Walk, override val boot: Int, override val seenAt: Long) : ActiveWalk {
        override val id get() = walk.id
    }

    data class Free(val walk: FreeSession, override val boot: Int, override val seenAt: Long) : ActiveWalk {
        override val id get() = walk.id
    }
}

/** What a free walk is made of, besides its GPS readings. */
data class FreeSession(
    val id: String,
    val startedClock: Long,
    val day: Long,
    /** False if the walker chose to walk without GPS. */
    val gps: Boolean,
    /** The walk was [baseTime] ms old at [baseElapsed] on the clock that never jumps. */
    val baseElapsed: Long,
    val baseTime: Long,
) {
    fun time(now: Long): Long = (baseTime + now - baseElapsed).coerceAtLeast(0)
}

/**
 * Everything Iku saves about walks, in one database on the phone.
 *
 * A walk in progress is written down as it happens: its state at every change, and each GPS reading as it
 * arrives. Finishing moves it to the saved walks in one step that either happens completely or not at all,
 * so a walk is never lost and never there twice.
 */
class Store(context: Context, name: String? = "iku.db") : SQLiteOpenHelper(context, name, null, 1) {

    override fun onConfigure(db: SQLiteDatabase) {
        db.enableWriteAheadLogging()
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE walks (id TEXT PRIMARY KEY NOT NULL, kind TEXT NOT NULL, started INTEGER NOT NULL,
            day INTEGER NOT NULL, walked_ms INTEGER NOT NULL, full_ms INTEGER NOT NULL, rounds INTEGER NOT NULL,
            rounds_done INTEGER NOT NULL, pace_ms INTEGER NOT NULL, first TEXT NOT NULL, distance_m REAL,
            measured_ms INTEGER NOT NULL, route TEXT NOT NULL)""",
        )
        db.execSQL("CREATE TABLE weeks (monday INTEGER PRIMARY KEY NOT NULL, goal INTEGER NOT NULL, met INTEGER NOT NULL)")
        // The CHECK keeps it to one row: one walk at a time.
        db.execSQL(
            """CREATE TABLE active (slot INTEGER PRIMARY KEY NOT NULL CHECK (slot = 0), id TEXT NOT NULL,
            kind TEXT NOT NULL, started INTEGER NOT NULL, day INTEGER NOT NULL, boot INTEGER NOT NULL,
            seen_at INTEGER NOT NULL, rounds INTEGER, pace_ms INTEGER, first TEXT, started_at INTEGER,
            paused_ms INTEGER, paused_at INTEGER, gps INTEGER, base_elapsed INTEGER, base_time INTEGER)""",
        )
        db.execSQL(
            """CREATE TABLE fixes (t INTEGER PRIMARY KEY NOT NULL, lat REAL NOT NULL, lon REAL NOT NULL,
            accuracy REAL NOT NULL, speed REAL)""",
        )
    }

    /** Later versions add their changes here, step by step. Walks are never dropped to make an update easier. */
    override fun onUpgrade(db: SQLiteDatabase, old: Int, new: Int) = Unit

    // Saved walks

    fun walks(): List<SavedWalk> =
        readableDatabase.query("walks", WALK_COLUMNS, null, null, null, null, "started DESC, id").all { it.walk() }

    fun route(id: String): Route =
        readableDatabase.query("walks", arrayOf("route"), "id = ?", arrayOf(id), null, null, null)
            .all { decodeRoute(it.getString(0)) }.firstOrNull().orEmpty()

    /** Does nothing if the walk is already there. Returns whether it was new. */
    fun add(walk: SavedWalk, route: Route): Boolean = insert(writableDatabase, walk, route)

    fun delete(id: String) {
        writableDatabase.delete("walks", "id = ?", arrayOf(id))
    }

    // Weeks

    fun weeks(): List<WeekResult> =
        readableDatabase.query("weeks", null, null, null, null, null, "monday").all {
            WeekResult(it.long("monday"), it.long("goal").toInt(), it.long("met") == 1L)
        }

    fun saveWeeks(weeks: List<WeekResult>) = writableDatabase.inOneStep { weeks.forEach { saveWeek(this, it) } }

    // The walk that is on

    fun active(): ActiveWalk? = readableDatabase.query("active", null, null, null, null, null, null).all {
        val id = it.getString(it.getColumnIndexOrThrow("id"))
        val boot = it.long("boot").toInt()
        val seenAt = it.long("seen_at")
        if (it.getString(it.getColumnIndexOrThrow("kind")) == WalkKind.INTERVAL.name) {
            val walk = Walk(
                id = id,
                rounds = it.long("rounds").toInt(),
                paceMs = it.long("pace_ms"),
                first = Pace.valueOf(it.getString(it.getColumnIndexOrThrow("first"))),
                startedAt = it.long("started_at"),
                startedClock = it.long("started"),
                day = it.long("day"),
                pausedMs = it.long("paused_ms"),
                pausedAt = it.getColumnIndexOrThrow("paused_at").let { i -> if (it.isNull(i)) null else it.getLong(i) },
            )
            ActiveWalk.Interval(walk, boot, seenAt)
        } else {
            val walk = FreeSession(
                id, it.long("started"), it.long("day"), it.long("gps") == 1L, it.long("base_elapsed"), it.long("base_time"),
            )
            ActiveWalk.Free(walk, boot, seenAt)
        }
    }.firstOrNull()

    /** Writes down the walk that is on. A new walk also clears readings left by an older one. */
    fun setActive(active: ActiveWalk, isNew: Boolean = false) = writableDatabase.inOneStep {
        if (isNew) delete("fixes", null, null)
        val values = ContentValues().apply {
            put("slot", 0)
            put("id", active.id)
            put("boot", active.boot)
            put("seen_at", active.seenAt)
            when (active) {
                is ActiveWalk.Interval -> {
                    put("kind", WalkKind.INTERVAL.name)
                    put("started", active.walk.startedClock)
                    put("day", active.walk.day)
                    put("rounds", active.walk.rounds)
                    put("pace_ms", active.walk.paceMs)
                    put("first", active.walk.first.name)
                    put("started_at", active.walk.startedAt)
                    put("paused_ms", active.walk.pausedMs)
                    put("paused_at", active.walk.pausedAt)
                }
                is ActiveWalk.Free -> {
                    put("kind", WalkKind.FREE.name)
                    put("started", active.walk.startedClock)
                    put("day", active.walk.day)
                    put("gps", active.walk.gps)
                    put("base_elapsed", active.walk.baseElapsed)
                    put("base_time", active.walk.baseTime)
                }
            }
        }
        insertWithOnConflict("active", null, values, SQLiteDatabase.CONFLICT_REPLACE)
        Unit
    }

    /** Notes that the walk is still running, so after a kill it is known until when it was. */
    fun seen(at: Long) {
        writableDatabase.execSQL("UPDATE active SET seen_at = ?", arrayOf<Any>(at))
    }

    fun addFix(fix: Fix) {
        val values = ContentValues().apply {
            put("t", fix.t)
            put("lat", fix.lat)
            put("lon", fix.lon)
            put("accuracy", fix.accuracy)
            put("speed", fix.speed)
        }
        writableDatabase.insertWithOnConflict("fixes", null, values, SQLiteDatabase.CONFLICT_IGNORE)
    }

    fun fixes(): List<Fix> = readableDatabase.query("fixes", null, null, null, null, null, "t").all {
        val speed = it.getColumnIndexOrThrow("speed")
        Fix(it.long("t"), it.double("lat"), it.double("lon"), it.double("accuracy"), if (it.isNull(speed)) null else it.getDouble(speed))
    }

    /** Ends the walk that is on. [walk] is what to keep of it, or null for nothing. */
    fun finish(walk: SavedWalk?, route: Route = emptyList()) = writableDatabase.inOneStep {
        if (walk != null) insert(this, walk, route)
        delete("active", null, null)
        delete("fixes", null, null)
        Unit
    }

    // Backup

    /** Adds what is not there yet and returns how many walks were new. Changes nothing if any of it fails. */
    fun merge(backup: Backup): Int = writableDatabase.inOneStep {
        val known = weeks().associateBy { it.monday }
        backup.weeks.forEach { week ->
            // Both files are right about what was won, so a week met in either is met.
            val old = known[week.monday]
            if (old == null || (week.met && !old.met)) saveWeek(this, week)
        }
        backup.walks.count { (walk, route) -> insert(this, walk, route) }
    }

    private fun saveWeek(db: SQLiteDatabase, week: WeekResult) {
        val values = ContentValues().apply {
            put("monday", week.monday)
            put("goal", week.goal)
            put("met", week.met)
        }
        db.insertWithOnConflict("weeks", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    private fun insert(db: SQLiteDatabase, walk: SavedWalk, route: Route): Boolean {
        val values = ContentValues().apply {
            put("id", walk.id)
            put("kind", walk.kind.name)
            put("started", walk.startedClock)
            put("day", walk.day)
            put("walked_ms", walk.walkedMs)
            put("full_ms", walk.fullMs)
            put("rounds", walk.rounds)
            put("rounds_done", walk.roundsDone)
            put("pace_ms", walk.paceMs)
            put("first", walk.first.name)
            put("distance_m", walk.distanceM)
            put("measured_ms", walk.measuredMs)
            put("route", route.encode())
        }
        // IGNORE would also hide a full disk behind -1, so only an existing walk is skipped.
        val exists = db.query("walks", arrayOf("id"), "id = ?", arrayOf(walk.id), null, null, null).use { it.count > 0 }
        if (!exists) db.insertOrThrow("walks", null, values)
        return !exists
    }

    private fun Cursor.walk(): SavedWalk {
        val distance = getColumnIndexOrThrow("distance_m")
        return SavedWalk(
            id = getString(getColumnIndexOrThrow("id")),
            kind = WalkKind.valueOf(getString(getColumnIndexOrThrow("kind"))),
            startedClock = long("started"),
            day = long("day"),
            walkedMs = long("walked_ms"),
            fullMs = long("full_ms"),
            rounds = long("rounds").toInt(),
            roundsDone = long("rounds_done").toInt(),
            paceMs = long("pace_ms"),
            first = Pace.valueOf(getString(getColumnIndexOrThrow("first"))),
            distanceM = if (isNull(distance)) null else getDouble(distance),
            measuredMs = long("measured_ms"),
        )
    }

    private fun Cursor.long(column: String) = getLong(getColumnIndexOrThrow(column))
    private fun Cursor.double(column: String) = getDouble(getColumnIndexOrThrow(column))

    private fun <T> Cursor.all(read: (Cursor) -> T): List<T> = use {
        buildList { while (it.moveToNext()) add(read(it)) }
    }

    private fun <T> SQLiteDatabase.inOneStep(work: SQLiteDatabase.() -> T): T {
        beginTransaction()
        try {
            return work().also { setTransactionSuccessful() }
        } finally {
            endTransaction()
        }
    }

    private companion object {
        // Everything but the route, which can be long and is only needed for one walk at a time.
        val WALK_COLUMNS = arrayOf(
            "id", "kind", "started", "day", "walked_ms", "full_ms", "rounds", "rounds_done", "pace_ms", "first",
            "distance_m", "measured_ms",
        )
    }
}
