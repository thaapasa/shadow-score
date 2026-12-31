package app.shadowscore.player

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.keepScreenOn
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.shadowscore.PlatformBackHandler
import app.shadowscore.engine.PlayedNote
import app.shadowscore.engine.PracticeTempo
import app.shadowscore.engine.musicBeats
import app.shadowscore.inspector.NoteInspector
import app.shadowscore.library.LibraryEntry
import app.shadowscore.midi.Piano
import app.shadowscore.sound.TabletSound
import app.shadowscore.sound.soundOutput
import app.shadowscore.text.LocalTexts
import app.shadowscore.theme.Colors
import app.shadowscore.theme.Icons
import app.shadowscore.theme.Spacing
import app.shadowscore.theme.Type
import app.shadowscore.ui.IconButton
import app.shadowscore.ui.PianoStatus
import app.shadowscore.ui.TopBar
import kotlin.time.TimeSource

/**
 * The player screen: the score in line cards under the top bar. The follower marks the notes that
 * the player plays on the piano.
 *
 * @param webView the web view that shows the score.
 * @param loadScore reads the MusicXML text of the score.
 * @param tabletSound what the app plays on when it can't play on the piano.
 * @param debugTools whether to offer the debug keyboard, which plays notes without a piano.
 * @param savedTempoPercent the practice tempo that the player has used for the score, or null if the
 *   player hasn't changed it.
 * @param onTempo saves the practice tempo of the score, as a percentage of the written tempo.
 */
