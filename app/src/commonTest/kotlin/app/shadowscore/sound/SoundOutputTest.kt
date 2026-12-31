package app.shadowscore.sound

import app.shadowscore.midi.PianoStatus
import app.shadowscore.player.FakePiano
import kotlin.test.Test
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlinx.coroutines.flow.MutableStateFlow

class SoundOutputTest {
    private object Tablet : TabletSound {
        override val isReady = MutableStateFlow(true)
        override suspend fun load() = Unit
        override fun start() = Unit
        override fun stop() = Unit
        override fun noteOn(pitch: Int) = Unit
        override fun noteOff(pitch: Int) = Unit
        override fun tick() = Unit
    }

    private val piano = FakePiano { 0 }

    @Test
    fun playsOnThePianoWhenItCan() {
        assertSame(piano, soundOutput(piano, Tablet, PianoStatus.Connected("Test", canPlay = true)))
    }

    @Test
    fun playsOnTheTabletWithoutAPianoOrWhenAnotherAppUsesThePiano() {
        assertSame(Tablet, soundOutput(piano, Tablet, PianoStatus.NotConnected))
        assertSame(Tablet, soundOutput(piano, Tablet, PianoStatus.Connected("Test", canPlay = false)))
    }

    @Test
    fun isSilentWhileThePianoConnects() {
        assertNull(soundOutput(piano, Tablet, PianoStatus.Connecting))
    }
}
