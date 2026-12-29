package app.shadowscore.library

import app.shadowscore.player.TappedNote
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object TestFiles {
    private val dir = File(System.getProperty("testdata.dir") ?: error("The testdata.dir property is not set"))

    fun minuet(): ByteArray = file("minuet.musicxml")

    fun file(name: String): ByteArray = File(dir, name).readBytes()

    /** The notes of `notes.musicxml`, from the file that `testdata/tools/score-events.mjs` writes. */
    fun notes(): List<TappedNote> = File(dir, "notes.notes.txt").readLines().map { line ->
        val (pitch, step, key, staff) = line.split(" ")
        TappedNote(pitch.toInt(), step, key.toInt(), staff.toInt(), onLine = true)
    }

    /** Makes an MXL file: a ZIP file with the given entries. */
    fun zip(vararg entries: Pair<String, ByteArray>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            for ((name, bytes) in entries) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(bytes)
                zip.closeEntry()
            }
        }
        return out.toByteArray()
    }
}
