package app.shadowscore.music

private val naturalPitches = mapOf('c' to 0, 'd' to 2, 'e' to 4, 'f' to 5, 'g' to 7, 'a' to 9, 'b' to 11)

/**
 * A note as the score writes it.
 *
 * @property step the letter of the note in English, from 'a' to 'g'.
 * @property alteration how many half steps the note is above the letter. Flats are negative.
 * @property octave the English octave number. It belongs to the letter, so B♯3 is the same piano key as C4.
 */
data class WrittenNote(val step: Char, val alteration: Int, val octave: Int) {
    /** The MIDI note number that the player plays. */
    val pitch: Int
        get() = naturalPitches.getValue(step) + alteration + 12 * (octave + 1)

    companion object {
        /** The note that is written with the letter [step] and played as the MIDI note [pitch]. */
        fun of(pitch: Int, step: Char): WrittenNote {
            val alteration = (pitch - naturalPitches.getValue(step) + 6).mod(12) - 6
            return WrittenNote(step, alteration, (pitch - alteration) / 12 - 1)
        }
    }
}

/** A key signature with the given number of sharps. Flats are negative. */
data class KeySignature(val sharps: Int) {
    /** How the key signature alters its notes: 1 for sharps, and -1 for flats. */
    val alteration: Int = if (sharps < 0) -1 else 1

    /** The letters of the notes that the key signature changes, in the order that it shows them. */
    val steps: List<Char> = if (sharps < 0) "beadgcf".take(-sharps).toList() else "fcgdaeb".take(sharps).toList()

    private val pitchClasses = steps.map { (naturalPitches.getValue(it) + alteration).mod(12) }.toSet()

    /** Whether the player plays [note] differently from its letter because of the key signature. */
    fun changes(note: WrittenNote) = note.step in steps && note.alteration == alteration

    /** Whether the piano key of the MIDI note [pitch] is one that the key signature changes a note to. */
    fun usesKey(pitch: Int) = pitch.mod(12) in pitchClasses
}
