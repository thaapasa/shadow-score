package app.shadowscore.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.shadowscore.resources.Res
import app.shadowscore.resources.inter
import app.shadowscore.resources.source_serif
import org.jetbrains.compose.resources.Font

/**
 * The colors of the app. The names follow the `color.*` tokens of the design in
 * `design/ShadowScore/Styles/default.ds`, with the same values.
 */
object Colors {
    val surface = Color(0xFFF8F8F8)
    val surfaceContainer = Color(0xFFF1F0F0)
    val outline = Color(0xFFC7C5C3)
    val outlineVariant = Color(0xFFE1E0DF)
    val textPrimary = Color(0xFF393733)
    val textSecondary = Color(0xFF46443F)
    val textDisabled = Color(0xFFC7C5C3)
    val primary = Color(0xFF1E2F55)
    val onPrimary = Color(0xFFF8F8F8)
    val primaryContainer = Color(0xFFF4F5F7)
    val hit = Color(0xFF1F8BFF)
    val hitContainer = Color(0xFFE4EDF7)
    val onHitContainer = Color(0xFF004E9A)
    val miss = Color(0xFFF0479B)
    val position = Color(0xFFFFB020)
    val keyNote = position
    val keyNoteContainer = Color(0xFFF7EFE5)
    val onKeyNoteContainer = Color(0xFF8B5D00)
    val keyBlack = Color(0xFF2A2826)
    val keySignature = Color(0xFF7B61FF)
    val keySignatureSoft = Color(0xFFB5B3F6)
    val keySignatureContainer = Color(0xFFE9E9F8)
    val onKeySignatureContainer = Color(0xFF4830A4)
    val success = Color(0xFF00C950)
    val shadow = Color(0xFF1E1D1B)

    /** The page behind the line cards of the cards style. */
    val cardsPage = Color(0xFFE8ECF5)
}

/** The spacing steps of the design, `spacing.xs` to `spacing.3xl`. */
object Spacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val xxxl = 48.dp
}

/** Inter for the interface, and Source Serif 4 for the titles of the scores. */
object Fonts {
    val sans: FontFamily
        @Composable get() = FontFamily(
            Font(Res.font.inter, FontWeight.Normal),
            Font(Res.font.inter, FontWeight.Medium),
            Font(Res.font.inter, FontWeight.SemiBold),
            Font(Res.font.inter, FontWeight.Bold),
        )

    val serif: FontFamily
        @Composable get() = FontFamily(Font(Res.font.source_serif, FontWeight.Normal))
}

/** The text styles of the design. */
object Type {
    val scoreTitleLarge: TextStyle
        @Composable get() = TextStyle(fontFamily = Fonts.serif, fontSize = 36.sp, lineHeight = 43.sp, color = Colors.textPrimary)

    val scoreTitle: TextStyle
        @Composable get() = TextStyle(fontFamily = Fonts.serif, fontSize = 24.sp, lineHeight = 30.sp, color = Colors.textPrimary)

    val label: TextStyle
        @Composable get() = TextStyle(
            fontFamily = Fonts.sans,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium,
            color = Colors.textSecondary,
        )

    val body: TextStyle
        @Composable get() = label.copy(fontWeight = FontWeight.Normal)

    /** A number that changes in place, such as the tempo. All digits have the same width. */
    val number: TextStyle
        @Composable get() = TextStyle(
            fontFamily = Fonts.sans,
            fontSize = 24.sp,
            lineHeight = 29.sp,
            fontWeight = FontWeight.SemiBold,
            fontFeatureSettings = "tnum",
            color = Colors.textPrimary,
        )

    val numberDetail: TextStyle
        @Composable get() = TextStyle(
            fontFamily = Fonts.sans,
            fontSize = 12.sp,
            lineHeight = 15.sp,
            fontWeight = FontWeight.Medium,
            fontFeatureSettings = "tnum",
            color = Colors.textSecondary,
        )

    val button: TextStyle
        @Composable get() = TextStyle(
            fontFamily = Fonts.sans,
            fontSize = 16.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.SemiBold,
            color = Colors.onPrimary,
        )
}
