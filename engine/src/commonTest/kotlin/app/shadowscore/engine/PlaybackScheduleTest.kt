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

    @Test
    fun marksTheBeatsUntilTheLastNoteEnds() {
        val events = listOf(event(0.0, "a" to (60 to 1.5)), event(1.5, "b" to (62 to 2.5)))
        val beats = musicBeats(events, listOf(0.0), beatLength = 1.0)
        assertEquals(listOf(0L, 1000, 2000, 3000), beatTimes(playbackSchedule(events, tempo, 0, beats)))
        // From an event between two beats, the first tick waits for the next beat.
        assertEquals(listOf(500L, 1500), beatTimes(playbackSchedule(events, tempo, 1, beats)))
        // The notes are the same with and without the beats.
        assertEquals(playbackSchedule(events, tempo, 0).keys(), playbackSchedule(events, tempo, 0, beats).keys())
        assertEquals(listOf("b"), playbackSchedule(events, tempo, 1, beats)[1].sounding)
    }

    @Test
    fun theBeatsFollowATempoChange() {
        val events = listOf(event(0.0, "a" to (60 to 4.0)))
        val tempos = listOf(TempoMark(0.0, 60.0), TempoMark(2.0, 120.0))
        val beats = musicBeats(events, listOf(0.0), beatLength = 1.0)
        assertEquals(listOf(0L, 1000, 2000, 2500), beatTimes(playbackSchedule(events, tempos, 0, beats)))
    }

    @Test
    fun aPickupBarCountsBackFromItsEnd() {
        val events = listOf(event(0.0, "a" to (60 to 8.0)))
        // One and a half beats before the first full bar of 3/4.
        assertEquals(listOf(0.5, 1.5, 2.5, 3.5, 4.5, 5.5, 6.5, 7.5), musicBeats(events, listOf(0.0, 1.5, 4.5, 7.5), 1.0))
        // Less than a beat, and a whole beat.
        assertEquals(listOf(0.5, 1.5), musicBeats(events, listOf(0.0, 0.5, 3.5), 1.0).take(2))
        assertEquals(listOf(0.0, 1.0, 2.0), musicBeats(events, listOf(0.0, 1.0, 4.0), 1.0).take(3))
        // A whole beat with a rounding error.
        assertEquals(listOf(0.0, 1.499999), musicBeats(events, listOf(0.0, 1.499999, 4.499999), 1.5).take(2))
    }

    @Test
    fun theBeatsStartAgainAfterAShortBarAtARepeat() {
        // A pickup of half a beat, a bar of 4/4 that is as much shorter, and the repeat of both.
        val events = listOf(event(0.0, "a" to (60 to 8.0)))
        val beats = musicBeats(events, listOf(0.0, 0.5, 4.0, 4.5), beatLength = 1.0)
        assertEquals(listOf(0.5, 1.5, 2.5, 3.5, 4.5, 5.5, 6.5, 7.5), beats)
    }

    @Test
    fun countsDottedBeatsAndEveryBarOfAMeterChange() {
        val events = listOf(event(0.0, "a" to (60 to 7.0)))
        assertEquals(listOf(0.0, 1.5, 3.0, 4.5, 6.0), musicBeats(events, listOf(0.0, 3.0, 6.0), beatLength = 1.5))
        // 5/8 and 2/4, in quarter notes.
        assertEquals(listOf(0.0, 1.0, 2.0, 2.5, 3.5), musicBeats(events, listOf(0.0, 2.5, 4.5), 1.0).take(5))
        assertEquals(emptyList(), musicBeats(emptyList(), listOf(0.0), beatLength = 1.0))
    }

    private fun beatTimes(steps: List<PlaybackStep>) = steps.filter { it.isBeat }.map { it.timeMillis }

    private fun keys(vararg events: ScoreEvent) = playbackSchedule(events.toList(), tempo, 0).keys()

    private fun List<PlaybackStep>.keys() = flatMap { step ->
        step.released.map { "${step.timeMillis} -$it" } + step.pressed.map { "${step.timeMillis} +$it" }
    }

    /** An event with notes as ID to (pitch to beats). */
    private fun event(beat: Double, vararg notes: Pair<String, Pair<Int, Double>>) =
        ScoreEvent(notes.map { (id, note) -> ScoreNote(id, note.first, note.second) }, beat)
}
