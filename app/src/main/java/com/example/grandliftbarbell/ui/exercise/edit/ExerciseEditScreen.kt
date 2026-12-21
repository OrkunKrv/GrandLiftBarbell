package com.example.grandliftbarbell.ui.exercise.edit

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.grandliftbarbell.R
import com.example.grandliftbarbell.domain.model.Equipment
import com.example.grandliftbarbell.domain.model.Muscle
import com.example.grandliftbarbell.ui.common.GrandLiftTopBar
import com.example.grandliftbarbell.ui.common.label
import com.example.grandliftbarbell.ui.exercise.ExerciseVideo
import com.example.grandliftbarbell.ui.exercise.MuscleRoleSelector
import com.example.grandliftbarbell.ui.theme.GrandLiftBarbellTheme
import com.example.grandliftbarbell.ui.theme.GrandLiftTheme
import com.example.grandliftbarbell.ui.theme.Spacing
import java.io.File

@Composable
fun ExerciseEditRoute(
    onDone: () -> Unit,
    onDeleted: () -> Unit,
    viewModel: ExerciseEditViewModel = viewModel(factory = ExerciseEditViewModel.Factory),
) {
    val state = viewModel.uiState
    LaunchedEffect(state.isDone) { if (state.isDone) onDone() }
    LaunchedEffect(state.isDeleted) { if (state.isDeleted) onDeleted() }

    ExerciseEditScreen(
        state = state,
        // Kaydetmeden kapatıldı: bu formda kopyalanan videolar silinmeli.
        onClose = {
            viewModel.onCancel()
            onDone()
        },
        onSave = viewModel::save,
        onNameChange = viewModel::onNameChange,
        onDescriptionChange = viewModel::onDescriptionChange,
        onEquipmentChange = viewModel::onEquipmentChange,
        onBodyweightChange = viewModel::onBodyweightChange,
        onMuscleClick = viewModel::onMuscleClick,
        onVideoPicked = viewModel::onVideoPicked,
        onVideoRemove = viewModel::onVideoRemove,
        onVideoErrorDismiss = viewModel::onVideoErrorDismiss,
        onRestoredDialogDismiss = viewModel::onRestoredDialogDismiss,
        onDelete = viewModel::delete,
    )
}

