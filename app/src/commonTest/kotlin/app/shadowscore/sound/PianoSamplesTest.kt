package app.shadowscore.sound

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PianoSamplesTest {
    @Test
    fun everyPianoKeyHasASampleNearby() {
        val samples = PianoSamples(PianoSamples.PITCHES.map { PianoSample(it, ShortArray(0)) })
        for (pitch in 21..108) {
            val distance = abs(samples.closest(pitch).pitch - pitch)
            assertTrue(distance <= if (pitch <= 106) 1 else 3, "$pitch is $distance half steps from its sample")
        }
    }

    @Test
    fun trimmingLeavesTwoMillisecondsBeforeTheAttack() {
        val decoded = ShortArray(4_000) { if (it < 2_000) 10 else 10_000 }
        val data = trimmed(decoded, decoded.size)
        assertEquals(2_000 + 2 * 96, data.size)
        assertEquals(10, data[2 * 96 - 1])
        assertEquals(10_000, data[2 * 96])
    }

    @Test
    fun aShortSampleStaysAsItIs() {
        val decoded = ShortArray(1_000) { 5_000 }
        assertContentEquals(decoded.copyOf(600), trimmed(decoded, 600))
    }

    @Test
    fun aLongSampleIsCutAndFadesOut() {
        val decoded = ShortArray(PianoSamples.DECODED_SIZE) { 10_000 }
        val data = trimmed(decoded, decoded.size)
        val second = 2 * SAMPLE_RATE
        assertEquals(8 * second, data.size)
        assertEquals(10_000, data[6 * second - 1])
        assertEquals(5_000, data[7 * second])
        assertTrue(data.last() < 5)
    }
}
