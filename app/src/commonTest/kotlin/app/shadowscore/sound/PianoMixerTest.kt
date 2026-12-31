package app.shadowscore.sound

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Plays a sine wave with 100 frames in a wave as the sample of middle C. */
class PianoMixerTest {
    private val sine = ShortArray(2 * SAMPLE_RATE) { (8_000 * sin(2 * PI * (it / 2) / 100)).toInt().toShort() }
    private val mixer = mixer(sine)

    private fun mixer(data: ShortArray) = PianoSamples(listOf(PianoSample(60, data))).let { PianoMixer { it } }

    private fun PianoMixer.render(frames: Int) = FloatArray(2 * frames).also(::render)

    private fun waves(sound: FloatArray) =
        (2 until sound.size step 2).count { sound[it - 2] < 0 && sound[it] >= 0 }

    private fun biggestStep(sound: FloatArray) = (2 until sound.size).maxOf { abs(sound[it] - sound[it - 2]) }

    @Test
    fun playsTheSampleAsItIsAtItsOwnPitch() {
        mixer.noteOn(60)
        assertContentEquals(FloatArray(2_000) { sine[it] / 32_768f }, mixer.render(1_000))
    }

    @Test
    fun keepsTheChannelsApart() {
        val mixer = mixer(ShortArray(200) { if (it % 2 == 0) 8_192 else -4_096 })
        mixer.noteOn(61)
        assertContentEquals(floatArrayOf(0.25f, -0.125f, 0.25f, -0.125f), mixer.render(2))
    }

    @Test
    fun aHalfStepUpIsSixPercentFaster() {
        mixer.noteOn(61)
        // At the pitch of the sample, this would be 400 waves.
        assertEquals(423, waves(mixer.render(40_000)))
    }

    @Test
    fun aNoteGoesOnFromOneBlockToTheNext() {
        val other = mixer(sine)
        mixer.noteOn(61)
        other.noteOn(61)
        val blocks = FloatArray(0).toMutableList()
        repeat(10) { blocks += mixer.render(192).toList() }
        assertContentEquals(other.render(1_920), blocks.toFloatArray())
    }

    @Test
    fun aReleasedNoteFadesOutWithoutAJump() {
        mixer.noteOn(60)
        val held = mixer.render(1_025)
        mixer.noteOff(60)
        val fading = mixer.render(SAMPLE_RATE / 5)
        assertTrue(biggestStep(held + fading) <= biggestStep(held) * 1.01f)
        assertTrue(mixer.isSilent)
        assertContentEquals(FloatArray(20), mixer.render(10))
    }

    @Test
    fun aKeyCanGoDownAgainWhileItsNoteFades() {
        mixer.noteOn(60)
        mixer.render(500)
        mixer.noteOff(60)
        mixer.render(500)
        mixer.noteOn(60)
        mixer.render(SAMPLE_RATE / 5)
        assertFalse(mixer.isSilent)
        mixer.noteOff(60)
        mixer.render(SAMPLE_RATE / 5)
        assertTrue(mixer.isSilent)
    }

    @Test
    fun aNoteEndsWithItsSample() {
        mixer.noteOn(60)
        mixer.render(SAMPLE_RATE)
        assertTrue(mixer.isSilent)
    }

    @Test
    fun manyNotesStayWithinTheLimit() {
        for (pitch in 40 until 80) mixer.noteOn(pitch)
        val loudest = mixer.render(20_000).maxOf { abs(it) }
        assertTrue(loudest > 0.9f && loudest <= 1f, "the loudest value is $loudest")
        mixer.releaseAll()
        mixer.render(SAMPLE_RATE / 5)
        assertTrue(mixer.isSilent)
    }

    @Test
    fun ticksWithoutTheSamples() {
        val mixer = PianoMixer { null }
        mixer.noteOn(60)
        assertTrue(mixer.isSilent)
        mixer.tick()
        assertTrue(mixer.render(500).any { abs(it) > 0.2f })
        mixer.render(1_000)
        assertTrue(mixer.isSilent)
    }
}
