package io.github.sriharyi.iku.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class BackupTest {
    private val backup = Backup(
        walks = listOf(
            SavedWalk("a", WalkKind.INTERVAL, 1_800_000_000_000, 20_000, 1_080_000, 1_200_000, 3, 3, 180_000, Pace.FAST) to emptyList(),
            SavedWalk("b", WalkKind.FREE, 1_800_000_100_000, 20_000, 900_000, 1_000_000, distanceM = 1234.5, measuredMs = 880_000) to
                listOf(listOf(Place(1.0, 2.0), Place(1.5, -2.25)), listOf(Place(3.0, 4.0), Place(3.0, 4.1))),
            SavedWalk("c", WalkKind.FREE, 1_800_000_200_000, 20_001, 900_000, 1_000_000) to emptyList(),
        ),
        weeks = listOf(WeekResult(mondayOf(20_000), 4, true)),
        choices = mapOf("goal" to "4", "style" to "WAVES"),
    )

    @Test
    fun `a backup reads back the same`() = assertEquals(backup, readBackup(backup.toJson()))

    @Test
    fun `an empty backup is fine`() {
        val empty = Backup(emptyList(), emptyList(), emptyMap())
        assertEquals(empty, readBackup(empty.toJson()))
    }

    @Test
    fun `anything else is refused as a whole`() {
        val good = backup.toJson()
        val bad = listOf(
            "", "hello", "{}", "[]", good.dropLast(20), good.replace("\"Iku\"", "\"Other\""),
            good.replace("INTERVAL", "SWIM"), good.replace("1234.5", "-3"), good.replace("1.50000,-2.25000", "north"),
            good.replace("\"goal\": 4", "\"goal\": 9"), good.replace("\"walkedMs\": 1080000", "\"walkedMs\": 99999999"),
        )
        bad.forEach {
            assertTrue("The test changed nothing", it != good)
            try {
                readBackup(it)
                fail("Accepted: $it")
            } catch (_: BadBackup) {
            }
        }
    }

    @Test
    fun `a file from a newer Iku says so`() {
        try {
            readBackup(backup.toJson().replace("\"version\": 1", "\"version\": 2"))
            fail()
        } catch (e: BadBackup) {
            assertTrue(e.newer)
        }
    }
}
