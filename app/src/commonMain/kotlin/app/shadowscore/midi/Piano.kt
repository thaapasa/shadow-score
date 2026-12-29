package app.shadowscore.midi

import app.shadowscore.engine.PlayedNote
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

sealed interface PianoStatus {
    data object NotConnected : PianoStatus

    /** @property canPlay whether the app can play notes on the piano. Another app can be using it. */
    data class Connected(val name: String, val canPlay: Boolean) : PianoStatus
}

/** The digital piano. Each platform connects to it over MIDI in its own way. */
interface Piano {
    val status: StateFlow<PianoStatus>

    /** The keys that the player presses. */
    val notes: Flow<PlayedNote>

    /** Presses a key of the piano. Does nothing if the piano has gone away. Any thread can call it. */
    fun noteOn(pitch: Int)

    /** Releases a key of the piano. */
    fun noteOff(pitch: Int)
}
