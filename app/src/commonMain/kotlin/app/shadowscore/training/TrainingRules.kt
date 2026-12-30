package app.shadowscore.training

import app.shadowscore.music.WrittenNote
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

// The numbers of the training: the levels and the scoring. The owner tunes them after trying them
// at the piano, so all of them are in this file.

/** How many items a round has. */
const val ITEMS_IN_ROUND = 20

/** How many items of a round have a note that the key signature changes, at least. It's a third, rounded up. */
const val CHANGED_ITEMS = (ITEMS_IN_ROUND + 2) / 3

/** How many items of a round have an accidental, on the level with accidentals. */
const val ACCIDENTAL_ITEMS = 6

/** The accuracy of an item with no mistakes, with one, and with two. With more mistakes, it's 0. */
private val ACCURACY = listOf(1.0, 0.5, 0.25)

/**
 * Wrong piano keys that the player presses within this time from the first one count as one mistake,
 * so that a misread chord is one mistake. With 0, each wrong key is a mistake. A right piano key within
 * this time from the last wrong one doesn't clear the miss color.
 */
val MISTAKE_WINDOW: Duration = 150.milliseconds

/** The speed of a slow item. The speed falls evenly from 1 at the target time to this. */
private const val SLOWEST_SPEED = 0.5

/** How many times the target time an item takes when its speed reaches [SLOWEST_SPEED]. */
private const val SLOWEST_AT = 4

/** The high score, as a percentage, from which on a level shows as mastered. */
const val MASTERED_PERCENT = 90

/** The lowest and the highest note of a hand. The notes are the ones on the staff, without the key signature. */
data class NoteRange(val lowest: WrittenNote, val highest: WrittenNote)

private val TREBLE = NoteRange(WrittenNote('c', 0, 4), WrittenNote('g', 0, 5))
private val BASS = NoteRange(WrittenNote('f', 0, 2), WrittenNote('c', 0, 4))

// Three ledger lines on both sides of each staff.
private val WIDE_TREBLE = NoteRange(WrittenNote('f', 0, 3), WrittenNote('e', 0, 6))
private val WIDE_BASS = NoteRange(WrittenNote('a', 0, 1), WrittenNote('g', 0, 4))

/**
 * What one hand plays in an item.
 *
 * @property forms the possible forms. Each one lists the notes from the lowest up, as steps on the
 *   staff above the lowest note.
 */
enum class HandShape(val forms: List<List<Int>>) {
    NOTE(listOf(listOf(0))),
    TWO_NOTES((1..7).map { listOf(0, it) }),
    ROOT_POSITION_CHORD(listOf(listOf(0, 2, 4))),
    CHORD(listOf(listOf(0, 2, 4), listOf(0, 2, 5), listOf(0, 3, 5))),
}

/**
 * A level of the training. The levels are in the order that the app shows them in.
 *
 * @property id the name of the level in the saved high scores. It has to stay the same when the levels
 *   change places.
 * @property target the time for an item that gives the full speed.
 * @property right what the right hand plays, on the treble staff, or null if the level doesn't use it.
 * @property left what the left hand plays, on the bass staff, or null if the level doesn't use it.
 * @property together whether both hands play in each item. Otherwise, an item is for one hand.
 * @property signs how many sharps or flats the key signature has.
 * @property accidentals whether some items have an accidental.
 */
enum class TrainingLevel(
    val id: String,
    val target: Duration,
    val right: HandShape? = null,
    val left: HandShape? = null,
    val together: Boolean = false,
    val signs: IntRange = 0..0,
    val accidentals: Boolean = false,
    val rightRange: NoteRange = TREBLE,
    val leftRange: NoteRange = BASS,
) {
    TREBLE_NOTES("treble-notes", 2.seconds, right = HandShape.NOTE),
    BASS_NOTES("bass-notes", 2.seconds, left = HandShape.NOTE),
    NOTES("notes", 2.seconds, HandShape.NOTE, HandShape.NOTE),
    LEDGER_LINES(
        "ledger-lines",
        2.5.seconds,
        HandShape.NOTE,
        HandShape.NOTE,
        rightRange = WIDE_TREBLE,
        leftRange = WIDE_BASS,
    ),
    TWO_NOTES("two-notes", 3.seconds, HandShape.TWO_NOTES, HandShape.TWO_NOTES),
    ROOT_POSITION_CHORDS("root-position-chords", 4.seconds, HandShape.ROOT_POSITION_CHORD, HandShape.ROOT_POSITION_CHORD),
    CHORDS("chords", 4.seconds, HandShape.CHORD, HandShape.CHORD),
    NOTES_IN_EASY_KEYS("notes-in-easy-keys", 2.5.seconds, HandShape.NOTE, HandShape.NOTE, signs = 1..2),
    NOTES_IN_HARD_KEYS("notes-in-hard-keys", 2.5.seconds, HandShape.NOTE, HandShape.NOTE, signs = 3..4),
    ACCIDENTALS("accidentals", 3.seconds, HandShape.NOTE, HandShape.NOTE, signs = 1..4, accidentals = true),
    CHORDS_IN_KEYS("chords-in-keys", 4.seconds, HandShape.CHORD, HandShape.CHORD, signs = 1..4),
    BOTH_HANDS("both-hands", 4.seconds, HandShape.NOTE, HandShape.NOTE, together = true, signs = 1..2),
    BOTH_HANDS_WITH_CHORDS(
        "both-hands-with-chords",
        5.seconds,
        HandShape.CHORD,
        HandShape.NOTE,
        together = true,
        signs = 1..4,
    ),
    ;

    /** The number that the player sees. */
    val number: Int get() = ordinal + 1

    /** The level after this one, or null after the last one. */
    val next: TrainingLevel? get() = entries.getOrNull(ordinal + 1)

    /** The numbers of sharps that the key signature of a round can have. Flats are negative. */
    val keys: List<Int> get() = signs.flatMap { listOf(it, -it) }.distinct()
}

/**
 * The points of an item, from 0 to 1.
 *
 * @param time how long the item took, or null for the first item, which isn't timed.
 * @param lookedAt whether the player saw the answer in the note inspector before finishing the item.
 */
fun itemPoints(mistakes: Int, time: Duration?, target: Duration, lookedAt: Boolean): Double {
    val accuracy = if (lookedAt) 0.0 else ACCURACY.getOrElse(mistakes) { 0.0 }
    return accuracy * speed(time, target)
}

private fun speed(time: Duration?, target: Duration): Double {
    if (time == null) return 1.0
    val lateness = ((time - target) / (target * (SLOWEST_AT - 1))).coerceIn(0.0, 1.0)
    return 1 - (1 - SLOWEST_SPEED) * lateness
}
