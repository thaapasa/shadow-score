package app.shadowscore.sound

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin

/**
 * Mixes the notes and the ticks into the sound that the tablet plays.
 *
 * It isn't thread-safe, so the platform code has to guard it with a lock. [render] allocates no memory,
 * so that the garbage collector doesn't disturb the audio thread.
 *
 * @param samples gives the piano samples, or null if they aren't loaded. Without them, notes are silent.
 */
class PianoMixer(private val samples: () -> PianoSamples?) {
    private class Voice {
        /** The sound of the note, or null if the voice is free. */
        var data: ShortArray? = null
        var pitch = 0

        /** The place in the sample, in frames. A frame has one value for each channel. */
        var position = 0.0
        var step = 1.0
        var level = 1f
        var released = false

        /** Tells which voice started first. */
        var number = 0L
    }

    private val voices = Array(VOICES) { Voice() }
    private var started = 0L
    private var tickPosition = TICK.size

    val isSilent: Boolean get() = tickPosition == TICK.size && voices.all { it.data == null }

    fun noteOn(pitch: Int) {
        noteOff(pitch)
        val sample = samples()?.closest(pitch) ?: return
        val voice = voices.firstOrNull { it.data == null }
            ?: voices.filter { it.released }.minByOrNull { it.number }
            ?: voices.minBy { it.number }
        voice.data = sample.data
        voice.pitch = pitch
        voice.position = 0.0
        voice.step = 2.0.pow((pitch - sample.pitch) / 12.0)
        voice.level = 1f
        voice.released = false
        voice.number = started++
    }

    /** Lets the note fade out. Does nothing if the piano key isn't down. */
    fun noteOff(pitch: Int) {
        for (voice in voices) if (voice.pitch == pitch) voice.released = true
    }

    fun releaseAll() {
        for (voice in voices) voice.released = true
    }

    fun tick() {
        tickPosition = 0
    }

    /** Fills [out] with the next part of the sound. The left and the right channel alternate. */
    fun render(out: FloatArray) {
        out.fill(0f)
        for (voice in voices) voice.data?.let { addNote(voice, it, out) }
        addTick(out)
        for (i in out.indices) out[i] = limited(out[i])
    }

    private fun addNote(voice: Voice, data: ShortArray, out: FloatArray) {
        val fade = if (voice.released) RELEASE_FADE else 1f
        val last = data.size / 2 - 1
        var position = voice.position
        var level = voice.level
        var i = 0
        while (i < out.size) {
            val frame = position.toInt()
            if (frame >= last || level < SILENCE) {
                voice.data = null
                return
            }
            val part = (position - frame).toFloat()
            val left = data[2 * frame] + (data[2 * frame + 2] - data[2 * frame]) * part
            val right = data[2 * frame + 1] + (data[2 * frame + 3] - data[2 * frame + 1]) * part
            out[i] += left * level / FULL_SCALE
            out[i + 1] += right * level / FULL_SCALE
            level *= fade
            position += voice.step
            i += 2
        }
        voice.position = position
        voice.level = level
    }

    private fun addTick(out: FloatArray) {
        var i = 0
        while (i < out.size && tickPosition < TICK.size) {
            out[i] += TICK[tickPosition]
            out[i + 1] += TICK[tickPosition]
            tickPosition++
            i += 2
        }
    }

    private companion object {
        /** More notes than two hands hold down, with room for the ones that fade out. */
        const val VOICES = 32

        const val FULL_SCALE = 32_768f

        /** The level at which a released note ends. */
        const val SILENCE = 0.001f

        /** How much of the level is left after each frame. A released note fades out in 150 ms. */
        val RELEASE_FADE = exp(ln(SILENCE) / (SAMPLE_RATE * 0.15f))

        /** The metronome: a high tone that fades out in 30 ms. */
        val TICK = FloatArray(SAMPLE_RATE * 30 / 1000) {
            val seconds = it.toDouble() / SAMPLE_RATE
            (0.5 * sin(2 * PI * 2_000 * seconds) * exp(-seconds / 0.006)).toFloat()
        }

        /** The loudest sound that [limited] doesn't change. */
        const val LIMIT_START = 0.8f

        /** Squeezes loud sound below 1. Otherwise, a chord of many notes would crackle. */
        fun limited(value: Float): Float {
            val over = abs(value) - LIMIT_START
            if (over <= 0) return value
            val room = 1 - LIMIT_START
            val result = LIMIT_START + room * over / (over + room)
            return if (value < 0) -result else result
        }
    }
}
