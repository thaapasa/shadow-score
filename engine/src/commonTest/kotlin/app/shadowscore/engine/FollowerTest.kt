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
        assertEquals(listOf(hit("c")), follower.play(PlayedNote(60)).judgments)
        assertEquals(1, follower.position)
    }

    @Test
    fun waitsForAllTheNotesOfAChord() {
        val follower = Follower(score)
        follower.play(PlayedNote(60))
        assertEquals(listOf(hit("g")), follower.play(PlayedNote(67)).judgments)
        assertEquals(1, follower.position)
        assertEquals(listOf(hit("e")), follower.play(PlayedNote(64)).judgments)
        assertEquals(2, follower.position)
    }

    @Test
    fun missesTheRestOfAChordWhenThePlayerMovesOn() {
        val follower = Follower(score)
        follower.play(PlayedNote(60))
        follower.play(PlayedNote(64))
        assertEquals(listOf(miss("g"), hit("d")), follower.play(PlayedNote(62)).judgments)
        assertEquals(3, follower.position)
    }

    @Test
    fun missesTheSkippedNotesWhenTheNextNoteConfirmsTheSkip() {
        val follower = Follower(score)
        follower.play(PlayedNote(60))
        assertEquals(emptyList(), follower.play(PlayedNote(65)).judgments)
        assertEquals(
            listOf(miss("e"), miss("g"), miss("d"), hit("f"), hit("a")),
            follower.play(PlayedNote(69)).judgments,
        )
        assertEquals(5, follower.position)
    }

    @Test
    fun doesntSkipForAWrongNoteThatIsInTheNextEvents() {
        val follower = Follower(score)
        follower.play(PlayedNote(60))
        // D4 is in a later event, but the player goes on with the chord.
        assertEquals(emptyList(), follower.play(PlayedNote(62)).judgments)
        assertEquals(listOf(hit("e")), follower.play(PlayedNote(64)).judgments)
        assertEquals(listOf(hit("g")), follower.play(PlayedNote(67)).judgments)
        assertEquals(2, follower.position)
    }

    @Test
    fun skipsAtOnceWhenWrongNotesExplainTheSkip() {
        val follower = Follower(score)
        follower.play(PlayedNote(60))
        follower.play(PlayedNote(50))
        follower.play(PlayedNote(51))
        assertEquals(listOf(miss("e"), miss("g"), miss("d"), hit("f")), follower.play(PlayedNote(65)).judgments)
    }

    @Test
    fun missesAWrongNoteWhenThePlayerMovesOn() {
        val follower = Follower(score)
        follower.play(PlayedNote(60))
        follower.play(PlayedNote(64))
        follower.play(PlayedNote(67))
        // D4 played as D#4, then the player goes on with F4.
        assertEquals(emptyList(), follower.play(PlayedNote(63)).judgments)
        assertEquals(2, follower.position)
        assertEquals(listOf(miss("d"), hit("f")), follower.play(PlayedNote(65)).judgments)
    }

    @Test
    fun extraNotesDontMoveThePosition() {
        val follower = Follower(score)
        follower.play(PlayedNote(60))
        assertEquals(emptyList(), follower.play(PlayedNote(30)).judgments)
        assertEquals(emptyList(), follower.play(PlayedNote(60)).judgments)
        assertEquals(1, follower.position)
        assertEquals(listOf(hit("g")), follower.play(PlayedNote(67)).judgments)
    }

    @Test
    fun doesntSkipFurtherThanTheLookahead() {
        val follower = Follower(score, lookahead = 2)
        assertEquals(emptyList(), follower.play(PlayedNote(65)).judgments)
        assertEquals(0, follower.position)
    }

    @Test
    fun ignoresNotesAfterTheEnd() {
        val follower = Follower(score)
        listOf(60, 64, 67, 62, 65, 69, 72).forEach { follower.play(PlayedNote(it)) }
        assertTrue(follower.isAtEnd)
        assertEquals(emptyList(), follower.play(PlayedNote(72)).judgments)
    }

    @Test
    fun marksEveryNoteOfAUnisonAsHit() {
        val follower = Follower(listOf(event("right" to 60, "left" to 60)))
        assertEquals(listOf(hit("right"), hit("left")), follower.play(PlayedNote(60)).judgments)
        assertTrue(follower.isAtEnd)
    }

    @Test
    fun startsAgainFromAGivenEvent() {
        val follower = Follower(score)
        follower.play(PlayedNote(60))
        follower.startAt(0)
        assertEquals(listOf(hit("c")), follower.play(PlayedNote(60)).judgments)
    }

    @Test
    fun takesBackTheVerdictsAfterAJump() {
        // Event 13 has the same note as event 5, so the follower first skips ahead to it.
        val follower = Follower(line((60..69) + listOf(90, 91, 92, 65, 94, 95)))
        follower.playAll(60..69)
        follower.playAll(62..64)
        assertEquals(
            FollowerUpdate(listOf(miss("10"), miss("11"), miss("12"), hit("13"))),
            follower.play(PlayedNote(65)),
        )
        assertEquals(FollowerUpdate(), follower.play(PlayedNote(66)))
        assertEquals(FollowerUpdate(listOf(hit("5"), hit("6"), hit("7")), undone = 4), follower.play(PlayedNote(67)))
        assertEquals(8, follower.position)
        assertEquals(FollowerUpdate(listOf(hit("8"))), follower.play(PlayedNote(68)))
    }

    @Test
    fun doesntMissThePlayedNotesOfTheChordWhereTheNewVerdictsStart() {
        val chord = event("low" to 64, "high" to 84)
        val follower = Follower(line(60..75).toMutableList().also { it[4] = chord })
        follower.playAll(listOf(60, 61, 62, 63, 64, 84) + (65..69))
        val updates = listOf(62, 63, 64, 84, 65, 66).map { follower.play(PlayedNote(it)) }
        assertEquals(listOf(hit("high"), hit("5"), hit("6")), updates.last().judgments)
        assertEquals(7, follower.position)
    }

    @Test
    fun startsOverWhenThePlayerStartsTheScoreAgain() {
        val follower = Follower(line(60..75))
        follower.playAll(60..69)
        val update = (60..65).map { follower.play(PlayedNote(it)) }.last()
        assertTrue(update.restarted)
        assertEquals((0..5).map { hit("$it") }, update.judgments)
        assertEquals(6, follower.position)
    }

    @Test
    fun findsThePlayerAfterTheEnd() {
        val follower = Follower(line(60..75))
        follower.playAll(60..75)
        assertTrue(follower.isAtEnd)
        follower.playAll(65..70)
        assertEquals(11, follower.position)
    }

    @Test
    fun forgetsTheEarlierNotesWhenThePositionIsSet() {
        val follower = Follower(line(60..75))
        follower.playAll(60..69)
        follower.playAll(62..66)
        follower.startAt(12)
        // One more note of the old place would have moved the position there.
        assertEquals(FollowerUpdate(), follower.play(PlayedNote(67)))
        assertEquals(12, follower.position)
    }

    private fun Follower.playAll(pitches: Iterable<Int>) = pitches.forEach { play(PlayedNote(it)) }

    /** Single notes, with their indexes as IDs. */
    private fun line(pitches: Iterable<Int>) = pitches.mapIndexed { index, pitch -> event("$index" to pitch) }

    private fun event(vararg notes: Pair<String, Int>) =
        ScoreEvent(notes.map { (id, pitch) -> ScoreNote(id, pitch) })

    private fun hit(id: String) = Judgment(id, Verdict.HIT)

    private fun miss(id: String) = Judgment(id, Verdict.MISS)
}
