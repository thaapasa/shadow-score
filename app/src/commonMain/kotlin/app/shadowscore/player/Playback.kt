package app.shadowscore.player

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.shadowscore.engine.PlaybackStep
import app.shadowscore.engine.ScoreEvent
import app.shadowscore.engine.TempoMark
import app.shadowscore.engine.playbackSchedule
import app.shadowscore.sound.SoundOutput
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.newSingleThreadContext

/**
 * Plays the score on the piano or the tablet.
 *
 * It sends each note at the moment that the note is due, and never ahead of time, so that a stop or
 * a new tempo takes effect right away.
 *
 * @param tempos the tempos of the score at 100%.
 * @param beats where the beats fall, in quarter notes. The metronome ticks there, if it's on.
 * @param percent the practice tempo as a percentage of the written tempo.
 * @param output gives what to play on, or null if the app can't play right now.
 * @param scope the playback stops when this scope is canceled.
 */
class Playback(
    private val events: List<ScoreEvent>,
    private val tempos: List<TempoMark>,
    private val beats: List<Double>,
    percent: Int,
    private val output: () -> SoundOutput?,
    private val metronome: Metronome,
    private val scope: CoroutineScope,
    private val dispatcher: CoroutineDispatcher = playbackThread,
    private val timeSource: TimeSource = TimeSource.Monotonic,
) {
    private class Moment(val position: Int, val sounding: List<String>)

    private var moment by mutableStateOf<Moment?>(null)
    private val speed = MutableStateFlow(percent / 100.0)
    private var job: Job? = null

    /** The index of the latest event that has started, or null if nothing is playing. */
    val position: Int? get() = moment?.position

    /** The IDs of the notes that sound. */
    val sounding: List<String> get() = moment?.sounding ?: emptyList()

    /** The practice tempo. A change during the playback also applies to the notes that sound. */
    var percent: Int = percent
        set(value) {
            field = value
            speed.value = value / 100.0
        }

    /** Plays from the event at [index]. At the end of the score, it plays from the beginning. */
    fun start(index: Int) {
        stop()
        val output = output() ?: return
        val steps = playbackSchedule(events, tempos, index, beats)
        job = scope.launch(dispatcher) { play(steps, output) }
    }

    fun stop() {
        job?.cancel()
        job = null
    }

    /** Presses and releases the keys on the same [output], also when the app would now play on another one. */
    private suspend fun play(steps: List<PlaybackStep>, output: SoundOutput) {
        val down = mutableSetOf<Int>()
        try {
            metronome.followsMusic = true
            val clock = MusicClock(speed, timeSource.markNow())
            for (step in steps) {
                clock.waitUntil(step.timeMillis.milliseconds)
                if (step.isBeat) metronome.tickWithMusic()
                step.released.forEach { pitch ->
                    output.noteOff(pitch)
                    down -= pitch
                }
                step.pressed.forEach { pitch ->
                    down += pitch
                    output.noteOn(pitch)
                }
                moment = Moment(step.event ?: moment?.position ?: 0, step.sounding)
            }
        } finally {
            // Without this, a note could ring on after the playback has stopped.
            down.forEach(output::noteOff)
            moment = null
            metronome.followsMusic = false
        }
    }
}

/** A thread of its own, so that drawing the score doesn't delay the notes and the ticks. */
@OptIn(ExperimentalCoroutinesApi::class, DelicateCoroutinesApi::class)
internal val playbackThread: CoroutineDispatcher = newSingleThreadContext("playback")
