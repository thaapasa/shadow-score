package app.shadowscore.midi

import android.content.Context
import android.content.pm.PackageManager
import android.media.midi.MidiDevice
import android.media.midi.MidiDeviceInfo
import android.media.midi.MidiDeviceStatus
import android.media.midi.MidiInputPort
import android.media.midi.MidiManager
import android.media.midi.MidiOutputPort
import android.media.midi.MidiReceiver
import android.os.Handler
import android.os.Looper
import app.shadowscore.engine.midi.MidiParser
import app.shadowscore.engine.midi.PERCUSSION_CHANNEL
import java.io.IOException
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The digital piano over USB MIDI, with `android.media.midi`.
 *
 * The app connects to the first USB MIDI device that sends MIDI, and to the next one when that
 * device goes away.
 */
class AndroidPiano(context: Context) : Piano {
    private val manager = if (context.packageManager.hasSystemFeature(PackageManager.FEATURE_MIDI)) {
        context.getSystemService(MidiManager::class.java)
    } else {
        null
    }
    private val handler = Handler(Looper.getMainLooper())

    private val mutableStatus = MutableStateFlow<PianoStatus>(PianoStatus.NotConnected)
    override val status: StateFlow<PianoStatus> = mutableStatus.asStateFlow()

    private val mutableKeys = MutableSharedFlow<KeyEvent>(
        extraBufferCapacity = 256,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    override val keys: Flow<KeyEvent> = mutableKeys.asSharedFlow()

    private var device: MidiDevice? = null
    private var port: MidiOutputPort? = null

    /** The port that plays notes on the piano. The playback and the metronome use it from a thread of their own. */
    @Volatile
    private var inputPort: MidiInputPort? = null
    private var deviceInfo: MidiDeviceInfo? = null

    private val callback = object : MidiManager.DeviceCallback() {
        override fun onDeviceAdded(info: MidiDeviceInfo) {
            if (deviceInfo == null) connect(info)
        }

        override fun onDeviceRemoved(info: MidiDeviceInfo) {
            if (info.id == deviceInfo?.id) {
                disconnect()
                connectFirst()
            }
        }

        /** Android calls this when a port opens or closes, such as when another app frees the input port. */
        override fun onDeviceStatusChanged(status: MidiDeviceStatus) {
            val info = status.deviceInfo
            if (info.id != deviceInfo?.id || inputPort != null) return
            val number = inputPortNumber(info) ?: return
            if (!status.isInputPortOpen(number)) openInputPort(info)
        }
    }

    /** Starts to listen for the piano. */
    fun start() {
        val manager = manager ?: return
        manager.registerDeviceCallback(MidiManager.TRANSPORT_MIDI_BYTE_STREAM, { handler.post(it) }, callback)
        connectFirst()
    }

    fun stop() {
        manager?.unregisterDeviceCallback(callback)
        disconnect()
    }

    override fun noteOn(pitch: Int) = send(NOTE_ON, pitch, VELOCITY)

    override fun noteOff(pitch: Int) = send(NOTE_OFF, pitch, 0)

    override fun tick() {
        send(NOTE_ON or PERCUSSION_CHANNEL, TICK_SOUND, TICK_VELOCITY)
        send(NOTE_OFF or PERCUSSION_CHANNEL, TICK_SOUND, 0)
    }

    private fun send(status: Int, pitch: Int, velocity: Int) {
        try {
            inputPort?.send(byteArrayOf(status.toByte(), pitch.toByte(), velocity.toByte()), 0, 3)
        } catch (_: IOException) {
            // The piano was unplugged. The device callback tells the rest of the app.
        }
    }

    /**
     * Connects to a piano that is already plugged in. The status tells that at once, so that the
     * metronome doesn't tick on the tablet while the connection opens.
     */
    private fun connectFirst() {
        val manager = manager ?: return
        val info = manager.getDevicesForTransport(MidiManager.TRANSPORT_MIDI_BYTE_STREAM).firstOrNull(::isPiano) ?: return
        mutableStatus.value = PianoStatus.Connecting
        connect(info)
    }

    /** A piano is a USB device with an output port, which is where its notes come out. */
    private fun isPiano(info: MidiDeviceInfo) = info.type == MidiDeviceInfo.TYPE_USB && info.outputPortCount > 0

    private fun connect(info: MidiDeviceInfo) {
        val manager = manager ?: return
        if (!isPiano(info)) return
        deviceInfo = info
        manager.openDevice(info, { opened ->
            if (opened == null || deviceInfo?.id != info.id) {
                opened?.close()
                if (deviceInfo?.id == info.id) {
                    deviceInfo = null
                    mutableStatus.value = PianoStatus.NotConnected
                }
                return@openDevice
            }
            val outputPort = info.ports.first { it.type == MidiDeviceInfo.PortInfo.TYPE_OUTPUT }.portNumber
            val openedPort = opened.openOutputPort(outputPort)
            device = opened
            port = openedPort
            openedPort?.connect(Receiver())
            openInputPort(info)
        }, handler)
    }

    /**
     * Opens the port that plays notes on the connected piano, and updates the status. Only one app
     * can have the port open. If another app has it, the follower still works.
     */
    private fun openInputPort(info: MidiDeviceInfo) {
        val device = device ?: return
        inputPort = inputPortNumber(info)?.let(device::openInputPort)
        mutableStatus.value = PianoStatus.Connected(deviceName(info), canPlay = inputPort != null)
    }

    private fun inputPortNumber(info: MidiDeviceInfo): Int? =
        info.ports.firstOrNull { it.type == MidiDeviceInfo.PortInfo.TYPE_INPUT }?.portNumber

    private fun disconnect() {
        inputPort?.close()
        inputPort = null
        port?.close()
        device?.close()
        port = null
        device = null
        deviceInfo = null
        mutableStatus.value = PianoStatus.NotConnected
    }

    private fun deviceName(info: MidiDeviceInfo): String =
        info.properties.getString(MidiDeviceInfo.PROPERTY_NAME)
            ?: info.properties.getString(MidiDeviceInfo.PROPERTY_PRODUCT)
            ?: "MIDI"

    private companion object {
        /** The status bytes of the messages on MIDI channel 1. */
        const val NOTE_ON = 0x90
        const val NOTE_OFF = 0x80

        /** How hard the playback presses the keys, from 1 to 127. */
        const val VELOCITY = 70

        /** The high wood block of General MIDI. */
        const val TICK_SOUND = 76

        /** How loud the metronome is, from 1 to 127. */
        const val TICK_VELOCITY = 100
    }

    /** Reads the bytes from the piano. Android calls it on a MIDI thread. */
    private inner class Receiver : MidiReceiver() {
        private val parser = MidiParser()

        override fun onSend(data: ByteArray, offset: Int, count: Int, timestamp: Long) {
            val millis = timestamp / 1_000_000
            for (change in parser.parse(data, offset, count)) {
                // If the piano sends the ticks of the metronome back, the player hasn't played them.
                if (change.isPercussion) continue
                mutableKeys.tryEmit(KeyEvent(change.pitch, change.pressed, millis))
            }
        }
    }
}
