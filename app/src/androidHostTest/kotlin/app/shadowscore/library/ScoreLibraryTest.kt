package app.shadowscore.library

import kotlinx.coroutines.test.runTest
import kotlinx.io.files.Path
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ScoreLibraryTest {
    private val dir = Files.createTempDirectory("library").toFile()

    @AfterTest
    fun cleanUp() {
        dir.deleteRecursively()
    }

    private fun library() = ScoreLibrary(Path(dir.absolutePath))

    @Test
    fun importsAScoreAndKeepsItAfterARestart() = runTest {
        val library = library().apply { load() }
        val score = library.import(ImportedFile("minuet.musicxml", TestFiles.minuet()))
        assertEquals("Minuet in G", score.title)

        val reopened = library().apply { load() }
        assertEquals(listOf("Minuet in G"), reopened.entries.value.map { it.title })
        assertTrue(reopened.read(score.id).contains("<work-title>Minuet in G</work-title>"))
    }

    @Test
    fun turnsAnMxlFileIntoMusicXml() = runTest {
        val library = library().apply { load() }
        val score = library.import(ImportedFile("minuet.mxl", TestFiles.zip("minuet.xml" to TestFiles.minuet())))
        assertTrue(File(dir, score.file).readText().startsWith("<?xml"))
    }

    @Test
    fun refusesAFileThatIsntAScore() = runTest {
        val library = library().apply { load() }
        assertFailsWith<ScoreFileException> { library.import(ImportedFile("notes.txt", "hello".encodeToByteArray())) }
        assertEquals(emptyList(), library.entries.value)
    }

    @Test
    fun showsAScoreWhoseFileIsGoneAsBroken() = runTest {
        val library = library().apply { load() }
        val score = library.import(ImportedFile("minuet.musicxml", TestFiles.minuet()))
        File(dir, score.file).delete()

        val reopened = library().apply { load() }
        assertEquals(listOf(true), reopened.entries.value.map { it.broken })
        reopened.remove(score.id)
        assertEquals(emptyList(), reopened.entries.value)
    }

    @Test
    fun findsTheScoresAgainWhenTheIndexIsLost() = runTest {
        library().apply { load() }.import(ImportedFile("minuet.musicxml", TestFiles.minuet()))
        File(dir, "library.json").writeText("not json")

        val reopened = library().apply { load() }
        assertEquals(listOf("Minuet in G"), reopened.entries.value.map { it.title })
    }

    @Test
    fun remembersThePracticeTempoOfEachScore() = runTest {
        val library = library().apply { load() }
        val slow = library.import(ImportedFile("slow.musicxml", TestFiles.minuet()))
        library.import(ImportedFile("other.musicxml", TestFiles.minuet()))
        library.setTempo(slow.id, 80)
        assertEquals(listOf(80, null), library.entries.value.map { it.score.tempoPercent })

        val reopened = library().apply { load() }
        assertEquals(listOf(80, null), reopened.entries.value.map { it.score.tempoPercent })
    }

    @Test
    fun removesAScoreWithItsFileAndTempo() = runTest {
        val library = library().apply { load() }
        val removed = library.import(ImportedFile("removed.musicxml", TestFiles.minuet()))
        val kept = library.import(ImportedFile("kept.musicxml", TestFiles.minuet()))
        library.setTempo(removed.id, 80)
        library.remove(removed.id)
        assertEquals(listOf(kept), library.entries.value.map { it.score })
        assertEquals(setOf("library.json", kept.file), dir.list()?.toSet())
        assertFalse(File(dir, "library.json").readText().contains(removed.id))

        val reopened = library().apply { load() }
        assertEquals(listOf(kept), reopened.entries.value.map { it.score })
    }

    /** The file is a copy of what the app wrote before it had a practice tempo. */
    @Test
    fun opensTheLibraryOfVersion1() = runTest {
        val index = File(dir, "library.json").apply { writeBytes(TestFiles.file("library/version-1.json")) }
        File(dir, "d3928b6e9036c622.musicxml").writeBytes(TestFiles.minuet())
        File(dir, "c04d95a968f193eb.musicxml").writeBytes(TestFiles.file("coda.musicxml"))

        val library = library().apply { load() }
        val minuet = StoredScore(
            id = "d3928b6e9036c622",
            file = "d3928b6e9036c622.musicxml",
            fileName = "minuet.musicxml",
            title = "Minuet in G",
            composer = "Christian Petzold",
            key = "G major",
            time = "3/4",
            bars = 32,
        )
        val coda = StoredScore(
            id = "c04d95a968f193eb",
            file = "c04d95a968f193eb.musicxml",
            fileName = "coda.musicxml",
            title = "Endings and D.S. al Coda",
            time = "4/4",
            bars = 12,
        )
        assertEquals(listOf(minuet, coda).map { LibraryEntry(it, broken = false) }, library.entries.value)
        assertTrue(library.read(minuet.id).contains("<work-title>Minuet in G</work-title>"))

        library.setTempo(minuet.id, 75)
        assertTrue(index.readText().contains("\"version\": 2"))
        val reopened = library().apply { load() }
        assertEquals(listOf(minuet.copy(tempoPercent = 75), coda), reopened.entries.value.map { it.score })
    }
}
