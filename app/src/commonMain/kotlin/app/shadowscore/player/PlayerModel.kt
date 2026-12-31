package app.shadowscore.player

import app.shadowscore.engine.PlayedNote
import app.shadowscore.engine.PracticeTempo

/**
 * What the player screen does with a score: the player practices it, or listens to the playback.
 *
 * The playback has a position of its own and never touches [practice]. So the position, the colors,
 * and the follower are as they were when the playback stops.
 */
class PlayerModel(
    val practice: Practice,
    val tempo: PracticeTempo,
    private val playback: Playback,
    val metronome: Metronome,
) {
    init {
        updateMetronome()
    }

    val isPlaying: Boolean get() = playback.position != null

    /** The position to show: the one of the playback, or the one of the player. */
    val position: Int get() = playback.position ?: practice.position

    val bar: Int get() = practice.barAt(position)

    /** The IDs of the notes that the playback plays. */
    val sounding: List<String> get() = playback.sounding

    /** The practice tempo as a percentage of the written tempo. */
    fun setTempo(percent: Int) {
        playback.percent = percent
        updateMetronome()
    }

    /** Moves the player to the event at [index], such as a note that the player tapped. */
    fun startAt(index: Int) {
        practice.startAt(index)
        updateMetronome()
    }

    /** Follows a note from the piano. During the playback, the player can play along, so it does nothing. */
    fun play(note: PlayedNote) {
        if (isPlaying) return
        practice.play(note)
        updateMetronome()
    }

    /** Plays the score from the position of the player. */
    fun startPlayback() = playback.start(practice.position)

    fun stopPlayback() = playback.stop()

    /** Gives the metronome the tempo of the place where the player is. */
    private fun updateMetronome() {
        metronome.bpm = tempo.bpmAt(practice.beat, playback.percent)
    }
}
