package app.shadowscore.android

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import app.shadowscore.App
import app.shadowscore.AppServices
import app.shadowscore.library.ImportedFile
import app.shadowscore.library.ScoreLibrary
import app.shadowscore.midi.AndroidPiano
import app.shadowscore.player.AndroidScoreWebView
import app.shadowscore.profiles.ProfileStore
import app.shadowscore.readImportedFile
import app.shadowscore.sound.AndroidTabletSound
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.io.files.Path

class MainActivity : ComponentActivity() {
    private val openedFiles = Channel<ImportedFile>(Channel.BUFFERED)
    private lateinit var piano: AndroidPiano
    private lateinit var scoreWebView: AndroidScoreWebView

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        hideSystemBars()

        piano = AndroidPiano(applicationContext)
        scoreWebView = AndroidScoreWebView(this, debugLog = BuildConfig.DEBUG)
        val services = AppServices(
            library = ScoreLibrary(Path(filesDir.absolutePath, "scores")),
            profiles = ProfileStore(Path(filesDir.absolutePath)),
            piano = piano,
            tabletSound = AndroidTabletSound(applicationContext, debugLog = BuildConfig.DEBUG),
            scoreWebView = scoreWebView,
            debugTools = BuildConfig.DEBUG,
        )
        setContent { App(services, openedFiles.receiveAsFlow()) }
        if (savedInstanceState == null) handleIntent(intent)
    }

    override fun onStart() {
        super.onStart()
        piano.start()
    }

    override fun onStop() {
        piano.stop()
        super.onStop()
    }

    override fun onDestroy() {
        scoreWebView.destroy()
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    /** Imports the file that another app opens with Shadow Score. */
    private fun handleIntent(intent: Intent?) {
        val uri: Uri = when (intent?.action) {
            Intent.ACTION_VIEW -> intent.data
            Intent.ACTION_SEND -> intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            else -> null
        } ?: return
        lifecycleScope.launch {
            readImportedFile(this@MainActivity, uri)?.let { openedFiles.send(it) }
        }
    }

    /** The score needs all the height, so the app hides the status bar and the navigation bar. */
    private fun hideSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}
