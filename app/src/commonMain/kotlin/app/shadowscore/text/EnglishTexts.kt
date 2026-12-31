package app.shadowscore.text

import app.shadowscore.music.KeySignature
import app.shadowscore.music.WrittenNote
import app.shadowscore.training.TrainingLevel
import kotlin.math.abs
import kotlin.time.Duration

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
        "The score and its practice tempos are removed from the app. The file that you imported stays on the tablet."
    override val cancel = "Cancel"
    override val profiles = "Profiles"
    override val guest = "Guest"
    override fun profileOf(name: String) = "Profile: $name"
    override val addProfile = "Add profile"
    override val editProfile = "Edit profile"
    override fun editProfileOf(name: String) = "Edit profile: $name"
    override val name = "Name"
    override val save = "Save"
    override val chooseImage = "Choose image"
    override val changeImage = "Change image"
    override val removeImage = "Remove image"
    override val cantOpenImage = "The app can't open this image."
    override val removeProfile = "Remove profile"
    override val removeProfileDetails =
        "The high scores and practice tempos of the profile are deleted. The imported scores stay."
    override val clearData = "Clear data"
    override fun clearQuestion(name: String) = "Clear the data of this profile: $name?"
    override val clearDetails =
        "The high scores and practice tempos are deleted. The name, image, and language stay."
    override val clearGuestDetails = "Clearing deletes the high scores and practice tempos. The language stays."
    override val clear = "Clear"
    override fun keyName(english: String) = english

    override val pianoConnected = "Piano connected"
    override val noPiano = "No piano"
    override val back = "Back"
    override val openingScore = "Opening the score"
    override fun barOf(bar: Int, bars: Int) = "Bar $bar of $bars"
    override val startPlayback = "Play the score"
    override val stopPlayback = "Stop playing"
    override val startMetronome = "Turn the metronome on"
    override val stopMetronome = "Turn the metronome off"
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

    override val training = "Training"
    override val levels = "Levels"
    override fun level(number: Int) = "Level $number"
    override fun levelName(level: TrainingLevel) = when (level) {
        TrainingLevel.TREBLE_NOTES -> "Treble clef"
        TrainingLevel.BASS_NOTES -> "Bass clef"
        TrainingLevel.NOTES -> "Both clefs"
        TrainingLevel.LEDGER_LINES -> "Ledger lines"
        TrainingLevel.TWO_NOTES -> "Two notes"
        TrainingLevel.ROOT_POSITION_CHORDS -> "Chords in root position"
        TrainingLevel.CHORDS -> "Chords with inversions"
        TrainingLevel.NOTES_IN_EASY_KEYS -> "Key signatures"
        TrainingLevel.NOTES_IN_HARD_KEYS -> "Harder key signatures"
        TrainingLevel.ACCIDENTALS -> "Accidentals"
        TrainingLevel.CHORDS_IN_KEYS -> "Chords with a key signature"
        TrainingLevel.BOTH_HANDS -> "Both hands"
        TrainingLevel.BOTH_HANDS_WITH_CHORDS -> "Both hands, with chords"
    }
    override fun levelKeys(signs: IntRange) = when {
        signs.last == 0 -> "No sharps or flats"
        signs.last == signs.first + 1 -> "${signs.first} or ${signs.last} sharps or flats"
        else -> "${signs.first} to ${signs.last} sharps or flats"
    }
    override fun percent(percent: Int) = "$percent%"
    override fun highScore(percent: Int) = "High score $percent%"
    override val newHighScore = "New high score"
    override val noHighScore = "No score yet"
    override val mastered = "Mastered"
    override fun itemOf(item: Int, items: Int) = "$item/$items"
    override fun mistakes(count: Int) = when (count) {
        0 -> "No mistakes"
        1 -> "1 mistake"
        else -> "$count mistakes"
    }
    override fun timePerItem(time: Duration) = "${seconds(time, '.')} s per item"
    override val playAgain = "Play again"
    override val nextLevel = "Next level"
    override val cantShowRound = "The app can't show this round. Go back, and start a new one."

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
