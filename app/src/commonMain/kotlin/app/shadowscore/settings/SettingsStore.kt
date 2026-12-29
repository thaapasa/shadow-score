package app.shadowscore.settings

import app.shadowscore.text.Language
import app.shadowscore.writeTextAtomically
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.io.buffered
import kotlinx.io.files.FileSystem
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** The settings of the app. The [language] is null until the player picks one. */
@Serializable
data class Settings(val version: Int = 1, val language: Language? = null)

/**
 * The settings, saved in `settings.json` in [dir]. A missing or broken file gives the defaults.
 *
 * The constructor reads the file, so that the first frame already shows the right language.
 */
class SettingsStore(private val dir: Path, private val fileSystem: FileSystem = SystemFileSystem) {
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true; encodeDefaults = true }
    private val path = Path(dir, "settings.json")

    private val mutableSettings = MutableStateFlow(read())
    val settings: StateFlow<Settings> = mutableSettings.asStateFlow()

    fun setLanguage(language: Language) {
        val changed = mutableSettings.value.copy(language = language)
        fileSystem.createDirectories(dir)
        fileSystem.writeTextAtomically(path, json.encodeToString(changed))
        mutableSettings.value = changed
    }

    private fun read(): Settings = runCatching {
        json.decodeFromString<Settings>(fileSystem.source(path).buffered().use { it.readString() })
    }.getOrDefault(Settings())
}
