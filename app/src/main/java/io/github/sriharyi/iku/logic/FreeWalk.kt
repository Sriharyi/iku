package io.github.sriharyi.iku.logic

import kotlin.math.hypot

enum class Motion {
    WALKING,

    /** Standing still, such as a stretch. */
    RESTING,

    /** Too fast for a walk: a car, a bus or a bike. */
    RIDING,
}

/** A free walk at one moment. */
data class FreeStats(
    val motion: Motion,
    val walkedMs: Long,
    val fullMs: Long,
    /** Null until GPS has found the walker. */
    val distanceM: Double?,
    val measuredMs: Long,
    /** When the walker was last known to be walking, in ms since the start. */
    val lastWalkedAt: Long,
    /** False while waiting for GPS, at the start or after losing it. */
    val hasGps: Boolean,
) {
    val secondsPerKm: Double? get() = secondsPerKm(distanceM, measuredMs)
    val kmPerHour: Double? get() = secondsPerKm?.let { 3600 / it }
}

/**
 * Turns GPS readings into walking time, distance and a route.
 *
 * It only knows what [add] told it, so the same readings always give the same walk. That is how a walk
 * survives the app being killed, and how its end is trimmed: the readings are played again.
 *
 * How it decides:
 * - A filter smooths the readings, trusting each one as much as its accuracy says.
 * - Staying within [REST_RADIUS_M] for [REST_WINDOW_MS] is a rest. It started when the walker stopped, not when
 *   it was noticed, so time and distance go back to that moment. Drift during a rest adds nothing.
 * - Covering [START_M] in [START_WINDOW_MS] is walking again, from the start of that window.
 * - One reading in an impossible place is ignored. Several that agree with each other mean the walker
 *   really is there, so the route starts a new line and the jump adds no distance.
 * - Without GPS, time counts as it did before: a walker keeps walking. When GPS comes back it checks. If the
 *   distance fits a walk, it is added in a straight line. If the walker hardly moved, it was a rest.
 */
class FreeWalk {
    private class Sample(val t: Long, val x: Double, val y: Double, val distance: Double, val speed: Double?)

    private var flat: Flat? = null
    private var filter = Filter()
    private var accuracy = 0.0
    private var lastFixAt = -1L
    private var firstFixAt = 0L
    private val window = ArrayDeque<Sample>()
    private val strays = mutableListOf<Fix>()

    private var motion = Motion.WALKING
    private var walkingSince = 0L
    private var walkedBefore = 0L
    private var lastWalkedAt = 0L

    /** Distance up to [cornerX], [cornerY]: the last place added to the route. */
    private var distance = 0.0
    private var cornerX = 0.0
    private var cornerY = 0.0
    private val lines = mutableListOf<MutableList<Place>>()

    val route: Route get() {
        val open = flat?.takeIf { motion == Motion.WALKING && fromCorner() >= 1 }?.place(filter.x, filter.y)
        return lines.mapIndexed { i, line -> if (open != null && i == lines.lastIndex) line + open else line.toList() }
            .filter { it.size > 1 }
    }

    fun stats(t: Long): FreeStats {
        val walking = motion == Motion.WALKING
        val walked = walkedBefore + if (walking) (t - walkingSince).coerceAtLeast(0) else 0
        val unmeasured = if (lastFixAt < 0) walked else firstFixAt + if (walking) (t - lastFixAt).coerceAtLeast(0) else 0
        val hasGps = lastFixAt >= 0 && t - lastFixAt <= GAP_MS
        return FreeStats(
            motion = motion,
            walkedMs = walked,
            fullMs = t,
            distanceM = if (flat == null) null else distanceNow(),
            measuredMs = (walked - unmeasured).coerceAtLeast(0),
            lastWalkedAt = when {
                !walking -> lastWalkedAt
                hasGps -> t
                else -> lastFixAt.coerceAtLeast(0)
            },
            hasGps = hasGps,
        )
    }

