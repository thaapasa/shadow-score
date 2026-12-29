package app.shadowscore.engine

import kotlin.math.abs

/**
 * Finds the place in the score that the latest notes fit best, so that the follower can find the
 * player after a jump.
 *
 * The locator keeps a score for every event: how well the latest notes fit if the player is there.
 * Each played note continues the best path to every event that has it. A path can skip events, and
 * allows wrong and extra notes, for a cost. The scores fade, so that old notes stop counting.
 *
 * The constants are tuned with simulated playing, not with recordings of a real player.
 *
 * @param lookahead how many events forward one note can move a path.
 */
internal class Locator(events: List<ScoreEvent>, private val lookahead: Int) {

    /** A played note that fits the event at index [event], and the note before it on the same path. */
    class Match(val event: Int, val pitch: Int, val noteNumber: Int, val previous: Match?)

    private val pitches = events.map { event -> event.notes.map { it.pitch }.distinct().toIntArray() }

    /** A number for the written notes of each event. The passes of a repeat have the same numbers. */
    private val written: IntArray

    // The cell of an event is its index plus one. Cell 0 is the place before the first event.
    private val scores = DoubleArray(events.size + 1)
    private val latest = arrayOfNulls<Match>(events.size + 1)

    /** The notes of each event that its path has played, as a bit for each index in [pitches]. */
    private val played = LongArray(events.size + 1)

    /** How many notes the player has played. */
    var noteNumber = 0
        private set

    /** For how many notes in a row a jump has been clear, but not which passage it went to. */
    private var ambiguousNotes = 0

    init {
        val numbers = mutableMapOf<List<ScoreNote>, Int>()
        written = IntArray(events.size) { numbers.getOrPut(events[it].notes) { numbers.size } }
        startAt(0)
    }

    /** Forgets the notes so far, and expects the player to play the event at [index] next. */
    fun startAt(index: Int) {
        scores.fill(0.0)
        latest.fill(null)
        played.fill(0)
        ambiguousNotes = 0
        // The score is for the event before, as if the player had played all of it.
        scores[index] = START_SCORE
        played[index] = -1
    }

    fun play(pitch: Int) {
        noteNumber++
        // A path comes from an earlier cell, so going backward leaves the old scores to read.
        for (cell in scores.indices.reversed()) update(cell, pitch)
    }

    private fun update(cell: Int, pitch: Int) {
        val isLate = cell >= 2 && pitch in pitches[cell - 2]
        val scoreIfWrong = maxOf(0.0, scores[cell] * FADE - if (isLate) 0.0 else WRONG_NOTE_COST)
        val note = if (cell == 0) -1 else pitches[cell - 1].indexOf(pitch)

        var best = scoreIfWrong
        var from = NOWHERE
        if (note >= 0) {
            val isUnplayed = played[cell] shr note and 1L == 0L
            for (steps in 0..minOf(lookahead, cell)) {
                val source = cell - steps
                if (scores[source] <= 0 || (steps == 0 && !isUnplayed)) continue
                val score = scores[source] * FADE + 1 - SKIP_COST * maxOf(0, steps - 1)
                if (score > best) {
                    best = score
                    from = source
                }
            }
            if (best < 1) {
                best = 1.0
                from = START_HERE
            }
        }

        scores[cell] = best
        if (from != NOWHERE) {
            val bit = 1L shl note
            played[cell] = if (from == cell) played[cell] or bit else bit
            latest[cell] = Match(cell - 1, pitch, noteNumber, previous = if (from == START_HERE) null else latest[from])
        } else if (best == 0.0) {
            played[cell] = 0
            latest[cell] = null
        }
    }

    /** Whether no other place fits better than the event at [index]. */
    fun isBest(index: Int): Boolean = scores[index + 1] >= scores.max()

    /**
     * The place that the player has jumped to, or null if the player seems to be at [current], the
     * event of the last matched note. Call this once after each note.
     *
     * When passages with different written notes fit about as well, this returns null for a few
     * notes, in case the music tells them apart. After that, it returns the one that fits best, and
     * the closest one if several fit equally well. If that is wrong, a later call returns the right
     * one, once the music differs.
     *
     * The passes of a repeat are the same written passage, so they need no wait.
     */
    fun findJump(current: Int): Match? {
        val matches = latest.filterNotNull()
        val best = matches.maxOfOrNull { scoreOf(it) } ?: 0.0
        if (best < scores[current + 1] + JUMP_LEAD) {
            ambiguousNotes = 0
            return null
        }

        val candidates = matches.filter { scoreOf(it) > best - LOOK_ALIKE_MARGIN }
        val closest = candidates.filter { scoreOf(it) == best }.minBy { abs(it.event - current) }
        val passes = candidates.filter { written[it.event] == written[closest.event] }
        if (passes.size < candidates.size && ++ambiguousNotes <= LOOK_ALIKE_WAIT) return null
        ambiguousNotes = 0
        return passes.minBy { abs(it.event - current) }
    }

    private fun scoreOf(match: Match) = scores[match.event + 1]

    private companion object {
        const val NOWHERE = -1
        const val START_HERE = -2

        /** The share of a score that is left after each note. It limits a score to 10. */
        const val FADE = 0.9

        /** The score of the place that the player chose. It's strong evidence, but the notes can beat it. */
        const val START_SCORE = 8.0

        /** The cost of a note that doesn't fit. */
        const val WRONG_NOTE_COST = 1.0

        /** The cost of each skipped event. */
        const val SKIP_COST = 0.5

        /** How much better another place has to fit. A smaller lead causes more false jumps. */
        const val JUMP_LEAD = 4.0

        /** Passages with a smaller difference than this are too alike to choose from. */
        const val LOOK_ALIKE_MARGIN = 1.25

        /** How many more notes to wait for the music to tell such passages apart. */
        const val LOOK_ALIKE_WAIT = 4
    }
}
