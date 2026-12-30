package app.shadowscore.library

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.shadowscore.PlatformBackHandler
import app.shadowscore.midi.PianoStatus
import app.shadowscore.text.Language
import app.shadowscore.text.LocalTexts
import app.shadowscore.theme.Colors
import app.shadowscore.theme.Icons
import app.shadowscore.theme.Spacing
import app.shadowscore.theme.Type
import app.shadowscore.ui.LanguageSwitch
import app.shadowscore.ui.PianoStatus
import app.shadowscore.ui.PrimaryButton
import app.shadowscore.ui.SecondaryButton

private val REMOVE_BUTTON_SIZE = 44.dp

/** The library screen, which lists the imported scores. The app opens to it. */
@Composable
fun LibraryScreen(
    entries: List<LibraryEntry>,
    pianoStatus: PianoStatus,
    language: Language,
    onLanguage: (Language) -> Unit,
    onTraining: () -> Unit,
    onImport: () -> Unit,
    onOpen: (LibraryEntry) -> Unit,
    onRemove: (LibraryEntry) -> Unit,
) {
    val texts = LocalTexts.current
    // The score that the app asks about before it removes it.
    var removing by remember { mutableStateOf<LibraryEntry?>(null) }
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .background(Colors.surfaceContainer)
                .padding(start = Spacing.xxxl, end = Spacing.xxxl, top = Spacing.xxl),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    BasicText(texts.scores, style = Type.scoreTitleLarge)
                    if (entries.isNotEmpty()) {
                        BasicText(texts.scoresCount(entries.size), style = Type.label)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md), verticalAlignment = Alignment.CenterVertically) {
                    LanguageSwitch(language, onLanguage)
                    PianoStatus(pianoStatus)
                    SecondaryButton(texts.training, onTraining)
                    PrimaryButton(texts.importScore, Icons.importFile, onClick = onImport)
                }
            }
            Spacer(Modifier.height(Spacing.xl))
            if (entries.isEmpty()) {
                BasicText(texts.noScores, style = Type.body)
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.lg),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    items(entries, key = { it.id }) { entry ->
                        ScoreCard(entry, onClick = { onOpen(entry) }, onRemove = { removing = entry })
                    }
                }
            }
        }
        removing?.let { entry ->
            RemoveDialog(
                title = entry.title,
                onCancel = { removing = null },
                onRemove = {
                    removing = null
                    onRemove(entry)
                },
            )
        }
    }
}

/** One score in the library, with a button to remove it. A broken score shows what went wrong. */
@Composable
fun ScoreCard(entry: LibraryEntry, onClick: () -> Unit, onRemove: () -> Unit, modifier: Modifier = Modifier) {
    val texts = LocalTexts.current
    val shape = RoundedCornerShape(16.dp)
    val frame = if (entry.broken) {
        modifier.drawBehind {
            val stroke = 1.5.dp.toPx()
            drawRoundRect(
                Colors.miss,
                cornerRadius = CornerRadius(16.dp.toPx()),
                style = Stroke(stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))),
            )
        }.clip(shape)
    } else {
        modifier.clip(shape).background(Colors.surface).border(1.5.dp, Colors.outlineVariant, shape).clickable(onClick = onClick)
    }
    Box(frame.fillMaxWidth()) {
        CardContent(entry, onRemove)
        if (!entry.broken) {
            RemoveButton(texts.removeScore(entry.title), onRemove, Modifier.align(Alignment.TopEnd).padding(Spacing.sm))
        }
    }
}

@Composable
private fun CardContent(entry: LibraryEntry, onRemove: () -> Unit) {
    val texts = LocalTexts.current
    // Keeps the texts next to the remove button from running under it.
    val heading = if (entry.broken) Modifier else Modifier.padding(end = REMOVE_BUTTON_SIZE + Spacing.sm - Spacing.lg)
    Column(Modifier.fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        BasicText(entry.title, style = Type.scoreTitle, maxLines = 2, modifier = heading)
        entry.score.composer?.let { BasicText(it, style = Type.label, maxLines = 1, modifier = heading) }
        if (entry.broken) {
            Row(
                Modifier.padding(top = Spacing.sm),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Image(Icons.warning, contentDescription = null, Modifier.size(20.dp), colorFilter = ColorFilter.tint(Colors.miss))
                BasicText(texts.cantReadFile, style = Type.body)
            }
            Divider()
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                BasicText(
                    texts.remove,
                    style = Type.label.copy(color = Colors.miss, fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.clickable(onClick = onRemove).padding(Spacing.xs),
                )
            }
        } else {
            val details = listOfNotNull(
                entry.score.key?.let(texts::keyName),
                entry.score.time,
                entry.score.bars.takeIf { it > 0 }?.let { texts.bars(it) },
            )
            if (details.isNotEmpty()) {
                BasicText(details.joinToString(" · "), style = Type.body, modifier = Modifier.padding(top = Spacing.sm))
            }
        }
    }
}

/** The quiet button in the corner of a score card. */
@Composable
private fun RemoveButton(contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.size(REMOVE_BUTTON_SIZE).clip(CircleShape).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            Icons.trash,
            contentDescription = contentDescription,
            Modifier.size(20.dp),
            colorFilter = ColorFilter.tint(Colors.textSecondary),
        )
    }
}

/**
 * Asks whether to remove a score, on top of the dimmed library. A tap outside the card and the back
 * button cancel.
 *
 * It isn't a platform dialog, because the window of an Android dialog can bring back the system bars
 * that the app hides.
 */
@Composable
private fun RemoveDialog(title: String, onCancel: () -> Unit, onRemove: () -> Unit) {
    val texts = LocalTexts.current
    val shape = RoundedCornerShape(16.dp)
    PlatformBackHandler(onCancel)
    Box(
        Modifier
            .fillMaxSize()
            .background(Colors.shadow.copy(alpha = 0.4f))
            .pointerInput(onCancel) { detectTapGestures { onCancel() } },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .width(440.dp)
                .shadow(16.dp, shape)
                .background(Colors.surface, shape)
                .pointerInput(Unit) { detectTapGestures {} }
                .padding(Spacing.xl),
        ) {
            BasicText(texts.removeQuestion(title), style = Type.scoreTitle)
            BasicText(
                texts.removeDetails,
                style = Type.body.copy(fontSize = 16.sp, lineHeight = 22.sp),
                modifier = Modifier.padding(top = Spacing.sm, bottom = Spacing.xl),
            )
            Row(Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                SecondaryButton(texts.cancel, onCancel)
                PrimaryButton(texts.remove, icon = null, onClick = onRemove)
            }
        }
    }
}

@Composable
private fun Divider() {
    Box(Modifier.padding(vertical = Spacing.sm).fillMaxWidth().height(1.5.dp).background(Colors.outlineVariant))
}
