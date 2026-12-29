package app.shadowscore.player

import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import app.shadowscore.engine.Judgment
import android.os.Handler
import android.os.Looper

/** The page of the score view in the app's assets. The Android app module puts it there. */
private const val PAGE_URL = "file:///android_asset/score/index.html"

@SuppressLint("SetJavaScriptEnabled")
@Composable
actual fun ScoreView(
    musicXml: String,
    judgments: List<Judgment>,
    position: Int,
    sounding: List<String>,
    onMessage: (ScoreViewMessage) -> Unit,
    modifier: Modifier,
) {
    val currentOnMessage by rememberUpdatedState(onMessage)
    var ready by remember { mutableStateOf(false) }
    var loaded by remember { mutableStateOf(false) }
    val sent = remember { SentState() }
    val webViewHolder = remember { arrayOfNulls<WebView>(1) }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                isVerticalScrollBarEnabled = false
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                val main = Handler(Looper.getMainLooper())
                addJavascriptInterface(
                    object {
                        @JavascriptInterface
                        fun post(text: String) {
                            val message = ScoreViewProtocol.parse(text) ?: return
                            main.post {
                                when (message) {
                                    ScoreViewMessage.Ready -> ready = true
                                    is ScoreViewMessage.Loaded -> loaded = true
                                    else -> Unit
                                }
                                currentOnMessage(message)
                            }
                        }
                    },
                    "ShadowBridge",
                )
                loadUrl(PAGE_URL)
                webViewHolder[0] = this
            }
        },
    )

    DisposableEffect(Unit) {
        onDispose {
            webViewHolder[0]?.destroy()
            webViewHolder[0] = null
        }
    }

    LaunchedEffect(ready, musicXml) {
        if (!ready) return@LaunchedEffect
        loaded = false
        sent.reset()
        webViewHolder[0]?.evaluateJavascript(ScoreViewProtocol.load(musicXml), null)
    }

    LaunchedEffect(loaded, judgments, position, sounding) {
        val webView = webViewHolder[0] ?: return@LaunchedEffect
        if (!loaded) return@LaunchedEffect
        ScoreViewProtocol.updateMarks(sent.judgments, judgments)?.let { webView.evaluateJavascript(it, null) }
        sent.judgments = judgments
        if (position != sent.position) {
            webView.evaluateJavascript(ScoreViewProtocol.moveTo(position), null)
            sent.position = position
        }
        if (sounding != sent.sounding) {
            webView.evaluateJavascript(ScoreViewProtocol.playing(sounding), null)
            sent.sounding = sounding
        }
    }
}

/** What the app has already sent to the page. */
private class SentState {
    var judgments = emptyList<Judgment>()
    var position = 0
    var sounding = emptyList<String>()

    fun reset() {
        judgments = emptyList()
        position = 0
        sounding = emptyList()
    }
}
