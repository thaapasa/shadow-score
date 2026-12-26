package app.shadowscore.library

/** What the library shows about a score. */
data class ScoreMetadata(
    val title: String?,
    val composer: String?,
    /** The key, such as "G major", from the first key signature. */
    val key: String?,
    /** The first time signature, such as "3/4". */
    val time: String?,
    val bars: Int,
)

class ScoreFileException(message: String) : Exception(message)

/**
 * Reads the MusicXML text of a score file. The file is either MusicXML or compressed MusicXML
 * (MXL), which is a ZIP file.
 *
 * @throws ScoreFileException if the file isn't a MusicXML score.
 */
fun readScoreFile(bytes: ByteArray): String {
    val xml = if (isZip(bytes)) readCompressedMusicXml(bytes) else decodeText(bytes)
    if (!isMusicXml(xml)) throw ScoreFileException("The file is not a MusicXML score")
    return xml
}

/** Reads the MusicXML file inside an MXL file. */
internal expect fun readCompressedMusicXml(bytes: ByteArray): String

private fun isZip(bytes: ByteArray) =
    bytes.size >= 4 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte() &&
        bytes[2] == 3.toByte() && bytes[3] == 4.toByte()

internal fun decodeText(bytes: ByteArray): String {
    fun b(i: Int) = bytes[i].toInt() and 0xFF
    return when {
        bytes.size >= 3 && b(0) == 0xEF && b(1) == 0xBB && b(2) == 0xBF -> bytes.decodeToString(3, bytes.size)
        bytes.size >= 2 && b(0) == 0xFF && b(1) == 0xFE -> decodeUtf16(bytes, littleEndian = true)
        bytes.size >= 2 && b(0) == 0xFE && b(1) == 0xFF -> decodeUtf16(bytes, littleEndian = false)
        else -> bytes.decodeToString()
    }
}

private fun decodeUtf16(bytes: ByteArray, littleEndian: Boolean): String {
    val chars = CharArray((bytes.size - 2) / 2) { i ->
        val lo = bytes[2 + i * 2 + (if (littleEndian) 0 else 1)].toInt() and 0xFF
        val hi = bytes[2 + i * 2 + (if (littleEndian) 1 else 0)].toInt() and 0xFF
        ((hi shl 8) or lo).toChar()
    }
    return chars.concatToString()
}

private fun isMusicXml(xml: String) = xml.contains("<score-partwise") || xml.contains("<score-timewise")

/** Reads the title, the composer, and the other details of a MusicXML score. */
fun scoreMetadata(xml: String): ScoreMetadata {
    val title = element(xml, "work-title") ?: element(xml, "movement-title")
    val composer = Regex("""<creator[^>]*type="composer"[^>]*>([^<]*)</creator>""").find(xml)?.groupValues?.get(1)
    val fifths = element(xml, "fifths")?.toIntOrNull()
    val mode = element(xml, "mode")
    val beats = element(xml, "beats")
    val beatType = element(xml, "beat-type")
    val firstPart = Regex("""<part\s[^>]*>""").find(xml)?.let { start ->
        val end = xml.indexOf("</part>", start.range.last)
        xml.substring(start.range.first, if (end < 0) xml.length else end)
    }
    val bars = firstPart?.let { Regex("""<measure[\s>]""").findAll(it).count() } ?: 0
    return ScoreMetadata(
        title = title?.let(::cleanText),
        composer = composer?.let(::cleanText),
        key = fifths?.let { keyName(it, mode) },
        time = if (beats != null && beatType != null) "$beats/$beatType" else null,
        bars = bars,
    )
}

private fun element(xml: String, name: String): String? =
    Regex("""<$name(?:\s[^>]*)?>([^<]*)</$name>""").find(xml)?.groupValues?.get(1)?.takeIf { it.isNotBlank() }

private fun cleanText(text: String): String? =
    text.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&apos;", "'")
        .replace("&amp;", "&").replace(Regex("""\s+"""), " ").trim().takeIf { it.isNotEmpty() }

private val majorKeys = listOf("C♭", "G♭", "D♭", "A♭", "E♭", "B♭", "F", "C", "G", "D", "A", "E", "B", "F♯", "C♯")
private val minorKeys = listOf("A♭", "E♭", "B♭", "F", "C", "G", "D", "A", "E", "B", "F♯", "C♯", "G♯", "D♯", "A♯")

private fun keyName(fifths: Int, mode: String?): String? {
    val index = fifths + 7
    if (index !in majorKeys.indices) return null
    return if (mode == "minor") "${minorKeys[index]} minor" else "${majorKeys[index]} major"
}
