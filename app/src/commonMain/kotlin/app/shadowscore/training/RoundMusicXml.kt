package app.shadowscore.training

import app.shadowscore.music.KeySignature
import app.shadowscore.music.WrittenNote

private const val ITEMS_IN_BAR = 5
private const val BARS_IN_LINE = 2

/**
 * Writes a round as a MusicXML score for the score view. Each item is a quarter note or a chord of
 * them, so that each item becomes one event of the score.
 *
 * The time signature and the rests are hidden, because the items have no rhythm. The part has no name,
 * because its label takes room on the left even when it's hidden.
 */
fun roundMusicXml(round: RoundMusic): String = buildString {
    appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
    appendLine("""<score-partwise version="4.0">""")
    appendLine("""<part-list><score-part id="P1"><part-name/></score-part></part-list>""")
    appendLine("""<part id="P1">""")
    round.items.chunked(ITEMS_IN_BAR).forEachIndexed { index, bar ->
        appendLine("""<measure number="${index + 1}">""")
        if (index == 0) {
            appendAttributes(round)
        } else if (index % BARS_IN_LINE == 0) {
            appendLine("""<print new-system="yes"><measure-numbering>none</measure-numbering></print>""")
        }
        round.staves.forEachIndexed { staffIndex, staff ->
            if (staffIndex > 0) appendLine("<backup><duration>${bar.size}</duration></backup>")
            appendStaff(bar, staff, staffIndex + 1, round.key)
        }
        appendLine("</measure>")
    }
    appendLine("</part>")
    appendLine("</score-partwise>")
}

private fun StringBuilder.appendAttributes(round: RoundMusic) {
    appendLine("<attributes><divisions>1</divisions><key><fifths>${round.key.sharps}</fifths></key>")
    appendLine("""<time print-object="no"><beats>$ITEMS_IN_BAR</beats><beat-type>4</beat-type></time>""")
    appendLine("<staves>${round.staves.size}</staves>")
    round.staves.forEachIndexed { index, staff ->
        val (sign, line) = if (staff == Staff.TREBLE) "G" to 2 else "F" to 4
        appendLine("""<clef number="${index + 1}"><sign>$sign</sign><line>$line</line></clef>""")
    }
    appendLine("</attributes>")
}

private fun StringBuilder.appendStaff(bar: List<Item>, staff: Staff, number: Int, key: KeySignature) {
    // The accidentals that are in force, by the letter and the octave.
    val accidentals = mutableMapOf<Pair<Char, Int>, Int>()
    val end = "<duration>1</duration><voice>$number</voice><type>quarter</type>"
    for (item in bar) {
        val notes = if (staff == Staff.TREBLE) item.right else item.left
        if (notes.isEmpty()) appendLine("""<note print-object="no"><rest/>$end<staff>$number</staff></note>""")
        notes.forEachIndexed { index, note ->
            val place = note.step to note.octave
            val inKey = if (note.step in key.steps) key.alteration else 0
            // Verovio prints only the accidentals that the file asks for. A repeated accidental prints
            // again, so that the player can read each item on its own.
            val sign = if (note.alteration != inKey || note.alteration != (accidentals[place] ?: inKey)) {
                accidentals[place] = note.alteration
                "<accidental>${accidentalName(note)}</accidental>"
            } else {
                ""
            }
            val chord = if (index > 0) "<chord/>" else ""
            appendLine("<note>$chord${pitch(note)}$end$sign<staff>$number</staff></note>")
        }
    }
}

private fun pitch(note: WrittenNote): String {
    val alter = if (note.alteration == 0) "" else "<alter>${note.alteration}</alter>"
    return "<pitch><step>${note.step.uppercase()}</step>$alter<octave>${note.octave}</octave></pitch>"
}

private fun accidentalName(note: WrittenNote) = when (note.alteration) {
    1 -> "sharp"
    -1 -> "flat"
    else -> "natural"
}
