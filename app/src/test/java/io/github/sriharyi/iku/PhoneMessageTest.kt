package io.github.sriharyi.iku

import io.github.sriharyi.iku.walk.BuzzStyle
import io.github.sriharyi.iku.walk.Cues
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneMessageTest {
    private val buzz = Cues(BuzzStyle.SIMPLE, vibration = true, sound = false)
    private val both = buzz.copy(sound = true)
    private val soundOnly = both.copy(vibration = false)
    private val neither = buzz.copy(vibration = false)
    private val everything = listOf(buzz, both, soundOnly, neither)

    @Test
    fun `a phone without a problem says nothing`() {
        listOf(buzz, both, soundOnly).forEach { assertNull(PhoneState().message(it)) }
    }

    @Test
    fun `vibration that is off on the phone matters only if Iku should buzz`() {
        val phone = PhoneState(vibrationOff = true)
        assertEquals(PhoneMessage.VIBRATION_OFF, phone.message(buzz))
        assertEquals(PhoneMessage.VIBRATION_OFF, phone.message(both))
        assertNull(phone.message(soundOnly))
    }

    @Test
    fun `a phone that can't vibrate needs Sound`() {
        val phone = PhoneState(canVibrate = false, vibrationOff = true)
        assertEquals(PhoneMessage.CANNOT_VIBRATE, phone.message(buzz))
        assertEquals(PhoneMessage.CANNOT_VIBRATE, phone.message(neither))
        assertNull(phone.message(both))
    }

    @Test
    fun `the volume matters only for a walk without a buzz`() {
        val phone = PhoneState(volumeAtZero = true)
        assertEquals(PhoneMessage.VOLUME_AT_ZERO, phone.message(soundOnly))
        assertEquals(PhoneMessage.VOLUME_AT_ZERO, phone.copy(canVibrate = false).message(both))
        assertNull(phone.message(both))
        assertNull(phone.message(buzz))
    }

    @Test
    fun `both off in Iku is a message too`() {
        assertEquals(PhoneMessage.ALL_OFF, PhoneState().message(neither))
    }

    @Test
    fun `a crash comes last, as it is about the last walk and not the next`() {
        val crashed = PhoneState(crashed = true)
        listOf(buzz, both, soundOnly).forEach { assertEquals(PhoneMessage.CRASHED, crashed.message(it)) }
        assertEquals(PhoneMessage.RESTRICTED, crashed.copy(restricted = true).message(buzz))
        everything.forEach {
            assertEquals(PhoneMessage.DO_NOT_DISTURB, crashed.copy(blocksEverything = true).message(it))
        }
    }

    @Test
    fun `only what Iku itself can change opens its Settings`() {
        assertEquals(
            listOf(PhoneMessage.CANNOT_VIBRATE, PhoneMessage.ALL_OFF),
            PhoneMessage.entries.filter { it.staysInIku },
        )
    }

    @Test
    fun `a report says where it went wrong, and not what was in an error`() {
        val error = IllegalStateException("walk 1800000000000", NumberFormatException("For input: 18 min"))
        val text = whereItWentWrong(error)
        assertTrue("java.lang.IllegalStateException" in text)
        assertTrue("caused by java.lang.NumberFormatException" in text)
        assertTrue("PhoneMessageTest" in text)
        assertFalse("1800000000000" in text || "18 min" in text)
    }
}
