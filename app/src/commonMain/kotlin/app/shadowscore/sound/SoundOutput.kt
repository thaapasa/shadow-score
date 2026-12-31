package app.shadowscore.sound

import app.shadowscore.midi.Piano
import app.shadowscore.midi.PianoStatus
import kotlinx.coroutines.flow.StateFlow

/** What the app plays notes and ticks on: the digital piano, or the tablet. Any thread can call it. */
interface SoundOutput {
    /** Presses the piano key of the MIDI note [pitch]. Does nothing if the output has gone away. */
    fun noteOn(pitch: Int)

    /** Releases a piano key. */
    fun noteOff(pitch: Int)

    /** Plays one tick of the metronome. */
    fun tick()
}

/** The sound of the tablet itself. Each platform decodes the piano samples and plays the sound in its own way. */
interface TabletSound : SoundOutput {
    /** Whether the piano samples are loaded. Before that, the tablet can only tick. */
    val isReady: StateFlow<Boolean>

    /** Loads the piano samples. If that fails, [isReady] stays false. */
    suspend fun load()

    /** Starts the sound. The tablet is silent before this. */
    fun start()

    /** Releases all the keys and ends the sound. */
    fun stop()
}

/** Where the app plays when the piano has the status [status], or null while the piano is connecting. */
fun soundOutput(piano: Piano, tablet: TabletSound, status: PianoStatus = piano.status.value): SoundOutput? =
    when (status) {
        PianoStatus.NotConnected -> tablet
        PianoStatus.Connecting -> null
        is PianoStatus.Connected -> if (status.canPlay) piano else tablet
    }
