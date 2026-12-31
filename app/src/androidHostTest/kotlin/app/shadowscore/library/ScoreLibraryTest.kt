package app.shadowscore.library

import app.shadowscore.profiles.GUEST_ID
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
    fun remembersThePracticeTempoOfEachScoreAndProfile() = runTest {
        val library = library().apply { load() }
        val slow = library.import(ImportedFile("slow.musicxml", TestFiles.minuet()))
        library.import(ImportedFile("other.musicxml", TestFiles.minuet()))
        library.setTempo(slow.id, GUEST_ID, 80)
        library.setTempo(slow.id, "aino", 60)
        assertEquals(listOf(mapOf(GUEST_ID to 80, "aino" to 60), emptyMap()), library.entries.value.map { it.score.tempoPercents })

        val reopened = library().apply { load() }
        assertEquals(listOf(mapOf(GUEST_ID to 80, "aino" to 60), emptyMap()), reopened.entries.value.map { it.score.tempoPercents })
    }

    @Test
    fun removesAScoreWithItsFileAndTempos() = runTest {
        val library = library().apply { load() }
        val removed = library.import(ImportedFile("removed.musicxml", TestFiles.minuet()))
        val kept = library.import(ImportedFile("kept.musicxml", TestFiles.minuet()))
        library.setTempo(removed.id, GUEST_ID, 80)
        library.setTempo(removed.id, "aino", 60)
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

        library.setTempo(minuet.id, GUEST_ID, 75)
        assertTrue(index.readText().contains("\"version\": 3"))
        val reopened = library().apply { load() }
        assertEquals(listOf(minuet.copy(tempoPercents = mapOf(GUEST_ID to 75)), coda), reopened.entries.value.map { it.score })
    }

    /** The file is a copy of what the app wrote before it had profiles. */
    @Test
    fun givesTheTemposOfVersion2ToTheGuest() = runTest {
        val index = File(dir, "library.json").apply { writeBytes(TestFiles.file("library/version-2.json")) }
        File(dir, "5e7c93d1c9ea560e.musicxml").writeBytes(TestFiles.minuet())
        File(dir, "10f5958f1ca57100.musicxml").writeBytes(TestFiles.file("coda.musicxml"))

        val library = library().apply { load() }
        assertEquals(listOf("Minuet in G", "Endings and D.S. al Coda"), library.entries.value.map { it.title })
        assertEquals(listOf(mapOf(GUEST_ID to 80), emptyMap()), library.entries.value.map { it.score.tempoPercents })

        library.setTempo("10f5958f1ca57100", GUEST_ID, 90)
        assertTrue(index.readText().contains("\"version\": 3"))
        assertFalse(index.readText().contains("\"tempoPercent\""))
        val reopened = library().apply { load() }
        assertEquals(
            listOf(mapOf(GUEST_ID to 80), mapOf(GUEST_ID to 90)),
            reopened.entries.value.map { it.score.tempoPercents },
        )
    }

    @Test
    fun clearsTheTemposOfOneProfile() = runTest {
        val library = library().apply { load() }
        val score = library.import(ImportedFile("minuet.musicxml", TestFiles.minuet()))
        library.setTempo(score.id, GUEST_ID, 80)
        library.setTempo(score.id, "aino", 60)
        library.clearTempos("aino")
        assertEquals(mapOf(GUEST_ID to 80), library.entries.value.single().score.tempoPercents)

        val reopened = library().apply { load() }
        assertEquals(mapOf(GUEST_ID to 80), reopened.entries.value.single().score.tempoPercents)
    }
}
