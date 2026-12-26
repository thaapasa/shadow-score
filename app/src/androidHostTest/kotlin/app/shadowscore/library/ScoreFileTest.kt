package app.shadowscore.library

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ScoreFileTest {
    @Test
    fun readsMusicXml() {
        val xml = readScoreFile(TestFiles.minuet())
        assertEquals(ScoreMetadata("Minuet in G", "Christian Petzold", "G major", "3/4", 32), scoreMetadata(xml))
    }

    @Test
    fun readsTheScoreThatTheContainerOfAnMxlFileNames() {
        val container = """<container><rootfiles><rootfile full-path="score/minuet.xml"/></rootfiles></container>"""
        val mxl = TestFiles.zip(
            "mimetype" to "application/vnd.recordare.musicxml".encodeToByteArray(),
            "META-INF/container.xml" to container.encodeToByteArray(),
            "other.xml" to "<other/>".encodeToByteArray(),
            "score/minuet.xml" to TestFiles.minuet(),
        )
        assertTrue(readScoreFile(mxl).contains("<work-title>Minuet in G</work-title>"))
    }

    @Test
    fun readsAnMxlFileWithoutAContainer() {
        val mxl = TestFiles.zip("minuet.musicxml" to TestFiles.minuet())
        assertTrue(readScoreFile(mxl).contains("<score-partwise"))
    }

    @Test
    fun readsUtf16() {
        val xml = "﻿<?xml version=\"1.0\" encoding=\"UTF-16\"?><score-partwise><work><work-title>Für Elise</work-title></work></score-partwise>"
        val bytes = xml.toByteArray(Charsets.UTF_16LE)
        assertEquals("Für Elise", scoreMetadata(readScoreFile(bytes)).title)
    }

    @Test
    fun rejectsFilesThatArentMusicXml() {
        assertFailsWith<ScoreFileException> { readScoreFile("<html></html>".encodeToByteArray()) }
        assertFailsWith<ScoreFileException> { readScoreFile(TestFiles.zip("a.txt" to "text".encodeToByteArray())) }
        assertFailsWith<ScoreFileException> { readScoreFile(byteArrayOf(0x25, 0x50, 0x44, 0x46)) }
    }

    @Test
    fun readsMinorKeysAndEntitiesAndTheMovementTitle() {
        val xml = """<score-partwise><movement-title>Ballade &amp; Song</movement-title>
            <identification><creator type="lyricist">X</creator><creator type="composer">Friedrich
            Burgmüller</creator></identification><part id="P1"><measure number="1"><attributes>
            <key><fifths>0</fifths><mode>minor</mode></key></attributes></measure><measure number="2"/></part>
            </score-partwise>"""
        assertEquals(ScoreMetadata("Ballade & Song", "Friedrich Burgmüller", "A minor", null, 2), scoreMetadata(xml))
    }
}
