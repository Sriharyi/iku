package io.github.sriharyi.iku.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

private const val SEC = 1_000L
private const val MIN = 60 * SEC

/**
 * A walker whose true path is known, seen through a GPS that is wrong the way a real one is: its error
 * drifts slowly from one reading to the next instead of jumping around the true place.
 */
private class Simulation(seed: Long, val error: Double = 4.0, val chip: Boolean = true, val everyMs: Long = 2 * SEC) {
    private val random = Random(seed)
    private val flat = Flat(Place(13.08, 80.27))
    val fixes = mutableListOf<Fix>()
    var t = 0L
    var x = 0.0
    var y = 0.0
    var heading = 0.7
    var trueDistance = 0.0
    var trueWalked = 0L
    private var ex = random.nextGaussian() * error * 0.7
    private var ey = random.nextGaussian() * error * 0.7

    fun walk(ms: Long, speed: Double = 1.35, gps: Boolean = true, turn: Double = 0.02) = go(ms, speed, gps, turn, counts = true)
    fun rest(ms: Long, gps: Boolean = true) = go(ms, 0.0, gps, 0.0, counts = false)
    fun ride(ms: Long, speed: Double = 11.0) = go(ms, speed, true, 0.01, counts = false)

    private fun go(ms: Long, speed: Double, gps: Boolean, turn: Double, counts: Boolean) {
        val end = t + ms
        while (t < end) {
            t += everyMs
            val step = speed * everyMs / 1000
            heading += random.nextGaussian() * turn
            x += step * cos(heading)
            y += step * sin(heading)
            if (counts) {
                trueDistance += step
                trueWalked += everyMs
            }
            val keep = 0.97
            ex = ex * keep + random.nextGaussian() * error * 0.7 * sqrt(1 - keep * keep)
            ey = ey * keep + random.nextGaussian() * error * 0.7 * sqrt(1 - keep * keep)
            if (gps) fix(x + ex, y + ey, if (chip) (speed + random.nextGaussian() * 0.12).coerceAtLeast(0.0) else null)
        }
    }

    fun fix(x: Double, y: Double, speed: Double? = null, accuracy: Double = error) {
        val place = flat.place(x, y)
        fixes += Fix(t, place.lat, place.lon, accuracy, speed)
    }

    fun result() = FreeWalk().also { walk -> fixes.forEach(walk::add) }
    fun stats() = result().stats(t)
}

class FreeWalkTest {
    /** Runs the same walk with many different GPS errors, so no test passes by luck. */
    private fun many(error: Double = 4.0, chip: Boolean = true, check: (Simulation, String) -> Unit) =
        (1L..40L).forEach { check(Simulation(it, error, chip), "seed $it") }

    private fun near(name: String, expected: Double, actual: Double, share: Double) = assertTrue(
        "$name: expected $expected within ${share * 100}%, got $actual", kotlin.math.abs(actual - expected) <= expected * share,
    )

    @Test
    fun `a steady walk has the right distance and time`() = many { sim, name ->
        sim.walk(30 * MIN)
        val stats = sim.stats()
        near("$name distance", sim.trueDistance, stats.distanceM!!, 0.04)
        assertEquals(name, sim.t, stats.walkedMs)
        assertEquals(name, Motion.WALKING, stats.motion)
        near("$name pace", 1000 / 1.35, stats.secondsPerKm!!, 0.05)
        near("$name speed", 4.86, stats.kmPerHour!!, 0.05)
    }

    @Test
    fun `a slow walk is not mistaken for a rest`() = many { sim, name ->
        sim.walk(15 * MIN, speed = 0.75)
        val stats = sim.stats()
        near("$name time", sim.trueWalked.toDouble(), stats.walkedMs.toDouble(), 0.05)
        near("$name distance", sim.trueDistance, stats.distanceM!!, 0.08)
    }

    @Test
    fun `stretch stops pause the walking time and walking starts it again`() = many { sim, name ->
        sim.walk(8 * MIN)
        sim.rest(3 * MIN)
        sim.walk(6 * MIN)
        sim.rest(90 * SEC)
        sim.walk(5 * MIN)
        val stats = sim.stats()
        assertEquals(name, sim.t, stats.fullMs)
        near("$name time", sim.trueWalked.toDouble(), stats.walkedMs.toDouble(), 0.03)
        near("$name distance", sim.trueDistance, stats.distanceM!!, 0.04)
        assertEquals(name, Motion.WALKING, stats.motion)
    }

