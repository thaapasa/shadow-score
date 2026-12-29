package app.shadowscore.settings

import app.shadowscore.text.Language
import kotlinx.io.files.Path
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsStoreTest {
    private val dir = Files.createTempDirectory("settings").toFile()

    @AfterTest
    fun cleanUp() {
        dir.deleteRecursively()
    }

    private fun store() = SettingsStore(Path(dir.absolutePath))

    @Test
    fun remembersTheLanguage() {
        assertEquals(null, store().settings.value.language)
        store().setLanguage(Language.FINNISH)
        assertEquals(Language.FINNISH, store().settings.value.language)
    }

    @Test
    fun startsOverWhenTheFileIsBroken() {
        File(dir, "settings.json").writeText("not json")
        assertEquals(Settings(), store().settings.value)
        store().setLanguage(Language.ENGLISH)
        assertEquals(Language.ENGLISH, store().settings.value.language)
    }
}
