package app.shadowscore.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

/**
 * The web view with the score view page. The app keeps one for all scores, because starting Verovio
 * takes long. Each platform has its own web view.
 *
 * Use it on the main thread only.
 */
abstract class ScoreWebView {
    /**
     * The number of the page that is ready to load a score, or null while a page starts.
     *
     * It's a number, because the page can start again while the app is in the background. Compose
     * doesn't see a value that changes and changes back there, and the score wouldn't load again.
     */
    var readyPage by mutableStateOf<Int?>(null)
        private set

    private var pages = 0
    private var loadNumber = 0
    private var onMessage: (ScoreViewMessage) -> Unit = {}
    private var failed = false

    /** Creates the web view and opens the page, if that hasn't happened yet. */
    abstract fun start()

    /** Opens the page again in the same web view. */
    protected abstract fun reopenPage()

    /** Runs JavaScript on the page. */
    abstract fun run(script: String)

    /** Shows the web view. Only one place can show it at a time. */
    @Composable
    abstract fun Content(modifier: Modifier)

    /** Writes a line to the debug log. It does nothing in a release build. */
    abstract fun log(text: String)

    /**
     * Loads a score into the page, which has to be ready.
     *
     * @param width the width of the web view in dp.
     * @param height the height of the web view in dp.
     * @param onMessage takes the messages about this score, until the next [load] or [clear].
     */
    fun load(musicXml: String, width: Int, height: Int, layout: ScoreLayout, onMessage: (ScoreViewMessage) -> Unit) {
        loadNumber++
        this.onMessage = onMessage
        run(ScoreViewProtocol.load(loadNumber, musicXml, width, height, layout))
    }

    /** Removes the score from the page. */
    fun clear() {
        loadNumber++
        onMessage = {}
        if (failed) {
            // Verovio may have crashed, and then it can't load other scores either.
            restarting()
            reopenPage()
        } else if (readyPage != null) {
            run(ScoreViewProtocol.clear())
        }
    }

    /** Takes a message from the page. */
    protected fun receive(message: PageMessage) {
        val content = message.content
        when {
            content is ScoreViewMessage.Ready -> readyPage = ++pages
            content is ScoreViewMessage.Timing -> log("${content.step}: ${content.ms} ms")
            message.load == loadNumber -> {
                if (content is ScoreViewMessage.Error) failed = true
                onMessage(content)
            }
        }
    }

    /** The platform calls this when the page is gone and a new one starts. */
    protected fun restarting() {
        readyPage = null
        failed = false
    }
}
