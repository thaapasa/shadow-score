package app.shadowscore.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Plays the test scores through the playback schedule. */
class PlaybackScoreTest {
    @Test
    fun releasesEveryKeyBeforeItGoesDownAgainAndAtTheEnd() {
        for (name in listOf("minuet", "tie", "repeat", "coda", "fine", "notes", "tempo")) {
            val events = TestScores.events(name)
            for (start in events.indices) {
                val steps = playbackSchedule(events, listOf(TempoMark(0.0, 104.0)), start)
                val down = mutableSetOf<Int>()
                for (step in steps) {
                    step.released.forEach { assertTrue(down.remove(it), "$name: released $it twice") }
                    step.pressed.forEach { assertTrue(down.add(it), "$name: pressed $it twice") }
                }
                assertEquals(emptySet(), down, name)
                assertEquals(emptyList(), steps.last().sounding, name)
                assertEquals((start..events.lastIndex).toList(), steps.mapNotNull { it.event }, name)
            }
        }
    }

    @Test
    fun followsTheTempoChangesAndTheRepeatedBars() {
        val steps = playbackSchedule(TestScores.events("tempo"), TestScores.tempos("tempo"), 0)
        // A dotted quarter takes 1 s at first, and 1.5 s from the middle of bar 2 on.
        val starts = steps.filter { it.event != null }.map { it.timeMillis }
        assertEquals(listOf(0L, 1000, 2000, 3000, 4500, 6000, 7500, 8500, 9000, 10_500, 11_500), starts.take(11))
        assertEquals(19_000, steps.last().timeMillis)
    }
}
