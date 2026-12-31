package app.shadowscore.sound

import kotlin.math.abs

/** The sample rate of the piano samples and of the sound that the tablet makes. */
const val SAMPLE_RATE = 48_000

/**
 * A recording of one piano key.
 *
 * @property pitch the MIDI note of the piano key.
 * @property data 16-bit stereo sound. The left and the right channel alternate. Averaging the channels
 *   into one would cancel part of the sound, and make some notes much quieter than others.
 */
class PianoSample(val pitch: Int, val data: ShortArray)

/** The recordings of the piano. The notes between them are the closest recording at another speed. */
class PianoSamples(private val samples: List<PianoSample>) {
    fun closest(pitch: Int): PianoSample = samples.minBy { abs(it.pitch - pitch) }

    companion object {
        /**
         * The MIDI notes of the bundled recordings. The recording of the highest piano key, C8, is left
         * out, because it's a half step too high.
         */
        val PITCHES = 21..105 step 3

        /** How much of a recording to decode at most, in values of both channels. [trimmed] uses no more. */
        const val DECODED_SIZE = 2 * (SAMPLE_RATE * 81 / 10)
    }
}

/**
 * The first [size] values of [decoded], without the silence before the note, which has a different
 * length in each recording. A long recording is cut, to save memory, and fades out.
 */
internal fun trimmed(decoded: ShortArray, size: Int): ShortArray {
    // Plain loops, because the functions of a range create an object for each value.
    var loudest = 0
    for (i in 0 until size) loudest = maxOf(loudest, abs(decoded[i].toInt()))
    var attack = 0
    while (attack < size && abs(decoded[attack].toInt()) <= loudest * ATTACK_LEVEL) attack++
    if (attack == size) attack = 0
    val start = maxOf(0, attack / 2 - FRAMES_BEFORE_ATTACK) * 2
    val end = minOf(size, start + LONGEST_SAMPLE * 2)
    val data = decoded.copyOfRange(start, end)
    if (end < size) {
        val fadeStart = data.size - FADE * 2
        for (i in fadeStart until data.size) {
            data[i] = (data[i] * ((data.size - i) / 2) / FADE).toShort()
        }
    }
    return data
}

/** The part of the loudest value at which the note starts. The noise before it is quieter. */
private const val ATTACK_LEVEL = 0.02

/** Two milliseconds. */
private const val FRAMES_BEFORE_ATTACK = SAMPLE_RATE / 500

/** Eight seconds. By then, a bass note has faded to less than a tenth of its first loudness. */
private const val LONGEST_SAMPLE = SAMPLE_RATE * 8

/** Two seconds. */
private const val FADE = SAMPLE_RATE * 2
