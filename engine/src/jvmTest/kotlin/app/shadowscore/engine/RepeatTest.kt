package app.shadowscore.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** C4, D4 tied over the bar line, and E4, all played twice, and then F4. */
class RepeatTest {
    private val events = TestScores.events("repeat")

    @Test
    fun playsTheRepeatedBarsTwice() {
        val follower = Follower(events)
        val judgments = listOf(60, 62, 64, 60, 62, 64, 65).flatMap { follower.play(PlayedNote(it)).judgments }
        assertEquals(7, judgments.size)
        assertTrue(judgments.all { it.verdict == Verdict.HIT })
        assertTrue(follower.isAtEnd)
    }

    @Test
    fun usesTheWrittenNotesAndBarsInTheSecondPass() {
        assertEquals(events.subList(0, 3).map { it.notes }, events.subList(3, 6).map { it.notes })
        assertEquals(listOf(1, 1, 2, 1, 1, 2, 3), events.map { it.bar })
    }
}
