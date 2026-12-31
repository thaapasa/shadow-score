package app.shadowscore.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.shadowscore.midi.PianoStatus
import app.shadowscore.text.Language
import app.shadowscore.text.LocalTexts
import app.shadowscore.theme.Colors
import app.shadowscore.theme.Icons
import app.shadowscore.theme.Spacing
import app.shadowscore.theme.Type

/**
 * A round 44 dp button with an icon. The active state is filled with the primary color, and the
 * disabled state has a pale icon.
 */
@Composable
fun IconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    enabled: Boolean = true,
) {
    val shape = CircleShape
    val base = modifier.size(44.dp).clip(shape)
    val styled = if (active) {
        base.background(Colors.primary)
    } else {
        base.background(Colors.surface).border(1.5.dp, Colors.outlineVariant, shape)
    }
    Box(
        styled.clickable(enabled, role = Role.Button, onClickLabel = contentDescription, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(24.dp),
            colorFilter = ColorFilter.tint(
                when {
                    !enabled -> Colors.textDisabled
                    active -> Colors.onPrimary
                    else -> Colors.textPrimary
                },
            ),
        )
    }
}

/** The filled button of the main action of a screen, such as importing a score. The disabled state is pale. */
@Composable
fun PrimaryButton(
    text: String,
    icon: ImageVector?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Row(
        modifier
            .height(44.dp)
            .clip(CircleShape)
            .background(if (enabled) Colors.primary else Colors.outline)
            .clickable(enabled, role = Role.Button, onClick = onClick)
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

/** The outlined button of a less important action, such as canceling a dialog. */
@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .height(44.dp)
            .clip(CircleShape)
            .background(Colors.surface)
            .border(1.5.dp, Colors.outlineVariant, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.lg),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(text, style = Type.button.copy(color = Colors.textPrimary))
    }
}

/** A turning ring that shows that the app is working on something. */
@Composable
fun LoadingIndicator(contentDescription: String, modifier: Modifier = Modifier) {
    val angle by rememberInfiniteTransition().animateFloat(0f, 360f, infiniteRepeatable(tween(1_000, easing = LinearEasing)))
    Canvas(modifier.size(48.dp).progressSemantics().semantics { this.contentDescription = contentDescription }) {
        val stroke = Stroke(4.dp.toPx(), cap = StrokeCap.Round)
        inset(stroke.width / 2) {
            drawCircle(Colors.outline, style = stroke)
            drawArc(Colors.primary, startAngle = angle, sweepAngle = 90f, useCenter = false, style = stroke)
        }
    }
}

/** The chip that shows whether the digital piano is connected. */
@Composable
fun PianoStatus(status: PianoStatus, modifier: Modifier = Modifier) {
    val texts = LocalTexts.current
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
        Image(
            Icons.pianoKeys,
            contentDescription = null,
            Modifier.size(16.dp),
            colorFilter = ColorFilter.tint(if (connected) Colors.textSecondary else Colors.textDisabled),
        )
        BasicText(
            if (connected) texts.pianoConnected else texts.noPiano,
            style = Type.label.copy(color = if (connected) Colors.textPrimary else Colors.textSecondary),
        )
        Box(Modifier.size(8.dp).clip(CircleShape).background(if (connected) Colors.success else Colors.textDisabled))
    }
}

/** The control that switches the language of the app. It shows all languages, with the current one raised. */
@Composable
fun LanguageSwitch(language: Language, onSelect: (Language) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .height(44.dp)
            .clip(CircleShape)
            .background(Colors.surfaceContainer)
            .border(1.5.dp, Colors.outlineVariant, CircleShape)
            .padding(Spacing.xs)
            .selectableGroup(),
    ) {
        Language.entries.forEach { option ->
            val selected = option == language
            val base = Modifier.fillMaxHeight()
            Box(
                (if (selected) base.shadow(1.dp, CircleShape).background(Colors.surface) else base)
                    .clip(CircleShape)
                    .selectable(selected, role = Role.RadioButton) { onSelect(option) }
                    .padding(horizontal = Spacing.md),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    option.label,
                    style = Type.label.copy(
                        color = if (selected) Colors.textPrimary else Colors.textSecondary,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                )
            }
        }
    }
}
