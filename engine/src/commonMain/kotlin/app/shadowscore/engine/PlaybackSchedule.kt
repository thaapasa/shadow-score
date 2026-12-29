package app.shadowscore.engine

import kotlin.math.roundToLong

/**
 * One moment of the playback of a score.
 *
 * @property timeMillis the time from the start of the playback, at the written tempo.
 * @property released the piano keys to release. The releases come before the presses.
 * @property pressed the piano keys to press.
 * @property event the index of the event that starts, or null if none does.
 * @property sounding the IDs of the notes that sound from this moment on.
 */
data class PlaybackStep(
    val timeMillis: Long,
    val released: List<Int>,
    val pressed: List<Int>,
    val event: Int?,
    val sounding: List<String>,
)

/**
 * The steps that play the score from the event at [start] to the end. After the last event, the
 * playback starts from the beginning. Notes that are held from the events before the start aren't
 * played.
 *
 * Every pressed key is released, and a key that is down is released before it's pressed again.
 */
fun playbackSchedule(events: List<ScoreEvent>, tempos: List<TempoMark>, start: Int): List<PlaybackStep> {
    val first = if (start in events.indices) start else 0
    val clock = TempoClock(tempos)
    val startMillis = clock.millis(events.getOrNull(first)?.beat ?: return emptyList())
    fun time(beat: Double) = (clock.millis(beat) - startMillis).roundToLong()

    val starts = (first..events.lastIndex).groupBy { time(events[it].beat) }
    val notes = starts.flatMap { (time, indexes) ->
        indexes.flatMap { index ->
            val event = events[index]
            event.notes.map { SoundingNote(it, time, maxOf(time(event.beat + it.beats), time + SHORTEST_NOTE)) }
        }
    }
    val presses = notes.groupBy { it.note.pitch }.values.flatMap(::keyPresses)

    val released = presses.groupBy({ it.end }, { it.pitch })
    val pressed = presses.groupBy({ it.start }, { it.pitch })
    val ending = notes.groupBy { it.end }
    val starting = notes.groupBy { it.start }
    val sounding = LinkedHashSet<SoundingNote>()
    return (starts.keys + released.keys + ending.keys).sorted().map { time ->
        sounding -= ending[time].orEmpty().toSet()
        sounding += starting[time].orEmpty()
        PlaybackStep(
            timeMillis = time,
            released = released[time].orEmpty(),
            pressed = pressed[time].orEmpty(),
            event = starts[time]?.last(),
            sounding = sounding.map { it.note.id }.distinct(),
        )
    }
}

private data class SoundingNote(val note: ScoreNote, val start: Long, val end: Long)

private class KeyPress(val pitch: Int, val start: Long, var end: Long)

/** Turns the notes of one piano key into presses that don't overlap. */
private fun keyPresses(notes: List<SoundingNote>): List<KeyPress> {
    val presses = mutableListOf<KeyPress>()
    for ((note, start, end) in notes.sortedBy { it.start }) {
        val last = presses.lastOrNull()
        if (last == null || last.start < start) {
            // Another voice can hold the key longer than the new note.
            val heldUntil = last?.end ?: end
            if (last != null) last.end = minOf(last.end, start - minOf(KEY_GAP, (start - last.start) / 2))
            presses += KeyPress(note.pitch, start, maxOf(end, heldUntil))
        } else {
            last.end = maxOf(last.end, end)
        }
    }
    return presses
}

/** Turns beats into time at the written tempo. */
private class TempoClock(private val tempos: List<TempoMark>) {
    private val starts = tempos.zipWithNext().runningFold(0.0) { time, (from, to) -> time + length(from, to.beat) }

    fun millis(beat: Double): Double {
        val index = tempos.indexOfLast { it.beat <= beat }.coerceAtLeast(0)
        return starts[index] + length(tempos[index], beat)
    }

    private fun length(from: TempoMark, toBeat: Double) = (toBeat - from.beat) * 60_000 / from.bpm
}

/** How long a key is up before the same key goes down again, in milliseconds. */
private const val KEY_GAP = 60L

/** The shortest time that a key is down, in milliseconds. */
private const val SHORTEST_NOTE = 20L
