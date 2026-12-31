package app.shadowscore.engine

/**
 * One note of the score.
 *
 * @property id the ID of the note in the rendered score, so that the score view can color it.
 * @property pitch the MIDI note number, such as 60 for middle C.
 * @property beats how long the note sounds, in quarter notes, with the notes that are tied to it.
 */
data class ScoreNote(val id: String, val pitch: Int, val beats: Double = 0.0)

/**
 * The notes that start at the same time, such as a chord, or a melody note and the bass note under
 * it. The follower matches the score one event at a time.
 *
 * @property beat when the event starts, in quarter notes from the start of the score.
 * @property bar the number of the bar that the event is in, counted from 1.
 */
data class ScoreEvent(val notes: List<ScoreNote>, val beat: Double = 0.0, val bar: Int = 1) {
    init {
        require(notes.isNotEmpty()) { "An event needs at least one note" }
    }
}

/** The tempo from [beat] on, in quarter notes per minute. The beat counts like the one of [ScoreEvent]. */
data class TempoMark(val beat: Double, val bpm: Double)

/** The tempo at [beat]. The music before the first tempo has that tempo too. */
internal fun List<TempoMark>.at(beat: Double): TempoMark = lastOrNull { it.beat <= beat } ?: first()

/** A note that the player played on the piano. */
data class PlayedNote(val pitch: Int, val timeMillis: Long = 0)

enum class Verdict { HIT, MISS }

/** The verdict of the follower on one note of the score. */
data class Judgment(val noteId: String, val verdict: Verdict)

/**
 * What a played note changes in the verdicts of the follower.
 *
 * @property judgments the new verdicts, oldest first.
 * @property undone how many of the latest verdicts to take back before adding [judgments]. The
 *   follower takes verdicts back when it notices that the player has jumped.
 * @property restarted whether the player has started the score again from the beginning. All the
 *   earlier verdicts are then out of date.
 */
data class FollowerUpdate(
    val judgments: List<Judgment> = emptyList(),
    val undone: Int = 0,
    val restarted: Boolean = false,
)
