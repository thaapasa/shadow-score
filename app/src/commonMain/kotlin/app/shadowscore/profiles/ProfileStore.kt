package app.shadowscore.profiles

import app.shadowscore.settings.SettingsStore
import app.shadowscore.text.Language
import app.shadowscore.training.TrainingStore
import app.shadowscore.writeTextAtomically
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.io.buffered
import kotlinx.io.files.FileSystem
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readByteArray
import kotlinx.io.readString
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** The ID of the guest profile, which always exists. It is in saved files, so it can't change. */
const val GUEST_ID = "guest"

/**
 * A profile that the player has added.
 *
 * @property image the name of the image file in the folder of the profile, or null if the profile has
 *   no image. A changed image gets a new name, so the name can be the key of a cache.
 */
@Serializable
data class Profile(val id: String, val name: String, val image: String? = null)

/**
 * The profiles that the player has added, and the one in use.
 *
 * @property current the profile in use, or null for the guest.
 */
data class ProfilesState(val profiles: List<Profile> = emptyList(), val current: Profile? = null) {
    val currentId: String get() = current?.id ?: GUEST_ID
}

/** What the app saves for one profile, apart from the practice tempos, which are in the library. */
class ProfileData(val settings: SettingsStore, val training: TrainingStore)

/** What happens to the image of a profile when the player saves the profile. */
sealed interface ImageChange {
    data object Keep : ImageChange
    data object Remove : ImageChange
    class Set(val bytes: ByteArray) : ImageChange
}

/** The contents of `profiles.json`. The guest isn't in the list. */
@Serializable
private data class ProfilesFile(
    val version: Int = 1,
    val current: String = GUEST_ID,
    val profiles: List<Profile> = emptyList(),
)

/**
 * The profiles, saved in `profiles.json` in [dir]. A missing or broken file gives only the guest.
 *
 * The files of the guest are in [dir] itself, where the app saved them before it had profiles. Each
 * other profile has a folder of its own.
 */
class ProfileStore(private val dir: Path, private val fileSystem: FileSystem = SystemFileSystem) {
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true; encodeDefaults = true }
    private val path = Path(dir, "profiles.json")
    private val data = mutableMapOf<String, ProfileData>()

    private val mutableState = MutableStateFlow(read())
    val state: StateFlow<ProfilesState> = mutableState.asStateFlow()

    /** The saved data of a profile. Every call with the same ID gives the same stores. */
    fun data(id: String): ProfileData = data.getOrPut(id) {
        ProfileData(SettingsStore(folder(id), fileSystem), TrainingStore(folder(id), fileSystem))
    }

    /** Adds a profile and switches to it. */
    fun add(name: String, image: ByteArray?, language: Language): Profile {
        val id = newId()
        // The profile goes to the list last, so that a crash can't leave a profile without its data.
        data(id).settings.setLanguage(language)
        val profile = Profile(id, name, image?.let { writeImage(id, it) })
        save(ProfilesState(state.value.profiles + profile, profile))
        return profile
    }

    fun update(id: String, name: String, image: ImageChange) {
        val old = state.value.profiles.first { it.id == id }
        val changed = old.copy(
            name = name,
            image = when (image) {
                ImageChange.Keep -> old.image
                ImageChange.Remove -> null
                is ImageChange.Set -> writeImage(id, image.bytes)
            },
        )
        val profiles = state.value.profiles.map { if (it.id == id) changed else it }
        save(ProfilesState(profiles, profiles.firstOrNull { it.id == state.value.currentId }))
        if (old.image != null && old.image != changed.image) {
            fileSystem.delete(Path(folder(id), old.image), mustExist = false)
        }
    }

    /** Switches to a profile. The ID is that of a profile in the list, or [GUEST_ID]. */
    fun select(id: String) {
        save(state.value.copy(current = state.value.profiles.firstOrNull { it.id == id }))
    }

    /** Removes a profile with its data. If it is in use, the guest is in use after it. */
    fun remove(id: String) {
        val old = state.value
        val profile = old.profiles.first { it.id == id }
        save(ProfilesState(old.profiles - profile, old.current.takeIf { it != profile }))
        data.remove(id)
        fileSystem.list(folder(id)).forEach { fileSystem.delete(it) }
        fileSystem.delete(folder(id))
    }

    /** Reads the image of a profile. Returns null if the profile has no image, or if its file is missing. */
    fun image(profile: Profile): ByteArray? = profile.image?.let { name ->
        runCatching {
            fileSystem.source(Path(folder(profile.id), name)).buffered().use { it.readByteArray() }
        }.getOrNull()
    }

    private fun folder(id: String) = if (id == GUEST_ID) dir else Path(dir, "profiles", id)

    private fun writeImage(id: String, bytes: ByteArray): String {
        val name = "image-${newId()}.png"
        fileSystem.createDirectories(folder(id))
        fileSystem.sink(Path(folder(id), name)).buffered().use { it.write(bytes) }
        return name
    }

    private fun save(changed: ProfilesState) {
        fileSystem.createDirectories(dir)
        val file = ProfilesFile(current = changed.currentId, profiles = changed.profiles)
        fileSystem.writeTextAtomically(path, json.encodeToString(file))
        mutableState.value = changed
    }

    private fun read(): ProfilesState = runCatching {
        val file = json.decodeFromString<ProfilesFile>(fileSystem.source(path).buffered().use { it.readString() })
        ProfilesState(file.profiles, file.profiles.firstOrNull { it.id == file.current })
    }.getOrDefault(ProfilesState())

    private fun newId(): String = Random.nextLong().toULong().toString(16).padStart(16, '0')
}
