package app.shadowscore.library

import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

internal actual fun readCompressedMusicXml(bytes: ByteArray): String {
    val entries = mutableMapOf<String, ByteArray>()
    ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
        while (true) {
            val entry = zip.nextEntry ?: break
            if (!entry.isDirectory) entries[entry.name] = zip.readBytes()
        }
    }
    // META-INF/container.xml names the score file. Without it, take the first XML file.
    val container = entries["META-INF/container.xml"]?.let(::decodeText)
    val rootFile = container?.let { Regex("""full-path="([^"]+)"""").find(it)?.groupValues?.get(1) }
    val score = rootFile?.let(entries::get)
        ?: entries.entries.firstOrNull { (name, _) ->
            !name.startsWith("META-INF/") && (name.endsWith(".xml") || name.endsWith(".musicxml"))
        }?.value
        ?: throw ScoreFileException("The MXL file has no MusicXML score")
    return decodeText(score)
}
