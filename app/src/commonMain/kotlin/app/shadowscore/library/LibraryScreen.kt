package app.shadowscore.library

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.shadowscore.midi.PianoStatus
import app.shadowscore.resources.Res
import app.shadowscore.resources.bars
import app.shadowscore.resources.cant_read_file
import app.shadowscore.resources.import_score
import app.shadowscore.resources.no_scores
import app.shadowscore.resources.remove
import app.shadowscore.resources.scores
import app.shadowscore.resources.scores_count
import app.shadowscore.theme.Colors
import app.shadowscore.theme.Icons
import app.shadowscore.theme.Spacing
import app.shadowscore.theme.Type
import app.shadowscore.ui.PianoStatus
import app.shadowscore.ui.PrimaryButton
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** The library screen, which lists the imported scores. The app opens to it. */
@Composable
fun LibraryScreen(
    entries: List<LibraryEntry>,
    pianoStatus: PianoStatus,
    onImport: () -> Unit,
    onOpen: (LibraryEntry) -> Unit,
    onRemove: (LibraryEntry) -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Colors.surfaceContainer)
            .padding(start = Spacing.xxxl, end = Spacing.xxxl, top = Spacing.xxl),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                BasicText(stringResource(Res.string.scores), style = Type.scoreTitleLarge)
                if (entries.isNotEmpty()) {
                    BasicText(pluralStringResource(Res.plurals.scores_count, entries.size, entries.size), style = Type.label)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md), verticalAlignment = Alignment.CenterVertically) {
                PianoStatus(pianoStatus)
                PrimaryButton(stringResource(Res.string.import_score), Icons.importFile, onClick = onImport)
            }
        }
        Spacer(Modifier.height(Spacing.xl))
        if (entries.isEmpty()) {
            BasicText(stringResource(Res.string.no_scores), style = Type.body)
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.lg),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(entries, key = { it.id }) { entry ->
                    ScoreCard(entry, onClick = { onOpen(entry) }, onRemove = { onRemove(entry) })
                }
            }
        }
    }
}

/** One score in the library. A broken score shows what went wrong, and a button to remove it. */
@Composable
fun ScoreCard(entry: LibraryEntry, onClick: () -> Unit, onRemove: () -> Unit, modifier: Modifier = Modifier) {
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
    Column(frame.fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        BasicText(entry.title, style = Type.scoreTitle, maxLines = 2)
        entry.score.composer?.let { BasicText(it, style = Type.label, maxLines = 1) }
        if (entry.broken) {
            Row(
                Modifier.padding(top = Spacing.sm),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Image(Icons.warning, contentDescription = null, Modifier.size(20.dp), colorFilter = ColorFilter.tint(Colors.miss))
                BasicText(stringResource(Res.string.cant_read_file), style = Type.body)
            }
            Divider()
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                BasicText(
                    stringResource(Res.string.remove),
                    style = Type.label.copy(color = Colors.miss, fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.clickable(onClick = onRemove).padding(Spacing.xs),
                )
            }
        } else {
            val details = listOfNotNull(
                entry.score.key,
                entry.score.time,
                entry.score.bars.takeIf { it > 0 }?.let { pluralStringResource(Res.plurals.bars, it, it) },
            )
            if (details.isNotEmpty()) {
                BasicText(details.joinToString(" · "), style = Type.body, modifier = Modifier.padding(top = Spacing.sm))
            }
        }
    }
}

@Composable
private fun Divider() {
    Box(Modifier.padding(vertical = Spacing.sm).fillMaxWidth().height(1.5.dp).background(Colors.outlineVariant))
}
