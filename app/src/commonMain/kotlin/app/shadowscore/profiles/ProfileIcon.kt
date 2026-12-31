package app.shadowscore.profiles

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.shadowscore.theme.Colors
import app.shadowscore.theme.Icons
import app.shadowscore.theme.Type

/**
 * The round icon of a profile: the first letter of its name, or a placeholder image for the guest.
 *
 * @param profile the profile, or null for the guest.
 */
@Composable
fun ProfileIcon(profile: Profile?, size: Dp, modifier: Modifier = Modifier) {
    val base = modifier.size(size).clip(CircleShape).border(1.5.dp, Colors.outlineVariant, CircleShape)
    if (profile == null) {
        Box(base.background(Colors.surface), contentAlignment = Alignment.Center) {
            Image(
                Icons.person,
                contentDescription = null,
                Modifier.size(size * 0.55f),
                colorFilter = ColorFilter.tint(Colors.textPrimary),
            )
        }
    } else {
        val (container, onContainer) = letterColors(profile.id)
        Box(base.background(container), contentAlignment = Alignment.Center) {
            val fontSize = (size.value * 0.42f).sp
            BasicText(
                initial(profile.name),
                style = Type.button.copy(color = onContainer, fontSize = fontSize, lineHeight = fontSize * 1.2f),
            )
        }
    }
}

/** The colors of the letter icons. The profile ID picks one, so that a profile keeps its color. */
private fun letterColors(id: String) = when (id.last().digitToInt(16) % 3) {
    0 -> Colors.hitContainer to Colors.onHitContainer
    1 -> Colors.keyNoteContainer to Colors.onKeyNoteContainer
    else -> Colors.keySignatureContainer to Colors.onKeySignatureContainer
}

/** The first letter of a name in upper case. An emoji can take two chars, so a name that starts with one gives both. */
internal fun initial(name: String): String =
    name.take(if (name.firstOrNull()?.isHighSurrogate() == true) 2 else 1).uppercase()
