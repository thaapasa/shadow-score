package app.shadowscore.text

import kotlin.test.Test
import kotlin.test.assertEquals

class TextsTest {
    @Test
    fun countsInBothLanguages() {
        assertEquals("1 bar", EnglishTexts.bars(1))
        assertEquals("32 bars", EnglishTexts.bars(32))
        assertEquals("1 tahti", FinnishTexts.bars(1))
        assertEquals("32 tahtia", FinnishTexts.bars(32))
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
}
