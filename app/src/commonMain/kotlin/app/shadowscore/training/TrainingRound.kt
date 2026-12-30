package app.shadowscore.training

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.shadowscore.engine.Judgment
import app.shadowscore.engine.ScoreEvent
import app.shadowscore.engine.Verdict
import kotlin.math.floor
import kotlin.time.Duration
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * How a round went.
 *
 * @property averageTime the average time of the items after the first one, which isn't timed.
 */
data class RoundScore(val percent: Int, val mistakes: Int, val averageTime: Duration)

/**
 * One round of training: it waits until the player holds all the notes of an item, and moves to the
 * next one.
 *
 * @param events the items, as the score view reads them from the rendered round.
 * @param target the time for an item that gives the full speed.
 */
class TrainingRound(
    private val events: List<ScoreEvent>,
    private val target: Duration,
    private val timeSource: TimeSource = TimeSource.Monotonic,
) {
    /** The index of the item to play. At the end of the round, the number of items. */
    var position by mutableIntStateOf(0)
        private set

    /** The mistakes of the whole round. */
    var mistakes by mutableIntStateOf(0)
        private set

    /** The colors of the notes: the finished items, and the notes of the current one that show something. */
    var judgments by mutableStateOf(emptyList<Judgment>())
        private set

    /** The score, or null until the player has finished the last item. */
    var score by mutableStateOf<RoundScore?>(null)
        private set

    /**
     * The pitches of the current item that the player has pressed during it and still holds. A key held
     * from the item before isn't here, so the player has to press it again.
     */
    private val held = mutableSetOf<Int>()
    private var finished = emptyList<Judgment>()

    /** Whether the notes that the player doesn't hold show as missed. */
    private var showsMistake = false
    private var itemMistakes = 0
    private var mistakeStart: TimeMark? = null
    private var lastWrongKey: TimeMark? = null
    private val lookedAt = mutableSetOf<Int>()
    private var itemStart: TimeMark? = null
    private val times = mutableListOf<Duration>()
    private var points = 0.0

    /** The pitches of the current item, for the debug keyboard. */
    fun expectedPitches(): List<Int> = events.getOrNull(position)?.notes?.map { it.pitch }?.distinct() ?: emptyList()

    fun press(pitch: Int) {
        val expected = expectedPitches()
        if (expected.isEmpty()) return
        if (pitch in expected) {
            held += pitch
            // The keys of a misread chord arrive one by one. A right one among them doesn't hide the
            // mistake, because the color would show for only a few milliseconds.
            if (!isWithinMistakeWindow(lastWrongKey)) showsMistake = false
            if (held.size == expected.size) finishItem()
        } else {
            showsMistake = true
            lastWrongKey = timeSource.markNow()
            if (!isWithinMistakeWindow(mistakeStart)) {
                mistakeStart = timeSource.markNow()
                mistakes++
                itemMistakes++
            }
        }
        showNotes()
    }

    private fun isWithinMistakeWindow(start: TimeMark?) = start != null && start.elapsedNow() <= MISTAKE_WINDOW

    fun release(pitch: Int) {
        if (held.remove(pitch)) showNotes()
    }

    /** Releases all the keys, such as when the piano disconnects and can't tell about them. */
    fun releaseAll() {
        held.clear()
        showNotes()
    }

    /** The player has opened the item at [index] in the note inspector, which shows the answer. */
    fun lookAt(index: Int) {
        if (index >= position) lookedAt += index
    }

    private fun finishItem() {
        val time = itemStart?.elapsedNow()
        itemStart = timeSource.markNow()
        time?.let(times::add)
        points += itemPoints(itemMistakes, time, target, lookedAt = position in lookedAt)
        finished = finished + events[position].notes.map { Judgment(it.id, Verdict.HIT) }
        held.clear()
        itemMistakes = 0
        showsMistake = false
        position++
        if (position == events.size) {
            // The small addition keeps a sum such as 0.28999999 from losing a whole percent.
            val percent = floor(100 * points / events.size + 1e-6).toInt()
            val average = if (times.isEmpty()) Duration.ZERO else times.reduce(Duration::plus) / times.size
            score = RoundScore(percent, mistakes, average)
        }
    }

    private fun showNotes() {
        val current = events.getOrNull(position)?.notes.orEmpty().mapNotNull { note ->
            when {
                note.pitch in held -> Judgment(note.id, Verdict.HIT)
                showsMistake -> Judgment(note.id, Verdict.MISS)
                else -> null
            }
        }
        judgments = finished + current
    }
}
