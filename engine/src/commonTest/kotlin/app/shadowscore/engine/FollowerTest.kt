package app.shadowscore.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FollowerTest {
    // C4, then the chord E4 + G4, then D4, F4, A4, C5.
    private val score = listOf(
        event("c" to 60),
        event("e" to 64, "g" to 67),
        event("d" to 62),
        event("f" to 65),
        event("a" to 69),
        event("c5" to 72),
    )

    @Test
    fun marksTheNotesThatThePlayerPlaysAsHits() {
        val follower = Follower(score)
        assertEquals(listOf(hit("c")), follower.play(PlayedNote(60)))
        assertEquals(1, follower.position)
    }

    @Test
    fun waitsForAllTheNotesOfAChord() {
        val follower = Follower(score)
        follower.play(PlayedNote(60))
        assertEquals(listOf(hit("g")), follower.play(PlayedNote(67)))
        assertEquals(1, follower.position)
        assertEquals(listOf(hit("e")), follower.play(PlayedNote(64)))
        assertEquals(2, follower.position)
    }

    @Test
    fun missesTheRestOfAChordWhenThePlayerMovesOn() {
        val follower = Follower(score)
        follower.play(PlayedNote(60))
        follower.play(PlayedNote(64))
        assertEquals(listOf(miss("g"), hit("d")), follower.play(PlayedNote(62)))
        assertEquals(3, follower.position)
    }

    @Test
    fun missesTheSkippedNotesWhenTheNextNoteConfirmsTheSkip() {
        val follower = Follower(score)
        follower.play(PlayedNote(60))
        assertEquals(emptyList(), follower.play(PlayedNote(65)))
        assertEquals(
            listOf(miss("e"), miss("g"), miss("d"), hit("f"), hit("a")),
            follower.play(PlayedNote(69)),
        )
        assertEquals(5, follower.position)
    }

    @Test
    fun doesntSkipForAWrongNoteThatIsInTheNextEvents() {
        val follower = Follower(score)
        follower.play(PlayedNote(60))
        // D4 is in a later event, but the player goes on with the chord.
        assertEquals(emptyList(), follower.play(PlayedNote(62)))
        assertEquals(listOf(hit("e")), follower.play(PlayedNote(64)))
        assertEquals(listOf(hit("g")), follower.play(PlayedNote(67)))
        assertEquals(2, follower.position)
    }

    @Test
    fun skipsAtOnceWhenWrongNotesExplainTheSkip() {
        val follower = Follower(score)
        follower.play(PlayedNote(60))
        follower.play(PlayedNote(50))
        follower.play(PlayedNote(51))
        assertEquals(listOf(miss("e"), miss("g"), miss("d"), hit("f")), follower.play(PlayedNote(65)))
    }

    @Test
    fun missesAWrongNoteWhenThePlayerMovesOn() {
        val follower = Follower(score)
        follower.play(PlayedNote(60))
        follower.play(PlayedNote(64))
        follower.play(PlayedNote(67))
        // D4 played as D#4, then the player goes on with F4.
        assertEquals(emptyList(), follower.play(PlayedNote(63)))
        assertEquals(2, follower.position)
        assertEquals(listOf(miss("d"), hit("f")), follower.play(PlayedNote(65)))
    }

    @Test
    fun extraNotesDontMoveThePosition() {
        val follower = Follower(score)
        follower.play(PlayedNote(60))
        assertEquals(emptyList(), follower.play(PlayedNote(30)))
        assertEquals(emptyList(), follower.play(PlayedNote(60)))
        assertEquals(1, follower.position)
        assertEquals(listOf(hit("g")), follower.play(PlayedNote(67)))
    }

    @Test
    fun doesntSkipFurtherThanTheLookahead() {
        val follower = Follower(score, lookahead = 2)
        assertEquals(emptyList(), follower.play(PlayedNote(65)))
        assertEquals(0, follower.position)
    }

    @Test
    fun ignoresNotesAfterTheEnd() {
        val follower = Follower(score)
        listOf(60, 64, 67, 62, 65, 69, 72).forEach { follower.play(PlayedNote(it)) }
        assertTrue(follower.isAtEnd)
        assertEquals(emptyList(), follower.play(PlayedNote(72)))
    }

    @Test
    fun marksEveryNoteOfAUnisonAsHit() {
        val follower = Follower(listOf(event("right" to 60, "left" to 60)))
        assertEquals(listOf(hit("right"), hit("left")), follower.play(PlayedNote(60)))
        assertTrue(follower.isAtEnd)
    }

    @Test
    fun startsAgainFromAGivenEvent() {
        val follower = Follower(score)
        follower.play(PlayedNote(60))
        follower.startAt(0)
        assertEquals(listOf(hit("c")), follower.play(PlayedNote(60)))
    }

    private fun event(vararg notes: Pair<String, Int>) =
        ScoreEvent(notes.map { (id, pitch) -> ScoreNote(id, pitch) })

    private fun hit(id: String) = Judgment(id, Verdict.HIT)

    private fun miss(id: String) = Judgment(id, Verdict.MISS)
}
