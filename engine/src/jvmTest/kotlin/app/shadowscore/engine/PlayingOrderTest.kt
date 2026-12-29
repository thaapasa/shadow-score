package app.shadowscore.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Scores that aren't played from the first bar to the last. */
class PlayingOrderTest {
    @Test
    fun followsEndingsAndDalSegnoAlCoda() {
        // The repeat of bars 5–8 isn't taken again after the D.S.
        val bars = (1..9) + (5..8) + 10 + (3..8) + 11 + 12
        assertPlaysInOrder("coda", bars)
    }

    @Test
    fun followsDaCapoAlFine() {
        assertPlaysInOrder("fine", listOf(1, 2, 1, 2, 3, 4, 5, 1, 2, 3))
    }

    private fun assertPlaysInOrder(name: String, bars: List<Int>) {
        val events = TestScores.events(name)
        val starts = events.indices.filter { it == 0 || events[it].bar != events[it - 1].bar }
        assertEquals(bars, starts.map { events[it].bar })

        val follower = Follower(events)
        val judgments = events.flatMap { event -> event.notes.flatMap { follower.play(PlayedNote(it.pitch)).judgments } }
        assertEquals(events.flatMap { event -> event.notes.map { Judgment(it.id, Verdict.HIT) } }, judgments)
        assertTrue(follower.isAtEnd)
    }
}
