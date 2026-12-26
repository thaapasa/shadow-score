package app.shadowscore.player

import app.shadowscore.engine.Judgment
import app.shadowscore.engine.ScoreEvent
import app.shadowscore.engine.ScoreNote
import app.shadowscore.engine.Verdict
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ScoreViewProtocolTest {
    @Test
    fun readsTheEventsOfALoadedScore() {
        val message = ScoreViewProtocol.parse(
            """{"type":"loaded","bars":2,"events":[
                {"beat":0,"bar":1,"line":0,"notes":[{"id":"a","pitch":74},{"id":"b","pitch":55}]},
                {"beat":1.5,"bar":2,"line":1,"notes":[{"id":"c","pitch":67}]}]}""",
        )
        val expected = ScoreViewMessage.Loaded(
            events = listOf(
                ScoreEvent(listOf(ScoreNote("a", 74), ScoreNote("b", 55)), beat = 0.0, bar = 1),
                ScoreEvent(listOf(ScoreNote("c", 67)), beat = 1.5, bar = 2),
            ),
            lines = listOf(0, 1),
            bars = 2,
        )
        assertEquals(expected, message)
    }

    @Test
    fun readsTheOtherMessages() {
        assertEquals(ScoreViewMessage.Ready, ScoreViewProtocol.parse("""{"type":"ready"}"""))
        assertEquals(ScoreViewMessage.Error("bad"), ScoreViewProtocol.parse("""{"type":"error","message":"bad"}"""))
        assertEquals(ScoreViewMessage.TapLine(12), ScoreViewProtocol.parse("""{"type":"tapLine","event":12}"""))
    }

    @Test
    fun ignoresUnknownMessages() {
        assertNull(ScoreViewProtocol.parse("""{"type":"later"}"""))
        assertNull(ScoreViewProtocol.parse("not json"))
    }

    @Test
    fun writesTheScriptCalls() {
        assertEquals(
            """ScoreView.mark([{"id":"a","verdict":"hit"},{"id":"b","verdict":"miss"}])""",
            ScoreViewProtocol.mark(listOf(Judgment("a", Verdict.HIT), Judgment("b", Verdict.MISS))),
        )
        assertEquals("""ScoreView.load("<a x=\"1\">\n</a>")""", ScoreViewProtocol.load("<a x=\"1\">\n</a>"))
        assertEquals("ScoreView.moveTo(3)", ScoreViewProtocol.moveTo(3))
    }
}
