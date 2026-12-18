package com.example.grandliftbarbell.ui.auth

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.grandliftbarbell.R
import com.example.grandliftbarbell.ui.theme.GrandLiftBarbellTheme
import com.example.grandliftbarbell.ui.theme.GrandLiftTheme
import com.example.grandliftbarbell.ui.theme.Spacing

@Composable
fun SignUpRoute(
    onBack: () -> Unit,
    onSignIn: () -> Unit,
    viewModel: SignUpViewModel = viewModel(factory = SignUpViewModel.Factory),
) {
    SignUpScreen(
        state = viewModel.uiState,
        onBack = onBack,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onConfirmChange = viewModel::onConfirmChange,
        onTogglePasswordVisibility = viewModel::togglePasswordVisibility,
        onSubmit = viewModel::submit,
        onSignIn = onSignIn,
    )
}

/** Yeni hesap formu: e-posta, parola, parola doğrulama. Başarıda kök onboarding'e geçer. */
@Composable
fun SignUpScreen(
    state: SignUpUiState,
    onBack: () -> Unit,
    onEmailChange: (TextFieldValue) -> Unit,
    onPasswordChange: (TextFieldValue) -> Unit,
    onConfirmChange: (TextFieldValue) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onSubmit: () -> Unit,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val next = { focusManager.moveFocus(FocusDirection.Down) }

    AuthFormScaffold(
        title = stringResource(R.string.auth_sign_up_title),
        subtitle = stringResource(R.string.auth_sign_up_subtitle),
        onBack = onBack,
        modifier = modifier,
        footer = {
            AuthFooterLink(
                question = stringResource(R.string.auth_have_account),
                action = stringResource(R.string.auth_sign_in_action),
                onClick = onSignIn,
            )
        },
    ) {
        EmailField(
            value = state.email,
            onValueChange = onEmailChange,
            isError = state.emailError,
            onImeAction = { next() },
        )
        Spacer(Modifier.height(Spacing.s))
        PasswordField(
            value = state.password,
            onValueChange = onPasswordChange,
            label = stringResource(R.string.auth_password),
            error = state.passwordError?.let { message(it) },
            visible = state.passwordVisible,
            onToggleVisibility = onTogglePasswordVisibility,
            imeAction = ImeAction.Next,
            onImeAction = { next() },
        )

        // Gösterge kutunun hemen altında; hata varsa `supportingText` zaten orada olduğu için
        // ikisi üst üste binmesin diye sadece hatasızken çizilir.
        if (state.passwordError == null) {
            PasswordStrengthMeter(
                strength = state.strength,
                modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s),
            )
        }

        PasswordField(
            value = state.confirm,
            onValueChange = onConfirmChange,
            label = stringResource(R.string.auth_password_confirm),
            error = state.confirmError?.let { message(it) },
            visible = state.passwordVisible,
            onToggleVisibility = onTogglePasswordVisibility,
            imeAction = ImeAction.Done,
            onImeAction = onSubmit,
        )

        Spacer(Modifier.height(Spacing.s))
        Text(
            text = stringResource(R.string.auth_password_hint, AuthInput.MIN_PASSWORD_LENGTH),
            style = MaterialTheme.typography.bodySmall,
            color = GrandLiftTheme.colors.textTertiary,
            modifier = Modifier.padding(horizontal = Spacing.xs),
        )

        Spacer(Modifier.height(Spacing.l))
        if (state.error != null) {
            AuthErrorBanner(error = state.error)
            Spacer(Modifier.height(Spacing.m))
        }
        AuthPrimaryButton(
            text = stringResource(R.string.auth_sign_up_action),
            onClick = onSubmit,
            loading = state.isSubmitting,
        )
    }
}

/** Kutunun altındaki hata cümlesi. Enum'a sabit eklenirse `when` derlenmez. */
@Composable
private fun message(error: SignUpFieldError): String = when (error) {
    SignUpFieldError.PASSWORD_SHORT ->
        stringResource(R.string.error_password_short, AuthInput.MIN_PASSWORD_LENGTH)
    SignUpFieldError.PASSWORD_MISMATCH -> stringResource(R.string.error_password_mismatch)
}

@Preview(showBackground = true, backgroundColor = 0xFF0B111E, heightDp = 860)
@Composable
private fun SignUpScreenPreview() {
    GrandLiftBarbellTheme {
        SignUpScreen(
            state = SignUpUiState(
                email = TextFieldValue("orkun@grandlift.app"),
                password = TextFieldValue("barbell42"),
                confirm = TextFieldValue("barbell4"),
                confirmError = SignUpFieldError.PASSWORD_MISMATCH,
            ),
            onBack = {}, onEmailChange = {}, onPasswordChange = {}, onConfirmChange = {},
            onTogglePasswordVisibility = {}, onSubmit = {}, onSignIn = {},
        )
    }
}
