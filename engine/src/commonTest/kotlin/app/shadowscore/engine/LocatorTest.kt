package app.shadowscore.engine

import kotlin.test.Test
import kotlin.test.assertEquals

/** How the position moves after a jump, in small scores of single notes. */
class LocatorTest {
    @Test
    fun findsThePlayerAfterAJumpBack() {
        val follower = Follower(line(60..89))
        follower.playAll(60..79)
        assertEquals(20, follower.position)
        follower.playAll(65..70)
        assertEquals(11, follower.position)
    }

    @Test
    fun findsThePlayerAfterAJumpAhead() {
        val follower = Follower(line(60..89))
        follower.playAll(60..69)
        follower.playAll(80..85)
        assertEquals(26, follower.position)
    }

    @Test
    fun aFewNotesFromElsewhereDontMoveThePosition() {
        val follower = Follower(line(60..89))
        follower.playAll(60..79)
        follower.playAll(65..68)
        assertEquals(20, follower.position)
        follower.playAll(80..89)
        assertEquals(30, follower.position)
    }

    @Test
    fun returnsToARepeatThatThePlayerPlaysAThirdTime() {
        // A tie at the end of the section makes a note longer in one pass only.
        val section = line(60..67, "section")
        val longer = section.map { event -> event.copy(notes = event.notes.map { it.copy(beats = 2.0) }) }
        val ending = line(80..89, "ending")
        val follower = Follower(section + longer + ending)
        repeat(2) { follower.playAll(60..67) }
        follower.playAll(80..82)
        // The passes look the same, but they are one written passage, so there is no extra wait.
        follower.playAll(60..65)
        assertEquals(14, follower.position)
        follower.playAll(66..67)
        follower.playAll(80..89)
        assertEquals(26, follower.position)
    }

    @Test
    fun waitsForTheMusicToTellLookAlikePassagesApart() {
        // Both passages start with the same seven notes. The player plays the farther one.
        val follower = Follower(line(60..66, "a") + line(70..76, "b") + line(60..66, "c") + line(90..99, "d"))
        follower.startAt(21)
        follower.playAll(90..95)
        val positions = ((60..66) + (70..72)).map { follower.positionAfter(it) }
        assertEquals(List(7) { 27 } + listOf(8, 9, 10), positions)
    }

    @Test
    fun goesToTheClosestLookAlikePassageAfterAWaitAndCorrectsItLater() {
        // Both passages start with the same twelve notes. The player plays the farther one.
        val follower = Follower(line(60..71, "a") + line(75..84, "b") + line(60..71, "c") + line(90..99, "d"))
        follower.startAt(34)
        follower.playAll(90..95)
        val positions = (60..71).map { follower.positionAfter(it) }
        // The jump is clear after 6 notes, and the wait takes 4 more.
        assertEquals(List(9) { 40 } + listOf(32, 33, 34), positions)
        follower.playAll(75..84)
        assertEquals(22, follower.position)
    }

    @Test
    fun staysInALookAlikePassageThatFits() {
        val follower = Follower(line(60..71, "a") + line(75..84, "b") + line(60..71, "c") + line(90..99, "d"))
        val positions = ((60..71) + (75..84)).map { follower.positionAfter(it) }
        assertEquals((1..22).toList(), positions)
    }

    private fun Follower.playAll(pitches: Iterable<Int>) = pitches.forEach { play(PlayedNote(it)) }

    private fun Follower.positionAfter(pitch: Int): Int {
        play(PlayedNote(pitch))
        return position
    }

    /** Single notes. The passages of a score need different names, so that their notes have different IDs. */
    private fun line(pitches: IntRange, name: String = "") =
        pitches.map { ScoreEvent(listOf(ScoreNote("$name$it", it))) }
}
