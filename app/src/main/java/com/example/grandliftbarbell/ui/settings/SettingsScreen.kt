package com.example.grandliftbarbell.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.grandliftbarbell.R
import com.example.grandliftbarbell.domain.model.AuthUser
import com.example.grandliftbarbell.domain.model.WeightUnit
import com.example.grandliftbarbell.ui.auth.AuthErrorBanner
import com.example.grandliftbarbell.ui.auth.PasswordField
import com.example.grandliftbarbell.ui.common.BodyInput
import com.example.grandliftbarbell.ui.common.BodyWeightField
import com.example.grandliftbarbell.ui.common.GrandLiftTopBar
import com.example.grandliftbarbell.ui.common.HeightField
import com.example.grandliftbarbell.ui.common.SectionTitle
import com.example.grandliftbarbell.ui.common.WeightUnitToggle
import com.example.grandliftbarbell.ui.common.formatWeight
import com.example.grandliftbarbell.ui.common.textFieldValueOf
import com.example.grandliftbarbell.ui.common.unitLabel
import com.example.grandliftbarbell.ui.preview.PreviewData
import com.example.grandliftbarbell.ui.theme.GrandLiftBarbellTheme
import com.example.grandliftbarbell.ui.theme.GrandLiftTheme
import com.example.grandliftbarbell.ui.theme.Spacing
import com.example.grandliftbarbell.ui.theme.tabular

@Composable
fun SettingsRoute(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SettingsScreen(
        state = state,
        onBack = onBack,
        onWeightUnitChange = viewModel::onWeightUnitChange,
        onSaveHeight = viewModel::saveHeight,
        onSaveBodyWeight = viewModel::saveBodyWeight,
        onSignOut = viewModel::signOut,
        onDeleteAccount = viewModel::deleteAccount,
        onDeleteAccountDismissed = viewModel::onDeleteAccountDismissed,
    )
}

private enum class EditDialog { HEIGHT, BODY_WEIGHT }

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onBack: () -> Unit,
    onWeightUnitChange: (WeightUnit) -> Unit,
    onSaveHeight: (Int) -> Unit,
    onSaveBodyWeight: (kg: Double) -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: (password: String) -> Unit,
    onDeleteAccountDismissed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var dialog by rememberSaveable { mutableStateOf<EditDialog?>(null) }
    var confirmSignOut by rememberSaveable { mutableStateOf(false) }
    var askDeleteAccount by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        topBar = { GrandLiftTopBar(title = stringResource(R.string.settings_title), onBack = onBack) },
    ) { padding ->
        if (state.isLoading) return@Scaffold

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.screen, vertical = Spacing.s),
            verticalArrangement = Arrangement.spacedBy(Spacing.xl),
        ) {
            SettingsSection(title = stringResource(R.string.settings_units)) {
                SettingsCard {
                    Row(
                        modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.m),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = Spacing.l)) {
                            Text(stringResource(R.string.settings_weight_unit), style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = stringResource(R.string.settings_weight_unit_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        WeightUnitToggle(
                            selected = state.weightUnit,
                            onSelect = onWeightUnitChange,
                            modifier = Modifier.width(112.dp),
                        )
                    }
                }
            }

            state.profile?.let { profile ->
                SettingsSection(
                    title = stringResource(R.string.settings_body),
                    footer = stringResource(R.string.settings_body_hint),
                ) {
                    SettingsCard {
                        ValueRow(
                            label = stringResource(R.string.profile_height),
                            value = "${profile.heightCm} ${stringResource(R.string.unit_cm)}",
                            onClick = { dialog = EditDialog.HEIGHT },
                        )
                        HorizontalDivider(
                            color = GrandLiftTheme.colors.divider,
                            modifier = Modifier.padding(start = Spacing.l),
                        )
                        ValueRow(
                            label = stringResource(R.string.profile_body_weight),
                            value = "${formatWeight(profile.bodyWeightKg, state.weightUnit)} ${unitLabel(state.weightUnit)}",
                            onClick = { dialog = EditDialog.BODY_WEIGHT },
                        )
                    }
                }
            }

            state.user?.let { user ->
                SettingsSection(title = stringResource(R.string.settings_account)) {
                    SettingsCard {
                        Column(modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.m)) {
                            Text(
                                text = stringResource(R.string.settings_signed_in_as),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(text = user.email, style = MaterialTheme.typography.bodyLarge)
                        }
                        HorizontalDivider(
                            color = GrandLiftTheme.colors.divider,
                            modifier = Modifier.padding(start = Spacing.l),
                        )
                        DangerRow(
                            text = stringResource(R.string.settings_sign_out),
                            onClick = { confirmSignOut = true },
                        )
                        HorizontalDivider(
                            color = GrandLiftTheme.colors.divider,
                            modifier = Modifier.padding(start = Spacing.l),
                        )
                        DangerRow(
                            text = stringResource(R.string.settings_delete_account),
                            onClick = { askDeleteAccount = true },
                        )
                    }
                }
            }
        }
    }

    if (confirmSignOut) {
        SignOutDialog(
            onDismiss = { confirmSignOut = false },
            onConfirm = {
                confirmSignOut = false
                onSignOut()
            },
        )
    }

    if (askDeleteAccount) {
        DeleteAccountDialog(
            state = state.deleteAccount,
            onDismiss = {
                askDeleteAccount = false
                onDeleteAccountDismissed()
            },
            // Pencere açık kalıyor: hata (yanlış parola) içinde gösteriliyor, başarıda ekran zaten gidiyor.
            onConfirm = onDeleteAccount,
        )
    }

    val profile = state.profile ?: return
    when (dialog) {
        EditDialog.HEIGHT -> HeightDialog(
            initialCm = profile.heightCm,
            onDismiss = { dialog = null },
            onSave = {
                dialog = null
                onSaveHeight(it)
            },
        )
        EditDialog.BODY_WEIGHT -> BodyWeightDialog(
            initialKg = profile.bodyWeightKg,
            unit = state.weightUnit,
            onDismiss = { dialog = null },
            onSave = {
                dialog = null
                onSaveBodyWeight(it)
            },
        )
        null -> Unit
    }
}

