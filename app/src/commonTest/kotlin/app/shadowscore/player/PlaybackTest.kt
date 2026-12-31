package app.shadowscore.player

import app.shadowscore.engine.PlayedNote
import app.shadowscore.engine.PracticeTempo
import app.shadowscore.engine.ScoreEvent
import app.shadowscore.engine.ScoreNote
import app.shadowscore.engine.TempoMark
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

/** Plays a chord, a long note, and a last note, at 60 BPM: a beat takes a second. */
@OptIn(ExperimentalCoroutinesApi::class)
class PlaybackTest {
    private val events = listOf(
        ScoreEvent(listOf(ScoreNote("a", 60, 1.0), ScoreNote("b", 64, 1.0)), beat = 0.0, bar = 1),
        ScoreEvent(listOf(ScoreNote("c", 67, 4.0)), beat = 1.0, bar = 1),
        ScoreEvent(listOf(ScoreNote("d", 72, 1.0)), beat = 5.0, bar = 2),
    )
    private val tempos = listOf(TempoMark(0.0, 60.0))

    private class Fixture(val piano: FakePiano, val scope: CoroutineScope, val playback: Playback, val metronome: Metronome)

    private fun TestScope.fixture(percent: Int = 100): Fixture {
        val piano = FakePiano { currentTime }
        val dispatcher = StandardTestDispatcher(testScheduler)
        val scope = CoroutineScope(dispatcher + Job())
        val metronome = Metronome({ piano }, scope, dispatcher, testScheduler.timeSource)
        val playback =
            Playback(events, tempos, emptyList(), percent, { piano }, metronome, scope, dispatcher, testScheduler.timeSource)
        return Fixture(piano, scope, playback, metronome)
    }

    @Test
    fun playsAtTheWrittenTempoAndStopsAtTheEnd() = runTest {
        val f = fixture()
        f.playback.start(0)
        runCurrent()
        assertEquals(0, f.playback.position)
        assertEquals(listOf("a", "b"), f.playback.sounding)
        advanceTimeBy(1_001)
        assertEquals(1, f.playback.position)
        assertEquals(listOf("c"), f.playback.sounding)
        advanceUntilIdle()
        val expected = "0 +60, 0 +64, 1000 -60, 1000 -64, 1000 +67, 5000 -67, 5000 +72, 6000 -72"
        assertEquals(expected, f.piano.sent.joinToString())
        assertNull(f.playback.position)
        assertEquals(emptyList(), f.playback.sounding)
    }

    @Test
    fun playsSlowerAtALowerPercentage() = runTest {
        val f = fixture(percent = 50)
        f.playback.start(1)
        advanceUntilIdle()
        assertEquals("0 +67, 8000 -67, 8000 +72, 10000 -72", f.piano.sent.joinToString())
    }

    @Test
    fun aNewTempoAppliesInTheMiddleOfALongNote() = runTest {
        val f = fixture()
        f.playback.start(1)
        advanceTimeBy(1_000)
        // Three of the four beats are left.
        f.playback.percent = 50
        advanceTimeBy(2_000)
        // Two beats are left.
        f.playback.percent = 200
        advanceUntilIdle()
        assertEquals("0 +67, 4000 -67, 4000 +72, 4500 -72", f.piano.sent.joinToString())
    }

    @Test
    fun stoppingInAChordReleasesEveryKeyAtOnce() = runTest {
        val f = fixture()
        f.playback.start(0)
        advanceTimeBy(500)
        f.playback.stop()
        runCurrent()
        assertEquals("0 +60, 0 +64, 500 -60, 500 -64", f.piano.sent.joinToString())
        assertNull(f.playback.position)
        advanceUntilIdle()
        assertEquals(4, f.piano.sent.size)
    }

    @Test
    fun leavingTheScreenReleasesTheKeys() = runTest {
        val f = fixture()
        f.playback.start(0)
        advanceTimeBy(500)
        f.scope.cancel()
        runCurrent()
        assertEquals(emptySet(), f.piano.down)
    }