@Composable
fun PlayerScreen(
    entry: LibraryEntry,
    savedTempoPercent: Int?,
    webView: ScoreWebView,
    loadScore: suspend () -> String,
    piano: Piano,
    tabletSound: TabletSound,
    debugTools: Boolean,
    onTempo: (Int) -> Unit,
    onBack: () -> Unit,
) {
    val texts = LocalTexts.current
    val opened = remember { TimeSource.Monotonic.markNow() }
    val loaded by produceState<Result<String>?>(null, entry.id) {
        value = runCatching { loadScore() }
        webView.log("read the file: ${opened.elapsedNow().inWholeMilliseconds} ms after opening")
    }
    val musicXml = loaded?.getOrNull()
    var model by remember(musicXml) { mutableStateOf<PlayerModel?>(null) }
    var bars by remember(musicXml) { mutableStateOf(entry.score.bars) }
    var tempoPercent by remember { mutableIntStateOf(savedTempoPercent ?: 100) }
    var renderFailed by remember(musicXml) { mutableStateOf(false) }
    val failed = renderFailed || loaded?.isFailure == true
    // The note inspector, with the position that the tap moved to.
    var inspected by remember(musicXml) { mutableStateOf<Pair<ScoreViewMessage.TapNote, Int>?>(null) }
    var showKeyboard by remember { mutableStateOf(false) }
    val status by piano.status.collectAsState()
    val output = soundOutput(piano, tabletSound, status)
    val hasOutput = output != null
    val tabletIsReady by tabletSound.isReady.collectAsState()
    val isPlaying = model?.isPlaying == true
    val scope = rememberCoroutineScope()

    LaunchedEffect(model) {
        val current = model ?: return@LaunchedEffect
        piano.notes.collect(current::play)
    }

    // Once the player plays on, the inspector would only cover the score.
    LaunchedEffect(model?.position) {
        if (inspected?.second != model?.position) inspected = null
    }

    // When the piano comes or goes, the playback doesn't move to another output in the middle.
    LaunchedEffect(status) { model?.stopPlayback() }
    // The app closes the connection to the piano when it stops. The keys have to be up before that.
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { model?.stopPlayback() }
    // This comes before the effect of the metronome, because a tick before the sound starts is silent.
    LifecycleResumeEffect(output) {
        if (output === tabletSound) tabletSound.start()
        onPauseOrDispose { tabletSound.stop() }
    }
    LifecycleResumeEffect(model, hasOutput) {
        val metronome = model?.metronome
        metronome?.canTick = hasOutput
        onPauseOrDispose { metronome?.canTick = false }
    }

    // The player plays the piano and doesn't touch the screen, so the tablet would turn it off.
    Column(Modifier.fillMaxSize().keepScreenOn().background(Colors.cardsPage)) {
        TopBar(
            title = entry.title,
            detail = listOfNotNull(
                entry.score.composer,
                model?.let { texts.barOf(it.bar, bars) },
            ).joinToString(" · "),
            onBack = onBack,
        ) {
            model?.let { current ->
                IconButton(
                    if (isPlaying) Icons.stop else Icons.play,
                    contentDescription = if (isPlaying) texts.stopPlayback else texts.startPlayback,
                    onClick = {
                        if (isPlaying) {
                            current.stopPlayback()
                        } else {
                            inspected = null
                            current.startPlayback()
                        }
                    },
                    active = isPlaying,
                    enabled = hasOutput && (output !== tabletSound || tabletIsReady),
                )
                TempoControl(
                    current.tempo,
                    tempoPercent,
                    onPercent = { percent ->
                        tempoPercent = percent
                        current.setTempo(percent)
                        onTempo(percent)
                    },
                    metronomeOn = current.metronome.isOn,
                    metronomeEnabled = hasOutput,
                    onMetronome = { current.metronome.isOn = it },
                )
            }
            if (debugTools) {
                IconButton(
                    Icons.keyboard,
                    contentDescription = texts.debugKeyboard,
                    onClick = { showKeyboard = !showKeyboard },
                    active = showKeyboard,
                )
            }
            PianoStatus(status)
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (!failed) {
                val current = model
                ScoreView(
                    webView = webView,
                    musicXml = musicXml,
                    judgments = current?.practice?.judgments ?: emptyList(),
                    position = current?.position ?: 0,
                    sounding = current?.sounding ?: emptyList(),
                    onMessage = { message ->
                        when (message) {
                            // When the platform has replaced the page, the score loads again, and the
                            // player keeps the position and the marks.
                            is ScoreViewMessage.Loaded -> if (model == null) {
                                val tempo = PracticeTempo(message.tempos, message.tempoBeat, entry.score.time)
                                val beats = musicBeats(message.events, message.barStarts, tempo.beat)
                                val currentOutput = { soundOutput(piano, tabletSound) }
                                val metronome = Metronome(currentOutput, scope)
                                val playback = Playback(
                                    message.events,
                                    tempo.marks,
                                    beats,
                                    tempoPercent,
                                    currentOutput,
                                    metronome,
                                    scope,
                                )
                                model = PlayerModel(Practice(message.events), tempo, playback, metronome)
                                bars = message.bars
                                webView.log("score shown: ${opened.elapsedNow().inWholeMilliseconds} ms after opening")
                            }
                            is ScoreViewMessage.Error -> renderFailed = true
                            is ScoreViewMessage.TapNote -> model?.let { tapped ->
                                message.event?.let(tapped::startAt)
                                inspected = message to tapped.practice.position
                            }
                            // With the inspector open, the tap only closes it, and the position stays.
                            is ScoreViewMessage.TapBar ->
                                if (inspected != null) inspected = null else message.event?.let { model?.startAt(it) }
                            ScoreViewMessage.Ready, is ScoreViewMessage.Timing -> Unit
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
                if (isPlaying) {
                    // Covers the score, so that a tap anywhere only stops the playback.
                    Box(Modifier.fillMaxSize().pointerInput(current) { detectTapGestures { current?.stopPlayback() } })
                }
                inspected?.let { (tap, _) ->
                    PlatformBackHandler { inspected = null }
                    NoteInspector(tap, onClose = { inspected = null })
                }
            }
            if (failed) {
                BasicText(
                    texts.cantReadFile,
                    style = Type.body,
                    modifier = Modifier.align(Alignment.Center).padding(Spacing.xxl),
                )
            }
        }
        val current = model
        if (showKeyboard && current != null) {
            DebugKeyboard(
                expected = current.practice.expectedPitches(),
                onPress = { pitch -> current.play(PlayedNote(pitch)) },
                onRelease = {},
            )
        }
    }
}
