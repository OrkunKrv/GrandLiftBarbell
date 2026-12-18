package com.example.grandliftbarbell.ui.auth

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.grandliftbarbell.R
import com.example.grandliftbarbell.domain.model.AuthError
import com.example.grandliftbarbell.ui.common.textFieldValueOf
import com.example.grandliftbarbell.ui.theme.GrandLiftTheme
import com.example.grandliftbarbell.ui.theme.Spacing

/** Giriş/kayıt butonlarının ortak yüksekliği. Onboarding'deki başlat butonuyla aynı. */
internal val AuthButtonHeight = 52.dp

/**
 * Üç form ekranının (giriş, kayıt, parola sıfırlama) ortak iskeleti:
 * geri oku → büyük başlık → açıklama → [content], en altta sabit duran [footer].
 *
 * Başlık üst barda değil gövdede: üst bar sadece geri okunu taşıyor, böylece başlık onboarding'deki
 * gibi iri ve sola yaslı kalıyor.
 */
@Composable
fun AuthFormScaffold(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    footer: @Composable (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        IconButton(onClick = onBack, modifier = Modifier.padding(start = Spacing.xs, top = Spacing.xs)) {
            Icon(
                painter = painterResource(R.drawable.ic_back),
                contentDescription = stringResource(R.string.action_back),
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.screen)
                .padding(top = Spacing.m, bottom = Spacing.l),
        ) {
            Text(text = title, style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(Spacing.s))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(Spacing.xl))
            content()
        }

        if (footer != null) {
            Column(modifier = Modifier.padding(horizontal = Spacing.screen, vertical = Spacing.s)) {
                footer()
            }
        }
    }
}

/** E-posta kutusu. Hata sadece gönderilince görünür; yazarken kızmaz. */
@Composable
fun EmailField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    isError: Boolean,
    modifier: Modifier = Modifier,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: () -> Unit = {},
) {
    AuthTextField(
        value = value,
        onValueChange = { onValueChange(it.filtered(AuthInput::filterEmail)) },
        label = stringResource(R.string.auth_email),
        error = if (isError) stringResource(R.string.error_email_invalid) else null,
        keyboardType = KeyboardType.Email,
        imeAction = imeAction,
        onImeAction = onImeAction,
        modifier = modifier,
    )
}

/**
 * Parola kutusu. Varsayılan olarak gizli; sağdaki göz ikonu açıp kapatır.
 *
 * Görünürlük durumu dışarıdan geliyor: kayıt ekranında parola ile doğrulama kutusu birlikte açılıp
 * kapanıyor, iki ayrı göz ikonuna basmak gereksiz.
 */
