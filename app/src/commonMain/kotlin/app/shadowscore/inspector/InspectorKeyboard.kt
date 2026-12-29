package app.shadowscore.inspector

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.shadowscore.music.KeySignature
import app.shadowscore.music.WrittenNote
import app.shadowscore.text.LocalTexts
import app.shadowscore.theme.Colors
import app.shadowscore.theme.Type

private const val LOWEST_KEY = 21 // A0
private const val HIGHEST_KEY = 108 // C8
private val blackKeys = setOf(1, 3, 6, 8, 10)

private fun isBlack(pitch: Int) = pitch.mod(12) in blackKeys

/**
 * The piano keys to show for the notes at [pitches]: whole octaves from C to C around the notes, at
 * least two of them, as far as a piano has keys.
 */
internal fun keyboardRange(pitches: List<Int>): IntRange {
    val lowest = minOf(pitches.min(), HIGHEST_KEY - 24)
    val low = lowest - lowest.mod(12)
    val high = maxOf(pitches.max() + (-pitches.max()).mod(12), low + 24)
    return (if (lowest >= LOWEST_KEY) maxOf(low, LOWEST_KEY) else low)..high
}

/**
 * A part of the piano keyboard with [notes] marked, and their names above the keys. The notes that
 * [key] changes are violet and the others amber. A paler color marks a note that a tie holds. A
 * violet dot marks the other piano keys that belong to the key signature.
 */
@Composable
internal fun InspectorKeyboard(notes: List<InspectedNote>, key: KeySignature, modifier: Modifier = Modifier) {
    val texts = LocalTexts.current
    val measurer = rememberTextMeasurer()
    val labelStyle = Type.label.copy(fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold)
    val range = keyboardRange(notes.map { it.pitch })
    val whites = range.filterNot(::isBlack)
    // If a note is both held and played, the played one decides the color.
    val byPitch = notes.sortedBy { !it.held }.associateBy { it.pitch }

    Canvas(modifier.fillMaxWidth().height(LABEL_HEIGHT + KEY_HEIGHT)) {
        val whiteWidth = size.width / whites.size
        val blackWidth = whiteWidth * 0.62f
        fun keyRect(pitch: Int): Rect {
            // A black key sits on the border of the white keys around it.
            val border = whites.count { it < pitch } * whiteWidth
            val top = LABEL_HEIGHT.toPx()
            return if (isBlack(pitch)) {
                Rect(Offset(border - blackWidth / 2, top), Size(blackWidth, BLACK_KEY_HEIGHT.toPx()))
            } else {
                Rect(Offset(border, top), Size(whiteWidth, KEY_HEIGHT.toPx()))
            }
        }

        for (pitch in whites + range.filter(::isBlack)) {
            val note = byPitch[pitch]
            val black = isBlack(pitch)
            val rect = keyRect(pitch)
            drawKey(rect, black, note?.color ?: if (black) Colors.keyBlack else Colors.surface)
            if (note == null && key.usesKey(pitch)) {
                val radius = minOf(4.dp.toPx(), rect.width * 0.3f)
                val bottom = if (black) 12.dp else 35.dp
                drawCircle(
                    if (black) Colors.keySignatureSoft else Colors.keySignature,
                    radius,
                    Offset(rect.center.x, rect.bottom - bottom.toPx()),
                )
            }
        }
        for (pitch in whites.filter { it % 12 == 0 }) {
            val note = byPitch[pitch]
            val rect = keyRect(pitch)
            val name = texts.noteName(WrittenNote.of(pitch, 'c'))
            // On a marked key, the name has the color for that key, so it can't extend past the key.
            if (note != null && measurer.measure(name, labelStyle).size.width > rect.width) continue
            val style = labelStyle.copy(color = note?.onColor ?: Colors.textSecondary)
            drawLabel(measurer, name, style, rect.center.x, rect.bottom - 20.dp.toPx())
        }

        // Leave out a name that doesn't fit next to the one before it. The list of notes has them all.
        var free = Float.NEGATIVE_INFINITY
        for (note in byPitch.values.sortedBy { it.pitch }) {
            val style = labelStyle.copy(
                color = if (note.changedByKey) Colors.keySignature else Colors.onKeyNoteContainer,
                fontWeight = FontWeight.Bold,
            )
            val name = texts.noteName(note.written)
            val center = keyRect(note.pitch).center.x
            val width = measurer.measure(name, style).size.width
            if (center - width / 2 < free) continue
            drawLabel(measurer, name, style, center, 0f)
            free = center + width / 2 + 2.dp.toPx()
        }
    }
}

private val LABEL_HEIGHT = 20.dp
private val KEY_HEIGHT = 112.dp
private val BLACK_KEY_HEIGHT = 70.dp

private val InspectedNote.color: Color
    get() = when {
        changedByKey -> if (held) Colors.keySignatureSoft else Colors.keySignature
        else -> if (held) Colors.keyNoteContainer else Colors.keyNote
    }

/** The color of text on a key with [color]. */
private val InspectedNote.onColor: Color
    get() = when {
        changedByKey -> if (held) Colors.onKeySignatureContainer else Colors.onPrimary
        else -> Colors.onKeyNoteContainer
    }

private fun DrawScope.drawKey(rect: Rect, black: Boolean, color: Color) {
    val corner = CornerRadius((if (black) 2.dp else 4.dp).toPx())
    val path = Path().apply { addRoundRect(RoundRect(rect, bottomLeft = corner, bottomRight = corner)) }
    drawPath(path, color)
    drawPath(path, if (black) Colors.keyBlack else Colors.outline, style = Stroke(1.dp.toPx()))
}

private fun DrawScope.drawLabel(measurer: TextMeasurer, text: String, style: TextStyle, center: Float, top: Float) {
    val layout = measurer.measure(text, style)
    drawText(layout, topLeft = Offset(center - layout.size.width / 2f, top))
}
