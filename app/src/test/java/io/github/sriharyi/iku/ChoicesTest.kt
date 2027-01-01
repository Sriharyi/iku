package io.github.sriharyi.iku

import org.junit.Assert.assertEquals
import org.junit.Test

class ChoicesTest {
    @Test
    fun `one of the three old lengths becomes its rounds`() {
        assertEquals(listOf(3, 5, 7), listOf("SHORT", "STANDARD", "LONG").map { savedRounds(null, it) })
    }

    @Test
    fun `new rounds win over the old length`() = assertEquals(2, savedRounds("2", "LONG"))

    @Test
    fun `5 rounds at first, and when what was saved makes no sense`() {
        listOf(null, "0", "8", "many").forEach { assertEquals(5, savedRounds(it, null)) }
    }
}