    fun add(fix: Fix) {
        if (!fix.lat.isFinite() || !fix.lon.isFinite() || !(fix.accuracy > 0) || fix.accuracy > MAX_ACCURACY_M) return
        if (fix.t < 0 || fix.t <= lastFixAt) return
        val flat = flat ?: return first(fix)
        val x = flat.x(fix.lon)
        val y = flat.y(fix.lat)
        val gap = fix.t - lastFixAt
        if (gap > GAP_MS && strays.isEmpty()) return afterGap(fix, x, y, gap)

        val fastest = if (motion == Motion.RIDING) MAX_RIDE_MPS else MAX_WALK_MPS
        val reach = fastest * gap / 1000 + fix.accuracy + accuracy
        if (hypot(x - filter.x, y - filter.y) > reach) return stray(fix, flat)
        strays.clear()

        filter.add(x, y, fix.accuracy, gap / 1000.0)
        accuracy = fix.accuracy
        lastFixAt = fix.t
        if (motion == Motion.WALKING && fromCorner() >= CORNER_M) corner(filter.x, filter.y)
        remember(fix)
        judge(fix)
    }

    private fun first(fix: Fix) {
        flat = Flat(Place(fix.lat, fix.lon))
        firstFixAt = fix.t
        restart(fix, newLine = true)
    }

    /** Starts smoothing again at [fix]. */
    private fun restart(fix: Fix, newLine: Boolean) {
        val flat = flat!!
        filter = Filter().also { it.start(flat.x(fix.lon), flat.y(fix.lat), fix.accuracy) }
        accuracy = fix.accuracy
        lastFixAt = fix.t
        strays.clear()
        window.clear()
        if (newLine) startLine(filter.x, filter.y)
        remember(fix)
    }

    private fun afterGap(fix: Fix, x: Double, y: Double, gap: Long) {
        val jump = hypot(x - filter.x, y - filter.y)
        val speed = jump / (gap / 1000.0)
        val before = lastFixAt
        when {
            speed > MAX_WALK_MPS -> {
                stopWalking(before, distanceNow(), filter.x, filter.y, Motion.RIDING)
                restart(fix, newLine = true)
            }
            speed >= MIN_GAP_MPS && jump > fix.accuracy + accuracy -> {
                if (motion != Motion.WALKING) startWalking(before, filter.x, filter.y)
                corner(filter.x, filter.y)
                corner(x, y)
                restart(fix, newLine = false)
            }
            else -> {
                stopWalking(before, distanceNow(), filter.x, filter.y, Motion.RESTING)
                restart(fix, newLine = true)
            }
        }
    }

    /** [fix] is somewhere the walker can't have got to. Believes it only when others agree. */
    private fun stray(fix: Fix, flat: Flat) {
        val last = strays.lastOrNull()
        if (last != null) {
            val apart = hypot(flat.x(fix.lon) - flat.x(last.lon), flat.y(fix.lat) - flat.y(last.lat))
            if (fix.t <= last.t) return
            if (apart > MAX_RIDE_MPS * (fix.t - last.t) / 1000 + fix.accuracy + last.accuracy) strays.clear()
        }
        strays += fix
        val start = strays.first()
        if (strays.size < STRAYS_TO_BELIEVE || fix.t - start.t < STRAYS_MS) return

        val apart = hypot(flat.x(fix.lon) - flat.x(start.lon), flat.y(fix.lat) - flat.y(start.lat))
        val fast = apart / ((fix.t - start.t) / 1000.0) > MAX_WALK_MPS
        if (fast) stopWalking(lastFixAt, distanceNow(), filter.x, filter.y, Motion.RIDING) else corner(filter.x, filter.y)
        restart(fix, newLine = true)
    }

    private fun remember(fix: Fix) {
        window += Sample(fix.t, filter.x, filter.y, distanceNow(), fix.speed)
        while (window.first().t < fix.t - WINDOW_KEPT_MS) window.removeFirst()
    }

