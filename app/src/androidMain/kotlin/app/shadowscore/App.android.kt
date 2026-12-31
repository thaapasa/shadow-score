package app.shadowscore

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.Rect
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import app.shadowscore.library.ImportedFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.roundToInt

@Composable
actual fun rememberScoreFilePicker(onPicked: (ImportedFile) -> Unit): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch { readImportedFile(context, uri)?.let(onPicked) }
    }
    // Android doesn't know the MIME types of MusicXML files everywhere, so the picker shows all
    // files, and the app checks the file when it reads it.
    return { launcher.launch(arrayOf("*/*")) }
}

@Composable
actual fun rememberProfileImagePicker(onPicked: (ByteArray?) -> Unit): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { onPicked(readProfileImage(context, uri)) }
    }
    return { launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
}

@Composable
actual fun PlatformBackHandler(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
}

/** Reads a file that another app or the file picker gives as a content URI. */
suspend fun readImportedFile(context: Context, uri: Uri): ImportedFile? = withContext(Dispatchers.IO) {
    runCatching {
        val resolver = context.contentResolver
        val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        } ?: uri.lastPathSegment ?: "score"
        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching null
        ImportedFile(name, bytes)
    }.getOrNull()
}

/** The width and height of a profile image. The largest icon is 96 dp, which is 192 pixels on an iPad. */
private const val PROFILE_IMAGE_SIZE = 256

/** Cuts a square from the center of an image. `ImageDecoder` turns a photo upright before that. */
private suspend fun readProfileImage(context: Context, uri: Uri): ByteArray? = withContext(Dispatchers.IO) {
    runCatching {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            val scale = PROFILE_IMAGE_SIZE.toDouble() / minOf(info.size.width, info.size.height)
            val width = maxOf(PROFILE_IMAGE_SIZE, (info.size.width * scale).roundToInt())
            val height = maxOf(PROFILE_IMAGE_SIZE, (info.size.height * scale).roundToInt())
            // By default, the bitmap can be in the memory of the graphics chip, where the app can't read it.
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.setTargetSize(width, height)
            val left = (width - PROFILE_IMAGE_SIZE) / 2
            val top = (height - PROFILE_IMAGE_SIZE) / 2
            decoder.crop = Rect(left, top, left + PROFILE_IMAGE_SIZE, top + PROFILE_IMAGE_SIZE)
        }
        // PNG keeps the transparent parts of an image. JPEG would turn them black.
        ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
    }.getOrNull()
}
