package app.shadowscore.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import app.shadowscore.text.LocalTexts
import app.shadowscore.theme.Colors
import app.shadowscore.theme.Spacing
import app.shadowscore.theme.Type
import app.shadowscore.ui.PrimaryButton

private const val LOWEST = 24 // C1
private const val HIGHEST = 96 // C7
private val blackKeys = setOf(1, 3, 6, 8, 10)

/**
 * A keyboard for debug builds, to play notes without a piano, such as in the emulator. The keys of
 * the next event are amber, and "Play next" plays all of them. Several fingers can hold a chord.
 */
@Composable
fun DebugKeyboard(
    expected: List<Int>,
    onPress: (Int) -> Unit,
    onRelease: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth().height(132.dp).background(Colors.surface).padding(Spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PrimaryButton(LocalTexts.current.playNext, icon = null, onClick = {
            expected.forEach(onPress)
            expected.forEach(onRelease)
        })
        Keys(expected.toSet(), onPress, onRelease, Modifier.weight(1f).fillMaxHeight())
    }
}

@Composable
private fun Keys(expected: Set<Int>, onPress: (Int) -> Unit, onRelease: (Int) -> Unit, modifier: Modifier) {
    val whites = (LOWEST..HIGHEST).filter { it % 12 !in blackKeys }
    BoxWithConstraints(modifier) {
        val keyWidth = maxWidth / whites.size
        Row(Modifier.fillMaxSize()) {
            whites.forEach { pitch ->
                Key(pitch, expected, onPress, onRelease, Colors.surface, Modifier.width(keyWidth).fillMaxHeight())
            }
        }
        whites.forEachIndexed { index, pitch ->
            val black = pitch + 1
            if (black % 12 in blackKeys && black <= HIGHEST) {
                Key(
                    black,
                    expected,
                    onPress,
                    onRelease,
                    Colors.textPrimary,
                    Modifier
                        .offset(x = keyWidth * (index + 1) - keyWidth * 0.3f)
                        .width(keyWidth * 0.6f)
                        .fillMaxHeight(0.6f),
                )
            }
        }
    }
}

@Composable
private fun Key(
    pitch: Int,
    expected: Set<Int>,
    onPress: (Int) -> Unit,
    onRelease: (Int) -> Unit,
    color: Color,
    modifier: Modifier,
) {
    val currentOnPress by rememberUpdatedState(onPress)
    val currentOnRelease by rememberUpdatedState(onRelease)
    val shape = RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp)
    Box(
        modifier
            .clip(shape)
            .background(if (pitch in expected) Colors.position else color)
            .border(1.dp, Colors.outline, shape)
            .pointerInput(pitch) {
                detectTapGestures(
                    onPress = {
                        currentOnPress(pitch)
                        try {
                            awaitRelease()
                        } finally {
                            // Also when the finger slides away, or when the keyboard closes.
                            currentOnRelease(pitch)
                        }
                    },
                )
            },
        contentAlignment = Alignment.BottomCenter,
    ) {
        if (pitch % 12 == 0) {
            BasicText("C${pitch / 12 - 1}", style = Type.label, modifier = Modifier.padding(bottom = Spacing.xs))
        }
    }
}
