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
 * When the player jumps somewhere else, the rules above don't find the new place. A [Locator]
 * compares the latest notes with the whole score at the same time. When another place clearly fits
 * better, the follower moves there and judges the latest notes again.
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

    /** The event of the last note that matched the score, or the one before the start. */
    private var lastMatched = -1

    private val locator = Locator(events, lookahead)

    /** What each of the latest notes did, oldest first. */
    private val history = ArrayDeque<Step>()

    /**
     * @property verdicts how many verdicts the note gave.
     * @property matched the value of [lastMatched] after the note.
     */
    private class Step(val noteNumber: Int, val verdicts: Int, val matched: Int)

    init {
        startAt(0)
    }

    val isAtEnd: Boolean get() = position >= events.size

    /** Moves the position to [index], and forgets what the player played in the current event. */
    fun startAt(index: Int) {
        trackFrom(index)
        locator.startAt(position)
        history.clear()
    }

    /** Matches a played note against the score, and returns how it changes the verdicts. */
    fun play(note: PlayedNote): FollowerUpdate {
        val judgments = track(note)
        locator.play(note.pitch)
        remember(locator.noteNumber, judgments)

        val jump = locator.findJump(lastMatched)
        if (jump != null) return follow(jump, newVerdicts = judgments.size)
        return FollowerUpdate(judgments)
    }

    private fun remember(noteNumber: Int, judgments: List<Judgment>) {
        history.addLast(Step(noteNumber, judgments.size, lastMatched))
        if (history.size > HISTORY_SIZE) history.removeFirst()
    }

    /**
     * Moves to the place of [jump], and judges the notes that led there again.
     *
     * @param newVerdicts how many verdicts the latest note gave. The caller hasn't seen them.
     */
    private fun follow(jump: Locator.Match, newVerdicts: Int): FollowerUpdate {
        val oldest = history.first().noteNumber
        val path = generateSequence(jump) { it.previous }.takeWhile { it.noteNumber >= oldest }.toList().reversed()
        val restart = path.indexOfFirst { it.event == 0 && history[it.noteNumber - oldest].matched != 0 }
        val newPath = path.drop(if (restart >= 0) restart else likelyStart(path))
        val first = newPath.first()

        var undone = 0
        while (history.isNotEmpty() && history.last().noteNumber >= first.noteNumber) {
            undone += history.removeLast().verdicts
        }
        if (restart >= 0) history.clear()

        trackFrom(first.event)
        // The history can start in the middle of a chord. The older notes of the chord aren't misses.
        unplayed -= generateSequence(first.previous) { it.previous }
            .takeWhile { it.event == first.event }.map { it.pitch }.toSet()

        val matches = newPath.associateBy { it.noteNumber }
        val judgments = (first.noteNumber..locator.noteNumber).flatMap { number ->
            val new = matches[number]?.let { skipTo(it.event) + hit(it.pitch) } ?: emptyList()
            remember(number, new)
            new
        }
        return FollowerUpdate(judgments, undone = undone - newVerdicts, restarted = restart >= 0)
    }

    /**
     * The index of the first note in [path] that the player played after the jump. A path can begin
     * with earlier notes that happen to fit but skip many events, and judging those would add misses
     * that the player didn't make. So the path starts where its notes most outnumber the events that
     * it skips. The search stops at a run of skips, because the notes before the jump often fit well
     * again behind it.
     */
    private fun likelyStart(path: List<Locator.Match>): Int {
        var start = path.lastIndex
        var best = 1
        var lead = 1
        for (i in path.lastIndex - 1 downTo 0) {
            val skipped = maxOf(0, path[i + 1].event - path[i].event - 1)
            lead += 1 - skipped
            if (lead > best) {
                best = lead
                start = i
            }
            if (lead <= best - MAX_DROP) break
        }
        return start
    }

    private fun trackFrom(index: Int) {
        moveTo(index)
        lastMatched = position - 1
        unmatched = 0
        pendingSkip = null
    }

    /** Matches a played note against the next few events, and returns the notes that it decides on. */
    private fun track(note: PlayedNote): List<Judgment> {
        if (isAtEnd) return emptyList()

        val pending = pendingSkip
        if (pending != null) {
            pendingSkip = null
            val (pendingNote, target) = pending
            if (note.pitch !in unplayed && continuesFrom(target, pendingNote.pitch, note.pitch)) {
                val judgments = skipTo(target) + hit(pendingNote.pitch)
                return judgments + track(note)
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
        lastMatched = position
        val hits = event.notes.filter { it.pitch == pitch }.map { Judgment(it.id, Verdict.HIT) }
        if (unplayed.isEmpty()) moveTo(position + 1)
        return hits
    }

    /** Marks the unplayed notes of the events before [index] as misses, and moves to [index]. */
    private fun skipTo(index: Int): List<Judgment> {
        if (index == position) return emptyList()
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

    private companion object {
        /** Enough notes to judge again when a look-alike passage has hidden the right place. */
        const val HISTORY_SIZE = 100

        /** How many more skipped events than notes end the search for the start of a path. */
        const val MAX_DROP = 2
    }
}
