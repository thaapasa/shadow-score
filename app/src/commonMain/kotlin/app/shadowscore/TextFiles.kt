package app.shadowscore

import kotlinx.io.buffered
import kotlinx.io.files.FileSystem
import kotlinx.io.files.Path
import kotlinx.io.writeString

/** Writes a text file through a temporary file, so that a crash never leaves a half-written file. */
internal fun FileSystem.writeTextAtomically(path: Path, text: String) {
    val temporary = Path("$path.new")
    sink(temporary).buffered().use { it.writeString(text) }
    atomicMove(temporary, path)
}