@Composable
fun ExerciseEditScreen(
    state: ExerciseEditUiState,
    onClose: () -> Unit,
    onSave: () -> Unit,
    onNameChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onEquipmentChange: (Equipment) -> Unit,
    onBodyweightChange: (Boolean) -> Unit,
    onMuscleClick: (Muscle) -> Unit,
    onVideoPicked: (Uri) -> Unit,
    onVideoRemove: () -> Unit,
    onVideoErrorDismiss: () -> Unit,
    onRestoredDialogDismiss: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        topBar = {
            GrandLiftTopBar(
                title = stringResource(if (state.isNew) R.string.exercise_new_title else R.string.exercise_edit_title),
                onBack = onClose,
                backIcon = R.drawable.ic_close,
                actions = {
                    TextButton(onClick = onSave, enabled = !state.isLoading && !state.isSaving) {
                        Text(stringResource(R.string.action_save))
                    }
                },
            )
        },
    ) { padding ->
        if (state.isLoading) return@Scaffold
        val form = state.form

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.screen, vertical = Spacing.s),
            verticalArrangement = Arrangement.spacedBy(Spacing.xl),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                // Yerleşik hareketin adı kilitli (karar 43): alan görünür ve okunur kalsın diye
                // devre dışı bırakılmıyor, salt okunur yapılıyor; altındaki satır nedenini söylüyor.
                OutlinedTextField(
                    value = form.name,
                    onValueChange = onNameChange,
                    modifier = Modifier.fillMaxWidth(),
                    readOnly = state.isBuiltIn,
                    label = { Text(stringResource(R.string.exercise_name)) },
                    placeholder = { Text(stringResource(R.string.exercise_name_hint)) },
                    singleLine = true,
                    isError = state.nameError != null,
                    supportingText = when {
                        state.nameError != null -> { { Text(stringResource(state.nameError.message)) } }
                        state.isBuiltIn -> { { Text(stringResource(R.string.exercise_built_in_name_locked)) } }
                        else -> null
                    },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    shape = MaterialTheme.shapes.small,
                )
                NameSuggestions(suggestions = state.suggestions, onPick = onNameChange)
            }

            FormSection(title = stringResource(R.string.exercise_equipment)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                    verticalArrangement = Arrangement.spacedBy(Spacing.s),
                ) {
                    Equipment.entries.forEach { equipment ->
                        val selected = equipment == form.equipment
                        FilterChip(
                            selected = selected,
                            onClick = { onEquipmentChange(equipment) },
                            label = { Text(stringResource(equipment.label)) },
                            shape = MaterialTheme.shapes.small,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = MaterialTheme.colorScheme.outline,
                                selectedBorderColor = Color.Transparent,
                            ),
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f).padding(end = Spacing.l)) {
                    Text(stringResource(R.string.exercise_bodyweight), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = stringResource(R.string.exercise_bodyweight_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = form.isBodyweight,
                    onCheckedChange = onBodyweightChange,
                    colors = SwitchDefaults.colors(
                        uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        uncheckedBorderColor = MaterialTheme.colorScheme.outline,
                        uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )
            }

            FormSection(
                title = stringResource(R.string.exercise_muscles),
                hint = if (state.primaryMissing) {
                    stringResource(R.string.error_primary_required)
                } else {
                    stringResource(R.string.exercise_muscles_hint)
                },
                hintIsError = state.primaryMissing,
            ) {
                MuscleRoleSelector(
                    primary = form.primary,
                    secondary = form.secondary,
                    onMuscleClick = onMuscleClick,
                    modifier = Modifier.padding(top = Spacing.xs),
                )
            }

            OutlinedTextField(
                value = form.description,
                onValueChange = onDescriptionChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.exercise_description)) },
                placeholder = { Text(stringResource(R.string.exercise_description_hint)) },
                minLines = 3,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = MaterialTheme.shapes.small,
            )

            VideoSection(
                state = state,
                onVideoPicked = onVideoPicked,
                onVideoRemove = onVideoRemove,
            )

            // Silme bilerek en altta ve sade: asıl iş hareketi kaydetmek, silmek nadir.
            // Yerleşik harekette hiç yok (karar 43): uygulamayla gelen hareket silinmez.
            if (!state.isNew && !state.isBuiltIn) {
                TextButton(
                    onClick = { confirmDelete = true },
                    enabled = !state.isSaving,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Text(stringResource(R.string.exercise_delete_action), color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.exercise_delete_title)) },
            text = { Text(stringResource(R.string.exercise_delete_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                    },
                ) { Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.action_cancel)) }
            },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        )
    }

    state.videoError?.let { error ->
        AlertDialog(
            onDismissRequest = onVideoErrorDismiss,
            title = { Text(stringResource(R.string.exercise_video_error_title)) },
            text = { Text(stringResource(error.message)) },
            confirmButton = {
                TextButton(onClick = onVideoErrorDismiss) { Text(stringResource(R.string.action_ok)) }
            },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        )
    }

    state.restoredName?.let { name ->
        AlertDialog(
            onDismissRequest = onRestoredDialogDismiss,
            title = { Text(stringResource(R.string.exercise_restored_title)) },
            text = { Text(stringResource(R.string.exercise_restored_body, name)) },
            confirmButton = {
                TextButton(onClick = onRestoredDialogDismiss) { Text(stringResource(R.string.action_ok)) }
            },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        )
    }
}

private val NameError.message: Int
    get() = when (this) {
        NameError.REQUIRED -> R.string.error_name_required
        NameError.EXISTS -> R.string.error_name_exists
        NameError.TAKEN_BY_DELETED -> R.string.error_name_taken_deleted
    }

private val VideoError.message: Int
    get() = when (this) {
        VideoError.TOO_LARGE -> R.string.exercise_video_too_large
        VideoError.FAILED -> R.string.exercise_video_failed
    }

/**
 * Form videosu: galeriden seçilir ya da kamerayla çekilir. Dosya seçilir seçilmez uygulamanın kendi
 * alanına kopyalanır (bkz. [com.example.grandliftbarbell.data.media.ExerciseVideoStore]).
 */