    private fun judge(fix: Fix) {
        val now = window.last()
        val start = sampleBefore(fix.t - START_WINDOW_MS)
        if (start != null) {
            val moved = hypot(now.x - start.x, now.y - start.y)
            val speed = moved / ((now.t - start.t) / 1000.0)
            if (motion != Motion.RIDING && speed > MAX_WALK_MPS) {
                stopWalking(start.t, start.distance, start.x, start.y, Motion.RIDING)
                return
            }
            if (motion == Motion.RIDING) {
                if (speed < MAX_WALK_MPS * 0.75) {
                    motion = Motion.RESTING
                    window.clear()
                    remember(fix)
                }
                return
            }
            if (motion == Motion.RESTING) {
                // Drift can wander as far as a slow walk. The chip's own speed tells the two apart. Without
                // it, vague readings have to show more, for longer.
                val chip = chipSpeed(start.t)
                if (chip != null) {
                    if (chip >= START_CHIP_MPS && moved >= maxOf(START_M, 0.6 * fix.accuracy)) resume(start)
                } else if (fix.accuracy <= SHARP_M) {
                    if (moved >= START_M) resume(start)
                } else {
                    val earlier = sampleBefore(fix.t - 3 * START_WINDOW_MS) ?: return
                    if (hypot(now.x - earlier.x, now.y - earlier.y) >= VAGUE_START * fix.accuracy) resume(earlier)
                }
                return
            }
        }
        if (motion != Motion.WALKING || sampleBefore(fix.t - REST_WINDOW_MS) == null) return
        val recent = window.filter { it.t >= fix.t - REST_WINDOW_MS }
        // Vague readings can hide a slow walk and make a rest wander. The chip's speed settles both.
        val chip = chipSpeed(recent.first().t)
        if (chip != null && chip >= START_CHIP_MPS) return
        val radius = when {
            chip != null && chip < REST_CHIP_MPS -> maxOf(REST_RADIUS_M, fix.accuracy)
            else -> (0.5 * fix.accuracy).coerceIn(REST_RADIUS_M, 7.0)
        }
        if (recent.any { hypot(it.x - now.x, it.y - now.y) > radius }) return
        val cx = recent.sumOf { it.x } / recent.size
        val cy = recent.sumOf { it.y } / recent.size
        // The last steps before a stop are still inside the circle, so look for where they ended.
        val stop = recent.firstOrNull { hypot(it.x - cx, it.y - cy) <= radius / 2 } ?: recent.first()
        stopWalking(stop.t, stop.distance, stop.x, stop.y, Motion.RESTING)
    }

    /** The average speed the chip measured since [t], or null if it gave none. */
    private fun chipSpeed(t: Long): Double? =
        window.filter { it.t >= t }.mapNotNull { it.speed }.let { if (it.isEmpty()) null else it.average() }

    /** The newest sample at or before [t], or null if the window does not reach back that far. */
    private fun sampleBefore(t: Long) = window.lastOrNull { it.t <= t }

    private fun resume(start: Sample) {
        val path = window.filter { it.t >= start.t }
        startWalking(start.t, start.x, start.y)
        for (sample in path) {
            if (hypot(sample.x - cornerX, sample.y - cornerY) >= CORNER_M) corner(sample.x, sample.y)
        }
        // The window was measured while resting, so its distances have to be worked out again.
        window.clear()
        window += Sample(path.last().t, filter.x, filter.y, distanceNow(), path.last().speed)
    }

    private fun startWalking(at: Long, x: Double, y: Double) {
        motion = Motion.WALKING
        walkingSince = at
        val from = flat!!.place(x, y)
        cornerX = x
        cornerY = y
        val line = lines.lastOrNull()
        if (line == null) lines += mutableListOf(from) else line += from
    }

    private fun stopWalking(at: Long, distanceThen: Double, x: Double, y: Double, now: Motion) {
        if (motion == Motion.WALKING) {
            val end = at.coerceAtLeast(walkingSince)
            walkedBefore += end - walkingSince
            lastWalkedAt = end
            distance = distanceThen
            cornerX = x
            cornerY = y
            lines.last() += flat!!.place(x, y)
        }
        motion = now
    }

    private fun startLine(x: Double, y: Double) {
        cornerX = x
        cornerY = y
        lines += mutableListOf(flat!!.place(x, y))
    }

    private fun corner(x: Double, y: Double) {
        if (motion != Motion.WALKING) return
        distance += hypot(x - cornerX, y - cornerY)
        cornerX = x
        cornerY = y
        lines.last() += flat!!.place(x, y)
    }

    private fun fromCorner() = hypot(filter.x - cornerX, filter.y - cornerY)
    private fun distanceNow() = distance + if (motion == Motion.WALKING) fromCorner() else 0.0

    /** A Kalman filter for something that moves at a nearly steady speed. Both directions share its doubt. */
    private class Filter {
        var x = 0.0; private set
        var y = 0.0; private set
        private var vx = 0.0
        private var vy = 0.0
        private var pp = 0.0
        private var pv = 0.0
        private var vv = 0.0

