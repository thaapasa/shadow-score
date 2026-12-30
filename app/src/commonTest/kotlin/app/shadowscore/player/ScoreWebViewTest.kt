package app.shadowscore.player

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import kotlin.test.Test
import kotlin.test.assertEquals

class ScoreWebViewTest {
    private val webView = FakeWebView()
    private val messages = mutableListOf<ScoreViewMessage>()

    @Test
    fun passesOnTheMessagesOfTheLatestLoadOnly() {
        webView.load("<a/>", 1280, 728, ScoreLayout.SCORE, messages::add)
        webView.load("<b/>", 1280, 728, ScoreLayout.ROUND, messages::add)
        webView.send(PageMessage(1, ScoreViewMessage.TapBar(5)))
        webView.send(PageMessage(1, ScoreViewMessage.Error("bad")))
        webView.send(PageMessage(2, ScoreViewMessage.TapBar(6)))
        assertEquals(
            listOf("""ScoreView.load(1, "<a/>", 1280, 728, "score")""", """ScoreView.load(2, "<b/>", 1280, 728, "round")"""),
            webView.scripts,
        )
        assertEquals(listOf<ScoreViewMessage>(ScoreViewMessage.TapBar(6)), messages)
    }

    @Test
    fun passesOnNoMessagesAfterTheScoreIsCleared() {
        webView.load("<a/>", 1280, 728, ScoreLayout.SCORE, messages::add)
        webView.clear()
        webView.send(PageMessage(1, ScoreViewMessage.TapBar(5)))
        assertEquals(emptyList(), messages)
    }

    private class FakeWebView : ScoreWebView() {
        val scripts = mutableListOf<String>()

        fun send(message: PageMessage) = receive(message)

        override fun start() = Unit
        override fun reopenPage() = Unit
        override fun run(script: String) {
            scripts += script
        }

        @Composable
        override fun Content(modifier: Modifier) = Unit
        override fun log(text: String) = Unit
    }
}
