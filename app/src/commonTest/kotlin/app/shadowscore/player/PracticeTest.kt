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
        assertEquals(hits(0..9) + hits(2..7), practice.judgments)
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
    fun startsAgainAfterTheEndWhenThreeNotesMatchTheStart() {
        play(pitches)
        play(60..61)
        assertEquals(pitches.size, practice.position)
        assertEquals(hits(pitches.indices), practice.judgments)
        play(listOf(62))
        assertEquals(hits(0..2), practice.judgments)
        assertEquals(3, practice.position)
    }

    @Test
    fun keepsTheColorsWhenThePlayerRestartsALaterBarAfterTheEnd() {
        // The first note of the later bar is also in the first chord.
        val practice = Practice(listOf(event("low" to 48, "high" to 67)) + (60..79).map { event("$it" to it) })
        (listOf(48, 67) + (60..79)).forEach { practice.play(PlayedNote(it)) }
        val colors = practice.judgments
        (67..71).forEach { practice.play(PlayedNote(it)) }
        assertEquals(colors, practice.judgments)
        practice.play(PlayedNote(72))
        assertEquals(colors + (67..72).map { Judgment("$it", Verdict.HIT) }, practice.judgments)
        assertEquals(14, practice.position)
    }

    @Test
    fun startsAShortScoreAgainWithAllItsNotes() {
        val practice = Practice(listOf(event("c" to 60), event("d" to 62)))
        listOf(60, 62, 60).forEach { practice.play(PlayedNote(it)) }
        assertEquals(2, practice.position)
        practice.play(PlayedNote(62))
        assertEquals(listOf("c", "d").map { Judgment(it, Verdict.HIT) }, practice.judgments)
    }

    private fun event(vararg notes: Pair<String, Int>) = ScoreEvent(notes.map { (id, pitch) -> ScoreNote(id, pitch) })

    private fun play(pitches: Iterable<Int>) = pitches.forEach { practice.play(PlayedNote(it)) }

    private fun hits(events: IntRange) = events.map { Judgment("$it", Verdict.HIT) }
}
