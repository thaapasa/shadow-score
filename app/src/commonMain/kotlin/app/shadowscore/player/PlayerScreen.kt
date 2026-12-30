package app.shadowscore.player

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import app.shadowscore.PlatformBackHandler
import app.shadowscore.engine.PlayedNote
import app.shadowscore.engine.PracticeTempo
import app.shadowscore.inspector.NoteInspector
import app.shadowscore.library.LibraryEntry
import app.shadowscore.midi.Piano
import app.shadowscore.midi.PianoStatus
import app.shadowscore.text.LocalTexts
import app.shadowscore.theme.Colors
import app.shadowscore.theme.Icons
import app.shadowscore.theme.Spacing
import app.shadowscore.theme.Type
import app.shadowscore.ui.IconButton
import app.shadowscore.ui.PianoStatus
import kotlin.time.TimeSource

/**
 * The player screen: the score in line cards under the top bar. The follower marks the notes that
 * the player plays on the piano.
 *
 * @param webView the web view that shows the score.
 * @param loadScore reads the MusicXML text of the score.
 * @param debugTools whether to offer the debug keyboard, which plays notes without a piano.
 * @param onTempo saves the practice tempo of the score, as a percentage of the written tempo.
 */
@Composable
fun PlayerScreen(
    entry: LibraryEntry,
    webView: ScoreWebView,
    loadScore: suspend () -> String,
    piano: Piano,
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
    var tempoPercent by remember { mutableIntStateOf(entry.score.tempoPercent ?: 100) }
    var renderFailed by remember(musicXml) { mutableStateOf(false) }
    val failed = renderFailed || loaded?.isFailure == true
    // The note inspector, with the position that the tap moved to.
    var inspected by remember(musicXml) { mutableStateOf<Pair<ScoreViewMessage.TapNote, Int>?>(null) }
    var showKeyboard by remember { mutableStateOf(false) }
    val status by piano.status.collectAsState()
    val canPlay = (status as? PianoStatus.Connected)?.canPlay == true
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

    LaunchedEffect(canPlay) {
        if (!canPlay) model?.stopPlayback()
    }
    // The app closes the connection to the piano when it stops. The keys have to be up before that.
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { model?.stopPlayback() }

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
                    enabled = canPlay,
                )
                TempoControl(current.tempo, tempoPercent, onPercent = { percent ->
                    tempoPercent = percent
                    current.setTempo(percent)
                    onTempo(percent)
                })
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
                                val playback = Playback(message.events, tempo.marks, tempoPercent, piano, scope)
                                model = PlayerModel(Practice(message.events), tempo, playback)
                                bars = message.bars
                                webView.log("score shown: ${opened.elapsedNow().inWholeMilliseconds} ms after opening")
                            }
                            is ScoreViewMessage.Error -> renderFailed = true
                            is ScoreViewMessage.TapNote -> model?.practice?.let { tapped ->
                                message.event?.let(tapped::startAt)
                                inspected = message to tapped.position
                            }
                            // With the inspector open, the tap only closes it, and the position stays.
                            is ScoreViewMessage.TapBar ->
                                if (inspected != null) inspected = null else message.event?.let { model?.practice?.startAt(it) }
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

/** The bar at the top of the player screen: the back button, the score, and the controls. */
@Composable
private fun TopBar(title: String, detail: String, onBack: () -> Unit, actions: @Composable () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(72.dp)
            .background(Colors.surface)
            .drawBehind {
                val stroke = 1.5.dp.toPx()
                drawLine(Colors.outlineVariant, Offset(0f, size.height - stroke / 2), Offset(size.width, size.height - stroke / 2), stroke)
            }
            .padding(horizontal = Spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        IconButton(Icons.back, contentDescription = LocalTexts.current.back, onClick = onBack)
        Column(Modifier.weight(1f)) {
            BasicText(title, style = Type.scoreTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (detail.isNotEmpty()) {
                BasicText(detail, style = Type.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.width(Spacing.sm))
        actions()
    }
}
