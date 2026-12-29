package app.shadowscore.player

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.shadowscore.engine.Judgment
import app.shadowscore.engine.ScoreEvent
import app.shadowscore.engine.ScoreNote
import app.shadowscore.engine.TempoMark
import app.shadowscore.engine.Verdict
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * The rendered score: the sheet music in line cards, the hit and miss colors, and the position
 * marker. It's a web page that runs Verovio (see `app/src/commonMain/web/score`), and each platform
 * shows the page in its own web view.
 *
 * @param judgments every verdict of the follower so far, oldest first. The follower can take back
 *   the latest ones.
 * @param position the index of the event that the marker shows: the one that the player is expected
 *   to play next, or the one that the playback plays.
 * @param sounding the IDs of the notes that the playback plays, to highlight.
 */
@Composable
expect fun ScoreView(
    musicXml: String,
    judgments: List<Judgment>,
    position: Int,
    sounding: List<String>,
    onMessage: (ScoreViewMessage) -> Unit,
    modifier: Modifier = Modifier,
)

/** A message from the score view page. */
sealed interface ScoreViewMessage {
    data object Ready : ScoreViewMessage

    /**
     * The page has rendered the score.
     *
     * @property lines the line index of each event.
     * @property tempos the tempos of the score in playing order, or an empty list if it has none.
     * @property tempoBeat how many quarter notes long the beat of the first tempo mark is, or null
     *   if the score doesn't print one.
     */
    data class Loaded(
        val events: List<ScoreEvent>,
        val lines: List<Int>,
        val bars: Int,
        val tempos: List<TempoMark> = emptyList(),
        val tempoBeat: Double? = null,
    ) : ScoreViewMessage

    data class Error(val message: String) : ScoreViewMessage

    /**
     * The player tapped a note.
     *
     * @property event the event to move to, or null if the tapped note is tied and no note comes after it.
     * @property bar the bar of the tapped note.
     * @property staves how many staves a line of the score has.
     * @property x the center of the tapped note head, in dp from the left edge of the score view.
     * @property notes the notes that start at the same time, and the tapped note.
     */
    data class TapNote(
        val event: Int?,
        val bar: Int,
        val staves: Int,
        val x: Float,
        val notes: List<TappedNote>,
    ) : ScoreViewMessage

    /**
     * The player tapped the score, but no note.
     *
     * @property event the first event of the tapped bar, or null if there is no event to move to.
     */
    data class TapBar(val event: Int?) : ScoreViewMessage
}

/**
 * A note at the place that the player tapped.
 *
 * @property pitch the MIDI note number that the player plays.
 * @property step the letter of the written note in English, from "a" to "g".
 * @property key the number of sharps in the key signature. Flats are negative.
 * @property staff the staff that the note is on, counted from 1 at the top.
 * @property onLine whether the note sits on a line of the staff, and not in a space.
 * @property held whether a tie holds the note from an earlier one, so that the player doesn't play it again.
 */
@Serializable
data class TappedNote(
    val pitch: Int,
    val step: String,
    val key: Int,
    val staff: Int,
    val onLine: Boolean,
    val held: Boolean = false,
)

/** Reads and writes the JSON messages between the app and the score view page. */
object ScoreViewProtocol {
    private val json = Json { ignoreUnknownKeys = true }

    @Serializable
    private data class Message(
        val type: String,
        val message: String? = null,
        val event: Int? = null,
        val bars: Int = 0,
        val events: List<Event> = emptyList(),
        val bar: Int = 1,
        val staves: Int = 1,
        val x: Float = 0f,
        val notes: List<TappedNote> = emptyList(),
        val tempos: List<Tempo> = emptyList(),
        val tempoBeat: Double? = null,
    )

    @Serializable
    private data class Event(val beat: Double, val bar: Int, val line: Int = 0, val notes: List<Note>)

    @Serializable
    private data class Note(val id: String, val pitch: Int, val beats: Double = 0.0)

    @Serializable
    private data class Tempo(val beat: Double, val bpm: Double)

    @Serializable
    private data class Mark(val id: String, val verdict: String)

    /** Reads a message from the page, or returns null if the app doesn't know it. */
    fun parse(text: String): ScoreViewMessage? {
        val message = runCatching { json.decodeFromString<Message>(text) }.getOrNull() ?: return null
        return when (message.type) {
            "ready" -> ScoreViewMessage.Ready
            "loaded" -> ScoreViewMessage.Loaded(
                events = message.events.map { event ->
                    val notes = event.notes.map { ScoreNote(it.id, it.pitch, it.beats) }
                    ScoreEvent(notes, beat = event.beat, bar = event.bar)
                },
                lines = message.events.map { it.line },
                bars = message.bars,
                tempos = message.tempos.map { TempoMark(it.beat, it.bpm) },
                tempoBeat = message.tempoBeat,
            )
            "error" -> ScoreViewMessage.Error(message.message ?: "")
            "tapNote" ->
                ScoreViewMessage.TapNote(message.event, message.bar, message.staves, message.x, message.notes)
            "tapBar" -> ScoreViewMessage.TapBar(message.event)
            else -> null
        }
    }

    /** The JavaScript that loads a score into the page. */
    fun load(musicXml: String) = "ScoreView.load(${json.encodeToString(musicXml)})"

    /** The JavaScript that colors the notes of [judgments]. */
    fun mark(judgments: List<Judgment>): String {
        val marks = judgments.map { Mark(it.noteId, if (it.verdict == Verdict.HIT) "hit" else "miss") }
        return "ScoreView.mark(${json.encodeToString(marks)})"
    }

    /**
     * The JavaScript that changes the colors on the page from the ones of [sent] to the ones of
     * [judgments], or null if they are the same. When the follower has taken back a verdict, one
     * script clears the colors and marks all the notes again, so that the page doesn't flicker.
     */
    fun updateMarks(sent: List<Judgment>, judgments: List<Judgment>): String? = when {
        judgments == sent -> null
        judgments.size > sent.size && judgments.subList(0, sent.size) == sent ->
            mark(judgments.subList(sent.size, judgments.size))
        else -> "ScoreView.clearMarks(); ${mark(judgments)}"
    }

    /** The JavaScript that highlights the notes that sound, and no others. */
    fun playing(sounding: List<String>) = "ScoreView.playing(${json.encodeToString(sounding)})"

    fun moveTo(position: Int) = "ScoreView.moveTo($position)"
}
