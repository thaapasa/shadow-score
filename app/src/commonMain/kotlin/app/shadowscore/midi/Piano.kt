package app.shadowscore.midi

import app.shadowscore.engine.PlayedNote
import app.shadowscore.sound.SoundOutput
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map

sealed interface PianoStatus {
    data object NotConnected : PianoStatus

    /** The app has found a piano and is opening the connection, such as when the player returns to the app. */
    data object Connecting : PianoStatus

    /** @property canPlay whether the app can play notes on the piano. Another app can be using it. */
    data class Connected(val name: String, val canPlay: Boolean) : PianoStatus
}

/** The player presses the piano key of the MIDI note [pitch], or lets go of it. */
data class KeyEvent(val pitch: Int, val pressed: Boolean, val timeMillis: Long = 0)

/** The digital piano. Each platform connects to it over MIDI in its own way. */
interface Piano : SoundOutput {
    val status: StateFlow<PianoStatus>

    /** The piano keys that the player presses and lets go of, in order. */
    val keys: Flow<KeyEvent>

    /** The presses of [keys], as the notes that the follower takes. */
    val notes: Flow<PlayedNote>
        get() = keys.filter { it.pressed }.map { PlayedNote(it.pitch, it.timeMillis) }
}