@Composable
private fun VideoSection(
    state: ExerciseEditUiState,
    onVideoPicked: (Uri) -> Unit,
    onVideoRemove: () -> Unit,
) {
    val context = LocalContext.current
    val preview = state.videoPreview

    val pickVideo = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onVideoPicked(uri)
    }

    // Kamera uygulaması videoyu bu dosyaya yazar; sonuç dönünce depoya kopyalanır.
    // Process ölümünden sonra sonuç gelebileceği için hedef adres rememberSaveable'da.
    var captureTarget by rememberSaveable { mutableStateOf<String?>(null) }
    val captureVideo = rememberLauncherForActivityResult(ActivityResultContracts.CaptureVideo()) { recorded ->
        val target = captureTarget
        captureTarget = null
        if (recorded && target != null) onVideoPicked(target.toUri())
    }

    val startCapture = {
        val target = context.newVideoCaptureUri()
        captureTarget = target.toString()
        captureVideo.launch(target)
    }

    // Faz 7'de CAMERA izni manifeste girdi (form analizi ekranı için). İzin tanımlıyken
    // ACTION_VIDEO_CAPTURE verilmiş olmasını şart koşuyor: izinsiz çağrılırsa SecurityException.
    // Uygulama kamerayı kendisi açmıyor, yine de izin istemek zorunda.
    val requestCameraPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        // Reddedilirse sessizce vazgeçiliyor: galeriden seçme hâlâ duruyor, çekim ikinci yol.
        if (granted) startCapture()
    }

    FormSection(
        title = stringResource(R.string.exercise_video),
        hint = stringResource(R.string.exercise_video_hint),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            if (preview != null) {
                ExerciseVideo(uri = preview)
            }

            if (state.isVideoSaving) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(Spacing.l), strokeWidth = 2.dp)
                    Text(
                        text = stringResource(R.string.exercise_video_copying),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    OutlinedButton(
                        onClick = {
                            pickVideo.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly),
                            )
                        },
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Text(
                            stringResource(
                                if (preview == null) R.string.exercise_video_pick else R.string.exercise_video_replace,
                            ),
                        )
                    }
                    if (context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)) {
                        OutlinedButton(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA,
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    startCapture()
                                } else {
                                    requestCameraPermission.launch(Manifest.permission.CAMERA)
                                }
                            },
                            shape = MaterialTheme.shapes.small,
                        ) {
                            Text(stringResource(R.string.exercise_video_record))
                        }
                    }
                    if (preview != null) {
                        TextButton(onClick = onVideoRemove) {
                            Text(stringResource(R.string.exercise_video_remove))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Kamera çekimi için önbellekte boş bir hedef dosya. Önceki çekimlerin artıkları burada temizlenir:
 * kopyalama bittikten sonra geçici dosyanın silinmesini beklemek yerine bir sonraki çekimde siliyoruz.
 */
private fun Context.newVideoCaptureUri(): Uri {
    val directory = File(cacheDir, "video_capture").apply {
        mkdirs()
        listFiles()?.forEach { it.delete() }
    }
    val file = File(directory, "capture.mp4")
    return FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
}

/**
 * Ad alanının altındaki standart ad önerileri. Alan boşken listenin başı (animasyonu olan
 * hareketler), yazdıkça eşleşenler gelir; dokununca ad alanına yazılır.
 */
@Composable
private fun NameSuggestions(suggestions: List<String>, onPick: (String) -> Unit) {
    if (suggestions.isEmpty()) return
    Text(
        text = stringResource(R.string.exercise_name_suggestions),
        style = MaterialTheme.typography.bodySmall,
        color = GrandLiftTheme.colors.textTertiary,
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        suggestions.forEach { name ->
            SuggestionChip(
                onClick = { onPick(name) },
                label = { Text(name) },
                shape = MaterialTheme.shapes.small,
                colors = SuggestionChipDefaults.suggestionChipColors(
                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
                border = SuggestionChipDefaults.suggestionChipBorder(
                    enabled = true,
                    borderColor = MaterialTheme.colorScheme.outline,
                ),
            )
        }
    }
}

@Composable
private fun FormSection(
    title: String,
    hint: String? = null,
    hintIsError: Boolean = false,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Column {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            if (hint != null) {
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (hintIsError) MaterialTheme.colorScheme.error else GrandLiftTheme.colors.textTertiary,
                )
            }
        }
        content()
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B111E, heightDp = 1100)
@Composable
private fun ExerciseEditScreenPreview() {
    GrandLiftBarbellTheme {
        ExerciseEditScreen(
            state = ExerciseEditUiState(
                isNew = true,
                isLoading = false,
                form = ExerciseForm(
                    name = "Bench Press",
                    equipment = Equipment.BARBELL,
                    primary = setOf(Muscle.CHEST),
                    secondary = setOf(Muscle.TRICEPS, Muscle.FRONT_DELTS),
                ),
            ),
            onClose = {}, onSave = {}, onNameChange = {}, onDescriptionChange = {},
            onEquipmentChange = {}, onBodyweightChange = {}, onMuscleClick = {},
            onVideoPicked = {}, onVideoRemove = {}, onVideoErrorDismiss = {},
            onRestoredDialogDismiss = {}, onDelete = {},
        )
    }
}
