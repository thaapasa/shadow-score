package app.shadowscore.player

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import kotlin.time.measureTimedValue

/** The page of the score view in the app's assets. The Android app module puts it there. */
private const val PAGE_URL = "file:///android_asset/score/index.html"

private const val LOG_TAG = "ScoreTiming"

/**
 * The [ScoreWebView] of Android.
 *
 * @param context the activity, which has to call [destroy] when it ends.
 * @param debugLog whether to write how long the steps of opening a score take to the log.
 */
class AndroidScoreWebView(private val context: Context, private val debugLog: Boolean) : ScoreWebView() {
    private val main = Handler(Looper.getMainLooper())
    private var webView by mutableStateOf<WebView?>(null)

    override fun start() {
        if (webView != null) return
        val (created, time) = measureTimedValue { createWebView() }
        log("create the web view: ${time.inWholeMilliseconds} ms")
        webView = created
        reopenPage()
    }

    override fun reopenPage() {
        webView?.loadUrl(PAGE_URL)
    }

    override fun run(script: String) {
        webView?.evaluateJavascript(script, null)
    }

    override fun log(text: String) {
        if (debugLog) Log.d(LOG_TAG, text)
    }

    @Composable
    override fun Content(modifier: Modifier) {
        val current = webView ?: return
        key(current) {
            AndroidView(
                modifier = modifier,
                factory = { context ->
                    // A view can have only one parent, and the previous screen may still have it.
                    current.removeFromParent()
                    FrameLayout(context).apply { addView(current) }
                },
                onRelease = { it.removeAllViews() },
            )
        }
    }

    fun destroy() {
        val old = webView ?: return
        webView = null
        restarting()
        old.removeFromParent()
        old.destroy()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createWebView() = WebView(context).apply {
        settings.javaScriptEnabled = true
        settings.allowFileAccess = false
        settings.allowContentAccess = false
        isVerticalScrollBarEnabled = false
        setBackgroundColor(Color.TRANSPARENT)
        addJavascriptInterface(
            object {
                @JavascriptInterface
                fun post(text: String) {
                    val message = ScoreViewProtocol.parse(text) ?: return
                    main.post { receive(message) }
                }
            },
            "ShadowBridge",
        )
        webViewClient = object : WebViewClient() {
            // Android can end the process that runs the page, such as when memory runs out. Without
            // this, the app would end too.
            override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                log("the renderer process is gone")
                destroy()
                start()
                return true
            }
        }
    }

    private fun WebView.removeFromParent() {
        (parent as? ViewGroup)?.removeView(this)
    }
}