@Composable
private fun SettingsSection(
    title: String,
    footer: String? = null,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        SectionTitle(text = title)
        content()
        if (footer != null) {
            Text(
                text = footer,
                style = MaterialTheme.typography.bodySmall,
                color = GrandLiftTheme.colors.textTertiary,
                modifier = Modifier.padding(horizontal = Spacing.xs),
            )
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(content = content)
    }
}

/**
 * Hesap bölümünün tehlike renkli satırları (çıkış, hesap silme). Biri geri alınabilir öteki değil ama
 * ikisi de sıradan bir ayar satırı gibi durmamalı; ayrımı satırın kendisi değil onay penceresi yapıyor.
 */
@Composable
private fun DangerRow(text: String, onClick: () -> Unit) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.l, vertical = Spacing.l),
    )
}

/** Oturum kapatma onayı. Verinin cihazda kaldığını söylüyor: asıl merak edilen o. */
@Composable
private fun SignOutDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_sign_out_title)) },
        text = { Text(stringResource(R.string.settings_sign_out_body)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(R.string.settings_sign_out),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    )
}

/**
 * Hesap silme onayı. Çıkış penceresinden iki farkı var, ikisi de kasıtlı: neyin gideceğini tek tek
 * sayıyor ve **parola istiyor** (karar 53). Parola hem sunucunun şartı hem de yanlışlıkla silmeye
 * karşı en iyi fren; "emin misiniz" sorusundan daha çok iş görüyor.
 */
