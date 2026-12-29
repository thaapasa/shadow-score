package app.shadowscore.inspector

import app.shadowscore.library.TestFiles
import app.shadowscore.player.TappedNote
import app.shadowscore.text.EnglishTexts
import kotlin.test.Test
import kotlin.test.assertEquals

class NoteInspectorTest {
    /**
     * The score has accidentals that last through a bar, double accidentals, a key change in bar 3, an
     * 8va sign, and a right-hand note on the lower staff. A star marks the notes that the key changes.
     */
    @Test
    fun namesTheNotesThatVerovioReads() {
        val names = TestFiles.notes().map { tapped ->
            val note = inspectedNotes(listOf(tapped)).single()
            "${EnglishTexts.noteName(note.written)}${if (note.changedByKey) "*" else ""}/${note.staff}"
        }
        val expected = "F♯5*/1 F♯3*/2 C4/2 F♯4*/1 F5/1 G2/2 F5/1 E♭5*/1 A♭3/2 B♭4*/1 F♯♯4/1 C♭4/2 E♭♭5/1 B♭2*/2 " +
            "C7/1 B6/1 B♯3/2 E3/2 D4/1"
        assertEquals(expected.split(" "), names)
    }

    @Test
    fun showsANoteOfTwoVoicesOnce() {
        val note = TappedNote(60, "c", 0, 1, onLine = true)
        assertEquals(listOf(67, 60), inspectedNotes(listOf(note, note, note.copy(pitch = 67, step = "g"))).map { it.pitch })
    }

    @Test
    fun showsWholeOctavesAroundTheNotes() {
        assertEquals(48..72, keyboardRange(listOf(57, 66)))
        assertEquals(60..84, keyboardRange(listOf(60)))
        assertEquals(36..84, keyboardRange(listOf(40, 79)))
        assertEquals(21..36, keyboardRange(listOf(21)))
        assertEquals(84..108, keyboardRange(listOf(108)))
    }
}
