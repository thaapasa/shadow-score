package app.shadowscore.engine.midi

/** A key pressed on the piano. */
data class NoteOn(val channel: Int, val pitch: Int, val velocity: Int)

/**
 * Turns a stream of raw MIDI bytes into note-on messages.
 *
 * Pianos often use running status: after the first note-on, they send only the note and the
 * velocity bytes. A note-on with velocity 0 is a note-off. System exclusive messages and real-time
 * messages, such as the clock, can come between the bytes of other messages, and the parser skips
 * them. The parser keeps its state between calls, so a message can span two calls.
 */
class MidiParser {
    private var status = 0
    private val data = IntArray(2)
    private var dataCount = 0
    private var inSysex = false

    fun parse(bytes: ByteArray, offset: Int = 0, count: Int = bytes.size - offset): List<NoteOn> {
        val notes = mutableListOf<NoteOn>()
        for (i in offset until offset + count) {
            val byte = bytes[i].toInt() and 0xFF
            when {
                byte >= 0xF8 -> Unit // Real-time messages can come anywhere.
                byte == 0xF0 -> { inSysex = true; status = 0 }
                byte == 0xF7 -> inSysex = false
                byte >= 0x80 -> {
                    inSysex = false
                    // System common messages cancel the running status.
                    status = if (byte >= 0xF0) 0 else byte
                    dataCount = 0
                }
                inSysex || status == 0 -> Unit
                else -> {
                    data[dataCount++] = byte
                    if (dataCount == dataLength(status)) {
                        dataCount = 0
                        if (status and 0xF0 == 0x90 && data[1] > 0) {
                            notes += NoteOn(channel = status and 0x0F, pitch = data[0], velocity = data[1])
                        }
                    }
                }
            }
        }
        return notes
    }

    private fun dataLength(status: Int): Int = when (status and 0xF0) {
        0xC0, 0xD0 -> 1
        else -> 2
    }
}
