package app.shadowscore.engine

import kotlin.math.roundToInt

/**
 * The tempos of a score, and how the practice tempo changes them. The practice tempo is a
 * percentage, so that the tempo changes in the middle of a score keep their proportions.
 *
 * @param written the tempos of the score in playing order, or an empty list if it has none.
 * @param writtenBeat how many quarter notes long the beat of the first tempo mark is, or null if the
 *   score doesn't print one.
 * @param time the time signature, such as "6/8".
 */
class PracticeTempo(written: List<TempoMark>, writtenBeat: Double?, time: String?) {
    /** The beat that the BPM count and the metronome ticks, in quarter notes. */
    val beat = writtenBeat ?: when {
        time in DOTTED_TIMES -> DOTTED_QUARTER
        // A bar such as 3/8 isn't a whole number of quarter notes, so quarter notes would tick unevenly.
        time?.endsWith("/8") == true -> EIGHTH
        else -> 1.0
    }

    /** Whether the score has a tempo. */
    val isWritten = written.isNotEmpty()

    /** The tempos at 100%. A score without a tempo gets a moderate one. */
    val marks: List<TempoMark> = written.ifEmpty {
        val moderate = when (beat) {
            DOTTED_QUARTER -> 60
            EIGHTH -> 120
            else -> 100
        }
        listOf(TempoMark(0.0, moderate * beat))
    }

    /** The first tempo of the score at [percent], in beats per minute. */
    fun bpm(percent: Int): Int = (marks.first().bpm / beat * percent / 100).roundToInt()

    /** The tempo at the place [position] of the score at [percent], in beats per minute. The place is in quarter notes. */
    fun bpmAt(position: Double, percent: Int): Double = marks.at(position).bpm / beat * percent / 100

    companion object {
        const val SLOWEST = 25
        const val FASTEST = 200
        private const val STEP = 5

        /** The lengths of the beats that aren't a quarter note, in quarter notes. */
        private const val DOTTED_QUARTER = 1.5
        private const val EIGHTH = 0.5

        /** The time signatures whose beat is usually a dotted quarter note. */
        private val DOTTED_TIMES = setOf("6/8", "9/8", "12/8")

        fun slower(percent: Int): Int = (percent - STEP).coerceAtLeast(SLOWEST)

        fun faster(percent: Int): Int = (percent + STEP).coerceAtMost(FASTEST)
    }
}
