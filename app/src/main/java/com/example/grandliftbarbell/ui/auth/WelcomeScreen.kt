package com.example.grandliftbarbell.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import com.example.grandliftbarbell.R
import com.example.grandliftbarbell.ui.theme.GrandLiftBarbellTheme
import com.example.grandliftbarbell.ui.theme.GrandLiftTheme
import com.example.grandliftbarbell.ui.theme.Spacing

/**
 * Hesap akışının ilk ekranı: marka ve iki yol (kayıt ol / giriş yap).
 *
 * Hesapsız devam yok (karar 45), o yüzden geri tuşu burada uygulamadan çıkar; ekranın kendi
 * geri oku da yok.
 */
@Composable
fun WelcomeScreen(
    onSignUp: () -> Unit,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = Spacing.screen),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .accentGlow(),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                BarbellBadge()
                Spacer(Modifier.height(Spacing.xl))
                Wordmark()
                Spacer(Modifier.height(Spacing.m))
                Text(
                    text = stringResource(R.string.auth_tagline),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = Spacing.l),
                )
            }
        }

        AuthPrimaryButton(text = stringResource(R.string.auth_sign_up_action), onClick = onSignUp)
        Spacer(Modifier.height(Spacing.m))
        OutlinedButton(
            onClick = onSignIn,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .height(AuthButtonHeight),
        ) {
            Text(stringResource(R.string.auth_sign_in_action))
        }

        Spacer(Modifier.height(Spacing.l))
        Text(
            text = stringResource(R.string.auth_welcome_footer),
            style = MaterialTheme.typography.bodySmall,
            color = GrandLiftTheme.colors.textTertiary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.l),
        )
        Spacer(Modifier.height(Spacing.l))
    }
}

/**
 * Uygulama adı iki satır: üstte ad, altta geniş harf aralıklı "BARBELL".
 * Tipografi ölçeğinde her yerde `letterSpacing = 0`; burada bilerek açılıyor, marka adı olduğu için.
 */
@Composable
private fun Wordmark(modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = stringResource(R.string.auth_wordmark_top),
            style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = 1.sp),
        )
        Spacer(Modifier.height(Spacing.xs))
        Text(
            text = stringResource(R.string.auth_wordmark_bottom),
            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 6.sp),
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

/**
 * Markanın arkasındaki hafif ışık. Tek vurgu renginin çok düşük alfadaki hâli (karar 13):
 * zemini kırmadan ekranın ortasını işaretler.
 */
@Composable
private fun Modifier.accentGlow(): Modifier {
    val accent = MaterialTheme.colorScheme.primary
    return drawBehind {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.16f), Color.Transparent),
                center = center,
                radius = size.minDimension * 0.75f,
            ),
            radius = size.minDimension * 0.75f,
            center = center,
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B111E, heightDp = 760)
@Composable
private fun WelcomeScreenPreview() {
    GrandLiftBarbellTheme {
        WelcomeScreen(onSignUp = {}, onSignIn = {})
    }
}
