package app.shadowscore.player

import app.shadowscore.engine.Judgment
import app.shadowscore.engine.PlayedNote
import app.shadowscore.engine.ScoreEvent
import app.shadowscore.engine.ScoreNote
import app.shadowscore.engine.Verdict
import kotlin.test.Test
import kotlin.test.assertEquals

class PracticeTest {
    // Event 13 has the same note as event 5.
    private val pitches = (60..69) + listOf(90, 91, 92, 65, 94, 95)
    private val practice = Practice(pitches.mapIndexed { i, pitch -> ScoreEvent(listOf(ScoreNote("$i", pitch))) })

    @Test
    fun replacesTheVerdictsThatTheFollowerTakesBack() {
        play(60..69)
        play(62..65)
        // The follower thinks that the player skipped events 10–12.
        assertEquals(hits(0..9) + (10..12).map { Judgment("$it", Verdict.MISS) } + hits(13..13), practice.judgments)
        play(66..67)
        assertEquals(hits(0..9) + hits(5..7), practice.judgments)
        assertEquals(8, practice.position)
    }

    @Test
    fun clearsTheVerdictsWhenThePlayerStartsTheScoreAgain() {
        play(60..69)
        play(60..66)
        assertEquals(hits(0..6), practice.judgments)
        assertEquals(7, practice.position)
    }

    @Test
    fun startsAgainAtOnceAfterTheEnd() {
        play(pitches)
        assertEquals(pitches.size, practice.position)
        play(listOf(60))
        assertEquals(hits(0..0), practice.judgments)
        assertEquals(1, practice.position)
    }

    private fun play(pitches: Iterable<Int>) = pitches.forEach { practice.play(PlayedNote(it)) }

    private fun hits(events: IntRange) = events.map { Judgment("$it", Verdict.HIT) }
}
