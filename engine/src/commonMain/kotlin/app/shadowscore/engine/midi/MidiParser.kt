package app.shadowscore.engine.midi

/** The MIDI channel of the percussion sounds in General MIDI. It's channel 10, and the messages count from 0. */
const val PERCUSSION_CHANNEL = 9

/** A piano key that goes down or comes up. */
data class KeyChange(val channel: Int, val pitch: Int, val velocity: Int, val pressed: Boolean) {
    /** Whether it's a percussion sound, and not a key that the player plays. */
    val isPercussion: Boolean get() = channel == PERCUSSION_CHANNEL
}

/**
 * Turns a stream of raw MIDI bytes into the piano keys that go down and come up.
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

    fun parse(bytes: ByteArray, offset: Int = 0, count: Int = bytes.size - offset): List<KeyChange> {
        val changes = mutableListOf<KeyChange>()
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
                        val message = status and 0xF0
                        if (message == NOTE_ON || message == NOTE_OFF) {
                            changes += KeyChange(
                                channel = status and 0x0F,
                                pitch = data[0],
                                velocity = data[1],
                                pressed = message == NOTE_ON && data[1] > 0,
                            )
                        }
                    }
                }
            }
        }
        return changes
    }

    private fun dataLength(status: Int): Int = when (status and 0xF0) {
        0xC0, 0xD0 -> 1
        else -> 2
    }

    private companion object {
        const val NOTE_OFF = 0x80
        const val NOTE_ON = 0x90
    }
}
