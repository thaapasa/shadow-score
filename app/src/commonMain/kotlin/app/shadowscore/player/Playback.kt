package app.shadowscore.player

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.shadowscore.engine.PlaybackStep
import app.shadowscore.engine.ScoreEvent
import app.shadowscore.engine.TempoMark
import app.shadowscore.engine.playbackSchedule
import app.shadowscore.midi.Piano
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.newSingleThreadContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Plays the score on the piano.
 *
 * It sends each note at the moment that the note is due, and never ahead of time, so that a stop or
 * a new tempo takes effect right away.
 *
 * @param tempos the tempos of the score at 100%.
 * @param percent the practice tempo as a percentage of the written tempo.
 * @param scope the playback stops when this scope is canceled.
 */
class Playback(
    private val events: List<ScoreEvent>,
    private val tempos: List<TempoMark>,
    percent: Int,
    private val piano: Piano,
    private val scope: CoroutineScope,
    private val dispatcher: CoroutineDispatcher = playbackThread,
    private val timeSource: TimeSource = TimeSource.Monotonic,
) {
    private class Moment(val position: Int, val sounding: List<String>)

    private var moment by mutableStateOf<Moment?>(null)
    private val currentPercent = MutableStateFlow(percent)
    private var job: Job? = null

    /** The index of the latest event that has started, or null if nothing is playing. */
    val position: Int? get() = moment?.position

    /** The IDs of the notes that sound. */
    val sounding: List<String> get() = moment?.sounding ?: emptyList()

    /** The practice tempo. A change during the playback also applies to the notes that sound. */
    var percent: Int by currentPercent::value

    /** Plays from the event at [index]. At the end of the score, it plays from the beginning. */
    fun start(index: Int) {
        stop()
        val steps = playbackSchedule(events, tempos, index)
        job = scope.launch(dispatcher) { play(steps) }
    }

    fun stop() {
        job?.cancel()
        job = null
    }

    private suspend fun play(steps: List<PlaybackStep>) {
        val down = mutableSetOf<Int>()
        try {
            val clock = Clock()
            for (step in steps) {
                clock.waitUntil(step.timeMillis.milliseconds)
                step.released.forEach { pitch ->
                    piano.noteOff(pitch)
                    down -= pitch
                }
                step.pressed.forEach { pitch ->
                    down += pitch
                    piano.noteOn(pitch)
                }
                moment = Moment(step.event ?: moment?.position ?: 0, step.sounding)
            }
        } finally {
            // Without this, a note could ring on the piano after the playback has stopped.
            down.forEach(piano::noteOff)
            moment = null
        }
    }

    /**
     * Turns the time of the score into real time. It counts from the last change of the tempo, so
     * that small delays don't add up.
     */
    private inner class Clock {
        private var percent = currentPercent.value
        private var scoreTime = Duration.ZERO
        private var realTime = timeSource.markNow()

        suspend fun waitUntil(time: Duration) {
            while (true) {
                val left = (time - scoreTime) * 100 / percent - realTime.elapsedNow()
                if (left <= Duration.ZERO) return
                val changed = withTimeoutOrNull(left) { currentPercent.first { it != percent } } ?: return
                val elapsed = realTime.elapsedNow()
                scoreTime += elapsed * percent / 100
                realTime += elapsed
                percent = changed
            }
        }
    }
}

/** A thread of its own, so that drawing the score doesn't delay the notes. */
@OptIn(ExperimentalCoroutinesApi::class, DelicateCoroutinesApi::class)
private val playbackThread: CoroutineDispatcher = newSingleThreadContext("playback")
