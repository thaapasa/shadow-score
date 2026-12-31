package app.shadowscore.player

import kotlin.time.Duration
import kotlin.time.TimeMark
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Turns the time of the music into real time. It counts from the last change of the speed, so that
 * small delays don't add up.
 *
 * @param speed how fast the music goes. At 2, a second of the music takes half a second.
 * @param realTime when the music starts.
 */
internal class MusicClock(private val speed: StateFlow<Double>, private var realTime: TimeMark) {
    private var currentSpeed = speed.value
    private var musicTime = Duration.ZERO

    /** Waits until the music is at [time]. A new speed takes effect during the wait. */
    suspend fun waitUntil(time: Duration) {
        while (true) {
            val left = (time - musicTime) / currentSpeed - realTime.elapsedNow()
            if (left <= Duration.ZERO) return
            val changed = withTimeoutOrNull(left) { speed.first { it != currentSpeed } } ?: return
            val elapsed = realTime.elapsedNow()
            musicTime += elapsed * currentSpeed
            realTime += elapsed
            currentSpeed = changed
        }
    }
}
