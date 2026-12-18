package com.example.grandliftbarbell.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.grandliftbarbell.R
import com.example.grandliftbarbell.ui.theme.GrandLiftBarbellTheme
import com.example.grandliftbarbell.ui.theme.GrandLiftTheme
import com.example.grandliftbarbell.ui.theme.Spacing

@Composable
fun PasswordResetRoute(
    onBack: () -> Unit,
    viewModel: PasswordResetViewModel = viewModel(factory = PasswordResetViewModel.Factory),
) {
    PasswordResetScreen(
        state = viewModel.uiState,
        onBack = onBack,
        onEmailChange = viewModel::onEmailChange,
        onSubmit = viewModel::submit,
        onDone = onBack,
    )
}

/**
 * Parola sıfırlama. İki hâli var: form ve gönderildikten sonraki onay.
 *
 * Onay metni "gönderildi" demiyor: depo hesabın var olup olmadığını söylemiyor (karar 47).
 */
@Composable
fun PasswordResetScreen(
    state: PasswordResetUiState,
    onBack: () -> Unit,
    onEmailChange: (TextFieldValue) -> Unit,
    onSubmit: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.isSent) {
        SentConfirmation(email = state.sentTo, onBack = onBack, onDone = onDone, modifier = modifier)
        return
    }

    AuthFormScaffold(
        title = stringResource(R.string.auth_reset_title),
        subtitle = stringResource(R.string.auth_reset_subtitle),
        onBack = onBack,
        modifier = modifier,
    ) {
        EmailField(
            value = state.email,
            onValueChange = onEmailChange,
            isError = state.emailError,
            imeAction = ImeAction.Done,
            onImeAction = onSubmit,
        )
        Spacer(Modifier.height(Spacing.l))
        if (state.error != null) {
            AuthErrorBanner(error = state.error)
            Spacer(Modifier.height(Spacing.m))
        }
        AuthPrimaryButton(
            text = stringResource(R.string.auth_reset_action),
            onClick = onSubmit,
            loading = state.isSubmitting,
        )
    }
}

@Composable
private fun SentConfirmation(
    email: String,
    onBack: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AuthFormScaffold(
        title = stringResource(R.string.auth_reset_sent_title),
        subtitle = stringResource(R.string.auth_reset_sent_body, email),
        onBack = onBack,
        modifier = modifier,
        footer = {
            AuthPrimaryButton(text = stringResource(R.string.auth_reset_done), onClick = onDone)
            Spacer(Modifier.height(Spacing.s))
        },
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(MaterialTheme.shapes.medium)
                .background(GrandLiftTheme.colors.successContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = GrandLiftTheme.colors.success,
                modifier = Modifier.size(28.dp),
            )
        }
        Spacer(Modifier.height(Spacing.l))
        Text(
            text = stringResource(R.string.auth_reset_sent_hint),
            style = MaterialTheme.typography.bodySmall,
            color = GrandLiftTheme.colors.textTertiary,
            modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.xs),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B111E, heightDp = 760)
@Composable
private fun PasswordResetScreenPreview() {
    GrandLiftBarbellTheme {
        PasswordResetScreen(
            state = PasswordResetUiState(email = TextFieldValue("demo@grandlift.app")),
            onBack = {}, onEmailChange = {}, onSubmit = {}, onDone = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B111E, heightDp = 760)
@Composable
private fun PasswordResetSentPreview() {
    GrandLiftBarbellTheme {
        PasswordResetScreen(
            state = PasswordResetUiState(isSent = true, sentTo = "demo@grandlift.app"),
            onBack = {}, onEmailChange = {}, onSubmit = {}, onDone = {},
        )
    }
}
