package app.shadowscore.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import app.shadowscore.engine.PracticeTempo
import app.shadowscore.text.LocalTexts
import app.shadowscore.theme.Colors
import app.shadowscore.theme.Icons
import app.shadowscore.theme.Spacing
import app.shadowscore.theme.Type
import app.shadowscore.ui.IconButton

/**
 * The practice tempo, with buttons to make it slower and faster, and to turn the metronome on and off.
 *
 * @param percent the practice tempo as a percentage of the written tempo.
 * @param metronomeEnabled whether the metronome can tick. If not, its button looks disabled, also when
 *   the metronome is on.
 */
@Composable
fun TempoControl(
    tempo: PracticeTempo,
    percent: Int,
    onPercent: (Int) -> Unit,
    metronomeOn: Boolean,
    metronomeEnabled: Boolean,
    onMetronome: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val texts = LocalTexts.current
    Row(
        modifier
            .height(52.dp)
            .clip(CircleShape)
            .background(Colors.surface)
            .border(1.5.dp, Colors.outlineVariant, CircleShape)
            .padding(Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        IconButton(
            Icons.metronome,
            contentDescription = if (metronomeOn) texts.stopMetronome else texts.startMetronome,
            onClick = { onMetronome(!metronomeOn) },
            active = metronomeOn && metronomeEnabled,
            enabled = metronomeEnabled,
        )
        IconButton(
            Icons.minus,
            contentDescription = texts.slower,
            onClick = { onPercent(PracticeTempo.slower(percent)) },
            enabled = percent > PracticeTempo.SLOWEST,
        )
        Column(Modifier.width(88.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            BasicText(tempo.bpm(percent).toString(), style = Type.number, maxLines = 1)
            BasicText(
                if (tempo.isWritten) texts.percentOf(percent, tempo.bpm(100)) else texts.bpm,
                style = Type.numberDetail,
                maxLines = 1,
            )
        }
        IconButton(
            Icons.plus,
            contentDescription = texts.faster,
            onClick = { onPercent(PracticeTempo.faster(percent)) },
            enabled = percent < PracticeTempo.FASTEST,
        )
    }
}
