package app.shadowscore.player

import app.shadowscore.engine.PlayedNote
import app.shadowscore.engine.PracticeTempo
import app.shadowscore.engine.ScoreEvent
import app.shadowscore.engine.ScoreNote
import app.shadowscore.engine.TempoMark
import app.shadowscore.engine.musicBeats
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest

/** Ticks through a score with a beat of a second in its first bar, and half a second from the second bar on. */
@OptIn(ExperimentalCoroutinesApi::class)
class MetronomeTest {
    private val events = listOf(
        ScoreEvent(listOf(ScoreNote("a", 60, 1.5)), beat = 0.0, bar = 1),
        ScoreEvent(listOf(ScoreNote("b", 62, 2.5)), beat = 1.5, bar = 1),
        ScoreEvent(listOf(ScoreNote("c", 64, 4.0)), beat = 4.0, bar = 2),
    )
    private val tempo = PracticeTempo(listOf(TempoMark(0.0, 60.0), TempoMark(4.0, 120.0)), 1.0, "4/4")

    private class Fixture(val piano: FakePiano, val scope: CoroutineScope, val model: PlayerModel) {
        val metronome = model.metronome

        /** The times of the ticks. */
        val ticks get() = piano.sent.filter { it.endsWith("tick") }.map { it.substringBefore(" ").toInt() }
    }

    /** The score with the metronome turned on. */
    private fun TestScope.fixture(percent: Int = 100): Fixture {
        val piano = FakePiano { currentTime }
        val dispatcher = StandardTestDispatcher(testScheduler)
        val scope = CoroutineScope(dispatcher + Job())
        val time = testScheduler.timeSource
        val metronome = Metronome({ piano }, scope, dispatcher, time)
        val beats = musicBeats(events, listOf(0.0, 4.0), tempo.beat)
        val playback = Playback(events, tempo.marks, beats, percent, { piano }, metronome, scope, dispatcher, time)
        metronome.canTick = true
        metronome.isOn = true
        return Fixture(piano, scope, PlayerModel(Practice(events), tempo, playback, metronome))
    }

    /** Runs the test in a scope that ends with it, because the metronome never stops by itself. */
    private fun metronomeTest(percent: Int = 100, test: suspend TestScope.(Fixture) -> Unit) = runTest {
        val f = fixture(percent)
        test(f)
        f.scope.cancel()
    }

    @Test
    fun ticksAtThePracticeTempoUntilItIsTurnedOff() = metronomeTest(percent = 50) { f ->
        advanceTimeBy(4_500)
        f.metronome.isOn = false
        advanceTimeBy(10_000)
        assertEquals(listOf(0, 2000, 4000), f.ticks)
    }

    @Test
    fun isOffUntilThePlayerTurnsItOn() = runTest {
        val piano = FakePiano { currentTime }
        val metronome = Metronome({ piano }, backgroundScope, StandardTestDispatcher(testScheduler), testScheduler.timeSource)
        metronome.canTick = true
        advanceTimeBy(3_000)
        assertFalse(metronome.isOn)
        assertEquals(emptyList(), piano.sent)
    }

    @Test
    fun playingDoesNotShiftTheBeat() = metronomeTest { f ->
        advanceTimeBy(1_300)
        f.model.play(PlayedNote(60))
        advanceTimeBy(400)
        f.model.startAt(0)
        advanceTimeBy(1_500)
        assertEquals(listOf(0, 1000, 2000, 3000), f.ticks)
    }

    @Test
    fun ticksAtTheTempoOfThePositionAndKeepsThePassedPartOfTheBeat() = metronomeTest { f ->
        advanceTimeBy(1_500)
        // Half of the beat is left, at twice the speed.
        f.model.startAt(2)
        advanceTimeBy(1_000)
        assertEquals(listOf(0, 1000, 1750, 2250), f.ticks)
    }

    @Test
    fun aNewPracticeTempoTakesEffectInTheMiddleOfABeat() = metronomeTest { f ->
        advanceTimeBy(500)
        f.model.setTempo(50)
        advanceTimeBy(3_200)
        assertEquals(listOf(0, 1500, 3500), f.ticks)
    }

