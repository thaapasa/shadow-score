package app.shadowscore.player

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.shadowscore.engine.Follower
import app.shadowscore.engine.Judgment
import app.shadowscore.engine.PlayedNote
import app.shadowscore.engine.ScoreEvent

/** One round of practice with one score: the follower and what it has decided so far. */
class Practice(private val events: List<ScoreEvent>) {
    private val follower = Follower(events)

    /** Every verdict of the follower so far, oldest first. */
    var judgments by mutableStateOf(emptyList<Judgment>())
        private set

    /** The index of the event that the player is expected to play next. */
    var position by mutableIntStateOf(0)
        private set

    /** The bar that the player is in. */
    val bar: Int get() = (events.getOrNull(position) ?: events.lastOrNull())?.bar ?: 1

    fun play(note: PlayedNote) {
        // At the end of the score, the first note of the score starts it again.
        if (follower.isAtEnd && events.firstOrNull()?.notes?.any { it.pitch == note.pitch } == true) {
            startAt(0)
        }
        val update = follower.play(note)
        val kept = if (update.restarted) emptyList() else judgments.dropLast(update.undone)
        judgments = kept + update.judgments
        position = follower.position
    }

    /** Starts following from the event at [index], such as a note that the player tapped. */
    fun startAt(index: Int) {
        follower.startAt(index)
        if (index == 0) judgments = emptyList()
        position = follower.position
    }

    /** The pitches of the event that the player is expected to play next, for the debug keyboard. */
    fun expectedPitches(): List<Int> = events.getOrNull(position)?.notes?.map { it.pitch }?.distinct() ?: emptyList()
}
