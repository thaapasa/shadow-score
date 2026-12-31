package app.shadowscore.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import app.shadowscore.engine.Judgment
import app.shadowscore.engine.ScoreEvent
import app.shadowscore.engine.ScoreNote
import app.shadowscore.engine.TempoMark
import app.shadowscore.engine.Verdict
import app.shadowscore.text.LocalTexts
import app.shadowscore.theme.Colors
import app.shadowscore.ui.LoadingIndicator
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt

/**
 * The rendered score: the sheet music in line cards, the hit and miss colors, and the position
 * marker. It's a web page that runs Verovio (see `app/src/commonMain/web/score`), in the web view that
 * the app keeps for all scores. Until the page shows the score, a loading indicator covers it.
 *
 * @param musicXml the score, or null while the app reads the file.
 * @param judgments every verdict so far, oldest first. The follower can take back the latest ones,
 *   and so can a round of the training.
 * @param position the index of the event that the marker shows: the one that the player is expected
 *   to play next, or the one that the playback plays.
 * @param sounding the IDs of the notes that the playback plays, to highlight.
 * @param layout how to lay out the score.
 */
@Composable
fun ScoreView(
    webView: ScoreWebView,
    musicXml: String?,
    judgments: List<Judgment>,
    position: Int,
    sounding: List<String>,
    onMessage: (ScoreViewMessage) -> Unit,
    modifier: Modifier = Modifier,
    layout: ScoreLayout = ScoreLayout.SCORE,
) {
    val currentOnMessage by rememberUpdatedState(onMessage)
    val density = LocalDensity.current.density
    var size by remember { mutableStateOf(IntSize.Zero) }
    var loaded by remember { mutableStateOf(false) }
    val sent = remember { SentState() }

    Box(modifier.onSizeChanged { size = it }) {
        webView.Content(Modifier.fillMaxSize())
        if (!loaded) {
            Box(Modifier.fillMaxSize().background(Colors.cardsPage), contentAlignment = Alignment.Center) {
                LoadingIndicator(LocalTexts.current.openingScore)
            }
        }
    }

    DisposableEffect(webView) {
        onDispose { webView.clear() }
    }

    LaunchedEffect(webView) { webView.start() }

    // The page sizes the score to the screen, so it needs the size first. Later size changes reach
    // the page on their own.
    val hasSize = size != IntSize.Zero
    LaunchedEffect(webView, webView.readyPage, musicXml, hasSize) {
        loaded = false
        if (webView.readyPage == null || musicXml == null || !hasSize) return@LaunchedEffect
        sent.reset()
        val width = (size.width / density).roundToInt()
        val height = (size.height / density).roundToInt()
        webView.load(musicXml, width, height, layout) { message ->
            if (message is ScoreViewMessage.Loaded) loaded = true
            currentOnMessage(message)
        }
    }

    LaunchedEffect(webView, loaded, judgments, position, sounding) {
        if (!loaded) return@LaunchedEffect
        ScoreViewProtocol.updateMarks(sent.judgments, judgments)?.let(webView::run)
        sent.judgments = judgments
        if (position != sent.position) {
            webView.run(ScoreViewProtocol.moveTo(position))
            sent.position = position
        }
        if (sounding != sent.sounding) {
            webView.run(ScoreViewProtocol.playing(sounding))
            sent.sounding = sounding
        }
    }
}

/** How the page lays out a score. The page knows each layout by its [id]. */
enum class ScoreLayout(val id: String) {
    /** The lines break where they fit, and about three of them fit on the screen. */
    SCORE("score"),

    /** A round of the training: the lines break where the file says, and two of them fill the screen. */
    ROUND("round"),
}

/** What the app has already sent to the page. */
private class SentState {
    var judgments = emptyList<Judgment>()
    var position = 0
    var sounding = emptyList<String>()

    fun reset() {
        judgments = emptyList()
        position = 0
        sounding = emptyList()
    }
}

/**
 * A message from the score view page.
 *
 * @property load the number of the load that the message belongs to, or 0 if it belongs to none.
 */
data class PageMessage(val load: Int, val content: ScoreViewMessage)

/** What a message from the score view page says. */
sealed interface ScoreViewMessage {
    /** Verovio has started, so the page can load a score. */
    data object Ready : ScoreViewMessage

    /** The page took [ms] milliseconds for a step of the start or of a load. */
    data class Timing(val step: String, val ms: Int) : ScoreViewMessage

    /**
     * The page shows the score.
     *
     * @property lines the line index of each event.
     * @property barStarts where the bars start, in quarter notes and in playing order.
     * @property tempos the tempos of the score in playing order, or an empty list if it has none.
     * @property tempoBeat how many quarter notes long the beat of the first tempo mark is, or null
     *   if the score doesn't print one.
     */
    data class Loaded(
        val events: List<ScoreEvent>,
        val lines: List<Int>,
        val bars: Int,
        val barStarts: List<Double> = emptyList(),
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
        val load: Int = 0,
        val step: String = "",
        val ms: Int = 0,
        val message: String? = null,
        val event: Int? = null,
        val bars: Int = 0,
        val events: List<Event> = emptyList(),
        val bar: Int = 1,
        val staves: Int = 1,
        val x: Float = 0f,
        val notes: List<TappedNote> = emptyList(),
        val barStarts: List<Double> = emptyList(),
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
    fun parse(text: String): PageMessage? {
        val message = runCatching { json.decodeFromString<Message>(text) }.getOrNull() ?: return null
        val content = when (message.type) {
            "ready" -> ScoreViewMessage.Ready
            "timing" -> ScoreViewMessage.Timing(message.step, message.ms)
            "loaded" -> ScoreViewMessage.Loaded(
                events = message.events.map { event ->
                    val notes = event.notes.map { ScoreNote(it.id, it.pitch, it.beats) }
                    ScoreEvent(notes, beat = event.beat, bar = event.bar)
                },
                lines = message.events.map { it.line },
                bars = message.bars,
                barStarts = message.barStarts,
                tempos = message.tempos.map { TempoMark(it.beat, it.bpm) },
                tempoBeat = message.tempoBeat,
            )
            "error" -> ScoreViewMessage.Error(message.message ?: "")
            "tapNote" ->
                ScoreViewMessage.TapNote(message.event, message.bar, message.staves, message.x, message.notes)
            "tapBar" -> ScoreViewMessage.TapBar(message.event)
            else -> return null
        }
        return PageMessage(message.load, content)
    }

    /**
     * The JavaScript that loads a score into the page.
     *
     * @param number the number that the messages about this score get.
     * @param width the width of the web view in dp, which are the pixels of the page.
     * @param height the height of the web view in dp.
     */
    fun load(number: Int, musicXml: String, width: Int, height: Int, layout: ScoreLayout) =
        "ScoreView.load($number, ${json.encodeToString(musicXml)}, $width, $height, \"${layout.id}\")"

    /** The JavaScript that removes the score from the page. */
    fun clear() = "ScoreView.clear()"

    /** The JavaScript that colors the notes of [judgments]. */
    fun mark(judgments: List<Judgment>): String {
        val marks = judgments.map { Mark(it.noteId, if (it.verdict == Verdict.HIT) "hit" else "miss") }
        return "ScoreView.mark(${json.encodeToString(marks)})"
    }

    /**
     * The JavaScript that changes the colors on the page from the ones of [sent] to the ones of
     * [judgments], or null if they are the same. When a verdict has been taken back, one script clears
     * the colors and marks all the notes again, so that the page doesn't flicker.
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
