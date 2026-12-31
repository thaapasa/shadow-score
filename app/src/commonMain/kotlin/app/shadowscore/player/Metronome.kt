package app.shadowscore.player

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.shadowscore.sound.SoundOutput
import kotlin.concurrent.Volatile
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * The metronome, which ticks on the piano or the tablet.
 *
 * While the player practices, it ticks freely at [bpm]. During the playback, [Playback] tells it when
 * to tick, so that the ticks and the notes share one clock. After the playback, it goes on one beat
 * after the last tick.
 *
 * @param output gives what to tick on, or null if the app can't play right now. Each tick asks for it,
 *   so the beat goes on when the output changes.
 * @param scope the metronome stops when this scope is canceled.
 * @param dispatcher the thread of the ticks. It has to be the one of the playback.
 */
class Metronome(
    private val output: () -> SoundOutput?,
    private val scope: CoroutineScope,
    private val dispatcher: CoroutineDispatcher = playbackThread,
    private val timeSource: TimeSource = TimeSource.Monotonic,
) {
    private var turnedOn by mutableStateOf(false)
    private val beatsPerSecond = MutableStateFlow(1.0)
    private val music = MutableStateFlow(false)

    /** Runs while the metronome ticks. The thread of the playback reads it too. */
    @Volatile
    private var job: Job? = null

    /** When the metronome last ticked, or null if it hasn't. Only the thread of the ticks uses it. */
    private var lastTick: TimeMark? = null

    /** Whether the player has turned the metronome on. */
    var isOn: Boolean
        get() = turnedOn
        set(value) {
            turnedOn = value
            update()
        }

    /**
     * Whether the metronome can tick: the app has something to play on, and it's on the screen. When
     * this changes, [isOn] stays as it is, so the ticks go on once they can.
     */
    var canTick = false
        set(value) {
            field = value
            update()
        }

    /** The tempo of the free ticks. A change keeps the part of the beat that has passed. */
    var bpm: Double
        get() = beatsPerSecond.value * 60
        set(value) {
            beatsPerSecond.value = value / 60
        }

    /** Whether the playback decides when the metronome ticks. */
    internal var followsMusic: Boolean by music::value

    /** Ticks on a beat of the playback, if the metronome is on. */
    internal fun tickWithMusic() {
        if (job != null) tick()
    }

    private fun update() {
        if (!isOn || !canTick) {
            job?.cancel()
            job = null
        } else if (job == null) {
            job = scope.launch(dispatcher) {
                lastTick = null
                music.collectLatest { if (!it) tickFreely() }
            }
        }
    }

    private suspend fun tickFreely() {
        lastTick?.let { MusicClock(beatsPerSecond, it).waitUntil(1.seconds) }
        // At 60 BPM, a beat takes a second, so the clock counts the beats as seconds.
        val clock = MusicClock(beatsPerSecond, timeSource.markNow())
        var beats = 0
        while (true) {
            clock.waitUntil(beats.seconds)
            // The playback can start at the moment when this tick is due.
            if (followsMusic) return
            tick()
            beats++
        }
    }

    private fun tick() {
        lastTick = timeSource.markNow()
        output()?.tick()
    }
}
