package app.shadowscore.library

import kotlinx.coroutines.test.runTest
import kotlinx.io.files.Path
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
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
}
