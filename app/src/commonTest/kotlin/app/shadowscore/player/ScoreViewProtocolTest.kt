package app.shadowscore.player

import app.shadowscore.engine.Judgment
import app.shadowscore.engine.ScoreEvent
import app.shadowscore.engine.ScoreNote
import app.shadowscore.engine.TempoMark
import app.shadowscore.engine.Verdict
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ScoreViewProtocolTest {
    @Test
    fun readsTheEventsOfALoadedScore() {
        val message = parse(
            """{"type":"loaded","bars":2,"barStarts":[0,1.5],"tempos":[{"beat":0,"bpm":90},{"beat":1.5,"bpm":61.5}],"tempoBeat":1.5,"events":[
                {"beat":0,"bar":1,"line":0,"notes":[{"id":"a","pitch":74,"beats":1.5},{"id":"b","pitch":55,"beats":3}]},
                {"beat":1.5,"bar":2,"line":1,"notes":[{"id":"c","pitch":67}]}]}""",
        )
        val expected = ScoreViewMessage.Loaded(
            events = listOf(
                ScoreEvent(listOf(ScoreNote("a", 74, 1.5), ScoreNote("b", 55, 3.0)), beat = 0.0, bar = 1),
                ScoreEvent(listOf(ScoreNote("c", 67)), beat = 1.5, bar = 2),
            ),
            lines = listOf(0, 1),
            bars = 2,
            barStarts = listOf(0.0, 1.5),
            tempos = listOf(TempoMark(0.0, 90.0), TempoMark(1.5, 61.5)),
            tempoBeat = 1.5,
        )
        assertEquals(expected, message)
    }

    @Test
    fun readsAScoreWithoutATempo() {
        val message = parse("""{"type":"loaded","bars":1,"tempos":[],"tempoBeat":null,"events":[]}""")
        assertEquals(ScoreViewMessage.Loaded(emptyList(), emptyList(), bars = 1), message)
    }

    @Test
    fun readsTheOtherMessages() {
        assertEquals(ScoreViewMessage.Ready, parse("""{"type":"ready"}"""))
        assertEquals(
            ScoreViewMessage.Timing("loadData", 812),
            parse("""{"type":"timing","load":2,"step":"loadData","ms":812}"""),
        )
        assertEquals(ScoreViewMessage.Error("bad"), parse("""{"type":"error","message":"bad"}"""))
        assertEquals(ScoreViewMessage.TapBar(12), parse("""{"type":"tapBar","event":12}"""))
        assertEquals(ScoreViewMessage.TapBar(null), parse("""{"type":"tapBar","event":null}"""))
    }

    @Test
    fun readsATapOnANote() {
        val note = """{"pitch":66,"step":"f","key":1,"staff":1,"onLine":false,"held":true}"""
        assertEquals(
            ScoreViewMessage.TapNote(12, 3, 2, 412.5f, listOf(TappedNote(66, "f", 1, 1, onLine = false, held = true))),
            parse("""{"type":"tapNote","event":12,"bar":3,"staves":2,"x":412.5,"notes":[$note]}"""),
        )
        assertEquals(
            ScoreViewMessage.TapNote(null, 3, 1, 9f, emptyList()),
            parse("""{"type":"tapNote","event":null,"bar":3,"staves":1,"x":9,"notes":[]}"""),
        )
    }

    @Test
    fun readsTheNumberOfTheLoad() {
        assertEquals(PageMessage(3, ScoreViewMessage.TapBar(1)), ScoreViewProtocol.parse("""{"load":3,"type":"tapBar","event":1}"""))
        assertEquals(0, ScoreViewProtocol.parse("""{"type":"ready"}""")?.load)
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
        assertEquals(
            """ScoreView.load(2, "<a x=\"1\">\n</a>", 1280, 728, "score")""",
            ScoreViewProtocol.load(2, "<a x=\"1\">\n</a>", 1280, 728, ScoreLayout.SCORE),
        )
        assertEquals("ScoreView.moveTo(3)", ScoreViewProtocol.moveTo(3))
        assertEquals("""ScoreView.playing(["a","b"])""", ScoreViewProtocol.playing(listOf("a", "b")))
        assertEquals("ScoreView.playing([])", ScoreViewProtocol.playing(emptyList()))
    }

    @Test
    fun sendsOnlyTheNewMarks() {
        assertNull(ScoreViewProtocol.updateMarks(emptyList(), emptyList()))
        assertNull(ScoreViewProtocol.updateMarks(listOf(a, b), listOf(a, b)))
        assertEquals("ScoreView.mark([$markOfB])", ScoreViewProtocol.updateMarks(listOf(a), listOf(a, b)))
    }

    @Test
    fun marksAllTheNotesAgainWhenVerdictsAreTakenBack() {
        val onlyB = "ScoreView.clearMarks(); ScoreView.mark([$markOfB])"
        assertEquals(onlyB, ScoreViewProtocol.updateMarks(listOf(a), listOf(b)))
        assertEquals(onlyB, ScoreViewProtocol.updateMarks(listOf(a, b), listOf(b)))
        assertEquals(
            "ScoreView.clearMarks(); ScoreView.mark([$markOfB,$markOfA])",
            ScoreViewProtocol.updateMarks(listOf(a), listOf(b, a)),
        )
        assertEquals("ScoreView.clearMarks(); ScoreView.mark([])", ScoreViewProtocol.updateMarks(listOf(a, b), emptyList()))
    }

    private fun parse(text: String) = ScoreViewProtocol.parse(text)?.content

    private val a = Judgment("a", Verdict.HIT)
    private val b = Judgment("b", Verdict.MISS)
    private val markOfA = """{"id":"a","verdict":"hit"}"""
    private val markOfB = """{"id":"b","verdict":"miss"}"""
}
