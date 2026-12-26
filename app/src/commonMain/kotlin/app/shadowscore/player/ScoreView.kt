package app.shadowscore.player

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.shadowscore.engine.Judgment
import app.shadowscore.engine.ScoreEvent
import app.shadowscore.engine.ScoreNote
import app.shadowscore.engine.Verdict
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * The rendered score: the sheet music in line cards, the hit and miss colors, and the position
 * marker. It's a web page that runs Verovio (see `app/src/commonMain/web/score`), and each platform
 * shows the page in its own web view.
 *
 * @param judgments every verdict of the follower so far, oldest first. The view colors the notes
 *   that are new since the last call, and starts over when the list gets shorter.
 * @param position the index of the event that the player is expected to play next.
 */
@Composable
expect fun ScoreView(
    musicXml: String,
    judgments: List<Judgment>,
    position: Int,
    onMessage: (ScoreViewMessage) -> Unit,
    modifier: Modifier = Modifier,
)

/** A message from the score view page. */
sealed interface ScoreViewMessage {
    data object Ready : ScoreViewMessage

    /** The page has rendered the score. [lines] holds the line index of each event. */
    data class Loaded(val events: List<ScoreEvent>, val lines: List<Int>, val bars: Int) : ScoreViewMessage

    data class Error(val message: String) : ScoreViewMessage

    /** The player tapped a line. [event] is the first event of that line. */
    data class TapLine(val event: Int) : ScoreViewMessage
}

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
    )

    @Serializable
    private data class Event(val beat: Double, val bar: Int, val line: Int = 0, val notes: List<Note>)

    @Serializable
    private data class Note(val id: String, val pitch: Int)

    @Serializable
    private data class Mark(val id: String, val verdict: String)

    /** Reads a message from the page, or returns null if the app doesn't know it. */
    fun parse(text: String): ScoreViewMessage? {
        val message = runCatching { json.decodeFromString<Message>(text) }.getOrNull() ?: return null
        return when (message.type) {
            "ready" -> ScoreViewMessage.Ready
            "loaded" -> ScoreViewMessage.Loaded(
                events = message.events.map { event ->
                    ScoreEvent(event.notes.map { ScoreNote(it.id, it.pitch) }, beat = event.beat, bar = event.bar)
                },
                lines = message.events.map { it.line },
                bars = message.bars,
            )
            "error" -> ScoreViewMessage.Error(message.message ?: "")
            "tapLine" -> message.event?.let { ScoreViewMessage.TapLine(it) }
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

    fun clearMarks() = "ScoreView.clearMarks()"

    fun moveTo(position: Int) = "ScoreView.moveTo($position)"
}
