package app.shadowscore.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.os.Process
import android.util.Log
import java.nio.ByteOrder
import kotlin.concurrent.thread
import kotlin.time.measureTimedValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

private const val LOG_TAG = "TabletSound"

/**
 * The [TabletSound] of Android. It plays the samples in the app's assets, where the Android app module
 * puts them.
 *
 * @param debugLog whether to log how long the loading takes, and how often the sound breaks up.
 */
class AndroidTabletSound(private val context: Context, private val debugLog: Boolean) : TabletSound {
    private val mutableIsReady = MutableStateFlow(false)
    override val isReady: StateFlow<Boolean> = mutableIsReady.asStateFlow()

    @Volatile
    private var samples: PianoSamples? = null

    @Volatile
    private var stream: Stream? = null

    override suspend fun load(): Unit = withContext(Dispatchers.Default) {
        try {
            val (loaded, time) = measureTimedValue {
                val buffer = ShortArray(PianoSamples.DECODED_SIZE)
                PianoSamples(
                    PianoSamples.PITCHES.map { pitch ->
                        ensureActive()
                        PianoSample(pitch, trimmed(buffer, decode("piano/$pitch.ogg", buffer)))
                    },
                )
            }
            log("load the piano samples: ${time.inWholeMilliseconds} ms")
            samples = loaded
            mutableIsReady.value = true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // The decoder can throw many kinds of exceptions. The app works without the samples.
            Log.e(LOG_TAG, "Can't load the piano samples", e)
        }
    }

    override fun start() {
        if (stream == null) stream = Stream()
    }

    override fun stop() {
        stream?.end()
        stream = null
    }

    override fun noteOn(pitch: Int) {
        stream?.change { noteOn(pitch) }
    }

    override fun noteOff(pitch: Int) {
        stream?.change { noteOff(pitch) }
    }

    override fun tick() {
        stream?.change { tick() }
    }

    private fun log(text: String) {
        if (debugLog) Log.d(LOG_TAG, text)
    }

    /** Decodes an asset until it ends or [buffer] is full. Returns the number of decoded values. */
    private fun decode(asset: String, buffer: ShortArray): Int {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            context.assets.openFd(asset).use(extractor::setDataSource)
            extractor.selectTrack(0)
            val format = extractor.getTrackFormat(0)
            codec = MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME)!!)
            codec.configure(format, null, null, 0)
            codec.start()
            return decode(extractor, codec, buffer)
        } finally {
            codec?.release()
            extractor.release()
        }
    }

    private fun decode(extractor: MediaExtractor, codec: MediaCodec, buffer: ShortArray): Int {
        val info = MediaCodec.BufferInfo()
        var inputEnded = false
        var size = 0
        while (size < buffer.size) {
            while (!inputEnded) {
                val index = codec.dequeueInputBuffer(0)
                if (index < 0) break
                val count = extractor.readSampleData(codec.getInputBuffer(index)!!, 0)
                inputEnded = count < 0
                if (inputEnded) {
                    codec.queueInputBuffer(index, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                } else {
                    codec.queueInputBuffer(index, 0, count, extractor.sampleTime, 0)
                    extractor.advance()
                }
            }
            val index = codec.dequeueOutputBuffer(info, OUTPUT_WAIT_MICROS)
            if (index < 0) continue
            val decoded = codec.getOutputBuffer(index)!!.order(ByteOrder.nativeOrder()).asShortBuffer()
            val count = minOf(decoded.remaining(), buffer.size - size)
            decoded.get(buffer, size, count)
            size += count
            codec.releaseOutputBuffer(index, false)
            if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
        }
        return size
    }

    /**
     * The sound from [start] to [stop]. It also plays the silence between the notes, so that no note has
     * to wait for the audio system to wake up.
     */
    private inner class Stream {
        private val mixer = PianoMixer { samples }

        @Volatile
        private var ended = false

        init {
            thread(name = "tablet-sound") { play() }
        }

        fun change(action: PianoMixer.() -> Unit) = synchronized(mixer) { mixer.action() }

        fun end() {
            ended = true
        }

        private fun play() {
            Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
            val block = FloatArray(BLOCK_FRAMES * 2)
            var track = startTrack()
            while (true) {
                val finished = synchronized(mixer) {
                    if (ended) mixer.releaseAll()
                    mixer.render(block)
                    ended && mixer.isSilent
                }
                if (track.write(block, 0, block.size, AudioTrack.WRITE_BLOCKING) < 0) {
                    // The track can die when the sound moves to another device, such as headphones.
                    track.release()
                    track = startTrack()
                }
                if (finished) break
            }
            log("the sound broke up ${track.underrunCount} times")
            track.stop()
            track.release()
        }

        /**
         * Without the low latency, Android can take the sound in steps of about 20 ms. The notes would
         * then start at the steps, and a fast passage would sound uneven.
         */
        private fun startTrack(): AudioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                    .build(),
            )
            .setBufferSizeInBytes(BUFFER_FRAMES * FRAME_BYTES)
            .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
            .build()
            .apply { play() }
    }

    private companion object {
        /** How much sound to mix at a time: 4 ms. A note starts at the next block. */
        const val BLOCK_FRAMES = 192

        /**
         * How much sound waits to be played: 20 ms. The smallest buffer that Android allows can run
         * empty when the audio thread gets the processor late, and the sound would then crackle.
         */
        const val BUFFER_FRAMES = SAMPLE_RATE / 50

        /** A frame has a value for the left and the right channel. */
        const val FRAME_BYTES = 2 * Float.SIZE_BYTES

        const val OUTPUT_WAIT_MICROS = 10_000L
    }
}
