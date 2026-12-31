package app.shadowscore.library

import app.shadowscore.profiles.GUEST_ID
import app.shadowscore.writeTextAtomically
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.io.buffered
import kotlinx.io.files.FileSystem
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readByteArray
import kotlinx.io.writeString
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** A score file that the player opened, before the app has read it. */
class ImportedFile(val name: String, val bytes: ByteArray)

/**
 * A score in the library, as the library index saves it.
 *
 * @property tempoPercents the practice tempo of each profile as a percentage of the written tempo, by
 *   the ID of the profile. A profile that hasn't changed the tempo isn't in the map.
 */
@Serializable
data class StoredScore(
    val id: String,
    val file: String,
    val fileName: String,
    val title: String? = null,
    val composer: String? = null,
    val key: String? = null,
    val time: String? = null,
    val bars: Int = 0,
    val tempoPercents: Map<String, Int> = emptyMap(),
)

/** One score of the library screen. A broken score has lost its file. */
data class LibraryEntry(val score: StoredScore, val broken: Boolean) {
    val id: String get() = score.id
    val title: String get() = score.title ?: score.fileName.substringBeforeLast('.')
}

/**
 * The contents of `library.json`. The first version of the file has no version number, so the
 * default must stay 1. Version 2 added one practice tempo per score, and version 3 replaced it with
 * [StoredScore.tempoPercents].
 */
@Serializable
private data class LibraryIndex(val version: Int = 1, val scores: List<StoredScore> = emptyList())

/** The practice tempos of version 2, from before the app had profiles. */
@Serializable
private data class Version2Index(val scores: List<Version2Tempo> = emptyList())

@Serializable
private data class Version2Tempo(val id: String, val tempoPercent: Int? = null)

/**
 * The imported scores. Each score is a MusicXML file in [dir], and `library.json` lists them with
 * their titles. If the index is lost, the library reads the score files again.
 */
class ScoreLibrary(private val dir: Path, private val fileSystem: FileSystem = SystemFileSystem) {
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }
    private val indexPath = Path(dir, "library.json")
    private val mutex = Mutex()
    private var scores = listOf<StoredScore>()

    private val mutableEntries = MutableStateFlow<List<LibraryEntry>>(emptyList())
    val entries: StateFlow<List<LibraryEntry>> = mutableEntries.asStateFlow()

    /** Reads the library from the disk. */
    suspend fun load() = io {
        fileSystem.createDirectories(dir)
        val indexed = readIndex()
        val files = fileSystem.list(dir).filter { it.name.endsWith(SCORE_EXTENSION) }
        val known = indexed.map { it.file }.toSet()
        val found = files.filter { it.name !in known }.mapNotNull { path ->
            runCatching {
                val xml = readText(path)
                storedScore(path.name.removeSuffix(SCORE_EXTENSION), path.name, path.name, scoreMetadata(xml))
            }.getOrNull()
        }
        scores = indexed + found
        if (found.isNotEmpty()) writeIndex()
        publish()
    }

    /**
     * Adds a score file to the library, and returns the new score.
     *
     * @throws ScoreFileException if the file isn't a MusicXML score.
     */
    suspend fun import(file: ImportedFile): StoredScore = io {
        val xml = readScoreFile(file.bytes)
        val metadata = scoreMetadata(xml)
        val id = newId()
        val score = storedScore(id, "$id$SCORE_EXTENSION", file.name, metadata)
        fileSystem.createDirectories(dir)
        fileSystem.sink(Path(dir, score.file)).buffered().use { it.writeString(xml) }
        scores = scores + score
        writeIndex()
        publish()
        score
    }

    /** Reads the MusicXML text of a score. */
    suspend fun read(id: String): String = io {
        val score = scores.first { it.id == id }
        readText(Path(dir, score.file))
    }

    /** Saves the practice tempo of a score for one profile, as a percentage of the written tempo. */
    suspend fun setTempo(id: String, profileId: String, percent: Int) = io {
        scores = scores.map {
            if (it.id == id) it.copy(tempoPercents = it.tempoPercents + (profileId to percent)) else it
        }
        writeIndex()
        publish()
    }

    /** Deletes the practice tempos of one profile. */
    suspend fun clearTempos(profileId: String) = io {
        scores = scores.map { it.copy(tempoPercents = it.tempoPercents - profileId) }
        writeIndex()
        publish()
    }

    suspend fun remove(id: String) = io {
        val score = scores.firstOrNull { it.id == id } ?: return@io
        val path = Path(dir, score.file)
        if (fileSystem.exists(path)) fileSystem.delete(path)
        scores = scores - score
        writeIndex()
        publish()
    }

    private suspend fun <T> io(block: suspend () -> T): T =
        withContext(Dispatchers.Default) { mutex.withLock { block() } }

    private fun publish() {
        mutableEntries.value = scores.map { LibraryEntry(it, broken = !fileSystem.exists(Path(dir, it.file))) }
    }

    private fun readIndex(): List<StoredScore> {
        if (!fileSystem.exists(indexPath)) return emptyList()
        return runCatching {
            val text = readText(indexPath)
            val index = json.decodeFromString<LibraryIndex>(text)
            if (index.version < 3) withGuestTempos(index.scores, text) else index.scores
        }.getOrDefault(emptyList())
    }

    /** Gives the practice tempos from before profiles to the guest. */
    private fun withGuestTempos(scores: List<StoredScore>, text: String): List<StoredScore> {
        val tempos = json.decodeFromString<Version2Index>(text).scores.associate { it.id to it.tempoPercent }
        return scores.map { score ->
            tempos[score.id]?.let { score.copy(tempoPercents = mapOf(GUEST_ID to it)) } ?: score
        }
    }

    private fun writeIndex() {
        fileSystem.writeTextAtomically(indexPath, json.encodeToString(LibraryIndex(INDEX_VERSION, scores)))
    }

    private fun readText(path: Path): String =
        decodeText(fileSystem.source(path).buffered().use { it.readByteArray() })

    private fun storedScore(id: String, file: String, fileName: String, metadata: ScoreMetadata) = StoredScore(
        id = id,
        file = file,
        fileName = fileName,
        title = metadata.title,
        composer = metadata.composer,
        key = metadata.key,
        time = metadata.time,
        bars = metadata.bars,
    )

    private fun newId(): String = Random.nextLong().toULong().toString(16).padStart(16, '0')

    private companion object {
        const val SCORE_EXTENSION = ".musicxml"
        const val INDEX_VERSION = 3
    }
}
