package app.shadowscore.training

import app.shadowscore.engine.Judgment
import app.shadowscore.engine.ScoreEvent
import app.shadowscore.engine.ScoreNote
import app.shadowscore.engine.Verdict
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

class TrainingRoundTest {
    private val time = TestTimeSource()

    /** Makes a round. The ID of each note is its item and its pitch, such as "0:60". */
    private fun round(vararg items: List<Int>) = TrainingRound(
        items.mapIndexed { index, pitches -> ScoreEvent(pitches.map { ScoreNote("$index:$it", it) }) },
        target = 2.seconds,
        timeSource = time,
    )

    private fun hit(id: String) = Judgment(id, Verdict.HIT)
    private fun miss(id: String) = Judgment(id, Verdict.MISS)

    private fun TrainingRound.tap(pitch: Int) {
        press(pitch)
        release(pitch)
    }

    @Test
    fun finishesAChordWhenThePlayerHoldsAllOfIt() {
        val round = round(listOf(60, 64, 67), listOf(72))
        round.press(67)
        round.press(60)
        assertEquals(listOf(hit("0:60"), hit("0:67")), round.judgments)
        round.release(60)
        assertEquals(listOf(hit("0:67")), round.judgments)
        round.press(64)
        assertEquals(0, round.position)
        round.press(60)
        assertEquals(1, round.position)
        assertEquals(listOf(hit("0:60"), hit("0:64"), hit("0:67")), round.judgments)
        assertEquals(0, round.mistakes)
    }

    @Test
    fun ignoresAKeyHeldFromTheItemBefore() {
        val round = round(listOf(60), listOf(60, 64), listOf(72))
        round.press(60)
        round.press(64)
        assertEquals(1, round.position)
        round.release(60)
        round.press(60)
        assertEquals(2, round.position)
    }

    @Test
    fun playsAPitchOfTwoNotesOnce() {
        val round = TrainingRound(listOf(ScoreEvent(listOf(ScoreNote("high", 60), ScoreNote("low", 60)))), 2.seconds, time)
        round.press(60)
        assertEquals(listOf(hit("high"), hit("low")), round.judgments)
        assertEquals(1, round.position)
    }

    @Test
    fun marksTheNotesThatThePlayerDoesNotHoldAfterAWrongOne() {
        val round = round(listOf(60, 64, 67), listOf(72))
        round.press(60)
        round.press(65)
        assertEquals(listOf(hit("0:60"), miss("0:64"), miss("0:67")), round.judgments)
        round.release(65)
        assertEquals(listOf(hit("0:60"), miss("0:64"), miss("0:67")), round.judgments)
        time += 1.seconds
        round.press(64)
        assertEquals(listOf(hit("0:60"), hit("0:64")), round.judgments)
        assertEquals(1, round.mistakes)
    }

    @Test
    fun keepsTheMissColorWhenAMisreadChordHasARightNote() {
        val round = round(listOf(60, 65, 69), listOf(72))
        listOf(64, 67, 60).forEach {
            round.press(it)
            time += 5.milliseconds
        }
        assertEquals(listOf(hit("0:60"), miss("0:65"), miss("0:69")), round.judgments)
        assertEquals(1, round.mistakes)
        time += 1.seconds
        round.press(65)
        assertEquals(listOf(hit("0:60"), hit("0:65")), round.judgments)
    }

    @Test
    fun startsTheNextItemWithoutTheMissColor() {
        val round = round(listOf(60), listOf(72))
        round.press(61)
        round.press(60)
        assertEquals(listOf(hit("0:60")), round.judgments)
    }

    @Test
    fun countsTheWrongOctaveAsAMistake() {
        val round = round(listOf(60))
        round.press(72)
        assertEquals(1, round.mistakes)
        assertEquals(0, round.position)
    }

    @Test
    fun countsWrongKeysPressedTogetherAsOneMistake() {
        val round = round(listOf(60, 64, 67))
        listOf(62, 65, 69).forEach {
            round.press(it)
            time += 75.milliseconds
        }
        assertEquals(1, round.mistakes)
        // 225 ms after the first wrong key.
        round.press(71)
        assertEquals(2, round.mistakes)
    }

    @Test
    fun forgetsTheHeldKeysWhenThePianoDisconnects() {
        val round = round(listOf(60, 64))
        round.press(60)
        round.releaseAll()
        assertEquals(emptyList(), round.judgments)
        round.press(64)
        assertEquals(0, round.position)
    }

    @Test
    fun scoresTheTimeAndTheMistakes() {
        val round = round(listOf(60), listOf(62), listOf(64))
        time += 60.seconds
        round.tap(60)
        time += 2.seconds
        round.tap(62)
        assertNull(round.score)
        round.tap(61)
        time += 5.seconds
        round.tap(64)
        // 100%, 100%, and half of 75%.
        assertEquals(RoundScore(79, 1, 3.5.seconds), round.score)
        round.tap(64)
        assertEquals(1, round.mistakes)
    }

    @Test
    fun givesNoPointsForAnItemWhoseAnswerThePlayerSaw() {
        val round = round(listOf(60), listOf(62), listOf(64), listOf(65))
        round.lookAt(0)
        round.tap(60)
        round.lookAt(0)
        round.lookAt(2)
        round.tap(62)
        round.lookAt(1)
        round.tap(64)
        round.tap(65)
        assertEquals(50, round.score?.percent)
    }

    @Test
    fun givesHalfTheScoreForASlowRoundWithoutMistakes() {
        val round = round(*Array(20) { listOf(60 + it % 2) })
        repeat(20) {
            round.tap(60 + it % 2)
            time += 60.seconds
        }
        // The first item isn't timed.
        assertEquals(52, round.score?.percent)
    }

    @Test
    fun slowsDownToHalfAtFourTimesTheTarget() {
        fun points(seconds: Int) = itemPoints(0, seconds.seconds, 2.seconds, lookedAt = false)
        assertEquals(listOf(1.0, 1.0, 0.75, 0.5, 0.5), listOf(1, 2, 5, 8, 20).map(::points))
        assertEquals(1.0, itemPoints(0, null, 2.seconds, lookedAt = false))
    }

    @Test
    fun losesAccuracyWithEachMistake() {
        fun points(mistakes: Int) = itemPoints(mistakes, null, 2.seconds, lookedAt = false)
        assertEquals(listOf(1.0, 0.5, 0.25, 0.0, 0.0), (0..4).map(::points))
    }
}
