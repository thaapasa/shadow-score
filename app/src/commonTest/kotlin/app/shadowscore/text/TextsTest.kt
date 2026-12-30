package app.shadowscore.text

import app.shadowscore.music.KeySignature
import app.shadowscore.music.WrittenNote
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds

class TextsTest {
    @Test
    fun countsInBothLanguages() {
        assertEquals("1 bar", EnglishTexts.bars(1))
        assertEquals("32 bars", EnglishTexts.bars(32))
        assertEquals("1 tahti", FinnishTexts.bars(1))
        assertEquals("32 tahtia", FinnishTexts.bars(32))
    }

    @Test
    fun comparesThePracticeTempoToTheWrittenOne() {
        assertEquals("80% of 104", EnglishTexts.percentOf(80, 104))
        assertEquals("80 % (104)", FinnishTexts.percentOf(80, 104))
    }

    @Test
    fun describesTheTraining() {
        assertEquals(listOf("No mistakes", "1 mistake", "2 mistakes"), (0..2).map(EnglishTexts::mistakes))
        assertEquals(listOf("Ei virheitä", "1 virhe", "2 virhettä"), (0..2).map(FinnishTexts::mistakes))
        assertEquals("2.4 s per item", EnglishTexts.timePerItem(2_350.milliseconds))
        assertEquals("12,0 s tehtävää kohti", FinnishTexts.timePerItem(11_960.milliseconds))
        val signs = listOf(0..0, 1..2, 1..4)
        assertEquals(
            listOf("No sharps or flats", "1 or 2 sharps or flats", "1 to 4 sharps or flats"),
            signs.map(EnglishTexts::levelKeys),
        )
        assertEquals(
            listOf("Ei ylennys- eikä alennusmerkkejä", "1 tai 2 ylennys- tai alennusmerkkiä", "1–4 ylennys- tai alennusmerkkiä"),
            signs.map(FinnishTexts::levelKeys),
        )
    }

    @Test
    fun translatesTheKeysOfTheLibrary() {
        assertEquals("G major", EnglishTexts.keyName("G major"))
        assertEquals("G-duuri", FinnishTexts.keyName("G major"))
        assertEquals("B-duuri", FinnishTexts.keyName("B♭ major"))
        assertEquals("Es-duuri", FinnishTexts.keyName("E♭ major"))
        assertEquals("h-molli", FinnishTexts.keyName("B minor"))
        assertEquals("fis-molli", FinnishTexts.keyName("F♯ minor"))
        assertEquals("as-molli", FinnishTexts.keyName("A♭ minor"))
    }

    @Test
    fun startsInFinnishOnAFinnishDevice() {
        assertEquals(Language.FINNISH, Language.ofDevice("fi"))
        assertEquals(Language.ENGLISH, Language.ofDevice("en"))
        assertEquals(Language.ENGLISH, Language.ofDevice("sv"))
    }

    @Test
    fun namesTheOctaves() {
        val expected = listOf(
            Triple(WrittenNote('a', 0, 0), "A0", "A₂"),
            Triple(WrittenNote('c', 0, 1), "C1", "C₁"),
            Triple(WrittenNote('c', 0, 2), "C2", "C"),
            Triple(WrittenNote('c', 0, 3), "C3", "c"),
            Triple(WrittenNote('c', 0, 4), "C4", "c¹"),
            Triple(WrittenNote('c', 0, 5), "C5", "c²"),
            Triple(WrittenNote('c', 0, 6), "C6", "c³"),
            Triple(WrittenNote('c', 0, 7), "C7", "c⁴"),
            Triple(WrittenNote('c', 0, 8), "C8", "c⁵"),
        )
        assertEquals(expected.map { it.second }, expected.map { EnglishTexts.noteName(it.first) })
        assertEquals(expected.map { it.third }, expected.map { FinnishTexts.noteName(it.first) })
        assertEquals("subkontraoktaavi", FinnishTexts.octaveName(0))
        assertEquals("yksiviivainen oktaavi", FinnishTexts.octaveName(4))
        assertEquals("viisiviivainen oktaavi", FinnishTexts.octaveName(8))
        assertEquals("one-line octave", EnglishTexts.octaveName(4))
    }

    @Test
    fun namesTheSharpsAndFlats() {
        fun names(step: Char, alteration: Int) =
            WrittenNote(step, alteration, 4).let { EnglishTexts.noteName(it) to FinnishTexts.noteName(it) }
        assertEquals("F♯4" to "fis¹", names('f', 1))
        assertEquals("E♭4" to "es¹", names('e', -1))
        assertEquals("A♭4" to "as¹", names('a', -1))
        assertEquals("D♭4" to "des¹", names('d', -1))
        assertEquals("B♭4" to "b¹", names('b', -1))
        assertEquals("B4" to "h¹", names('b', 0))
        assertEquals("B♯4" to "his¹", names('b', 1))
        assertEquals("F♯♯4" to "fisis¹", names('f', 2))
        assertEquals("E♭♭4" to "eses¹", names('e', -2))
        assertEquals("A♭♭4" to "ases¹", names('a', -2))
        assertEquals("B♭♭4" to "heses¹", names('b', -2))
        assertEquals("Fis", FinnishTexts.noteName('f', 1))
    }

    @Test
    fun explainsTheKeySignature() {
        val note = WrittenNote('f', 1, 4)
        assertEquals(
            "This note sits on the F line, but you play F♯ because of the key signature.",
            EnglishTexts.keyHint(note, onLine = true),
        )
        assertEquals(
            "Nuotti on F:n viivavälissä, mutta etumerkinnän takia soitetaan Fis.",
            FinnishTexts.keyHint(note, onLine = false),
        )
        assertEquals("Key signature: 1 sharp. Every F is played as F♯.", EnglishTexts.keySignature(KeySignature(1)))
        assertEquals(
            "Key signature: 3 flats. Every B, E, and A is played flat: B♭, E♭, and A♭.",
            EnglishTexts.keySignature(KeySignature(-3)),
        )
        assertEquals("Etumerkintä: 1 ylennysmerkki. Jokainen F soitetaan Fis-nuottina.", FinnishTexts.keySignature(KeySignature(1)))
        assertEquals(
            "Etumerkintä: 2 alennusmerkkiä. Jokainen H ja E soitetaan alennettuna: B ja Es.",
            FinnishTexts.keySignature(KeySignature(-2)),
        )
        assertEquals("Etumerkintä: ei ylennysmerkkejä eikä alennusmerkkejä.", FinnishTexts.keySignature(KeySignature(0)))
    }
}
