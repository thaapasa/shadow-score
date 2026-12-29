package app.shadowscore.engine

import kotlin.test.Test
import kotlin.test.assertEquals

/** At 60 BPM, a beat takes a second. */
class PlaybackScheduleTest {
    private val tempo = listOf(TempoMark(0.0, 60.0))

    @Test
    fun playsNotesAndChordsForTheirLength() {
        val events = listOf(event(0.0, "a" to (60 to 1.0), "b" to (48 to 2.0)), event(1.0, "c" to (62 to 1.0)))
        val steps = playbackSchedule(events, tempo, start = 0)
        val expected = listOf(
            PlaybackStep(0, emptyList(), listOf(60, 48), 0, listOf("a", "b")),
            PlaybackStep(1000, listOf(60), listOf(62), 1, listOf("b", "c")),
            PlaybackStep(2000, listOf(48, 62), emptyList(), null, emptyList()),
        )
        assertEquals(expected, steps.map { it.copy(released = it.released.sorted()) })
    }

    @Test
    fun liftsTheKeyBeforeTheSameKeyAgain() {
        assertEquals(
            listOf("0 +60", "940 -60", "1000 +60", "2000 -60"),
            keys(event(0.0, "a" to (60 to 1.0)), event(1.0, "b" to (60 to 1.0))),
        )
    }

    @Test
    fun aShortNoteBeforeTheSameKeySoundsForHalfOfItsLength() {
        assertEquals(
            listOf("0 +60", "25 -60", "50 +60", "1050 -60"),
            keys(event(0.0, "a" to (60 to 0.05)), event(0.05, "b" to (60 to 1.0))),
        )
    }

    @Test
    fun aKeyInBothHandsIsPressedOnceForTheLongerNote() {
        assertEquals(
            listOf("0 +60", "2000 -60"),
            keys(event(0.0, "right" to (60 to 1.0), "left" to (60 to 2.0))),
        )
    }

    @Test
    fun aKeyThatAnotherVoiceHoldsIsPressedAgainAndHeldUntilTheLastEnd() {
        assertEquals(
            listOf("0 +48", "940 -48", "1000 +48", "4000 -48"),
            keys(event(0.0, "long" to (48 to 4.0)), event(1.0, "short" to (48 to 1.0))),
        )
    }

    @Test
    fun aNoteWithoutALengthIsReleased() {
        assertEquals(listOf("0 +60", "20 -60"), keys(event(0.0, "a" to (60 to 0.0))))
    }

    @Test
    fun theTempoCanChangeInTheMiddleOfANote() {
        val tempos = listOf(TempoMark(0.0, 60.0), TempoMark(1.0, 120.0), TempoMark(3.0, 30.0))
        val events = listOf(event(0.0, "a" to (60 to 2.0)), event(2.0, "b" to (62 to 2.0)))
        assertEquals(listOf(0L, 1500, 4000), playbackSchedule(events, tempos, 0).map { it.timeMillis })
        assertEquals(listOf(0L, 2500), playbackSchedule(events, tempos, 1).map { it.timeMillis })
    }

    @Test
    fun startsInTheMiddleWithoutTheHeldNotes() {
        val events = listOf(event(0.0, "a" to (60 to 1.0), "held" to (48 to 4.0)), event(1.0, "b" to (62 to 1.0)))
        val steps = playbackSchedule(events, tempo, start = 1)
        assertEquals(listOf("0 +62", "1000 -62"), steps.keys())
        assertEquals(1, steps.first().event)
        assertEquals(listOf("b"), steps.first().sounding)
    }

    @Test
    fun startsFromTheBeginningAtTheEndOfTheScore() {
        val events = listOf(event(0.0, "a" to (60 to 1.0)), event(1.0, "b" to (62 to 1.0)))
        assertEquals(playbackSchedule(events, tempo, 0), playbackSchedule(events, tempo, start = 2))
        assertEquals(emptyList(), playbackSchedule(emptyList(), tempo, 0))
    }

    private fun keys(vararg events: ScoreEvent) = playbackSchedule(events.toList(), tempo, 0).keys()

    private fun List<PlaybackStep>.keys() = flatMap { step ->
        step.released.map { "${step.timeMillis} -$it" } + step.pressed.map { "${step.timeMillis} +$it" }
    }

    /** An event with notes as ID to (pitch to beats). */
    private fun event(beat: Double, vararg notes: Pair<String, Pair<Int, Double>>) =
        ScoreEvent(notes.map { (id, note) -> ScoreNote(id, note.first, note.second) }, beat)
}
