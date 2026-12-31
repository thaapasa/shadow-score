package app.shadowscore.midi

import app.shadowscore.engine.PlayedNote
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map

sealed interface PianoStatus {
    data object NotConnected : PianoStatus

    /** @property canPlay whether the app can play notes on the piano. Another app can be using it. */
    data class Connected(val name: String, val canPlay: Boolean) : PianoStatus
}

/** The player presses the piano key of the MIDI note [pitch], or lets go of it. */
data class KeyEvent(val pitch: Int, val pressed: Boolean, val timeMillis: Long = 0)

/** The digital piano. Each platform connects to it over MIDI in its own way. */
interface Piano {
    val status: StateFlow<PianoStatus>

    /** The piano keys that the player presses and lets go of, in order. */
    val keys: Flow<KeyEvent>

    /** The presses of [keys], as the notes that the follower takes. */
    val notes: Flow<PlayedNote>
        get() = keys.filter { it.pressed }.map { PlayedNote(it.pitch, it.timeMillis) }

    /** Presses a key of the piano. Does nothing if the piano has gone away. Any thread can call it. */
    fun noteOn(pitch: Int)

    /** Releases a key of the piano. */
    fun noteOff(pitch: Int)

    /** Plays one tick of the metronome. Like [noteOn], any thread can call it. */
    fun tick()
}
