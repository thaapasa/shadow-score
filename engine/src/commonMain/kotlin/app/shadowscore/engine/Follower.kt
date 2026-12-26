package app.shadowscore.engine

/**
 * Follows the player through the score, and marks each note as a hit or a miss.
 *
 * The follower never waits for the right note. It keeps a position, which is the event that the
 * player is expected to play next. When a played note belongs to that event, the note is a hit.
 *
 * When the note belongs to one of the next few events instead, the player may have skipped ahead,
 * or played a wrong note that happens to be in the next events. The follower skips ahead at once
 * when the skip is easy to explain:
 *
 * - The player has played part of the current event, and the note is in the next event. The rest
 *   of the current event is a miss.
 * - The player has played as many wrong notes since the last match as there are whole events to
 *   skip. Each wrong note was played instead of an expected one.
 *
 * Otherwise the follower waits for one more note. If that note continues from the skip, both notes
 * are hits and the skipped notes are misses. If the note is in the current event, the first note
 * was a wrong one.
 *
 * A note that matches nothing nearby is a wrong or an extra note, and doesn't move the position.
 *
 * This version doesn't find the player again after a jump.
 *
 * @param lookahead how many events past the current one a played note can skip to.
 */
class Follower(private val events: List<ScoreEvent>, private val lookahead: Int = 4) {

    /** The index of the event that the player is expected to play next. At the end, the size of the score. */
    var position: Int = 0
        private set

    /** The pitches of the current event that the player hasn't played yet. */
    private val unplayed = mutableSetOf<Int>()

    /** How many notes the player has played since the last note that matched the score. */
    private var unmatched = 0

    /** A note that would skip ahead to the event at the given index, waiting for the next note. */
    private var pendingSkip: Pair<PlayedNote, Int>? = null

    init {
        startAt(0)
    }

    val isAtEnd: Boolean get() = position >= events.size

    /** Moves the position to [index], and forgets what the player played in the current event. */
    fun startAt(index: Int) {
        moveTo(index)
        unmatched = 0
        pendingSkip = null
    }

    /** Matches a played note against the score, and returns the notes that it decides on. */
    fun play(note: PlayedNote): List<Judgment> {
        if (isAtEnd) return emptyList()

        val pending = pendingSkip
        if (pending != null) {
            pendingSkip = null
            val (pendingNote, target) = pending
            if (note.pitch !in unplayed && continuesFrom(target, pendingNote.pitch, note.pitch)) {
                val judgments = skipTo(target) + hit(pendingNote.pitch)
                return judgments + play(note)
            }
            // The pending note was a wrong note.
            unmatched++
        }

        if (note.pitch in unplayed) return hit(note.pitch)

        val target = findAhead(note.pitch) ?: run {
            unmatched++
            return emptyList()
        }
        val partlyPlayed = unplayed.size < events[position].notes.map { it.pitch }.toSet().size
        val wholeEventsSkipped = target - position - (if (partlyPlayed) 1 else 0)
        if (wholeEventsSkipped <= unmatched) return skipTo(target) + hit(note.pitch)

        pendingSkip = note to target
        return emptyList()
    }

    /** Finds the first event after the current one, within the lookahead, that has [pitch]. */
    private fun findAhead(pitch: Int): Int? {
        val last = minOf(position + lookahead, events.lastIndex)
        return (position + 1..last).firstOrNull { index -> events[index].notes.any { it.pitch == pitch } }
    }

    /** Whether [pitch] fits right after [firstPitch] is played in the event at [target]. */
    private fun continuesFrom(target: Int, firstPitch: Int, pitch: Int): Boolean {
        val rest = events[target].notes.map { it.pitch }.toSet() - firstPitch
        if (pitch in rest) return true
        val next = target + 1
        return rest.isEmpty() && next < events.size && events[next].notes.any { it.pitch == pitch }
    }

    private fun hit(pitch: Int): List<Judgment> {
        val event = events[position]
        unplayed -= pitch
        unmatched = 0
        val hits = event.notes.filter { it.pitch == pitch }.map { Judgment(it.id, Verdict.HIT) }
        if (unplayed.isEmpty()) moveTo(position + 1)
        return hits
    }

    /** Marks the unplayed notes of the events before [index] as misses, and moves to [index]. */
    private fun skipTo(index: Int): List<Judgment> {
        val misses = mutableListOf<Judgment>()
        misses += events[position].notes.filter { it.pitch in unplayed }.map { Judgment(it.id, Verdict.MISS) }
        for (skipped in position + 1 until index) {
            misses += events[skipped].notes.map { Judgment(it.id, Verdict.MISS) }
        }
        moveTo(index)
        return misses
    }

    private fun moveTo(index: Int) {
        position = index.coerceIn(0, events.size)
        unplayed.clear()
        events.getOrNull(position)?.let { event -> unplayed += event.notes.map { it.pitch } }
    }
}
