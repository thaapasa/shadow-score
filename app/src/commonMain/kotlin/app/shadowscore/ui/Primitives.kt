package app.shadowscore.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.shadowscore.midi.PianoStatus
import app.shadowscore.resources.Res
import app.shadowscore.resources.no_piano
import app.shadowscore.resources.piano_connected
import app.shadowscore.theme.Colors
import app.shadowscore.theme.Icons
import app.shadowscore.theme.Spacing
import app.shadowscore.theme.Type
import org.jetbrains.compose.resources.stringResource

/** A round 44 dp button with an icon. The active state is filled with the primary color. */
@Composable
fun IconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
) {
    val shape = CircleShape
    val base = modifier.size(44.dp).clip(shape)
    val styled = if (active) {
        base.background(Colors.primary)
    } else {
        base.background(Colors.surface).border(1.5.dp, Colors.outlineVariant, shape)
    }
    Box(
        styled.clickable(role = Role.Button, onClickLabel = contentDescription, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(24.dp),
            colorFilter = ColorFilter.tint(if (active) Colors.onPrimary else Colors.textPrimary),
        )
    }
}

/** The filled button of the main action of a screen, such as importing a score. */
@Composable
fun PrimaryButton(text: String, icon: ImageVector?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .height(44.dp)
            .clip(CircleShape)
            .background(Colors.primary)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(PaddingValues(horizontal = Spacing.lg)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        if (icon != null) {
            Image(icon, contentDescription = null, Modifier.size(20.dp), colorFilter = ColorFilter.tint(Colors.onPrimary))
        }
        BasicText(text, style = Type.button)
    }
}

/** The chip that shows whether the digital piano is connected. */
@Composable
fun PianoStatus(status: PianoStatus, modifier: Modifier = Modifier) {
    val connected = status is PianoStatus.Connected
    Row(
        modifier
            .height(32.dp)
            .clip(CircleShape)
            .background(Colors.surface)
            .border(1.5.dp, Colors.outlineVariant, CircleShape)
            .padding(horizontal = Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Image(Icons.pianoKeys, contentDescription = null, Modifier.size(16.dp), colorFilter = ColorFilter.tint(Colors.textPrimary))
        BasicText(
            stringResource(if (connected) Res.string.piano_connected else Res.string.no_piano),
            style = Type.label.copy(color = Colors.textPrimary),
        )
        if (connected) Box(Modifier.size(8.dp).clip(CircleShape).background(Colors.success))
    }
}
