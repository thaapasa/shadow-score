package app.shadowscore.music

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WrittenNoteTest {
    @Test
    fun findsTheAccidentalAndTheOctave() {
        assertEquals(WrittenNote('f', 1, 4), WrittenNote.of(66, 'f'))
        assertEquals(WrittenNote('g', -1, 4), WrittenNote.of(66, 'g'))
        assertEquals(WrittenNote('f', 2, 4), WrittenNote.of(67, 'f'))
        assertEquals(WrittenNote('e', -2, 5), WrittenNote.of(74, 'e'))
    }

    @Test
    fun keepsTheOctaveOfTheLetterAtTheOctaveBorder() {
        assertEquals(WrittenNote('b', 1, 3), WrittenNote.of(60, 'b'))
        assertEquals(WrittenNote('c', -1, 4), WrittenNote.of(59, 'c'))
    }

    @Test
    fun knowsThePitchOfTheNote() {
        assertEquals(60, WrittenNote('c', 0, 4).pitch)
        assertEquals(60, WrittenNote('b', 1, 3).pitch)
        assertEquals(59, WrittenNote('c', -1, 4).pitch)
    }

    @Test
    fun listsTheNotesThatEachKeySignatureChanges() {
        assertEquals("", KeySignature(0).steps.joinToString(""))
        for (count in 1..7) {
            assertEquals("fcgdaeb".take(count), KeySignature(count).steps.joinToString(""))
            assertEquals("beadgcf".take(count), KeySignature(-count).steps.joinToString(""))
        }
    }

    @Test
    fun changesOnlyTheNotesThatFollowTheKeySignature() {
        val gMajor = KeySignature(1)
        assertTrue(gMajor.changes(WrittenNote.of(66, 'f')))
        assertFalse(gMajor.changes(WrittenNote.of(65, 'f')))
        assertFalse(gMajor.changes(WrittenNote.of(67, 'f')))
        assertFalse(gMajor.changes(WrittenNote.of(61, 'c')))
    }

    @Test
    fun usesWhiteKeysToo() {
        // C♯ major plays E♯ and B♯ on the white keys of F and C.
        assertEquals(setOf(1, 3, 5, 6, 8, 10, 0), (0..11).filter(KeySignature(7)::usesKey).toSet())
        assertEquals(setOf(10, 3), (0..11).filter(KeySignature(-2)::usesKey).toSet())
    }
}