        fun start(x: Double, y: Double, accuracy: Double) {
            this.x = x
            this.y = y
            pp = accuracy * accuracy
            vv = 2.0
        }

        fun add(mx: Double, my: Double, accuracy: Double, dt: Double) {
            x += vx * dt
            y += vy * dt
            val q = PUSH * PUSH
            pp += dt * (2 * pv + dt * vv) + q * dt * dt * dt / 3
            pv += dt * vv + q * dt * dt / 2
            vv += q * dt
            val s = pp + accuracy * accuracy
            val kp = pp / s
            val kv = pv / s
            val dx = mx - x
            val dy = my - y
            x += kp * dx
            y += kp * dy
            vx += kv * dx
            vy += kv * dy
            vv -= kv * pv
            pv *= 1 - kp
            pp *= 1 - kp
        }

        private companion object {
            /** How quickly a walker changes speed. */
            const val PUSH = 0.5
        }
    }

    companion object {
        /** Readings vaguer than this say nothing about a walk. */
        const val MAX_ACCURACY_M = 35.0
        const val MAX_WALK_MPS = 4.0
        const val MAX_RIDE_MPS = 90.0

        /** Longer than this without a reading is lost GPS. */
        const val GAP_MS = 20_000L
        const val MIN_GAP_MPS = 0.35
        const val REST_RADIUS_M = 5.0
        const val REST_WINDOW_MS = 14_000L
        const val START_M = 6.0
        const val START_WINDOW_MS = 10_000L
        const val START_CHIP_MPS = 0.4
        const val REST_CHIP_MPS = 0.25
        const val SHARP_M = 6.0
        const val VAGUE_START = 2.7
        private const val WINDOW_KEPT_MS = 36_000L
        private const val CORNER_M = 8.0
        private const val STRAYS_TO_BELIEVE = 4
        private const val STRAYS_MS = 6_000L
    }
}

/** When to ask a walker who seems to have forgotten to finish. Asked again, but less and less often. */
object ForgottenWalk {
    const val STILL_MS = 15 * 60_000L
    const val RIDING_MS = 3 * 60_000L

    /** Without GPS nobody can tell when the walking stopped, so only a very long walk is asked about. */
    const val NO_GPS_MS = 90 * 60_000L

    /** From here on the screen offers to end the walk where the walking stopped. */
    const val OFFER_TRIM_MS = 5 * 60_000L

    /** How many reminders are due by now. The service sends one each time this grows. */
    fun remindersDue(stats: FreeStats): Int {
        val away = stats.fullMs - if (stats.distanceM == null) 0 else stats.lastWalkedAt
        val first = when {
            stats.distanceM == null -> NO_GPS_MS
            stats.motion == Motion.RIDING -> RIDING_MS
            else -> STILL_MS
        }
        return listOf(first, first + 60 * 60_000L, first + 3 * 60 * 60_000L).count { away >= it }
    }

    /** Whether to offer ending the walk at [FreeStats.lastWalkedAt]. */
    fun offersTrim(stats: FreeStats) = stats.distanceM != null && stats.fullMs - stats.lastWalkedAt >=
        if (stats.motion == Motion.RIDING) RIDING_MS else OFFER_TRIM_MS

    /** Whether to ask how long the walk was, because GPS never saw it. */
    fun asksLength(stats: FreeStats) = stats.distanceM == null && stats.fullMs >= NO_GPS_MS
}

/** The finished walk from its readings, ended at [endAt], and its route. Null if there is too little to keep. */
fun finishFreeWalk(id: String, startedClock: Long, day: Long, fixes: List<Fix>, endAt: Long): Pair<SavedWalk, Route>? {
    val walk = FreeWalk()
    fixes.forEach { if (it.t <= endAt) walk.add(it) }
    val stats = walk.stats(endAt)
    if (stats.walkedMs < MIN_SAVED_MS) return null
    return SavedWalk(
        id = id,
        kind = WalkKind.FREE,
        startedClock = startedClock,
        day = day,
        walkedMs = stats.walkedMs,
        fullMs = stats.fullMs,
        distanceM = stats.distanceM,
        measuredMs = stats.measuredMs,
    ) to walk.route
}
