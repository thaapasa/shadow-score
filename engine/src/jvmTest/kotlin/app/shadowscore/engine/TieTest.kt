package app.shadowscore.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** C4, then D4 tied over the bar line, then E4. */
class TieTest {
    @Test
    fun doesntExpectTheTiedNoteAgain() {
        val follower = Follower(TestScores.events("tie"))
        val judgments = listOf(60, 62, 64).flatMap { follower.play(PlayedNote(it)).judgments }
        assertEquals(3, judgments.size)
        assertTrue(judgments.all { it.verdict == Verdict.HIT })
        assertTrue(follower.isAtEnd)
    }
}
