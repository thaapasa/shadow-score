package app.shadowscore.training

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

/**
 * The saved results of the training.
 *
 * @property highScores the best percentage of each level, by the ID of the level.
 */
@Serializable
data class TrainingResults(val version: Int = 1, val highScores: Map<String, Int> = emptyMap()) {
    fun highScore(level: TrainingLevel): Int? = highScores[level.id]
}

/** The results of the training, saved in `training.json` in [dir]. A missing or broken file gives no results. */
class TrainingStore(private val dir: Path, private val fileSystem: FileSystem = SystemFileSystem) {
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true; encodeDefaults = true }
    private val path = Path(dir, "training.json")

    private val mutableResults = MutableStateFlow(read())
    val results: StateFlow<TrainingResults> = mutableResults.asStateFlow()

    /** Saves the score of a round if it's the best one of the level. Returns whether it is. */
    fun record(level: TrainingLevel, percent: Int): Boolean {
        val old = mutableResults.value
        if (percent <= (old.highScore(level) ?: -1)) return false
        val changed = old.copy(highScores = old.highScores + (level.id to percent))
        fileSystem.createDirectories(dir)
        fileSystem.writeTextAtomically(path, json.encodeToString(changed))
        mutableResults.value = changed
        return true
    }

    /** Deletes the results. */
    fun clear() {
        fileSystem.delete(path, mustExist = false)
        mutableResults.value = TrainingResults()
    }

    private fun read(): TrainingResults = runCatching {
        json.decodeFromString<TrainingResults>(fileSystem.source(path).buffered().use { it.readString() })
    }.getOrDefault(TrainingResults())
}
