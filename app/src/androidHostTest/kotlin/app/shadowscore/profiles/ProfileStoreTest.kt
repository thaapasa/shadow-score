package app.shadowscore.profiles

import app.shadowscore.text.Language
import app.shadowscore.training.TrainingLevel
import app.shadowscore.training.TrainingResults
import kotlinx.io.files.Path
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProfileStoreTest {
    private val dir = Files.createTempDirectory("profiles").toFile()
    private val level = TrainingLevel.NOTES

    @AfterTest
    fun cleanUp() {
        dir.deleteRecursively()
    }

    private fun store() = ProfileStore(Path(dir.absolutePath))

    private fun folder(profile: Profile) = File(dir, "profiles/${profile.id}")

    private fun ProfileStore.language(id: String) = data(id).settings.settings.value.language

    private fun ProfileStore.highScore(id: String) = data(id).training.results.value.highScore(level)

    /** The files are what the app wrote before it had profiles. */
    @Test
    fun givesTheFilesFromBeforeProfilesToTheGuest() {
        File(dir, "settings.json").writeText("""{ "version": 1, "language": "fi" }""")
        File(dir, "training.json").writeText("""{ "version": 1, "highScores": { "${level.id}": 70 } }""")
        val store = store()
        assertEquals(ProfilesState(), store.state.value)
        assertEquals(GUEST_ID, store.state.value.currentId)
        assertEquals(Language.FINNISH, store.language(GUEST_ID))
        assertEquals(70, store.highScore(GUEST_ID))
    }

    @Test
    fun addsAProfileThatStartsEmptyAndIsInUse() {
        val store = store()
        store.data(GUEST_ID).training.record(level, 70)
        val aino = store.add("Aino", image = null, Language.FINNISH)

        for (opened in listOf(store, store())) {
            assertEquals(ProfilesState(listOf(aino), aino), opened.state.value)
            assertEquals(Language.FINNISH, opened.language(aino.id))
            assertNull(opened.highScore(aino.id))
            assertEquals(70, opened.highScore(GUEST_ID))
        }
    }

    @Test
    fun remembersTheProfileInUse() {
        val store = store()
        val aino = store.add("Aino", image = null, Language.FINNISH)
        val eino = store.add("Eino", image = null, Language.FINNISH)
        store.select(aino.id)
        assertEquals(aino, store().state.value.current)
        store.select(GUEST_ID)
        assertEquals(ProfilesState(listOf(aino, eino), null), store().state.value)
    }

    @Test
    fun keepsTheDataOfTheProfilesApart() {
        val store = store()
        val aino = store.add("Aino", image = null, Language.FINNISH)
        val eino = store.add("Eino", image = null, Language.FINNISH)
        store.data(aino.id).training.record(level, 80)
        store.data(eino.id).settings.setLanguage(Language.ENGLISH)

        for (opened in listOf(store, store())) {
            assertEquals(listOf(80, null, null), listOf(aino.id, eino.id, GUEST_ID).map { opened.highScore(it) })
            assertEquals(
                listOf(Language.FINNISH, Language.ENGLISH, null),
                listOf(aino.id, eino.id, GUEST_ID).map { opened.language(it) },
            )
        }
    }

    @Test
    fun renamesAProfile() {
        val store = store()
        val aino = store.add("Aino", image = null, Language.FINNISH)
        val eino = store.add("Eino", image = null, Language.FINNISH)
        store.update(aino.id, "Aino A.", ImageChange.Keep)
        val renamed = aino.copy(name = "Aino A.")
        assertEquals(ProfilesState(listOf(renamed, eino), eino), store().state.value)
        store.select(aino.id)
        store.update(aino.id, "Aino", ImageChange.Keep)
        assertEquals(ProfilesState(listOf(aino, eino), aino), store().state.value)
    }

    @Test
    fun switchesToTheGuestWhenTheProfileInUseIsRemoved() {
        val store = store()
        store.data(GUEST_ID).settings.setLanguage(Language.ENGLISH)
        store.data(GUEST_ID).training.record(level, 70)
        val aino = store.add("Aino", byteArrayOf(1), Language.FINNISH)
        store.data(aino.id).training.record(level, 80)
        store.remove(aino.id)

        assertFalse(folder(aino).exists())
        for (opened in listOf(store, store())) {
            assertEquals(ProfilesState(), opened.state.value)
            assertEquals(Language.ENGLISH, opened.language(GUEST_ID))
            assertEquals(70, opened.highScore(GUEST_ID))
        }
    }

    @Test
    fun keepsTheProfileInUseWhenAnotherOneIsRemoved() {
        val store = store()
        val aino = store.add("Aino", image = null, Language.FINNISH)
        val eino = store.add("Eino", image = null, Language.FINNISH)
        store.remove(aino.id)
        assertEquals(ProfilesState(listOf(eino), eino), store().state.value)
    }

    @Test
    fun changesAndRemovesTheImage() {
        val store = store()
        val aino = store.add("Aino", byteArrayOf(1), Language.FINNISH)
        assertContentEquals(byteArrayOf(1), store.image(aino))

        store.update(aino.id, "Aino", ImageChange.Set(byteArrayOf(2)))
        val changed = store().state.value.current!!
        assertNotEquals(aino.image, changed.image)
        assertContentEquals(byteArrayOf(2), store.image(changed))
        assertNull(store.image(aino))

        store.update(aino.id, "Aino", ImageChange.Remove)
        assertEquals(aino.copy(image = null), store().state.value.current)
        assertEquals(listOf("settings.json"), folder(aino).list()?.toList())
    }

    @Test
    fun clearsOnlyTheResults() {
        val store = store()
        store.data(GUEST_ID).settings.setLanguage(Language.FINNISH)
        val aino = store.add("Aino", byteArrayOf(1), Language.ENGLISH)
        for (id in listOf(GUEST_ID, aino.id)) {
            val results = store.data(id).training.results
            store.data(id).training.record(level, 80)
            store.data(id).training.clear()
            assertEquals(TrainingResults(), results.value)
            assertNull(store().highScore(id))
        }
        assertEquals(aino, store().state.value.current)
        assertTrue(store().image(aino) != null)
        assertEquals(Language.FINNISH, store().language(GUEST_ID))
        assertEquals(Language.ENGLISH, store().language(aino.id))
    }

    @Test
    fun startsWithTheGuestWhenTheFileIsBroken() {
        store().add("Aino", image = null, Language.FINNISH)
        File(dir, "profiles.json").writeText("not json")
        assertEquals(ProfilesState(), store().state.value)
    }
}
