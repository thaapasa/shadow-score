package app.shadowscore.inspector

import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.shadowscore.music.KeySignature
import app.shadowscore.music.WrittenNote
import app.shadowscore.player.ScoreViewMessage
import app.shadowscore.player.TappedNote
import app.shadowscore.text.LocalTexts
import app.shadowscore.theme.Colors
import app.shadowscore.theme.Icons
import app.shadowscore.theme.Spacing
import app.shadowscore.theme.Type

private val CARD_WIDTH = 420.dp
private val NOTE_DISTANCE = 32.dp

/** A note in the inspector, with everything that the list and the keyboard show about it. */
internal data class InspectedNote(
    val pitch: Int,
    val written: WrittenNote,
    val changedByKey: Boolean,
    val staff: Int,
    val onLine: Boolean,
    val held: Boolean,
)

/** The notes to show, from the highest to the lowest. Two voices can share a note, which shows once. */
internal fun inspectedNotes(notes: List<TappedNote>): List<InspectedNote> = notes.map { note ->
    val written = WrittenNote.of(note.pitch, note.step.first())
    val changed = KeySignature(note.key).changes(written)
    InspectedNote(note.pitch, written, changed, note.staff, note.onLine, note.held)
}.distinct().sortedByDescending { it.pitch }

/**
 * The note inspector: a card next to the note that the player tapped. It shows the notes that start
 * there, where they are on the keyboard, and what the key signature changes.
 *
 * A tap on the card doesn't reach the score, but a tap outside it does, so that the player can go from
 * one note to another. The card stays in its place when the player scrolls the score.
 */
@Composable
fun NoteInspector(tap: ScoreViewMessage.TapNote, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val texts = LocalTexts.current
    val notes = inspectedNotes(tap.notes)
    val key = KeySignature(tap.notes.first().key)

    BoxWithConstraints(modifier.fillMaxSize()) {
        // The card goes to the side of the note that has more room.
        val left = if (tap.x.dp < maxWidth / 2) tap.x.dp + NOTE_DISTANCE else tap.x.dp - NOTE_DISTANCE - CARD_WIDTH
        val shape = RoundedCornerShape(12.dp)
        Column(
            Modifier
                .align(Alignment.CenterStart)
                .offset(x = left)
                .width(CARD_WIDTH)
                .heightIn(max = maxHeight - Spacing.lg * 2)
                .shadow(16.dp, shape)
                .background(Colors.surface, shape)
                .border(1.5.dp, Colors.outlineVariant, shape)
                .pointerInput(Unit) { detectTapGestures {} }
                .padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    BasicText(
                        // Both hands can share a piano key, which the player presses once.
                        texts.notesToPlay(notes.filterNot { it.held }.distinctBy { it.pitch }.size),
                        style = Type.button.copy(color = Colors.textPrimary),
                    )
                    BasicText(texts.bar(tap.bar), style = Type.body)
                }
                CloseButton(onClose)
            }
            // A big chord scrolls, so that the keyboard stays in view.
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(remember(tap) { ScrollState(0) }),
                verticalArrangement = Arrangement.spacedBy(Spacing.lg),
            ) {
                notes.forEach { NoteRow(it, tap.staves) }
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(Colors.surfaceContainer, RoundedCornerShape(8.dp))
                    .padding(vertical = Spacing.md, horizontal = Spacing.sm),
            ) {
                InspectorKeyboard(notes, key)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Box(Modifier.height(20.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(10.dp).background(Colors.keySignature, CircleShape))
                }
                BasicText(texts.keySignature(key), style = Type.label.copy(color = Colors.textPrimary))
            }
        }
    }
}

/** One note of the inspector: its name, its hand and octave, and how to play it if that isn't plain from the staff. */
@Composable
private fun NoteRow(note: InspectedNote, staves: Int) {
    val texts = LocalTexts.current
    val badge = if (note.changedByKey) Colors.keySignature else Colors.keyNoteContainer
    val onBadge = if (note.changedByKey) Colors.onPrimary else Colors.onKeyNoteContainer
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
            Box(
                Modifier
                    .height(48.dp)
                    .defaultMinSize(minWidth = 48.dp)
                    .background(badge, RoundedCornerShape(8.dp))
                    .padding(horizontal = Spacing.xs),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    texts.noteName(note.written.step, note.written.alteration),
                    style = Type.button.copy(fontSize = 24.sp, lineHeight = 29.sp, fontWeight = FontWeight.Bold, color = onBadge),
                )
            }
            Column {
                BasicText(
                    texts.noteName(note.written),
                    style = Type.button.copy(fontSize = 20.sp, lineHeight = 24.sp, color = Colors.textPrimary),
                )
                val hand = when {
                    staves != 2 -> null
                    note.staff == 1 -> texts.rightHand
                    else -> texts.leftHand
                }
                BasicText(listOfNotNull(hand, texts.octaveName(note.written.octave)).joinToString(" · "), style = Type.body)
            }
        }
        if (note.changedByKey) {
            val hint = texts.keyHint(note.written, note.onLine)
            Hint(hint, Colors.keySignatureContainer, Colors.onKeySignatureContainer)
        }
        if (note.held) Hint(texts.heldHint, Colors.keyNoteContainer, Colors.onKeyNoteContainer)
    }
}

@Composable
private fun Hint(text: String, background: Color, color: Color) {
    BasicText(
        text,
        style = Type.label.copy(color = color),
        modifier = Modifier
            .fillMaxWidth()
            .background(background, RoundedCornerShape(6.dp))
            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
    )
}

@Composable
private fun CloseButton(onClick: () -> Unit) {
    val label = LocalTexts.current.close
    Box(
        Modifier.size(44.dp).clip(CircleShape).clickable(role = Role.Button, onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Image(Icons.close, contentDescription = label, Modifier.size(24.dp), colorFilter = ColorFilter.tint(Colors.textSecondary))
    }
}
