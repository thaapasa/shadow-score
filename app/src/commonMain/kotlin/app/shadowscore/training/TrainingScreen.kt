package app.shadowscore.training

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.shadowscore.midi.PianoStatus
import app.shadowscore.text.LocalTexts
import app.shadowscore.theme.Colors
import app.shadowscore.theme.Icons
import app.shadowscore.theme.Spacing
import app.shadowscore.theme.Type
import app.shadowscore.ui.IconButton
import app.shadowscore.ui.PianoStatus

/** The training screen, which lists the levels with their high scores. The player can start any of them. */
@Composable
fun TrainingScreen(
    results: TrainingResults,
    pianoStatus: PianoStatus,
    onLevel: (TrainingLevel) -> Unit,
    onBack: () -> Unit,
) {
    val texts = LocalTexts.current
    Column(
        Modifier
            .fillMaxSize()
            .background(Colors.surfaceContainer)
            .padding(start = Spacing.xxxl, end = Spacing.xxxl, top = Spacing.xxl),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.lg)) {
            IconButton(Icons.back, contentDescription = texts.back, onClick = onBack)
            BasicText(texts.training, style = Type.scoreTitleLarge, modifier = Modifier.weight(1f))
            PianoStatus(pianoStatus)
        }
        Spacer(Modifier.height(Spacing.xl))
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            contentPadding = PaddingValues(bottom = Spacing.xxl),
            horizontalArrangement = Arrangement.spacedBy(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(TrainingLevel.entries) { level ->
                LevelCard(level, results.highScore(level), onClick = { onLevel(level) })
            }
        }
    }
}

/** One level of the training: what the player reads, and the high score. */
@Composable
fun LevelCard(level: TrainingLevel, highScore: Int?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val texts = LocalTexts.current
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Colors.surface)
            .border(1.5.dp, Colors.outlineVariant, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.lg, vertical = Spacing.md),
    ) {
        Row(Modifier.heightIn(min = 24.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicText(texts.level(level.number), style = Type.label, modifier = Modifier.weight(1f))
            if (highScore != null && highScore >= MASTERED_PERCENT) Badge(texts.mastered)
        }
        BasicText(texts.levelName(level), style = Type.button.copy(color = Colors.textPrimary), maxLines = 1)
        BasicText(texts.levelKeys(level.signs), style = Type.body, maxLines = 1)
        BasicText(
            highScore?.let(texts::highScore) ?: texts.noHighScore,
            style = if (highScore == null) Type.body else Type.label.copy(color = Colors.textPrimary, fontWeight = FontWeight.SemiBold),
            modifier = Modifier.padding(top = Spacing.xs),
        )
    }
}

/** A small blue label for good news, such as a new high score. */
@Composable
internal fun Badge(text: String, modifier: Modifier = Modifier) {
    Box(modifier.background(Colors.hitContainer, CircleShape).padding(horizontal = Spacing.md, vertical = 2.dp)) {
        BasicText(text, style = Type.label.copy(color = Colors.onHitContainer))
    }
}
