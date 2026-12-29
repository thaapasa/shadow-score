package app.shadowscore.text

import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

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

    /** The name of a key that the library has saved in English, such as "G major". */
    fun keyName(english: String): String

    val pianoConnected: String
    val noPiano: String
    val back: String
    fun barOf(bar: Int, bars: Int): String
    val debugKeyboard: String
    val playNext: String
}
