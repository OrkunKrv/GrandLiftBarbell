package com.example.grandliftbarbell.ui.auth

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.grandliftbarbell.R
import com.example.grandliftbarbell.domain.model.AuthError
import com.example.grandliftbarbell.ui.theme.GrandLiftBarbellTheme
import com.example.grandliftbarbell.ui.theme.Spacing

@Composable
fun SignInRoute(
    onBack: () -> Unit,
    onForgotPassword: () -> Unit,
    onSignUp: () -> Unit,
    viewModel: SignInViewModel = viewModel(factory = SignInViewModel.Factory),
) {
    SignInScreen(
        state = viewModel.uiState,
        onBack = onBack,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onTogglePasswordVisibility = viewModel::togglePasswordVisibility,
        onSubmit = viewModel::submit,
        onForgotPassword = onForgotPassword,
        onSignUp = onSignUp,
    )
}

/** Var olan hesaba giriş. Başarıda ekran kapanmaz; kök oturumu görünce ana uygulamaya geçer. */
@Composable
fun SignInScreen(
    state: SignInUiState,
    onBack: () -> Unit,
    onEmailChange: (TextFieldValue) -> Unit,
    onPasswordChange: (TextFieldValue) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onSubmit: () -> Unit,
    onForgotPassword: () -> Unit,
    onSignUp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current

    AuthFormScaffold(
        title = stringResource(R.string.auth_sign_in_title),
        subtitle = stringResource(R.string.auth_sign_in_subtitle),
        onBack = onBack,
        modifier = modifier,
        footer = {
            AuthFooterLink(
                question = stringResource(R.string.auth_no_account),
                action = stringResource(R.string.auth_sign_up_action),
                onClick = onSignUp,
            )
        },
    ) {
        EmailField(
            value = state.email,
            onValueChange = onEmailChange,
            isError = state.emailError,
            onImeAction = { focusManager.moveFocus(FocusDirection.Down) },
        )
        Spacer(Modifier.height(Spacing.s))
        PasswordField(
            value = state.password,
            onValueChange = onPasswordChange,
            label = stringResource(R.string.auth_password),
            error = if (state.passwordError) stringResource(R.string.error_password_empty) else null,
            visible = state.passwordVisible,
            onToggleVisibility = onTogglePasswordVisibility,
            imeAction = ImeAction.Done,
            onImeAction = onSubmit,
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Text(
                text = stringResource(R.string.auth_forgot_password),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(MaterialTheme.shapes.extraSmall)
                    .clickable(onClick = onForgotPassword)
                    .padding(Spacing.s),
            )
        }

        Spacer(Modifier.height(Spacing.m))
        if (state.error != null) {
            AuthErrorBanner(error = state.error)
            Spacer(Modifier.height(Spacing.m))
        }
        AuthPrimaryButton(
            text = stringResource(R.string.auth_sign_in_action),
            onClick = onSubmit,
            loading = state.isSubmitting,
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B111E, heightDp = 760)
@Composable
private fun SignInScreenPreview() {
    GrandLiftBarbellTheme {
        SignInScreen(
            state = SignInUiState(
                email = TextFieldValue("demo@grandlift.app"),
                password = TextFieldValue("demo1234"),
                error = AuthError.INVALID_CREDENTIALS,
            ),
            onBack = {}, onEmailChange = {}, onPasswordChange = {}, onTogglePasswordVisibility = {},
            onSubmit = {}, onForgotPassword = {}, onSignUp = {},
        )
    }
}
