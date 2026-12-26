package app.shadowscore.engine.midi

import kotlin.test.Test
import kotlin.test.assertEquals

class MidiParserTest {
    private fun bytes(vararg values: Int) = ByteArray(values.size) { values[it].toByte() }

    @Test
    fun readsNoteOn() {
        assertEquals(listOf(NoteOn(0, 60, 100)), MidiParser().parse(bytes(0x90, 60, 100)))
    }

    @Test
    fun treatsVelocityZeroAsNoteOff() {
        assertEquals(emptyList(), MidiParser().parse(bytes(0x90, 60, 0, 0x80, 60, 64)))
    }

    @Test
    fun readsRunningStatus() {
        val notes = MidiParser().parse(bytes(0x91, 60, 90, 64, 80, 60, 0, 67, 70))
        assertEquals(listOf(NoteOn(1, 60, 90), NoteOn(1, 64, 80), NoteOn(1, 67, 70)), notes)
    }

    @Test
    fun keepsStateBetweenCalls() {
        val parser = MidiParser()
        assertEquals(emptyList(), parser.parse(bytes(0x90, 60)))
        assertEquals(listOf(NoteOn(0, 60, 100)), parser.parse(bytes(100)))
    }

    @Test
    fun skipsRealTimeAndSysexAndOtherMessages() {
        val notes = MidiParser().parse(
            bytes(0xF8, 0xF0, 0x7E, 0x01, 0xF7, 0xB0, 64, 127, 0xC0, 5, 0x90, 60, 0xFE, 100),
        )
        assertEquals(listOf(NoteOn(0, 60, 100)), notes)
    }

    @Test
    fun usesTheOffsetAndCount() {
        val notes = MidiParser().parse(bytes(0xFF, 0x90, 60, 100, 0x90), offset = 1, count = 3)
        assertEquals(listOf(NoteOn(0, 60, 100)), notes)
    }
}
