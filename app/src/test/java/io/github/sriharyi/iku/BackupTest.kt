package io.github.sriharyi.iku

import io.github.sriharyi.iku.walk.LoggedWalk
import io.github.sriharyi.iku.walk.WeekResult
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class BackupTest {
    private val monday = LocalDate.of(2027, 1, 4)
    private val today = LocalDate.of(2027, 1, 14)
    private val walks = List(4) { walk(it.toLong()) }
    private val weeks = listOf(WeekResult(monday, goal = 4, met = true))
    private val choices = mapOf(
        "rounds" to "3", "paceMinutes" to "2", "first" to "FAST", "goal" to "5",
        "vibration" to "false", "sound" to "true", "style" to "WAVES",
    )
    private val copy = Backup(walks, weeks, choices)

    private fun walk(day: Long) = LoggedWalk(
        startedAt = 1_799_000_000_000 + day * 86_400_000, day = monday.plusDays(day),
        walkedMs = 1_080_000, plannedMs = 1_080_000, rounds = 3, roundsDone = 3,
    )

    private fun changed(from: String, to: String): String {
        val text = copy.encode()
        check(from in text) { from }
        return text.replaceFirst(from, to)
    }

    @Test
    fun `a copy reads back the same`() = assertEquals(ReadBackup.Good(copy), readBackup(copy.encode()))

    @Test
    fun `the example in the guide can be read`() {
        val text = """
            {
              "app": "Iku",
              "version": 1,
              "walks": [
                { "started": 1799891520000, "day": "2027-01-14", "walkedMs": 1080000, "plannedMs": 1080000, "rounds": 3, "roundsDone": 3 }
              ],
              "weeks": [
                { "monday": "2027-01-04", "goal": 4, "met": true }
              ],
              "choices": { "rounds": "5", "paceMinutes": "3", "first": "SLOW", "goal": "4", "vibration": "true", "sound": "false", "style": "SIMPLE" }
            }
        """
        val good = readBackup(text) as ReadBackup.Good
        assertEquals(LocalDate.of(2027, 1, 14), good.backup.walks.single().day)
        assertEquals(Choice.ALL.map { it.key }.toSet(), good.backup.choices.keys)
    }

    @Test
    fun `a file that was cut off anywhere is refused`() {
        val text = copy.encode()
        for (length in 0 until text.length) assertEquals(ReadBackup.NotIku, readBackup(text.take(length)))
    }

    @Test
    fun `a file that is not from Iku is refused`() {
        listOf(
            "", "hello", "[]", "{}", "{\"app\": \"Other\", \"version\": 1}", "{\"app\": \"Iku\"}",
            "{\"app\": \"Iku\", \"version\": 1}", "\u0000\u0001PNG",
        ).forEach { assertEquals(it, ReadBackup.NotIku, readBackup(it)) }
    }

    @Test
    fun `one wrong value is enough to refuse the whole file`() {
        listOf(
            "\"day\": \"2027-01-05\"" to "\"day\": \"5 January\"",
            "\"walkedMs\": 1080000" to "\"walkedMs\": -5",
            "\"walkedMs\": 1080000" to "\"walkedMs\": 9080000",
            "\"rounds\": 3" to "\"rounds\": 300",
            "\"roundsDone\": 3" to "\"roundsDone\": 4",
            "\"goal\": 4" to "\"goal\": 9",
            "\"monday\": \"2027-01-04\"" to "\"monday\": \"2027-01-05\"",
            "\"version\": 1" to "\"version\": 0",
            "\"WAVES\"" to "\"LOUD\"",
        ).forEach { (from, to) -> assertEquals(to, ReadBackup.NotIku, readBackup(changed(from, to))) }
    }

    @Test
    fun `a file from a newer Iku is refused, whatever else is in it`() {
        assertEquals(ReadBackup.Newer, readBackup(changed("\"version\": 1", "\"version\": 2")))
        assertEquals(ReadBackup.Newer, readBackup("{\"app\": \"Iku\", \"version\": 7, \"walks\": \"elsewhere\"}"))
    }

    @Test
    fun `restoring twice adds nothing the second time`() {
        val once = copy.addedTo(emptyList(), emptyList())
        assertEquals(walks to weeks, once)
        assertEquals(once, copy.addedTo(once.first, once.second))
    }

    @Test
    fun `a walk that is in both places is there once, as it is here`() {
        val here = walks[1].copy(walkedMs = 600_000, roundsDone = 1)
        val (all, _) = copy.addedTo(listOf(here, walk(20)), emptyList())
        assertEquals(5, all.size)
        assertEquals(here, all.single { it.startedAt == here.startedAt })
    }

    @Test
    fun `a week is met if either side says so`() {
        fun result(met: Boolean, goal: Int = 4) = WeekResult(monday, goal, met)
        fun both(here: WeekResult, there: WeekResult) =
            Backup(emptyList(), listOf(there), emptyMap()).addedTo(emptyList(), listOf(here)).second.single()
        assertEquals(result(true), both(result(true), result(false)))
        assertEquals(result(true), both(result(false), result(true, goal = 2)))
        assertEquals(result(false), both(result(false), result(false)))
    }

    @Test
    fun `nothing that is here goes away`() {
        val (all, results) = Backup(emptyList(), emptyList(), emptyMap()).addedTo(walks, weeks)
        assertEquals(walks to weeks, all to results)
    }
}
