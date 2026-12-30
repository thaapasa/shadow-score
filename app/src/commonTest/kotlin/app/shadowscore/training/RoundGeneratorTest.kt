package app.shadowscore.training

import app.shadowscore.music.WrittenNote
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RoundGeneratorTest {
    private fun rounds(level: TrainingLevel) = (1..100).map { generateRound(level, Random(it)) }

    private fun forEachRound(check: (TrainingLevel, RoundMusic) -> Unit) =
        TrainingLevel.entries.forEach { level -> rounds(level).forEach { check(level, it) } }

    @Test
    fun picksTwentyItemsWithoutTheSameOneTwiceInARow() = forEachRound { level, round ->
        assertEquals(20, round.items.size)
        round.items.zipWithNext().forEach { (a, b) -> assertTrue(a.pitches != b.pitches, "$level repeats $a") }
    }

    @Test
    fun staysInTheRangesOfTheLevel() = forEachRound { level, round ->
        val right = if (level == TrainingLevel.LEDGER_LINES) "f3".."e6" else "c4".."g5"
        val left = if (level == TrainingLevel.LEDGER_LINES) "a1".."g4" else "f2".."c4"
        fun check(range: ClosedRange<String>, notes: List<WrittenNote>) = notes.forEach {
            // Compare the places on the staff, because a sharp can raise the highest note.
            val place = it.copy(alteration = 0).pitch
            assertTrue(place in natural(range.start)..natural(range.endInclusive), "$level has $it")
        }
        round.items.forEach {
            check(right, it.right)
            check(left, it.left)
        }
    }

    @Test
    fun usesTheWholeRangeAndBothClefs() {
        val notes = rounds(TrainingLevel.LEDGER_LINES).flatMap { it.items }
        assertEquals(natural("f3") to natural("e6"), notes.flatMap { it.right }.let { all -> all.minOf { it.pitch } to all.maxOf { it.pitch } })
        assertEquals(natural("a1") to natural("g4"), notes.flatMap { it.left }.let { all -> all.minOf { it.pitch } to all.maxOf { it.pitch } })
    }

    @Test
    fun picksKeysWithTheRightNumberOfSharpsAndFlats() {
        fun keys(level: TrainingLevel) = rounds(level).map { it.key.sharps }.toSet()
        assertEquals(setOf(0), keys(TrainingLevel.CHORDS))
        assertEquals(setOf(-2, -1, 1, 2), keys(TrainingLevel.NOTES_IN_EASY_KEYS))
        assertEquals(setOf(-4, -3, 3, 4), keys(TrainingLevel.NOTES_IN_HARD_KEYS))
        assertEquals(setOf(-4, -3, -2, -1, 1, 2, 3, 4), keys(TrainingLevel.CHORDS_IN_KEYS))
    }

    @Test
    fun changesAThirdOfTheItemsWithTheKeySignature() = forEachRound { level, round ->
        val changed = round.items.count { item -> item.notes.any(round.key::changes) }
        if (round.key.sharps == 0) assertEquals(0, changed) else assertTrue(changed >= 7, "$level has $changed")
    }

    @Test
    fun hasSixAccidentalsOnTheLevelWithAccidentals() = forEachRound { level, round ->
        val accidentals = round.items.flatMap { it.notes }.filter { note ->
            note.alteration != if (note.step in round.key.steps) round.key.alteration else 0
        }
        assertEquals(if (level == TrainingLevel.ACCIDENTALS) 6 else 0, accidentals.size)
        accidentals.forEach { note ->
            assertEquals(if (note.step in round.key.steps) 0 else round.key.alteration, note.alteration)
            assertTrue(note.step to note.alteration !in setOf('e' to 1, 'b' to 1, 'c' to -1, 'f' to -1), "$note")
        }
    }

    @Test
    fun givesEachHandTheRightNumberOfNotes() {
        fun sizes(level: TrainingLevel) = rounds(level).flatMap { it.items }.map { it.right.size to it.left.size }.toSet()
        assertEquals(setOf(1 to 0), sizes(TrainingLevel.TREBLE_NOTES))
        assertEquals(setOf(0 to 1), sizes(TrainingLevel.BASS_NOTES))
        assertEquals(setOf(1 to 0, 0 to 1), sizes(TrainingLevel.NOTES))
        assertEquals(setOf(2 to 0, 0 to 2), sizes(TrainingLevel.TWO_NOTES))
        assertEquals(setOf(3 to 0, 0 to 3), sizes(TrainingLevel.CHORDS_IN_KEYS))
        assertEquals(setOf(1 to 1), sizes(TrainingLevel.BOTH_HANDS))
        assertEquals(setOf(3 to 1), sizes(TrainingLevel.BOTH_HANDS_WITH_CHORDS))
    }

    @Test
    fun buildsTheChordsFromThirds() {
        fun shapes(level: TrainingLevel) = rounds(level).flatMap { it.items }.map { item ->
            val places = item.notes.map { it.octave * 7 + "cdefgab".indexOf(it.step) }
            places.map { it - places.first() }
        }.toSet()
        assertEquals((1..7).map { listOf(0, it) }.toSet(), shapes(TrainingLevel.TWO_NOTES))
        assertEquals(setOf(listOf(0, 2, 4)), shapes(TrainingLevel.ROOT_POSITION_CHORDS))
        assertEquals(setOf(listOf(0, 2, 4), listOf(0, 2, 5), listOf(0, 3, 5)), shapes(TrainingLevel.CHORDS))
    }

    @Test
    fun keepsTheLeftHandBelowTheRightHand() = forEachRound { level, round ->
        if (level.together) round.items.forEach { item ->
            assertTrue(item.left.maxOf { it.pitch } < item.right.minOf { it.pitch }, "$level has $item")
        }
    }

    private fun natural(name: String) = WrittenNote(name[0], 0, name[1].digitToInt()).pitch
}
