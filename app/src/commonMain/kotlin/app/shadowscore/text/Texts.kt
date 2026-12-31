package app.shadowscore.text

import androidx.compose.runtime.staticCompositionLocalOf
import app.shadowscore.music.KeySignature
import app.shadowscore.music.WrittenNote
import app.shadowscore.training.TrainingLevel
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Duration

/** A language of the app. The language switch shows each [label] in its own language. */
@Serializable
enum class Language(val label: String) {
    @SerialName("fi")
    FINNISH("Suomi"),

    @SerialName("en")
    ENGLISH("English"),
    ;

    val texts: Texts
        get() = when (this) {
            FINNISH -> FinnishTexts
            ENGLISH -> EnglishTexts
        }

    companion object {
        /** The language to use until the player picks one. [code] is the language of the device, such as "fi". */
        fun ofDevice(code: String): Language = if (code == "fi") FINNISH else ENGLISH
    }
}

/** The texts of the current language. */
val LocalTexts = staticCompositionLocalOf<Texts> { EnglishTexts }

/**
 * All texts of the app in one language.
 *
 * They are code instead of string resources, because Compose resources follow the language of the
 * device, and because the hints of the note inspector need grammar that differs by language.
 */
interface Texts {
    val scores: String
    fun scoresCount(count: Int): String
    val noScores: String
    val importScore: String
    fun bars(count: Int): String
    val cantReadFile: String
    fun cantReadFile(name: String): String
    val remove: String

    /** Describes the button that removes the score with the given [title] to a screen reader. */
    fun removeScore(title: String): String

    /** Asks whether to remove the score with the given [title]. */
    fun removeQuestion(title: String): String
    val removeDetails: String
    val cancel: String

    val profiles: String

    /** The name of the profile that is in use until the player picks another one. */
    val guest: String

    /**
     * Describes the profile icon to a screen reader. The name comes after a colon, because Finnish
     * would inflect it in a sentence.
     */
    fun profileOf(name: String): String
    val addProfile: String
    val editProfile: String

    /** Describes the button that edits the profile with the given [name] to a screen reader. */
    fun editProfileOf(name: String): String

    /** The label of the name field of a profile. */
    val name: String
    val save: String
    val chooseImage: String
    val changeImage: String
    val removeImage: String
    val cantOpenImage: String
    val removeProfile: String
    val removeProfileDetails: String
    val clearData: String

    /** Asks whether to clear the data of the profile with the given [name]. */
    fun clearQuestion(name: String): String
    val clearDetails: String

    /** Like [clearDetails], for the guest, which has no name or image of its own. */
    val clearGuestDetails: String
    val clear: String

    /** The name of a key that the library has saved in English, such as "G major". */
    fun keyName(english: String): String

    val pianoConnected: String
    val noPiano: String
    val back: String

    /** Describes the loading indicator to a screen reader. */
    val openingScore: String
    fun barOf(bar: Int, bars: Int): String
    val startPlayback: String
    val stopPlayback: String
    val startMetronome: String
    val stopMetronome: String
    val slower: String
    val faster: String

    /** The practice tempo as a percentage of the written tempo, which is [bpm]. */
    fun percentOf(percent: Int, bpm: Int): String
    val bpm: String
    val debugKeyboard: String
    val playNext: String

    /** The title of the note inspector. [count] is 0 if the player tapped a tied note and no other note starts there. */
    fun notesToPlay(count: Int): String
    fun bar(bar: Int): String
    val close: String
    val leftHand: String
    val rightHand: String

    /** The name of a note without its octave, such as "F♯". */
    fun noteName(step: Char, alteration: Int): String

    /** The name of a note with its octave, such as "F♯4". */
    fun noteName(note: WrittenNote): String

    /** The name of the octave with the given English number. Middle C starts octave 4. */
    fun octaveName(octave: Int): String

    /** Explains why the player plays [note] and not the note of its line or space on the staff. */
    fun keyHint(note: WrittenNote, onLine: Boolean): String

    /** Tells the player that a tie holds the note. */
    val heldHint: String

    /** Names the key signature and what it changes. */
    fun keySignature(key: KeySignature): String

    val training: String
    val levels: String
    fun level(number: Int): String
    fun levelName(level: TrainingLevel): String

    /** How many sharps or flats the key signatures of a level have. */
    fun levelKeys(signs: IntRange): String
    fun percent(percent: Int): String
    fun highScore(percent: Int): String
    val newHighScore: String
    val noHighScore: String
    val mastered: String

    /** How far a round is: the item to play, and the number of items. */
    fun itemOf(item: Int, items: Int): String
    fun mistakes(count: Int): String

    /** The average time for an item, in seconds with one decimal. */
    fun timePerItem(time: Duration): String
    val playAgain: String
    val nextLevel: String
    val cantShowRound: String
}

/** The time in seconds with one decimal, such as "2.4". */
internal fun seconds(time: Duration, decimalSeparator: Char): String {
    val tenths = (time.inWholeMilliseconds + 50) / 100
    return "${tenths / 10}$decimalSeparator${tenths % 10}"
}
