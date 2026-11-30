package com.example.grandliftbarbell.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.grandliftbarbell.R
import com.example.grandliftbarbell.domain.model.WeightUnit
import com.example.grandliftbarbell.ui.theme.GrandLiftBarbellTheme
import com.example.grandliftbarbell.ui.theme.tabular

/**
 * kg / lb seçici. Material'in SegmentedButton'ı yerine sade bir iki parçalı kutu:
 * seçili parça vurgu zeminiyle dolar, tik ikonu yok.
 */
@Composable
fun WeightUnitToggle(
    selected: WeightUnit,
    onSelect: (WeightUnit) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .height(40.dp)
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small)
            .padding(3.dp)
            .selectableGroup(),
    ) {
        WeightUnit.entries.forEach { unit ->
            val isSelected = unit == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                    .selectable(selected = isSelected, onClick = { onSelect(unit) }, role = Role.RadioButton),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = unitLabel(unit),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}

/** Boy kutusu (cm). Hatalıysa kabul edilen aralığı yazar. */
@Composable
fun HeightField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    isError: Boolean,
    modifier: Modifier = Modifier,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: () -> Unit = {},
) {
    val range = BodyInput.HEIGHT_CM_RANGE
    BodyNumberField(
        value = value,
        onValueChange = { onValueChange(it.filtered(BodyInput::filterHeight)) },
        label = stringResource(R.string.profile_height),
        suffix = stringResource(R.string.unit_cm),
        error = if (isError) stringResource(R.string.error_height_range, range.first, range.last) else null,
        keyboardType = KeyboardType.Number,
        imeAction = imeAction,
        onImeAction = onImeAction,
        modifier = modifier,
    )
}

/** Vücut ağırlığı kutusu, [unit] cinsinden. Hatalıysa kabul edilen aralığı yazar. */
@Composable
fun BodyWeightField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    unit: WeightUnit,
    isError: Boolean,
    modifier: Modifier = Modifier,
    imeAction: ImeAction = ImeAction.Done,
    onImeAction: () -> Unit = {},
) {
    val range = BodyInput.weightRange(unit)
    BodyNumberField(
        value = value,
        onValueChange = { onValueChange(it.filtered(BodyInput::filterWeight)) },
        label = stringResource(R.string.profile_body_weight),
        suffix = unitLabel(unit),
        error = if (isError) {
            stringResource(R.string.error_weight_range, range.first, range.last, unitLabel(unit))
        } else {
            null
        },
        keyboardType = KeyboardType.Decimal,
        imeAction = imeAction,
        onImeAction = onImeAction,
        modifier = modifier,
    )
}

@Composable
private fun BodyNumberField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    label: String,
    suffix: String,
    error: String?,
    keyboardType: KeyboardType,
    imeAction: ImeAction,
    onImeAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        suffix = { Text(suffix, color = MaterialTheme.colorScheme.onSurfaceVariant) },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.tabular,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        keyboardActions = KeyboardActions { onImeAction() },
        shape = MaterialTheme.shapes.small,
    )
}

/** [text] için kutu değeri: imleç sonda, [selectAll] ise metnin tamamı seçili (üstüne yazınca silinsin diye). */
fun textFieldValueOf(text: String, selectAll: Boolean = false): TextFieldValue =
    TextFieldValue(text, if (selectAll) TextRange(0, text.length) else TextRange(text.length))

/** Filtre bir şey attıysa imleci sona alır; atmadıysa imleç/seçim olduğu gibi kalır. */
private fun TextFieldValue.filtered(filter: (String) -> String): TextFieldValue {
    val clean = filter(text)
    return if (clean == text) this else textFieldValueOf(clean)
}

@Preview(showBackground = true, backgroundColor = 0xFF0B111E)
@Composable
private fun WeightUnitTogglePreview() {
    GrandLiftBarbellTheme {
        WeightUnitToggle(selected = WeightUnit.KG, onSelect = {}, modifier = Modifier.padding(16.dp).fillMaxWidth())
    }
}
