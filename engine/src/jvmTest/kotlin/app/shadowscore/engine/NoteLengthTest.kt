package app.shadowscore.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The lengths of the notes and the tempos that the score view reads from Verovio. */
class NoteLengthTest {
    /** `tempo.musicxml` is in 6/8. The D.S. plays bars 2–4 again. */
    private val events = TestScores.events("tempo")

    @Test
    fun everyNoteHasALength() {
        for (name in listOf("minuet", "tie", "repeat", "coda", "fine", "notes", "tempo")) {
            assertTrue(TestScores.events(name).all { event -> event.notes.all { it.beats > 0 } }, name)
        }
    }

    @Test
    fun aTiedNoteSoundsOverTheBarLineInBothPasses() {
        val tied = events.flatMap { event -> event.notes.filter { it.pitch == 79 }.map { event.beat to it.beats } }
        assertEquals(listOf(4.5 to 3.0, 13.5 to 3.0), tied)
    }

    @Test
    fun aKeyInBothHandsKeepsTheLengthOfEachHand() {
        assertEquals(listOf(1.0, 3.0), events.first { it.bar == 4 }.notes.map { it.beats })
    }

    @Test
    fun theTempoChangesInTheMiddleOfABarAndReturnsAfterTheDalSegno() {
        val tempos = listOf(0.0 to 90.0, 4.5 to 60.0, 12.0 to 90.0, 13.5 to 60.0)
        assertEquals(tempos.map { (beat, bpm) -> TempoMark(beat, bpm) }, TestScores.tempos("tempo"))
    }
}
