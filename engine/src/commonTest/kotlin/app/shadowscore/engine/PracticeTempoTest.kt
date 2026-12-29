package app.shadowscore.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PracticeTempoTest {
    @Test
    fun countsTheBeatThatTheScorePrints() {
        val dottedQuarter = PracticeTempo(listOf(TempoMark(0.0, 90.0), TempoMark(4.5, 60.0)), 1.5, "6/8")
        assertEquals(60, dottedQuarter.bpm(100))
        assertEquals(30, dottedQuarter.bpm(50))
        // The time signature doesn't matter when the score prints the beat.
        assertEquals(90, PracticeTempo(listOf(TempoMark(0.0, 90.0)), 1.0, "6/8").bpm(100))
        assertEquals(60, PracticeTempo(listOf(TempoMark(0.0, 120.0)), 2.0, "4/4").bpm(100))
    }

    @Test
    fun countsTheUsualBeatWhenTheScorePrintsNone() {
        assertEquals(60, PracticeTempo(listOf(TempoMark(0.0, 90.0)), null, "6/8").bpm(100))
        assertEquals(90, PracticeTempo(listOf(TempoMark(0.0, 90.0)), null, "3/4").bpm(100))
        assertEquals(90, PracticeTempo(listOf(TempoMark(0.0, 90.0)), null, null).bpm(100))
    }

    @Test
    fun givesATempoToAScoreWithoutOne() {
        val common = PracticeTempo(emptyList(), null, "4/4")
        assertFalse(common.isWritten)
        assertEquals(100, common.bpm(100))
        assertEquals(listOf(TempoMark(0.0, 100.0)), common.marks)
        val compound = PracticeTempo(emptyList(), null, "6/8")
        assertEquals(60, compound.bpm(100))
        assertEquals(listOf(TempoMark(0.0, 90.0)), compound.marks)
        assertTrue(PracticeTempo(listOf(TempoMark(0.0, 90.0)), null, null).isWritten)
    }

    @Test
    fun theStepsStayInTheLimitsAndReturnToTheWrittenTempo() {
        assertEquals(PracticeTempo.SLOWEST, PracticeTempo.slower(PracticeTempo.SLOWEST))
        assertEquals(PracticeTempo.FASTEST, PracticeTempo.faster(PracticeTempo.FASTEST))
        val down = (1..10).fold(100) { percent, _ -> PracticeTempo.slower(percent) }
        assertEquals(50, down)
        assertEquals(100, (1..10).fold(down) { percent, _ -> PracticeTempo.faster(percent) })
    }
}
