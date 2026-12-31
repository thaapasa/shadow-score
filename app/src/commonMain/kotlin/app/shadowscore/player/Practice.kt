package app.shadowscore.player

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.shadowscore.engine.Follower
import app.shadowscore.engine.Judgment
import app.shadowscore.engine.PlayedNote
import app.shadowscore.engine.ScoreEvent
import app.shadowscore.engine.Verdict

/** One sitting of practice with one score: the follower and what it has decided so far. */
class Practice(private val events: List<ScoreEvent>) {
    private val follower = Follower(events)

    /** Every verdict of the follower so far, oldest first. */
    var judgments by mutableStateOf(emptyList<Judgment>())
        private set

    /** The index of the event that the player is expected to play next. */
    var position by mutableIntStateOf(0)
        private set

    /** The bar of the event at [index]. At the end of the score, the last bar. */
    fun barAt(index: Int): Int = (events.getOrNull(index) ?: events.lastOrNull())?.bar ?: 1

    /** Where the player is, in quarter notes from the start of the score. At the end, the last event. */
    val beat: Double get() = (events.getOrNull(position) ?: events.lastOrNull())?.beat ?: 0.0

    /** How many notes from the beginning start the score again after the end. */
    private val restartNotes = minOf(3, events.take(3).sumOf { event -> event.notes.distinctBy { it.pitch }.size })

    /** The latest notes that the player has played after the end of the score, at most [restartNotes]. */
    private var notesAfterEnd = emptyList<PlayedNote>()

    fun play(note: PlayedNote) {
        notesAfterEnd = if (follower.isAtEnd) (notesAfterEnd + note).takeLast(restartNotes) else emptyList()
        val latest = notesAfterEnd
        if (isStart(latest)) {
            startAt(0)
            latest.forEach(::follow)
        } else {
            follow(note)
        }
    }

    /**
     * Whether [notes] start the score again. One matching note isn't enough: the player can also go
     * back to a later part after the end, and its first notes are often in the first chord too.
     */
    private fun isStart(notes: List<PlayedNote>): Boolean {
        if (notes.isEmpty() || notes.size < restartNotes) return false
        val start = Follower(events.take(restartNotes))
        return notes.all { note ->
            val judgments = start.play(note).judgments
            judgments.isNotEmpty() && judgments.all { it.verdict == Verdict.HIT }
        }
    }

    private fun follow(note: PlayedNote) {
        val update = follower.play(note)
        val kept = if (update.restarted) emptyList() else judgments.dropLast(update.undone)
        judgments = kept + update.judgments
        position = follower.position
    }

    /** Starts following from the event at [index], such as a note that the player tapped. */
    fun startAt(index: Int) {
        follower.startAt(index)
        notesAfterEnd = emptyList()
        if (index == 0) judgments = emptyList()
        position = follower.position
    }

    /** The pitches of the event that the player is expected to play next, for the debug keyboard. */
    fun expectedPitches(): List<Int> = events.getOrNull(position)?.notes?.map { it.pitch }?.distinct() ?: emptyList()
}