    @Test
    fun aSilencedMetronomeStaysOnAndTicksAgain() = metronomeTest { f ->
        advanceTimeBy(1_500)
        f.metronome.canTick = false
        advanceTimeBy(3_800)
        assertTrue(f.metronome.isOn)
        assertEquals(listOf(0, 1000), f.ticks)
        f.metronome.canTick = true
        advanceTimeBy(1_100)
        assertEquals(listOf(0, 1000, 5300, 6300), f.ticks)
    }

    @Test
    fun leavingTheScoreStopsTheTicks() = metronomeTest { f ->
        advanceTimeBy(1_500)
        f.scope.cancel()
        advanceTimeBy(5_000)
        assertEquals(listOf(0, 1000), f.ticks)
    }

    @Test
    fun ticksOnTheBeatsOfThePlaybackAndGoesOnAfterIt() = metronomeTest { f ->
        advanceTimeBy(400)
        f.model.startPlayback()
        // Bar 1 is four beats of a second, and bar 2 four beats of half a second.
        advanceTimeBy(8_200)
        assertFalse(f.model.isPlaying)
        val free = listOf(0)
        val music = listOf(400, 1400, 2400, 3400, 4400, 4900, 5400, 5900)
        // The position is back at the start, where the beat is a second.
        assertEquals(free + music + listOf(6900, 7900), f.ticks)
        assertTrue(f.metronome.isOn)
    }

    @Test
    fun theTicksAndTheNotesShareANewTempo() = metronomeTest { f ->
        f.model.startPlayback()
        advanceTimeBy(1_250)
        f.model.setTempo(50)
        advanceTimeBy(6_000)
        assertEquals("0 tick, 0 +60, 1000 tick, 1750 -60, 1750 +62, 2750 tick, 4750 tick, 6750 tick, 6750 -62, 6750 +64", f.piano.sent.joinToString())
    }

    @Test
    fun aStoppedPlaybackLeavesTheBeatAsItWas() = metronomeTest { f ->
        f.model.startPlayback()
        advanceTimeBy(1_600)
        f.model.stopPlayback()
        advanceTimeBy(1_600)
        assertEquals(listOf(0, 1000, 2000, 3000), f.ticks)
    }

    @Test
    fun aStopAfterALongBeatDoesNotCatchUp() = metronomeTest(percent = 25) { f ->
        f.model.startPlayback()
        advanceTimeBy(3_000)
        f.model.stopPlayback()
        // The new beat is shorter than the time since the last tick.
        f.model.setTempo(100)
        advanceTimeBy(1_500)
        assertEquals(listOf(0, 3000, 4000), f.ticks)
    }

    @Test
    fun canBeTurnedOffAndOnDuringThePlayback() = metronomeTest { f ->
        f.model.startPlayback()
        advanceTimeBy(500)
        f.metronome.isOn = false
        advanceTimeBy(1_000)
        assertTrue(f.model.isPlaying)
        f.metronome.isOn = true
        advanceTimeBy(1_000)
        assertEquals(listOf(0, 2000), f.ticks)
    }

    @Test
    fun ticksInThePlaybackOnlyWhenTurnedOn() = metronomeTest { f ->
        f.metronome.isOn = false
        f.model.startPlayback()
        advanceTimeBy(10_000)
        assertEquals(emptyList(), f.ticks)
        assertFalse(f.metronome.isOn)
    }

    @Test
    fun keepsTheBeatWhenTheOutputChanges() = runTest {
        val piano = FakePiano { currentTime }
        val tablet = FakePiano { currentTime }
        var output = piano
        val dispatcher = StandardTestDispatcher(testScheduler)
        val metronome = Metronome({ output }, backgroundScope, dispatcher, testScheduler.timeSource)
        metronome.canTick = true
        metronome.isOn = true
        advanceTimeBy(1_500)
        output = tablet
        advanceTimeBy(2_000)
        assertEquals(listOf("0 tick", "1000 tick"), piano.sent)
        assertEquals(listOf("2000 tick", "3000 tick"), tablet.sent)
        assertTrue(metronome.isOn)
    }
}
