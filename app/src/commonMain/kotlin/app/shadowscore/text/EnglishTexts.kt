package app.shadowscore.text

import app.shadowscore.music.KeySignature
import app.shadowscore.music.WrittenNote
import kotlin.math.abs

object EnglishTexts : Texts {
    override val scores = "Scores"
    override fun scoresCount(count: Int) =
        if (count == 1) "1 score · Tap it to practice" else "$count scores · Tap one to practice"
    override val noScores = "No scores yet. Import a MusicXML file, or open one with Shadow Score from another app."
    override val importScore = "Import score"
    override fun bars(count: Int) = if (count == 1) "1 bar" else "$count bars"
    override val cantReadFile = "The app can't read this file. Your other scores still work."
    override fun cantReadFile(name: String) = "The app can't read $name. Your other scores still work."
    override val remove = "Remove"
    override fun removeScore(title: String) = "Remove $title"
    override fun removeQuestion(title: String) = "Remove $title?"
    override val removeDetails =
        "The score and its practice tempo are removed from the app. The file that you imported stays on the tablet."
    override val cancel = "Cancel"
    override fun keyName(english: String) = english

    override val pianoConnected = "Piano connected"
    override val noPiano = "No piano"
    override val back = "Back"
    override val openingScore = "Opening the score"
    override fun barOf(bar: Int, bars: Int) = "Bar $bar of $bars"
    override val startPlayback = "Play the score"
    override val stopPlayback = "Stop playing"
    override val slower = "Slower"
    override val faster = "Faster"
    override fun percentOf(percent: Int, bpm: Int) = "$percent% of $bpm"
    override val bpm = "BPM"
    override val debugKeyboard = "Debug keyboard"
    override val playNext = "Play next"

    override fun notesToPlay(count: Int) = when (count) {
        0 -> "No notes to play"
        1 -> "1 note to play"
        else -> "$count notes to play together"
    }
    override fun bar(bar: Int) = "Bar $bar"
    override val close = "Close"
    override val leftHand = "Left hand"
    override val rightHand = "Right hand"

    // Two sharp signs stand for the double sharp sign, which many fonts don't have.
    override fun noteName(step: Char, alteration: Int) =
        step.uppercase() + (if (alteration < 0) "♭" else "♯").repeat(abs(alteration))

    override fun noteName(note: WrittenNote) = noteName(note.step, note.alteration) + note.octave

    override fun octaveName(octave: Int) = octaves.getOrElse(octave) { "" }

    override fun keyHint(note: WrittenNote, onLine: Boolean): String {
        val letter = noteName(note.step, 0)
        val place = if (onLine) "on the $letter line" else "in the $letter space"
        return "This note sits $place, but you play ${noteName(note.step, note.alteration)} because of the key signature."
    }

    override val heldHint = "Held from the note before. Don't play it again."

    override fun keySignature(key: KeySignature): String {
        val sign = if (key.sharps < 0) "flat" else "sharp"
        val from = key.steps.map { noteName(it, 0) }
        val to = key.steps.map { noteName(it, key.alteration) }
        return when (from.size) {
            0 -> "Key signature: no sharps or flats."
            1 -> "Key signature: 1 $sign. Every ${from[0]} is played as ${to[0]}."
            else -> "Key signature: ${from.size} ${sign}s. Every ${list(from)} is played $sign: ${list(to)}."
        }
    }

    private fun list(names: List<String>) =
        if (names.size == 2) names.joinToString(" and ") else "${names.dropLast(1).joinToString(", ")}, and ${names.last()}"

    private val octaves = listOf(
        "sub-contra octave",
        "contra octave",
        "great octave",
        "small octave",
        "one-line octave",
        "two-line octave",
        "three-line octave",
        "four-line octave",
        "five-line octave",
    )
}
