package app.shadowscore.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** The line icons of the app, drawn on a 24 × 24 grid like the Phosphor icons of the design. */
object Icons {
    val back: ImageVector by lazy {
        icon("Back") {
            moveTo(15f, 5f)
            lineTo(8f, 12f)
            lineTo(15f, 19f)
        }
    }

    val close: ImageVector by lazy {
        icon("Close") {
            moveTo(5f, 5f)
            lineTo(19f, 19f)
            moveTo(19f, 5f)
            lineTo(5f, 19f)
        }
    }

    val play: ImageVector by lazy {
        icon("Play") {
            moveTo(7f, 4.5f)
            lineTo(19f, 12f)
            lineTo(7f, 19.5f)
            close()
        }
    }

    val stop: ImageVector by lazy {
        icon("Stop") {
            moveTo(6f, 6f)
            lineTo(18f, 6f)
            lineTo(18f, 18f)
            lineTo(6f, 18f)
            close()
        }
    }

    val metronome: ImageVector by lazy {
        icon("Metronome") {
            moveTo(8.5f, 3f)
            lineTo(15f, 3f)
            lineTo(20f, 20.5f)
            lineTo(3.5f, 20.5f)
            close()
            moveTo(5f, 15.5f)
            lineTo(18.5f, 15.5f)
            moveTo(11.5f, 15.5f)
            lineTo(20f, 6.5f)
        }
    }

    val minus: ImageVector by lazy {
        icon("Minus") {
            moveTo(4f, 12f)
            lineTo(20f, 12f)
        }
    }

    val plus: ImageVector by lazy {
        icon("Plus") {
            moveTo(4f, 12f)
            lineTo(20f, 12f)
            moveTo(12f, 4f)
            lineTo(12f, 20f)
        }
    }

    val pianoKeys: ImageVector by lazy {
        icon("PianoKeys") {
            moveTo(4f, 3.5f)
            lineTo(20f, 3.5f)
            lineTo(20f, 20.5f)
            lineTo(4f, 20.5f)
            close()
            moveTo(9.5f, 3.5f)
            lineTo(9.5f, 20.5f)
            moveTo(14.5f, 3.5f)
            lineTo(14.5f, 20.5f)
            moveTo(7.5f, 3.5f)
            lineTo(7.5f, 12f)
            lineTo(11.5f, 12f)
            lineTo(11.5f, 3.5f)
            moveTo(12.5f, 3.5f)
            lineTo(12.5f, 12f)
            lineTo(16.5f, 12f)
            lineTo(16.5f, 3.5f)
        }
    }

    val importFile: ImageVector by lazy {
        icon("ImportFile") {
            moveTo(14f, 3f)
            lineTo(6f, 3f)
            lineTo(6f, 21f)
            lineTo(18f, 21f)
            lineTo(18f, 7f)
            close()
            moveTo(14f, 3f)
            lineTo(14f, 7f)
            lineTo(18f, 7f)
            moveTo(12f, 10f)
            lineTo(12f, 17f)
            moveTo(9f, 14f)
            lineTo(12f, 17f)
            lineTo(15f, 14f)
        }
    }

    val trash: ImageVector by lazy {
        icon("Trash") {
            moveTo(4f, 6f)
            lineTo(20f, 6f)
            moveTo(8.5f, 6f)
            lineTo(8.5f, 3f)
            lineTo(15.5f, 3f)
            lineTo(15.5f, 6f)
            moveTo(6f, 6f)
            lineTo(6f, 20.5f)
            lineTo(18f, 20.5f)
            lineTo(18f, 6f)
            moveTo(10f, 10.5f)
            lineTo(10f, 16f)
            moveTo(14f, 10.5f)
            lineTo(14f, 16f)
        }
    }

    val warning: ImageVector by lazy {
        icon("Warning") {
            moveTo(12f, 3.5f)
            lineTo(21.5f, 20f)
            lineTo(2.5f, 20f)
            close()
            moveTo(12f, 10f)
            lineTo(12f, 14f)
            moveTo(12f, 17f)
            lineTo(12f, 17.2f)
        }
    }

    /** The placeholder image of the guest profile. */
    val person: ImageVector by lazy {
        icon("Person") {
            moveTo(8f, 8f)
            arcTo(4f, 4f, 0f, isMoreThanHalf = true, isPositiveArc = true, 16f, 8f)
            arcTo(4f, 4f, 0f, isMoreThanHalf = true, isPositiveArc = true, 8f, 8f)
            close()
            moveTo(4f, 20.5f)
            curveTo(5f, 17f, 8f, 15f, 12f, 15f)
            curveTo(16f, 15f, 19f, 17f, 20f, 20.5f)
        }
    }

    val pencil: ImageVector by lazy {
        icon("Pencil") {
            moveTo(4f, 20f)
            lineTo(4f, 16f)
            lineTo(16f, 4f)
            lineTo(20f, 8f)
            lineTo(8f, 20f)
            close()
            moveTo(13f, 7f)
            lineTo(17f, 11f)
        }
    }

    val check: ImageVector by lazy {
        icon("Check") {
            moveTo(4.5f, 12.5f)
            lineTo(9.5f, 17.5f)
            lineTo(19.5f, 7f)
        }
    }

    /** A small keyboard, for the debug keyboard that plays notes without a piano. */
    val keyboard: ImageVector by lazy {
        icon("Keyboard") {
            moveTo(2.5f, 6f)
            lineTo(21.5f, 6f)
            lineTo(21.5f, 18f)
            lineTo(2.5f, 18f)
            close()
            moveTo(6f, 10f)
            lineTo(6.2f, 10f)
            moveTo(10f, 10f)
            lineTo(10.2f, 10f)
            moveTo(14f, 10f)
            lineTo(14.2f, 10f)
            moveTo(18f, 10f)
            lineTo(18.2f, 10f)
            moveTo(7f, 14f)
            lineTo(17f, 14f)
        }
    }

    private fun icon(name: String, block: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.6f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block,
        ).build()
}