    @Test
    fun aQuickStopAndStartReleasesTheKeysBeforeTheyGoDownAgain() = runTest {
        val f = fixture()
        f.playback.start(0)
        advanceTimeBy(500)
        f.playback.stop()
        f.playback.start(0)
        runCurrent()
        assertEquals("0 +60, 0 +64, 500 -60, 500 -64, 500 +60, 500 +64", f.piano.sent.joinToString())
        assertEquals(0, f.playback.position)
        f.playback.stop()
        advanceUntilIdle()
        assertEquals(emptySet(), f.piano.down)
    }

    @Test
    fun aPlaybackThatStopsBeforeItBeginsPressesNothing() = runTest {
        val f = fixture()
        f.playback.start(0)
        f.playback.stop()
        advanceUntilIdle()
        assertEquals(emptyList(), f.piano.sent)
    }

    @Test
    fun playbackLeavesThePracticeAsItWas() = runTest {
        // Nothing played, half of the first chord, and the second event with a miss before it.
        for (played in listOf(emptyList(), listOf(60), listOf(60, 67))) {
            val f = fixture()
            val practice = Practice(events)
            val untouched = Practice(events)
            val model = PlayerModel(practice, PracticeTempo(tempos, 1.0, "4/4"), f.playback, f.metronome)
            played.forEach { model.play(PlayedNote(it)) }
            played.forEach { untouched.play(PlayedNote(it)) }

            model.startPlayback()
            advanceTimeBy(500)
            assertTrue(model.isPlaying)
            assertEquals(untouched.position, model.position)
            // The player plays along.
            listOf(60, 64, 67, 72).forEach { model.play(PlayedNote(it)) }
            model.stopPlayback()
            runCurrent()

            assertFalse(model.isPlaying)
            assertEquals(untouched.position, model.position)
            assertEquals(untouched.judgments, practice.judgments)
            // The follower goes on in the same way too.
            listOf(64, 67, 72).forEach {
                model.play(PlayedNote(it))
                untouched.play(PlayedNote(it))
                assertEquals(untouched.position, model.position)
                assertEquals(untouched.judgments, practice.judgments)
            }
        }
    }

    @Test
    fun playbackFromTheEndStartsFromTheBeginningAndReturnsToTheEnd() = runTest {
        val f = fixture()
        val model = PlayerModel(Practice(events), PracticeTempo(tempos, 1.0, "4/4"), f.playback, f.metronome)
        listOf(60, 64, 67, 72).forEach { model.play(PlayedNote(it)) }
        assertEquals(3, model.position)
        model.startPlayback()
        runCurrent()
        assertEquals(0, model.position)
        assertEquals(1, model.bar)
        advanceUntilIdle()
        assertEquals(3, model.position)
        assertEquals(2, model.bar)
    }

    @Test
    fun releasesTheKeysOnTheOutputThatPressedThem() = runTest {
        val piano = FakePiano { currentTime }
        val tablet = FakePiano { currentTime }
        var output: FakePiano? = piano
        val dispatcher = StandardTestDispatcher(testScheduler)
        val time = testScheduler.timeSource
        val metronome = Metronome({ output }, backgroundScope, dispatcher, time)
        val playback =
            Playback(events, tempos, emptyList(), 100, { output }, metronome, backgroundScope, dispatcher, time)
        playback.start(0)
        advanceTimeBy(500)
        output = tablet
        advanceTimeBy(1_000)
        playback.stop()
        runCurrent()
        assertEquals("0 +60, 0 +64, 1000 -60, 1000 -64, 1000 +67, 1500 -67", piano.sent.joinToString())
        assertEquals(emptyList(), tablet.sent)

        playback.start(2)
        runCurrent()
        assertEquals(setOf(72), tablet.down)
        assertEquals(emptySet(), piano.down)
    }

    @Test
    fun doesNotStartWithoutAnOutput() = runTest {
        val metronome = Metronome({ null }, backgroundScope)
        val playback = Playback(events, tempos, emptyList(), 100, { null }, metronome, backgroundScope)
        playback.start(0)
        runCurrent()
        assertNull(playback.position)
    }
}
