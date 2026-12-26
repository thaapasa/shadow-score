package app.shadowscore.library

import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object TestFiles {
    private val dir = File(System.getProperty("testdata.dir") ?: error("The testdata.dir property is not set"))

    fun minuet(): ByteArray = File(dir, "minuet.musicxml").readBytes()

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
