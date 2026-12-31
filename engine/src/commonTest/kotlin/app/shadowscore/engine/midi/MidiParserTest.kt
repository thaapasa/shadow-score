package app.shadowscore.engine.midi

import kotlin.test.Test
import kotlin.test.assertEquals

class MidiParserTest {
    private fun bytes(vararg values: Int) = ByteArray(values.size) { values[it].toByte() }

    private fun press(channel: Int, pitch: Int, velocity: Int) = KeyChange(channel, pitch, velocity, pressed = true)

    private fun release(channel: Int, pitch: Int, velocity: Int) = KeyChange(channel, pitch, velocity, pressed = false)

    @Test
    fun readsNoteOn() {
        assertEquals(listOf(press(0, 60, 100)), MidiParser().parse(bytes(0x90, 60, 100)))
    }

    @Test
    fun readsBothFormsOfNoteOff() {
        assertEquals(listOf(release(0, 60, 0), release(0, 62, 64)), MidiParser().parse(bytes(0x90, 60, 0, 0x80, 62, 64)))
    }

    @Test
    fun readsRunningStatus() {
        val pressed = MidiParser().parse(bytes(0x91, 60, 90, 64, 80, 60, 0, 67, 70))
        assertEquals(listOf(press(1, 60, 90), press(1, 64, 80), release(1, 60, 0), press(1, 67, 70)), pressed)
        val released = MidiParser().parse(bytes(0x81, 60, 64, 64, 50))
        assertEquals(listOf(release(1, 60, 64), release(1, 64, 50)), released)
    }

    @Test
    fun keepsStateBetweenCalls() {
        val parser = MidiParser()
        assertEquals(emptyList(), parser.parse(bytes(0x90, 60)))
        assertEquals(listOf(press(0, 60, 100)), parser.parse(bytes(100)))
        assertEquals(emptyList(), parser.parse(bytes(0x80)))
        assertEquals(emptyList(), parser.parse(bytes(60)))
        assertEquals(listOf(release(0, 60, 64)), parser.parse(bytes(64)))
    }

    @Test
    fun skipsRealTimeAndSysexAndOtherMessages() {
        val notes = MidiParser().parse(
            bytes(0xF8, 0xF0, 0x7E, 0x01, 0xF7, 0xB0, 64, 127, 0xC0, 5, 0x90, 60, 0xFE, 100),
        )
        assertEquals(listOf(press(0, 60, 100)), notes)
    }

    @Test
    fun tellsThePercussionFromTheKeys() {
        val notes = MidiParser().parse(bytes(0x99, 76, 100, 0x90, 76, 100))
        assertEquals(listOf(true, false), notes.map { it.isPercussion })
    }

    @Test
    fun usesTheOffsetAndCount() {
        val notes = MidiParser().parse(bytes(0xFF, 0x90, 60, 100, 0x90), offset = 1, count = 3)
        assertEquals(listOf(press(0, 60, 100)), notes)
    }
}
