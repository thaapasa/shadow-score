package app.shadowscore.engine

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Jumps in whole scores, and mistakes that must not look like a jump. */
class JumpTest {
    private val minuet = TestScores.events("minuet")
    private val coda = TestScores.events("coda")

    @Test
    fun returnsToARepeatThatThePlayerPlaysAThirdTime() {
        // The score repeats bars 5–8, and goes on with bar 10 and the D.S. to bar 3. The player
        // plays bar 10, and then bars 5–8 once more.
        val bar10 = coda.barStart(10)
        val follower = Follower(coda)
        follower.playEvents(coda, 0 until coda.barStart(3, from = bar10))
        assertFinds(follower, coda, coda.barStart(5) until coda.barStart(9), withinNotes = 10)
        assertEquals(8, coda[follower.position - 1].bar)
    }

    @Test
    fun findsABarThatThePlayerRepeats() {
        assertFindsAfterJump(from = minuet.barStart(18), to = minuet.barStart(17), withinNotes = 10)
    }

    @Test
    fun findsFourBarsThatThePlayerRepeats() {
        assertFindsAfterJump(from = minuet.barStart(21), to = minuet.barStart(17), withinNotes = 10)
    }

    @Test
    fun findsThePlayerWhoStartsThePieceAgain() {
        assertFindsAfterJump(from = minuet.barStart(17), to = 0, withinNotes = 15)
    }

    /** Uses fixed random seeds, so that the result is the same on every run. */
    @Test
    fun mistakesRarelyLookLikeAJump() {
        var notes = 0
        var jumps = 0
        for (events in listOf(minuet, coda)) for (seed in 1..100) {
            val follower = Follower(events)
            for (pitch in pitchesWithMistakes(events, Random(seed))) {
                val before = follower.position
                follower.play(PlayedNote(pitch))
                notes++
                // Without a jump, a note can skip four events and finish the one that it's in.
                if (follower.position - before !in 0..5) jumps++
            }
        }
        assertTrue(notes > 20_000, "Only $notes notes")
        assertTrue(jumps * 1000 < notes, "$jumps jumps in $notes notes")
    }

    private fun assertFindsAfterJump(from: Int, to: Int, withinNotes: Int) {
        val follower = Follower(minuet)
        follower.playEvents(minuet, 0 until from)
        assertFinds(follower, minuet, to..to + 30, withinNotes)
    }

    /**
     * Plays the events in [range], and checks that the follower is with the player from the note
     * number [withinNotes] on, and not before the first note.
     */
    private fun assertFinds(follower: Follower, events: List<ScoreEvent>, range: IntRange, withinNotes: Int) {
        fun isWithPlayer(event: Int) =
            (follower.position - 1..follower.position).any { ids(events.getOrNull(it)) == ids(events[event]) }

        assertFalse(isWithPlayer(range.first))
        var played = 0
        for (event in range) for (note in events[event].notes) {
            follower.play(PlayedNote(note.pitch))
            played++
            if (played >= withinNotes) assertTrue(isWithPlayer(event), "Lost at event $event after $played notes")
        }
    }

    private fun ids(event: ScoreEvent?) = event?.notes?.map { it.id }

    private fun Follower.playEvents(events: List<ScoreEvent>, range: IntRange) =
        range.forEach { index -> events[index].notes.forEach { play(PlayedNote(it.pitch)) } }

    private fun List<ScoreEvent>.barStart(bar: Int, from: Int = 0) =
        (from..lastIndex).first { this[it].bar == bar }

    /**
     * The whole score with 3% wrong notes, 3% missing notes, and 2% extra notes. The hands are
     * slightly apart, so 10% of the notes change places with the next one.
     */
    private fun pitchesWithMistakes(events: List<ScoreEvent>, random: Random): List<Int> {
        val pitches = events.flatMap { it.notes.shuffled(random) }.flatMap { (_, pitch) ->
            val near = pitch + listOf(-2, -1, 1, 2).random(random)
            when (random.nextInt(100)) {
                in 0..2 -> listOf(near)
                in 3..5 -> emptyList()
                in 6..7 -> listOf(pitch, near)
                else -> listOf(pitch)
            }
        }.toMutableList()
        for (i in 0 until pitches.lastIndex) {
            if (random.nextInt(10) == 0) pitches[i] = pitches[i + 1].also { pitches[i + 1] = pitches[i] }
        }
        return pitches
    }
}
