package app.shadowscore.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.shadowscore.PlatformBackHandler
import app.shadowscore.text.LocalTexts
import app.shadowscore.theme.Colors
import app.shadowscore.theme.Spacing
import app.shadowscore.theme.Type

/**
 * A card on top of the dimmed screen. It stays in the middle of the space above the keyboard.
 *
 * It isn't a platform dialog, because the window of an Android dialog can bring back the system bars
 * that the app hides.
 */
@Composable
fun ModalCard(width: Dp, onBack: () -> Unit, onTapOutside: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    PlatformBackHandler(onBack)
    Box(
        Modifier
            .fillMaxSize()
            .background(Colors.shadow.copy(alpha = 0.4f))
            .pointerInput(onTapOutside) { detectTapGestures { onTapOutside() } }
            .imePadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .width(width)
                .shadow(16.dp, shape)
                .background(Colors.surface, shape)
                .pointerInput(Unit) { detectTapGestures {} }
                .padding(Spacing.xl),
            content = content,
        )
    }
}

/** Asks before the app deletes something. A tap outside the card and the back button cancel. */
@Composable
fun ConfirmDialog(title: String, details: String, action: String, onCancel: () -> Unit, onConfirm: () -> Unit) {
    ModalCard(width = 440.dp, onBack = onCancel, onTapOutside = onCancel) {
        BasicText(title, style = Type.scoreTitle)
        DialogText(details, Modifier.padding(top = Spacing.sm, bottom = Spacing.xl))
        Row(Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
            SecondaryButton(LocalTexts.current.cancel, onCancel)
            PrimaryButton(action, icon = null, onClick = onConfirm)
        }
    }
}

/** The text of a dialog, which is larger than the body text of the screens. */
@Composable
fun DialogText(text: String, modifier: Modifier = Modifier) {
    BasicText(text, style = Type.body.copy(fontSize = 16.sp, lineHeight = 22.sp), modifier = modifier)
}