@Composable
private fun DeleteAccountDialog(
    state: DeleteAccountState,
    onDismiss: () -> Unit,
    onConfirm: (password: String) -> Unit,
) {
    var password by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue())
    }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    val submit = { if (password.text.isNotEmpty()) onConfirm(password.text) }

    AlertDialog(
        // İşlem başladıysa dışarı dokunarak kapatılamaz: silme sürerken pencere kaybolmasın.
        onDismissRequest = { if (!state.isSubmitting) onDismiss() },
        title = { Text(stringResource(R.string.settings_delete_account_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                Text(
                    text = stringResource(R.string.settings_delete_account_body),
                    style = MaterialTheme.typography.bodyMedium,
                )
                PasswordField(
                    value = password,
                    onValueChange = { password = it },
                    label = stringResource(R.string.auth_password),
                    error = null,
                    visible = passwordVisible,
                    onToggleVisibility = { passwordVisible = !passwordVisible },
                    onImeAction = submit,
                )
                state.error?.let { AuthErrorBanner(error = it) }
            }
        },
        confirmButton = {
            TextButton(onClick = submit, enabled = !state.isSubmitting && password.text.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.settings_delete_account_confirm),
                    color = if (state.isSubmitting || password.text.isEmpty()) {
                        GrandLiftTheme.colors.textTertiary
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !state.isSubmitting) {
                Text(stringResource(R.string.action_cancel))
            }
        },
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    )
}

/** Solda ad, sağda mevcut değer; dokununca düzenleme penceresi açılır. */
@Composable
private fun ValueRow(label: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = Spacing.l, end = Spacing.m, top = Spacing.l, bottom = Spacing.l),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge.tabular,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(Spacing.xs))
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = GrandLiftTheme.colors.textTertiary,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun HeightDialog(initialCm: Int, onDismiss: () -> Unit, onSave: (Int) -> Unit) {
    var text by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(textFieldValueOf(initialCm.toString(), selectAll = true))
    }
    var isError by rememberSaveable { mutableStateOf(false) }
    fun submit() {
        if (BodyInput.isValidHeight(text.text)) onSave(BodyInput.parseHeight(text.text)!!) else isError = true
    }

    EditValueDialog(
        title = stringResource(R.string.profile_height),
        onDismiss = onDismiss,
        onSave = ::submit,
    ) { fieldModifier ->
        HeightField(
            value = text,
            onValueChange = {
                text = it
                isError = false
            },
            isError = isError,
            imeAction = ImeAction.Done,
            onImeAction = ::submit,
            modifier = fieldModifier,
        )
    }
}

@Composable
private fun BodyWeightDialog(
    initialKg: Double,
    unit: WeightUnit,
    onDismiss: () -> Unit,
    onSave: (kg: Double) -> Unit,
) {
    val initialText = remember(initialKg, unit) { BodyInput.weightText(initialKg, unit) }
    var text by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(textFieldValueOf(initialText, selectAll = true))
    }
    var isError by rememberSaveable { mutableStateOf(false) }
    fun submit() {
        when {
            // Değişmediyse kaydetme: lb'de yuvarlanmış değeri geri çevirmek kg'ı ufak ufak kaydırırdı.
            text.text == initialText -> onDismiss()
            BodyInput.isValidWeight(text.text, unit) -> onSave(unit.toKg(BodyInput.parseWeight(text.text)!!))
            else -> isError = true
        }
    }

    EditValueDialog(
        title = stringResource(R.string.profile_body_weight),
        onDismiss = onDismiss,
        onSave = ::submit,
    ) { fieldModifier ->
        BodyWeightField(
            value = text,
            onValueChange = {
                text = it
                isError = false
            },
            unit = unit,
            isError = isError,
            onImeAction = ::submit,
            modifier = fieldModifier,
        )
    }
}

/** Tek kutulu düzenleme penceresi. Açılınca kutu odaklanır, değer seçili gelir; yazınca üstüne yazılır. */
@Composable
private fun EditValueDialog(
    title: String,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    field: @Composable (Modifier) -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { field(Modifier.focusRequester(focusRequester)) },
        confirmButton = { TextButton(onClick = onSave) { Text(stringResource(R.string.action_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    )
}

@Preview(showBackground = true, backgroundColor = 0xFF0B111E)
@Composable
private fun SettingsScreenPreview() {
    GrandLiftBarbellTheme {
        SettingsScreen(
            state = SettingsUiState(
                isLoading = false,
                profile = PreviewData.profile,
                weightUnit = WeightUnit.KG,
                user = AuthUser(id = "1", email = "demo@grandlift.app"),
            ),
            onBack = {}, onWeightUnitChange = {}, onSaveHeight = {}, onSaveBodyWeight = {}, onSignOut = {},
            onDeleteAccount = {}, onDeleteAccountDismissed = {},
        )
    }
}