    @Test
    fun `a rest is noticed within half a minute and dated from when it began`() = many { sim, name ->
        sim.walk(5 * MIN)
        val stoppedAt = sim.t
        sim.rest(30 * SEC)
        val stats = sim.stats()
        assertEquals(name, Motion.RESTING, stats.motion)
        near("$name rest start", stoppedAt.toDouble(), stats.lastWalkedAt.toDouble(), 0.05)
    }

    @Test
    fun `walking again is noticed within half a minute`() = many { sim, name ->
        sim.walk(3 * MIN)
        sim.rest(5 * MIN)
        sim.walk(24 * SEC)
        assertEquals(name, Motion.WALKING, sim.stats().motion)
    }

    @Test
    fun `an hour of drift while standing adds almost nothing`() = many { sim, name ->
        sim.walk(5 * MIN)
        val before = sim.stats()
        sim.rest(60 * MIN)
        val after = sim.stats()
        assertTrue("$name: drift added ${after.distanceM!! - before.distanceM!!} m", after.distanceM - before.distanceM < 15)
        assertTrue("$name: drift added ${after.walkedMs - before.walkedMs} ms", after.walkedMs - before.walkedMs < 20 * SEC)
        assertEquals(name, Motion.RESTING, after.motion)
    }

    @Test
    fun `an hour of standing in bad GPS stays far below a real walk`() {
        for (chip in listOf(true, false)) many(error = 12.0, chip = chip) { sim, name ->
            sim.walk(5 * MIN)
            val before = sim.stats()
            sim.rest(60 * MIN)
            val added = sim.stats().distanceM!! - before.distanceM!!
            assertTrue("$name, chip $chip: drift added $added m", added < 150)
        }
    }

    @Test
    fun `worse GPS between buildings still gives a fair walk`() = many(error = 12.0) { sim, name ->
        sim.walk(10 * MIN)
        sim.rest(5 * MIN)
        sim.walk(10 * MIN)
        val stats = sim.stats()
        near("$name time", sim.trueWalked.toDouble(), stats.walkedMs.toDouble(), 0.08)
        near("$name distance", sim.trueDistance, stats.distanceM!!, 0.10)
    }

    @Test
    fun `a phone whose GPS gives no speed still works`() = many(chip = false) { sim, name ->
        sim.walk(10 * MIN)
        sim.rest(4 * MIN)
        sim.walk(10 * MIN)
        val stats = sim.stats()
        near("$name time", sim.trueWalked.toDouble(), stats.walkedMs.toDouble(), 0.06)
        near("$name distance", sim.trueDistance, stats.distanceM!!, 0.06)
    }

    @Test
    fun `single wild readings are ignored`() = many { sim, name ->
        repeat(10) { i ->
            sim.walk(MIN)
            sim.t += 500
            sim.fix(sim.x + 300 + 100 * i, sim.y - 250, speed = 1.3)
        }
        sim.walk(MIN)
        near("$name distance", sim.trueDistance, sim.stats().distanceM!!, 0.05)
        assertEquals(name, 1, sim.result().route.size)
    }

    @Test
    fun `a wild reading during a rest does not start a walk`() = many { sim, name ->
        sim.walk(3 * MIN)
        sim.rest(MIN)
        val before = sim.stats()
        repeat(5) {
            sim.t += 500
            sim.fix(sim.x + 80, sim.y + 60, speed = 0.1)
            sim.rest(MIN)
        }
        assertEquals(name, Motion.RESTING, sim.stats().motion)
        assertEquals(name, before.distanceM!!, sim.stats().distanceM!!, 12.0)
    }

    @Test
    fun `when GPS moves to a new place for good, the route breaks and the jump adds nothing`() = many { sim, name ->
        sim.walk(5 * MIN)
        sim.x += 400
        sim.walk(5 * MIN)
        val walk = sim.result()
        near("$name distance", sim.trueDistance, walk.stats(sim.t).distanceM!!, 0.06)
        assertEquals(name, 2, walk.route.size)
    }

