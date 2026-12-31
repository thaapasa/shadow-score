package app.shadowscore.profiles

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.shadowscore.rememberProfileImagePicker
import app.shadowscore.text.LocalTexts
import app.shadowscore.theme.Colors
import app.shadowscore.theme.Icons
import app.shadowscore.theme.Spacing
import app.shadowscore.theme.Type
import app.shadowscore.ui.ConfirmDialog
import app.shadowscore.ui.DialogText
import app.shadowscore.ui.IconButton
import app.shadowscore.ui.ModalCard
import app.shadowscore.ui.PrimaryButton
import app.shadowscore.ui.SecondaryButton

private const val MAX_NAME_LENGTH = 24

private sealed interface Dialog {
    data object List : Dialog
    data object Add : Dialog
    data object Guest : Dialog
    data class Edit(val profile: Profile) : Dialog
}

/** The list of profiles on top of the library, and the forms that open from it. */
@Composable
fun ProfileDialogs(
    state: ProfilesState,
    readImage: (Profile) -> ByteArray?,
    onSelect: (id: String) -> Unit,
    onAdd: (name: String, image: ByteArray?) -> Unit,
    onUpdate: (id: String, name: String, image: ImageChange) -> Unit,
    onClear: (id: String) -> Unit,
    onRemove: (id: String) -> Unit,
    onClose: () -> Unit,
) {
    var dialog by remember { mutableStateOf<Dialog>(Dialog.List) }
    val backToList = { dialog = Dialog.List }
    when (val current = dialog) {
        Dialog.List -> ProfileList(
            state = state,
            readImage = readImage,
            onSelect = {
                onSelect(it)
                onClose()
            },
            onEdit = { dialog = if (it == null) Dialog.Guest else Dialog.Edit(it) },
            onAdd = { dialog = Dialog.Add },
            onClose = onClose,
        )
        Dialog.Add -> ProfileForm(
            profile = null,
            savedImage = null,
            onSave = { name, image ->
                onAdd(name, (image as? ImageChange.Set)?.bytes)
                onClose()
            },
            onClear = {},
            onRemove = {},
            onCancel = backToList,
        )
        is Dialog.Edit -> ProfileForm(
            profile = current.profile,
            savedImage = rememberProfileImage(current.profile, readImage),
            onSave = { name, image ->
                onUpdate(current.profile.id, name, image)
                backToList()
            },
            onClear = { onClear(current.profile.id) },
            onRemove = {
                onRemove(current.profile.id)
                backToList()
            },
            onCancel = backToList,
        )
        Dialog.Guest -> GuestForm(
            onClear = {
                onClear(GUEST_ID)
                backToList()
            },
            onClose = backToList,
        )
    }
}

/** The list where the player switches the profile. In the callbacks, a null profile is the guest. */
@Composable
private fun ProfileList(
    state: ProfilesState,
    readImage: (Profile) -> ByteArray?,
    onSelect: (id: String) -> Unit,
    onEdit: (Profile?) -> Unit,
    onAdd: () -> Unit,
    onClose: () -> Unit,
) {
    val texts = LocalTexts.current
    ModalCard(width = 480.dp, onBack = onClose, onTapOutside = onClose) {
        BasicText(texts.profiles, style = Type.scoreTitle)
        LazyColumn(Modifier.padding(vertical = Spacing.lg).fillMaxWidth().heightIn(max = 400.dp).selectableGroup()) {
            items(listOf(null) + state.profiles, key = { it?.id ?: GUEST_ID }) { profile ->
                ProfileRow(
                    profile = profile,
                    image = rememberProfileImage(profile, readImage),
                    current = profile == state.current,
                    onSelect = { onSelect(profile?.id ?: GUEST_ID) },
                    onEdit = { onEdit(profile) },
                )
            }
        }
        PrimaryButton(texts.addProfile, Icons.plus, onClick = onAdd)
    }
}

