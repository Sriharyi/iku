package io.github.sriharyi.iku

import io.github.sriharyi.iku.walk.BuzzStyle
import io.github.sriharyi.iku.walk.Pace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChoicesTest {
    @Test
    fun `one of the three old lengths becomes its rounds`() {
        assertEquals(listOf(3, 5, 7), listOf("SHORT", "STANDARD", "LONG").map(Choices::roundsOf))
    }

    @Test
    fun `what every choice is at first`() {
        assertEquals(
            listOf(5, 3, Pace.SLOW, 4, true, false, BuzzStyle.SIMPLE),
            Choice.ALL.map { it.read(null) },
        )
    }

    @Test
    fun `a buzz style that is gone becomes Simple, and the ones that stayed are kept`() {
        listOf("CLASSIC", "GALLOP", "SPEED_CHANGE", "COUNT", "STRONG", "LONG_ALARM").forEach {
            assertEquals(it, BuzzStyle.SIMPLE, Choice.STYLE.read(it))
        }
        assertEquals(BuzzStyle.HEARTBEAT, Choice.STYLE.read("HEARTBEAT"))
    }

    @Test
    fun `only what can be picked is accepted`() {
        assertEquals(listOf(5, 1, 7, 5), listOf("0", "1", "7", "8").map(Choice.ROUNDS_TO_WALK::read))
        assertEquals(listOf(3, 1, 5, 3), listOf("0", "1", "5", "6").map(Choice.MINUTES::read))
        assertEquals(listOf(4, 1, 7, 4), listOf("0", "1", "7", "8").map(Choice.GOAL::read))
        assertTrue(Choice.SOUND.accepts("true"))
        assertFalse(Choice.SOUND.accepts("yes"))
    }
}