    @Test
    fun `a tunnel is crossed in a straight line`() = many { sim, name ->
        sim.walk(5 * MIN, turn = 0.0)
        sim.walk(4 * MIN, gps = false, turn = 0.0)
        assertFalse(name, sim.stats().hasGps)
        assertEquals(name, sim.t, sim.stats().walkedMs)
        sim.walk(5 * MIN, turn = 0.0)
        val stats = sim.stats()
        near("$name distance", sim.trueDistance, stats.distanceM!!, 0.04)
        assertEquals(name, sim.t, stats.walkedMs)
        assertEquals(name, 1, sim.result().route.size)
    }

    @Test
    fun `a rest without GPS is found out when it comes back`() = many { sim, name ->
        sim.walk(5 * MIN)
        sim.rest(12 * MIN, gps = false)
        sim.walk(5 * MIN)
        near("$name time", sim.trueWalked.toDouble(), sim.stats().walkedMs.toDouble(), 0.06)
        near("$name distance", sim.trueDistance, sim.stats().distanceM!!, 0.06)
    }

    @Test
    fun `a ride home adds neither time nor distance`() = many { sim, name ->
        sim.walk(10 * MIN)
        val stoppedAt = sim.t
        sim.ride(10 * MIN)
        val stats = sim.stats()
        assertEquals(name, Motion.RIDING, stats.motion)
        near("$name distance", sim.trueDistance, stats.distanceM!!, 0.06)
        near("$name time", stoppedAt.toDouble(), stats.walkedMs.toDouble(), 0.04)
        assertEquals(name, 1, ForgottenWalk.remindersDue(stats))

        sim.rest(MIN)
        sim.walk(5 * MIN)
        assertEquals(name, Motion.WALKING, sim.stats().motion)
        near("$name distance after", sim.trueDistance, sim.stats().distanceM!!, 0.06)
    }

    @Test
    fun `a slow bus or a bike is not a walk either`() = many { sim, name ->
        sim.walk(10 * MIN)
        sim.ride(5 * MIN, speed = 5.5)
        assertEquals(name, Motion.RIDING, sim.stats().motion)
        near("$name distance", sim.trueDistance, sim.stats().distanceM!!, 0.06)
    }

    @Test
    fun `without any GPS the time still counts`() {
        val stats = FreeWalk().stats(25 * MIN)
        assertEquals(25 * MIN, stats.walkedMs)
        assertNull(stats.distanceM)
        assertNull(stats.secondsPerKm)
        val (saved, route) = finishFreeWalk("a", 0, 1, emptyList(), 25 * MIN)!!
        assertNull(saved.distanceM)
        assertTrue(route.isEmpty() && saved.countsForDay)
    }

    @Test
    fun `a slow first fix does not spoil the pace`() = many { sim, name ->
        sim.walk(3 * MIN, gps = false)
        sim.walk(20 * MIN)
        val stats = sim.stats()
        assertEquals(name, sim.t, stats.walkedMs)
        near("$name pace", 1000 / 1.35, stats.secondsPerKm!!, 0.05)
    }

    @Test
    fun `readings that are broken, vague, repeated or late change nothing`() {
        val sim = Simulation(1).apply { walk(5 * MIN) }
        val good = sim.stats()
        val last = sim.fixes.last()
        val bad = listOf(
            last, last.copy(t = 10), last.copy(t = last.t + 1, accuracy = 80.0), last.copy(t = last.t + 1, accuracy = 0.0),
            last.copy(t = last.t + 1, lat = Double.NaN), last.copy(t = -5), last.copy(t = last.t + 1, accuracy = Double.NaN),
        )
        val walk = sim.result()
        bad.forEach(walk::add)
        assertEquals(good, walk.stats(sim.t))
    }

    @Test
    fun `playing the readings again gives the same walk, so a killed app loses nothing`() = many { sim, _ ->
        sim.walk(6 * MIN); sim.rest(2 * MIN); sim.walk(4 * MIN)
        assertEquals(sim.stats(), sim.stats())
        assertEquals(sim.result().route, sim.result().route)
    }

