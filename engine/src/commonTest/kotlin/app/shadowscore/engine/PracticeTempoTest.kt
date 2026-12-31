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
    fun countsEighthNotesInTheOtherTimesInEighths() {
        for (time in listOf("3/8", "5/8", "7/8")) {
            val tempo = PracticeTempo(listOf(TempoMark(0.0, 90.0)), null, time)
            assertEquals(0.5, tempo.beat, time)
            assertEquals(180, tempo.bpm(100), time)
            assertEquals(listOf(TempoMark(0.0, 90.0)), tempo.marks, time)
        }
        assertEquals(1.5, PracticeTempo(listOf(TempoMark(0.0, 90.0)), 1.5, "3/8").beat)
        for (time in listOf("6/8", "9/8", "12/8")) assertEquals(1.5, PracticeTempo(emptyList(), null, time).beat, time)
    }

    @Test
    fun ticksEvenlyInThreeEight() {
        val beat = PracticeTempo(emptyList(), null, "3/8").beat
        val events = listOf(ScoreEvent(listOf(ScoreNote("a", 60, 3.0))))
        assertEquals(listOf(0.0, 0.5, 1.0, 1.5, 2.0, 2.5), musicBeats(events, listOf(0.0, 1.5), beat))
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
        val eighths = PracticeTempo(emptyList(), null, "3/8")
        assertEquals(120, eighths.bpm(100))
        assertEquals(listOf(TempoMark(0.0, 60.0)), eighths.marks)
        assertTrue(PracticeTempo(listOf(TempoMark(0.0, 90.0)), null, null).isWritten)
    }

    @Test
    fun tellsTheTempoOfEachPlaceInBeats() {
        val tempo = PracticeTempo(listOf(TempoMark(0.0, 90.0), TempoMark(4.5, 60.0)), 1.5, "6/8")
        assertEquals(listOf(60.0, 60.0, 40.0, 40.0), listOf(0.0, 4.0, 4.5, 90.0).map { tempo.bpmAt(it, 100) })
        assertEquals(20.0, tempo.bpmAt(6.0, 50))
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
