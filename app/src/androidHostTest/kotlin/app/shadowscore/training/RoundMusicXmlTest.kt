package app.shadowscore.training

import app.shadowscore.library.TestFiles
import app.shadowscore.music.KeySignature
import app.shadowscore.music.WrittenNote
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class RoundMusicXmlTest {
    /** Items for each hand and for both, chords, a second, and accidentals, in D major on two lines. */
    private val round = RoundMusic(
        KeySignature(2),
        listOf(Staff.TREBLE, Staff.BASS),
        listOf(
            item(right = "f#4"),
            item(right = "f4"),
            item(right = "f4"),
            item(right = "f#4"),
            item(left = "g#2"),
            item(left = "g2"),
            item(right = "f#4 a4 d5", left = "d3"),
            item(right = "e4 f#4"),
            item(left = "c#3 e3 a3"),
            item(right = "c4", left = "b3"),
            item(right = "c#4"),
            item(left = "c4"),
        ),
    )

    /**
     * Verovio reads the same file, and `testdata/training.events.txt` has what it finds. After a change
     * in the writer, copy the file that a failed test leaves in `app/build`, and run
     * `mise run testdata`.
     */
    @Test
    fun writesTheTestScore() {
        val written = roundMusicXml(round)
        val expected = TestFiles.file("training.musicxml").decodeToString()
        if (written != expected) File("build/training.musicxml").writeText(written)
        assertEquals(expected, written)
    }

    @Test
    fun givesOneEventForEachItem() {
        val events = TestFiles.file("training.events.txt").decodeToString().trim().lines().map { line ->
            line.split(" ").drop(2).map { it.substringBefore(":").toInt() }.sorted()
        }
        assertEquals(round.items.map { it.pitches }, events)
    }

    private fun item(right: String = "", left: String = "") = Item(notes(right), notes(left))

    private fun notes(names: String) = names.split(" ").filter { it.isNotEmpty() }.map {
        WrittenNote(it.first(), if ('#' in it) 1 else 0, it.last().digitToInt())
    }
}