    @Test
    fun `trimming a forgotten walk ends it where the walking stopped`() = many { sim, name ->
        sim.walk(20 * MIN)
        val stoppedAt = sim.t
        sim.rest(100 * MIN)
        val stats = sim.stats()
        assertTrue(name, ForgottenWalk.offersTrim(stats))
        assertEquals(name, 2, ForgottenWalk.remindersDue(stats))
        val trimmed = finishFreeWalk("a", 0, 1, sim.fixes, stats.lastWalkedAt)!!.first
        near("$name full time", stoppedAt.toDouble(), trimmed.fullMs.toDouble(), 0.02)
        near("$name distance", sim.trueDistance, trimmed.distanceM!!, 0.05)
        val whole = finishFreeWalk("a", 0, 1, sim.fixes, sim.t)!!.first
        assertEquals(name, sim.t, whole.fullMs)
        assertEquals(name, whole.walkedMs.toDouble(), trimmed.walkedMs.toDouble(), 25_000.0)
    }

    @Test
    fun `nobody is reminded during a normal walk or a stretch`() = many { sim, name ->
        repeat(4) {
            sim.walk(10 * MIN)
            sim.rest(4 * MIN)
            assertEquals(name, 0, ForgottenWalk.remindersDue(sim.stats()))
        }
    }

    @Test
    fun `losing GPS for a long time also brings the reminder`() {
        val sim = Simulation(3).apply { walk(5 * MIN); rest(16 * MIN, gps = false) }
        assertEquals(1, ForgottenWalk.remindersDue(sim.stats()))
        assertEquals(5 * MIN, sim.stats().lastWalkedAt)
    }

    @Test
    fun `a walk without GPS is only asked about when it gets very long`() {
        val walk = FreeWalk()
        assertEquals(0, ForgottenWalk.remindersDue(walk.stats(89 * MIN)))
        assertFalse(ForgottenWalk.asksLength(walk.stats(89 * MIN)))
        assertEquals(1, ForgottenWalk.remindersDue(walk.stats(90 * MIN)))
        assertTrue(ForgottenWalk.asksLength(walk.stats(90 * MIN)))
        assertFalse(ForgottenWalk.offersTrim(walk.stats(90 * MIN)))
        assertEquals(3, ForgottenWalk.remindersDue(walk.stats(24 * 60 * MIN)))
    }

    @Test
    fun `under a minute of walking is not saved`() {
        assertNull(finishFreeWalk("a", 0, 1, emptyList(), MIN - 1))
        assertNotNull(finishFreeWalk("a", 0, 1, emptyList(), MIN))
    }

    @Test
    fun `the route follows the true path`() = many { sim, name ->
        val truth = mutableListOf<Pair<Double, Double>>()
        repeat(60) { sim.walk(10 * SEC); truth += sim.x to sim.y }
        val flat = Flat(Place(13.08, 80.27))
        sim.result().route.flatten().forEach { p ->
            val off = truth.minOf { hypot(it.first - flat.x(p.lon), it.second - flat.y(p.lat)) }
            assertTrue("$name: $off m off", off < 25)
        }
    }

    @Test
    fun `crossing the date line is an ordinary step`() {
        val walk = FreeWalk()
        for (i in 0..300) {
            var lon = 179.999 + i * 2 * 1.3 / 111_320
            if (lon > 180) lon -= 360
            walk.add(Fix(i * 2 * SEC, 0.0, lon, 4.0, 1.3))
        }
        near("distance", 780.0, walk.stats(600 * SEC).distanceM!!, 0.02)
    }

    @Test
    fun `a route survives being written as text, and nonsense does not`() {
        val route = Simulation(5).apply { walk(3 * MIN) }.result().route
        val again = decodeRoute(route.encode())
        assertEquals(route.encode(), again.encode())
        assertEquals(emptyList<Any>(), decodeRoute(""))
        listOf("x", "1,2,3", "91,0", "1", "1,2 ", "NaN,1").forEach {
            assertTrue(it, runCatching { decodeRoute(it) }.exceptionOrNull() is IllegalArgumentException)
        }
        assertEquals(2 * PI, Flat(Place(0.0, 0.0)).let { f -> f.x(f.place(2 * PI, 0.0).lon) }, 1e-6)
    }
}