/** One profile in the list, with a check mark if it is in use. A null [profile] is the guest. */
@Composable
private fun ProfileRow(
    profile: Profile?,
    image: ImageBitmap?,
    current: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
) {
    val texts = LocalTexts.current
    val name = profile?.name ?: texts.guest
    Row(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(12.dp))
            .selectable(current, role = Role.RadioButton, onClick = onSelect)
            .padding(horizontal = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        ProfileIcon(profile, image, size = 40.dp)
        BasicText(
            name,
            style = Type.button.copy(
                color = Colors.textPrimary,
                fontWeight = if (current) FontWeight.SemiBold else FontWeight.Medium,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (current) {
            Image(Icons.check, contentDescription = null, Modifier.size(24.dp), colorFilter = ColorFilter.tint(Colors.primary))
        }
        IconButton(Icons.pencil, contentDescription = texts.editProfileOf(name), onClick = onEdit)
    }
}

private enum class Question { CLEAR, REMOVE }

/**
 * The form that adds or edits a profile.
 *
 * @param profile the profile to edit, or null to add one.
 * @param savedImage the image that the profile has before the player changes it.
 */
@Composable
private fun ProfileForm(
    profile: Profile?,
    savedImage: ImageBitmap?,
    onSave: (name: String, image: ImageChange) -> Unit,
    onClear: () -> Unit,
    onRemove: () -> Unit,
    onCancel: () -> Unit,
) {
    val texts = LocalTexts.current
    val focus = LocalFocusManager.current
    val nameField = rememberTextFieldState(profile?.name.orEmpty())
    val name = nameField.text.trim().toString()
    var imageChange by remember { mutableStateOf<ImageChange>(ImageChange.Keep) }
    var image by remember { mutableStateOf(savedImage) }
    var cantOpenImage by remember { mutableStateOf(false) }
    val pickImage = rememberProfileImagePicker { bytes ->
        cantOpenImage = bytes == null
        if (bytes != null) {
            imageChange = ImageChange.Set(bytes)
            image = decodeImage(bytes)
        }
    }
    var question by remember { mutableStateOf<Question?>(null) }

    fun ask(asked: Question) {
        // Closes the keyboard, so that the question isn't squeezed above it.
        focus.clearFocus()
        question = asked
    }

    // A tap outside only closes the keyboard, so that it doesn't throw away the name.
    ModalCard(width = 600.dp, onBack = onCancel, onTapOutside = { focus.clearFocus() }) {
        BasicText(if (profile == null) texts.addProfile else texts.editProfile, style = Type.scoreTitle)
        Row(
            Modifier.padding(vertical = Spacing.xl),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xl),
        ) {
            ProfileIcon(profile?.copy(name = name), image, size = 96.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                NameField(nameField, focusAtOnce = profile == null)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    SecondaryButton(if (image == null) texts.chooseImage else texts.changeImage, pickImage)
                    if (image != null) {
                        SecondaryButton(texts.removeImage, {
                            imageChange = ImageChange.Remove
                            image = null
                        })
                    }
                }
                if (cantOpenImage) BasicText(texts.cantOpenImage, style = Type.body)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
            if (profile != null) {
                SecondaryButton(texts.clearData, { ask(Question.CLEAR) })
                SecondaryButton(texts.removeProfile, { ask(Question.REMOVE) })
            }
            Spacer(Modifier.weight(1f))
            SecondaryButton(texts.cancel, onCancel)
            PrimaryButton(texts.save, icon = null, onClick = { onSave(name, imageChange) }, enabled = name.isNotEmpty())
        }
    }
    if (profile != null) {
        when (question) {
            Question.CLEAR -> ConfirmDialog(
                title = texts.clearQuestion(profile.name),
                details = texts.clearDetails,
                action = texts.clear,
                onCancel = { question = null },
                // The form stays open, so that a changed name or image isn't lost.
                onConfirm = {
                    question = null
                    onClear()
                },
            )
            Question.REMOVE -> ConfirmDialog(
                title = texts.removeQuestion(profile.name),
                details = texts.removeProfileDetails,
                action = texts.remove,
                onCancel = { question = null },
                onConfirm = onRemove,
            )
            null -> Unit
        }
    }
}

/** The form of the guest profile, which has no name or image to change. */
@Composable
private fun GuestForm(onClear: () -> Unit, onClose: () -> Unit) {
    val texts = LocalTexts.current
    var asking by remember { mutableStateOf(false) }
    ModalCard(width = 440.dp, onBack = onClose, onTapOutside = onClose) {
        BasicText(texts.guest, style = Type.scoreTitle)
        DialogText(texts.clearGuestDetails, Modifier.padding(top = Spacing.sm, bottom = Spacing.xl))
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
            SecondaryButton(texts.clearData, { asking = true })
            Spacer(Modifier.weight(1f))
            SecondaryButton(texts.close, onClose)
        }
    }
    if (asking) {
        ConfirmDialog(
            title = texts.clearQuestion(texts.guest),
            details = texts.clearGuestDetails,
            action = texts.clear,
            onCancel = { asking = false },
            onConfirm = onClear,
        )
    }
}

@Composable
private fun NameField(state: TextFieldState, focusAtOnce: Boolean) {
    val label = LocalTexts.current.name
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (focusAtOnce) focusRequester.requestFocus() }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        BasicText(label, style = Type.label)
        BasicTextField(
            state = state,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .semantics { contentDescription = label },
            inputTransformation = InputTransformation.maxLengthTrim(MAX_NAME_LENGTH),
            textStyle = Type.button.copy(color = Colors.textPrimary, fontWeight = FontWeight.Normal),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Done,
            ),
            lineLimits = TextFieldLineLimits.SingleLine,
            cursorBrush = SolidColor(Colors.primary),
            decorator = { field ->
                val shape = RoundedCornerShape(12.dp)
                Box(
                    Modifier
                        .height(48.dp)
                        .background(Colors.surface, shape)
                        .border(1.5.dp, Colors.outline, shape)
                        .padding(horizontal = Spacing.md),
                    contentAlignment = Alignment.CenterStart,
                ) { field() }
            },
        )
    }
}
