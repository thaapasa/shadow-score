package app.shadowscore

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.unit.dp
import app.shadowscore.library.ImportedFile
import app.shadowscore.library.LibraryScreen
import app.shadowscore.library.ScoreFileException
import app.shadowscore.library.ScoreLibrary
import app.shadowscore.midi.Piano
import app.shadowscore.player.PlayerScreen
import app.shadowscore.player.ScoreWebView
import app.shadowscore.profiles.ProfileDialogs
import app.shadowscore.profiles.ProfileStore
import app.shadowscore.profiles.rememberProfileImage
import app.shadowscore.sound.TabletSound
import app.shadowscore.text.Language
import app.shadowscore.text.LocalTexts
import app.shadowscore.theme.Colors
import app.shadowscore.theme.Spacing
import app.shadowscore.theme.Type
import app.shadowscore.training.RoundScreen
import app.shadowscore.training.TrainingLevel
import app.shadowscore.training.TrainingScreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/** What the platform gives the app. */
class AppServices(
    val library: ScoreLibrary,
    val profiles: ProfileStore,
    val piano: Piano,
    val tabletSound: TabletSound,
    val scoreWebView: ScoreWebView,
    /** Whether to offer tools for testing, such as the debug keyboard. */
    val debugTools: Boolean,
)

private sealed interface Screen {
    data object Library : Screen
    data class Player(val scoreId: String) : Screen
    data object Training : Screen

    /** @property number tells the rounds apart, because the player can play the same level again. */
    data class Round(val level: TrainingLevel, val number: Int = 1) : Screen
}

/**
 * The app: the library screen, the player screen, and the screens of the training.
 *
 * @param openedFiles the score files that the player opens with the app from other apps.
 */
@Composable
fun App(services: AppServices, openedFiles: Flow<ImportedFile>) {
    val library = services.library
    val scope = rememberCoroutineScope()
    var screen by remember { mutableStateOf<Screen>(Screen.Library) }
    var unreadableFile by remember { mutableStateOf<String?>(null) }
    val entries by library.entries.collectAsState()
    val pianoStatus by services.piano.status.collectAsState()
    val profiles by services.profiles.state.collectAsState()
    val profileId = profiles.currentId
    val data = services.profiles.data(profileId)
    // With the key, a switch of the profile shows the new language at once. Without it,
    // collectAsState gives the old value for one more frame.
    val settings by key(profileId) { data.settings.settings.collectAsState() }
    val language = settings.language ?: Language.ofDevice(LocalLocale.current.language)

    fun importAndOpen(file: ImportedFile) {
        scope.launch {
            try {
                val score = library.import(file)
                screen = Screen.Player(score.id)
            } catch (_: ScoreFileException) {
                unreadableFile = file.name
            }
        }
    }

    LaunchedEffect(Unit) {
        library.load()
        // Creating the web view blocks the UI thread for a moment. The second frame starts when the
        // first one, with the list of scores, is drawn.
        withFrameNanos {}
        withFrameNanos {}
        services.scoreWebView.start()
        services.tabletSound.load()
    }
    LaunchedEffect(openedFiles) { openedFiles.collect(::importAndOpen) }
    val pickFile = rememberScoreFilePicker(onPicked = ::importAndOpen)

    CompositionLocalProvider(LocalTexts provides language.texts) {
        Box(Modifier.fillMaxSize()) {
            when (val current = screen) {
                Screen.Library -> {
                    var showProfiles by remember { mutableStateOf(false) }
                    LibraryScreen(
                        entries = entries,
                        pianoStatus = pianoStatus,
                        language = language,
                        onLanguage = data.settings::setLanguage,
                        profile = profiles.current,
                        profileImage = rememberProfileImage(profiles.current, services.profiles::image),
                        onProfiles = { showProfiles = true },
                        onTraining = { screen = Screen.Training },
                        onImport = pickFile,
                        onOpen = { screen = Screen.Player(it.id) },
                        onRemove = { scope.launch { library.remove(it.id) } },
                    )
                    if (showProfiles) {
                        ProfileDialogs(
                            state = profiles,
                            readImage = services.profiles::image,
                            onSelect = services.profiles::select,
                            onAdd = { name, image -> services.profiles.add(name, image, language) },
                            onUpdate = services.profiles::update,
                            onClear = { id ->
                                scope.launch {
                                    library.clearTempos(id)
                                    services.profiles.data(id).training.clear()
                                }
                            },
                            onRemove = { id ->
                                scope.launch {
                                    library.clearTempos(id)
                                    services.profiles.remove(id)
                                }
                            },
                            onClose = { showProfiles = false },
                        )
                    }
                }
                is Screen.Player -> {
                    val entry = entries.firstOrNull { it.id == current.scoreId }
                    // Each score gets a new screen, so that nothing carries over from the last one.
                    if (entry != null) key(entry.id) {
                        PlatformBackHandler { screen = Screen.Library }
                        PlayerScreen(
                            entry = entry,
                            savedTempoPercent = entry.score.tempoPercents[profileId],
                            webView = services.scoreWebView,
                            loadScore = { library.read(entry.id) },
                            piano = services.piano,
                            tabletSound = services.tabletSound,
                            debugTools = services.debugTools,
                            onTempo = { percent -> scope.launch { library.setTempo(entry.id, profileId, percent) } },
                            onBack = { screen = Screen.Library },
                        )
                    }
                }
                Screen.Training -> {
                    val results by data.training.results.collectAsState()
                    PlatformBackHandler { screen = Screen.Library }
                    TrainingScreen(
                        results = results,
                        pianoStatus = pianoStatus,
                        onLevel = { screen = Screen.Round(it) },
                        onBack = { screen = Screen.Library },
                    )
                }
                is Screen.Round -> key(current) {
                    PlatformBackHandler { screen = Screen.Training }
                    RoundScreen(
                        level = current.level,
                        store = data.training,
                        webView = services.scoreWebView,
                        piano = services.piano,
                        debugTools = services.debugTools,
                        onPlayAgain = { screen = current.copy(number = current.number + 1) },
                        onLevel = { screen = Screen.Round(it) },
                        onBack = { screen = Screen.Training },
                    )
                }
            }
            unreadableFile?.let { name ->
                Notice(LocalTexts.current.cantReadFile(name), Modifier.align(Alignment.BottomCenter))
                LaunchedEffect(name) {
                    delay(6_000)
                    unreadableFile = null
                }
            }
        }
    }
}

/** A short message at the bottom of the screen, such as when the app can't read a file. */
@Composable
private fun Notice(text: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(12.dp)
    BasicText(
        text,
        style = Type.body.copy(color = Colors.onPrimary),
        modifier = modifier
            .padding(Spacing.xxl)
            .shadow(8.dp, shape)
            .clip(shape)
            .background(Colors.primary)
            .padding(horizontal = Spacing.xl, vertical = Spacing.lg),
    )
}

/** Returns a function that lets the player pick a score file in the platform's file picker. */
@Composable
expect fun rememberScoreFilePicker(onPicked: (ImportedFile) -> Unit): () -> Unit

/**
 * Returns a function that lets the player pick an image for a profile.
 *
 * @param onPicked gets a small square PNG from the center of the image, or null if the app can't open
 *   the image.
 */
@Composable
expect fun rememberProfileImagePicker(onPicked: (ByteArray?) -> Unit): () -> Unit

/** Calls [onBack] when the player uses the platform's back gesture or button. */
@Composable
expect fun PlatformBackHandler(onBack: () -> Unit)
