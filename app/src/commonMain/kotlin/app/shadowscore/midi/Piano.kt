package app.shadowscore.midi

import app.shadowscore.engine.PlayedNote
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

sealed interface PianoStatus {
    data object NotConnected : PianoStatus
    data class Connected(val name: String) : PianoStatus
}

/** The digital piano. Each platform connects to it over MIDI in its own way. */
interface Piano {
    val status: StateFlow<PianoStatus>

    /** The keys that the player presses. */
    val notes: Flow<PlayedNote>
}
