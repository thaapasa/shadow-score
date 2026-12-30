package app.shadowscore.training

import kotlinx.io.files.Path
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TrainingStoreTest {
    private val dir = Files.createTempDirectory("training").toFile()

    @AfterTest
    fun cleanUp() {
        dir.deleteRecursively()
    }

    private fun store() = TrainingStore(Path(dir.absolutePath))

    private fun highScore(level: TrainingLevel) = store().results.value.highScore(level)

    @Test
    fun keepsTheBestScoreOfEachLevel() {
        assertNull(highScore(TrainingLevel.NOTES))
        assertTrue(store().record(TrainingLevel.NOTES, 70))
        assertFalse(store().record(TrainingLevel.NOTES, 60))
        assertFalse(store().record(TrainingLevel.NOTES, 70))
        assertEquals(70, highScore(TrainingLevel.NOTES))
        assertTrue(store().record(TrainingLevel.NOTES, 80))
        assertEquals(80, highScore(TrainingLevel.NOTES))
        assertNull(highScore(TrainingLevel.CHORDS))
    }

    @Test
    fun startsOverWhenTheFileIsBroken() {
        File(dir, "training.json").writeText("not json")
        assertNull(highScore(TrainingLevel.NOTES))
        assertTrue(store().record(TrainingLevel.NOTES, 50))
        assertEquals(50, highScore(TrainingLevel.NOTES))
    }

    /** The saved high scores need the IDs to stay the same. */
    @Test
    fun givesEachLevelItsOwnId() {
        assertEquals(TrainingLevel.entries.size, TrainingLevel.entries.map { it.id }.toSet().size)
    }
}
