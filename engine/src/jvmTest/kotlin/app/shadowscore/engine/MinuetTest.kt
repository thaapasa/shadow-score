package app.shadowscore.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Plays Petzold's Minuet in G through the follower. */
class MinuetTest {
    private val events = TestScores.events("minuet")
    private val noteCount = events.sumOf { it.notes.size }

    @Test
    fun hitsEveryNoteWhenPlayedRight() {
        val follower = Follower(events)
        val judgments = events.flatMap { event -> event.notes.flatMap { follower.play(PlayedNote(it.pitch)).judgments } }
        assertEquals(noteCount, judgments.size)
        assertTrue(judgments.all { it.verdict == Verdict.HIT })
        assertTrue(follower.isAtEnd)
    }

    @Test
    fun handlesChordNotesInAnyOrder() {
        val follower = Follower(events)
        val judgments = events.flatMap { event ->
            event.notes.reversed().flatMap { follower.play(PlayedNote(it.pitch)).judgments }
        }
        assertTrue(judgments.all { it.verdict == Verdict.HIT })
        assertTrue(follower.isAtEnd)
    }

    @Test
    fun keepsFollowingWhenTheLeftHandRests() {
        // The player plays only the right hand, which is the highest note of each event.
        val follower = Follower(events)
        val judgments = events.flatMap { event -> follower.play(PlayedNote(event.notes.maxOf { it.pitch })).judgments }
        val hits = judgments.count { it.verdict == Verdict.HIT }
        assertEquals(events.size, hits)
        // The last event is still open, waiting for its left-hand note.
        assertEquals(events.lastIndex, follower.position)
    }

    @Test
    fun keepsFollowingWithAWrongNoteInEveryBar() {
        val follower = Follower(events)
        var lastBar = 0
        val judgments = events.flatMap { event ->
            val wrong = if (event.bar != lastBar) listOf(PlayedNote(event.notes.first().pitch + 1)) else emptyList()
            lastBar = event.bar
            // The player plays a wrong note at the start of each bar instead of the first note of
            // the event, and plays the rest of the event right.
            (wrong + event.notes.drop(if (wrong.isEmpty()) 0 else 1).map { PlayedNote(it.pitch) })
                .flatMap { follower.play(it).judgments }
        }
        val misses = judgments.count { it.verdict == Verdict.MISS }
        assertTrue(misses in 1..32, "Expected at most one miss per bar, got $misses")
        assertTrue(follower.position >= events.lastIndex)
    }
}
