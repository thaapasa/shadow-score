package app.shadowscore.training

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.shadowscore.PlatformBackHandler
import app.shadowscore.inspector.NoteInspector
import app.shadowscore.midi.Piano
import app.shadowscore.midi.PianoStatus
import app.shadowscore.player.DebugKeyboard
import app.shadowscore.player.ScoreLayout
import app.shadowscore.player.ScoreView
import app.shadowscore.player.ScoreViewMessage
import app.shadowscore.player.ScoreWebView
import app.shadowscore.text.LocalTexts
import app.shadowscore.theme.Colors
import app.shadowscore.theme.Icons
import app.shadowscore.theme.Spacing
import app.shadowscore.theme.Type
import app.shadowscore.ui.IconButton
import app.shadowscore.ui.PianoStatus
import app.shadowscore.ui.PrimaryButton
import app.shadowscore.ui.SecondaryButton
import app.shadowscore.ui.TopBar
import kotlinx.coroutines.launch

/** A finished round, with whether its score is the new high score of the level. */
private data class FinishedRound(val score: RoundScore, val isHighScore: Boolean)

/**
 * One round of training: the items as sheet music, and the result after the last one. Leaving the
 * screen stops the round, and then it gives no score.
 *
 * @param store takes the high score. A round that the player played on the debug keyboard doesn't
 *   change it.
 * @param onLevel starts a round of another level.
 */
@Composable
fun RoundScreen(
    level: TrainingLevel,
    store: TrainingStore,
    webView: ScoreWebView,
    piano: Piano,
    debugTools: Boolean,
    onPlayAgain: () -> Unit,
    onLevel: (TrainingLevel) -> Unit,
    onBack: () -> Unit,
) {
    val texts = LocalTexts.current
    val musicXml = remember { roundMusicXml(generateRound(level)) }
    var round by remember { mutableStateOf<TrainingRound?>(null) }
    var inspected by remember { mutableStateOf<ScoreViewMessage.TapNote?>(null) }
    var failed by remember { mutableStateOf(false) }
    var showKeyboard by remember { mutableStateOf(false) }
    var usedDebugKeyboard by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf<FinishedRound?>(null) }
    val status by piano.status.collectAsState()
    val results by store.results.collectAsState()
    val current = round

    LaunchedEffect(current) {
        if (current == null) return@LaunchedEffect
        launch {
            // The releases don't arrive while the piano is away.
            piano.status.collect { if (it == PianoStatus.NotConnected) current.releaseAll() }
        }
        piano.keys.collect { if (it.pressed) current.press(it.pitch) else current.release(it.pitch) }
    }

    // Once the player plays on, the inspector would only cover the notes.
    LaunchedEffect(current?.position) { inspected = null }

    val score = current?.score
    LaunchedEffect(score) {
        if (score != null) finished = FinishedRound(score, !usedDebugKeyboard && store.record(level, score.percent))
    }

    Box(Modifier.fillMaxSize()) {
        // The player plays the piano and doesn't touch the screen, so the tablet would turn it off.
        Column(Modifier.fillMaxSize().keepScreenOn().background(Colors.cardsPage)) {
            TopBar(
                title = "${texts.level(level.number)} · ${texts.levelName(level)}",
                detail = current?.let {
                    val item = minOf(it.position + 1, ITEMS_IN_ROUND)
                    "${texts.itemOf(item, ITEMS_IN_ROUND)} · ${texts.mistakes(it.mistakes)}"
                }.orEmpty(),
                onBack = onBack,
            ) {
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
                if (failed) {
                    BasicText(
                        texts.cantShowRound,
                        style = Type.body,
                        modifier = Modifier.align(Alignment.Center).padding(Spacing.xxl),
                    )
                } else {
                    ScoreView(
                        webView = webView,
                        musicXml = musicXml,
                        judgments = current?.judgments ?: emptyList(),
                        position = current?.position ?: 0,
                        sounding = emptyList(),
                        onMessage = { message ->
                            when (message) {
                                // When the platform has replaced the page, the round loads again, and
                                // the player keeps the progress.
                                is ScoreViewMessage.Loaded ->
                                    if (round == null) round = TrainingRound(message.events, level.target)
                                is ScoreViewMessage.Error -> failed = true
                                is ScoreViewMessage.TapNote -> {
                                    message.event?.let { round?.lookAt(it) }
                                    inspected = message
                                }
                                is ScoreViewMessage.TapBar -> inspected = null
                                ScoreViewMessage.Ready, is ScoreViewMessage.Timing -> Unit
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                        layout = ScoreLayout.ROUND,
                    )
                    inspected?.let { tap ->
                        PlatformBackHandler { inspected = null }
                        NoteInspector(tap, onClose = { inspected = null })
                    }
                }
            }
            if (showKeyboard && current != null) {
                DebugKeyboard(
                    expected = current.expectedPitches(),
                    onPress = { pitch ->
                        usedDebugKeyboard = true
                        current.press(pitch)
                    },
                    onRelease = current::release,
                )
            }
        }
        finished?.let { result ->
            RoundResult(
                score = result.score,
                highScore = results.highScore(level),
                isHighScore = result.isHighScore,
                onLevels = onBack,
                onNextLevel = level.next?.let { next -> { onLevel(next) } },
                onPlayAgain = onPlayAgain,
            )
        }
    }
}

/**
 * The score of a round, on top of the dimmed sheet music.
 *
 * @param highScore the high score of the level after this round, or null if it has none.
 * @param onNextLevel starts the next level, or null on the last one.
 */
@Composable
private fun RoundResult(
    score: RoundScore,
    highScore: Int?,
    isHighScore: Boolean,
    onLevels: () -> Unit,
    onNextLevel: (() -> Unit)?,
    onPlayAgain: () -> Unit,
) {
    val texts = LocalTexts.current
    val shape = RoundedCornerShape(16.dp)
    Box(
        Modifier.fillMaxSize().background(Colors.shadow.copy(alpha = 0.4f)).pointerInput(Unit) { detectTapGestures {} },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .width(500.dp)
                .shadow(16.dp, shape)
                .background(Colors.surface, shape)
                .padding(Spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            BasicText(texts.percent(score.percent), style = Type.number.copy(fontSize = 64.sp, lineHeight = 72.sp))
            if (isHighScore) {
                Badge(texts.newHighScore)
            } else if (highScore != null) {
                BasicText(texts.highScore(highScore), style = Type.label)
            }
            BasicText(
                "${texts.mistakes(score.mistakes)} · ${texts.timePerItem(score.averageTime)}",
                style = Type.body.copy(fontSize = 16.sp, lineHeight = 22.sp),
            )
            Row(Modifier.padding(top = Spacing.lg), horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                SecondaryButton(texts.levels, onLevels)
                onNextLevel?.let { SecondaryButton(texts.nextLevel, it) }
                PrimaryButton(texts.playAgain, icon = null, onClick = onPlayAgain)
            }
        }
    }
}
