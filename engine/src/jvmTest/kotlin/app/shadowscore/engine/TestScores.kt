package app.shadowscore.engine

import java.io.File

/** Reads the test scores in `testdata/`. */
object TestScores {
    private val dir = File(System.getProperty("testdata.dir") ?: error("The testdata.dir property is not set"))

    /**
     * Reads the events of a score from `<name>.events.txt`, which
     * `testdata/tools/score-events.mjs` writes. Each line is the beat, the bar, and the notes as
     * pitch:id:beats.
     */
    fun events(name: String): List<ScoreEvent> =
        File(dir, "$name.events.txt").readLines().filter { it.isNotBlank() }.map { line ->
            val parts = line.trim().split(" ")
            val notes = parts.drop(2).map { note ->
                val (pitch, id, beats) = note.split(":")
                ScoreNote(id, pitch.toInt(), beats.toDouble())
            }
            ScoreEvent(notes, beat = parts[0].toDouble(), bar = parts[1].toInt())
        }

    /** Reads the tempos of a score from `<name>.tempos.txt`. The first line is the beat of the first tempo mark. */
    fun tempos(name: String): List<TempoMark> =
        File(dir, "$name.tempos.txt").readLines().drop(1).map { line ->
            val (beat, bpm) = line.split(" ")
            TempoMark(beat.toDouble(), bpm.toDouble())
        }
}
