package com.example.grandliftbarbell.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.grandliftbarbell.R
import com.example.grandliftbarbell.domain.model.WeightUnit
import com.example.grandliftbarbell.ui.common.BodyWeightField
import com.example.grandliftbarbell.ui.common.HeightField
import com.example.grandliftbarbell.ui.common.WeightUnitToggle
import com.example.grandliftbarbell.ui.theme.GrandLiftBarbellTheme
import com.example.grandliftbarbell.ui.theme.Spacing

@Composable
fun OnboardingRoute(
    /**
     * Onboarding'i gören hesabın kimliği. ViewModel'i anahtarlamak için: bu ekran navigasyon
     * grafiğinin dışında, Activity'nin ViewModel deposunda duruyor ve hesap değişince kendiliğinden
     * yenilenmiyor. Anahtar olmasa, ikinci hesaba öncekinin yazdığı boy/kilo gösterilir ve kilitli
     * bir butonla karşılaşırdı (bkz. [com.example.grandliftbarbell.ui.AppStart.Onboarding]).
     */
    userId: String,
    viewModel: OnboardingViewModel = viewModel(key = userId, factory = OnboardingViewModel.Factory),
) {
    OnboardingScreen(
        state = viewModel.uiState,
        onUnitChange = viewModel::onUnitChange,
        onHeightChange = viewModel::onHeightChange,
        onWeightChange = viewModel::onWeightChange,
        onSubmit = viewModel::submit,
    )
}

/** İlk açılış ekranı. Tamamlanmadan uygulamanın geri kalanına geçilmez; geri tuşu uygulamadan çıkar. */
@Composable
fun OnboardingScreen(
    state: OnboardingUiState,
    onUnitChange: (WeightUnit) -> Unit,
    onHeightChange: (TextFieldValue) -> Unit,
    onWeightChange: (TextFieldValue) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = Spacing.screen),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(top = Spacing.xxl + Spacing.l, bottom = Spacing.l),
        ) {
            Text(text = stringResource(R.string.onboarding_title), style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(Spacing.s))
            Text(
                text = stringResource(R.string.onboarding_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(Spacing.xxl))
            Text(text = stringResource(R.string.settings_weight_unit), style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(Spacing.s))
            WeightUnitToggle(selected = state.unit, onSelect = onUnitChange, modifier = Modifier.fillMaxWidth())

            Spacer(Modifier.height(Spacing.xl))
            HeightField(
                value = state.height,
                onValueChange = onHeightChange,
                isError = state.heightError,
                onImeAction = { focusManager.moveFocus(FocusDirection.Down) },
            )
            Spacer(Modifier.height(Spacing.s))
            BodyWeightField(
                value = state.weight,
                onValueChange = onWeightChange,
                unit = state.unit,
                isError = state.weightError,
                onImeAction = onSubmit,
            )
        }

        Button(
            onClick = onSubmit,
            enabled = !state.isSaving,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Text(stringResource(R.string.onboarding_start))
        }
        Spacer(Modifier.height(Spacing.l))
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B111E, heightDp = 760)
@Composable
private fun OnboardingScreenPreview() {
    GrandLiftBarbellTheme {
        OnboardingScreen(
            state = OnboardingUiState(
                unit = WeightUnit.KG,
                height = TextFieldValue("181"),
                weight = TextFieldValue("24"),
                weightError = true,
            ),
            onUnitChange = {}, onHeightChange = {}, onWeightChange = {}, onSubmit = {},
        )
    }
}