@Composable
fun PasswordField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    label: String,
    error: String?,
    visible: Boolean,
    onToggleVisibility: () -> Unit,
    modifier: Modifier = Modifier,
    imeAction: ImeAction = ImeAction.Done,
    onImeAction: () -> Unit = {},
) {
    AuthTextField(
        value = value,
        onValueChange = { onValueChange(it.filtered(AuthInput::filterPassword)) },
        label = label,
        error = error,
        keyboardType = KeyboardType.Password,
        imeAction = imeAction,
        onImeAction = onImeAction,
        modifier = modifier,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailing = {
            IconButton(onClick = onToggleVisibility) {
                Icon(
                    painter = painterResource(if (visible) R.drawable.ic_eye_off else R.drawable.ic_eye),
                    contentDescription = stringResource(
                        if (visible) R.string.auth_hide_password else R.string.auth_show_password,
                    ),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    )
}

@Composable
private fun AuthTextField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    label: String,
    error: String?,
    keyboardType: KeyboardType,
    imeAction: ImeAction,
    onImeAction: () -> Unit,
    modifier: Modifier = Modifier,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailing: @Composable (() -> Unit)? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        trailingIcon = trailing,
        singleLine = true,
        visualTransformation = visualTransformation,
        textStyle = MaterialTheme.typography.bodyLarge,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        keyboardActions = KeyboardActions { onImeAction() },
        shape = MaterialTheme.shapes.small,
    )
}

/**
 * Parola güç göstergesi: üç çubuk ve yanında tek kelime. Kaydı engellemez (bkz. [AuthInput.strength]),
 * "daha uzun yaz" demenin kutuyu kırmızıya boyamayan hâli.
 */
@Composable
fun PasswordStrengthMeter(strength: PasswordStrength, modifier: Modifier = Modifier) {
    val target = when (strength) {
        PasswordStrength.NONE, PasswordStrength.WEAK -> MaterialTheme.colorScheme.error
        PasswordStrength.FAIR -> MaterialTheme.colorScheme.primary
        PasswordStrength.STRONG -> GrandLiftTheme.colors.success
    }
    val empty = MaterialTheme.colorScheme.surfaceContainerHighest

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            repeat(PasswordStrength.BARS) { index ->
                // Renk animasyonu çubuğun kendisinde: güç değişince hem dolma hem renk yumuşak geçer.
                val barColor by animateColorAsState(
                    targetValue = if (index < strength.filledBars) target else empty,
                    label = "strengthBar$index",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(barColor),
                )
            }
        }
        Text(
            text = when (strength) {
                PasswordStrength.NONE -> ""
                PasswordStrength.WEAK -> stringResource(R.string.auth_strength_weak)
                PasswordStrength.FAIR -> stringResource(R.string.auth_strength_fair)
                PasswordStrength.STRONG -> stringResource(R.string.auth_strength_strong)
            },
            style = MaterialTheme.typography.labelMedium,
            // Boşken yer tutmaya devam etsin: etiket belirince kutular aşağı kaymasın.
            color = if (strength == PasswordStrength.NONE) Color.Transparent else target,
            modifier = Modifier.width(48.dp),
            textAlign = TextAlign.End,
        )
    }
}

/**
 * Sunucudan dönen hatanın şeridi. Kutuların altında değil butonun üstünde duruyor: hata tek bir alana
 * ait değil ("e-posta ya da parola yanlış"), bir kutunun altına yazmak hangisinin yanlış olduğu
 * konusunda yanıltırdı.
 */
@Composable
fun AuthErrorBanner(error: AuthError, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.errorContainer)
            .padding(horizontal = Spacing.m, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(width = 3.dp, height = 18.dp)
                .clip(MaterialTheme.shapes.extraSmall)
                .background(MaterialTheme.colorScheme.error),
        )
        Spacer(Modifier.width(Spacing.m))
        Text(
            text = authErrorMessage(error),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
        )
    }
}

/** Ekranın ana aksiyonu. [loading] iken metin yerine halka döner ve buton kilitlenir. */
@Composable
fun AuthPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
) {
    Button(
        onClick = onClick,
        enabled = !loading,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
            .fillMaxWidth()
            .height(AuthButtonHeight),
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.dp,
            )
        } else {
            Text(text)
        }
    }
}

/** Ekranın en altındaki geçiş satırı: "Hesabın yok mu?  Kayıt ol". */
@Composable
fun AuthFooterLink(
    question: String,
    action: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(AuthButtonHeight),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = question,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(Spacing.xs))
        Text(
            text = action,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .clip(MaterialTheme.shapes.extraSmall)
                .clickable(onClick = onClick)
                .padding(Spacing.xs),
        )
    }
}

/** [AuthError] için kullanıcıya gösterilecek cümle. Enum'a sabit eklenirse `when` derlenmez. */
@Composable
fun authErrorMessage(error: AuthError): String = stringResource(
    when (error) {
        AuthError.INVALID_EMAIL -> R.string.error_email_invalid
        AuthError.WEAK_PASSWORD -> R.string.auth_error_weak_password
        AuthError.EMAIL_IN_USE -> R.string.auth_error_email_in_use
        AuthError.INVALID_CREDENTIALS -> R.string.auth_error_invalid_credentials
        AuthError.NETWORK -> R.string.auth_error_network
        AuthError.UNKNOWN -> R.string.auth_error_unknown
    },
)

/** Filtre bir şey attıysa imleci sona alır; atmadıysa imleç/seçim olduğu gibi kalır. */
private fun TextFieldValue.filtered(filter: (String) -> String): TextFieldValue {
    val clean = filter(text)
    return if (clean == text) this else textFieldValueOf(clean)
}
