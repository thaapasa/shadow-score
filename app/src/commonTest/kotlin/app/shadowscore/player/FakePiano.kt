package app.shadowscore.player

import app.shadowscore.midi.KeyEvent
import app.shadowscore.midi.Piano
import app.shadowscore.midi.PianoStatus
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow

/** Writes down the keys with their time, such as "1000 +60" for a press after a second. */
internal class FakePiano(private val time: () -> Long) : Piano {
    override val status = MutableStateFlow(PianoStatus.Connected("Test", canPlay = true))
    override val keys = emptyFlow<KeyEvent>()
    val sent = mutableListOf<String>()
    val down = mutableSetOf<Int>()

    override fun tick() {
        sent += "${time()} tick"
    }

    override fun noteOn(pitch: Int) {
        sent += "${time()} +$pitch"
        assertTrue(down.add(pitch), "$pitch is already down")
    }

    override fun noteOff(pitch: Int) {
        sent += "${time()} -$pitch"
        assertTrue(down.remove(pitch), "$pitch isn't down")
    }
}
