package com.example.grandliftbarbell.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Material renk şemasına sığmayan renkler. Ekranlarda `GrandLiftTheme.colors.success` şeklinde kullanılır.
 */
@Immutable
data class ExtendedColors(
    val success: Color,
    val successContainer: Color,
    val textTertiary: Color,
    val divider: Color,
)

private val Extended = ExtendedColors(
    success = Success,
    successContainer = SuccessContainer,
    textTertiary = TextTertiary,
    divider = Divider,
)

private val LocalExtendedColors = staticCompositionLocalOf { Extended }

// Material bileşenleri varsayılan olarak mor/pastel tonlar kullanır; boş kalan her rol burada
// bilerek dolduruldu ki şablondan renk sızmasın.
private val ColorScheme = darkColorScheme(
    primary = Accent,
    onPrimary = OnAccent,
    primaryContainer = AccentContainer,
    onPrimaryContainer = Color(0xFFAECBFF),
    inversePrimary = AccentPressed,

    secondary = Accent,
    onSecondary = OnAccent,
    secondaryContainer = SurfaceHigh,
    onSecondaryContainer = TextPrimary,

    tertiary = Accent,
    onTertiary = OnAccent,
    tertiaryContainer = AccentContainer,
    onTertiaryContainer = Color(0xFFAECBFF),

    background = Background,
    onBackground = TextPrimary,
    surface = Background,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceRaised,
    onSurfaceVariant = TextSecondary,
    surfaceTint = Color.Transparent,
    surfaceDim = Background,
    surfaceBright = SurfaceHigh,
    surfaceContainerLowest = Background,
    surfaceContainerLow = Surface,
    surfaceContainer = Surface,
    surfaceContainerHigh = SurfaceRaised,
    surfaceContainerHighest = SurfaceHigh,

    inverseSurface = Color(0xFFE6EBF4),
    inverseOnSurface = Background,

    error = Danger,
    onError = Color.White,
    errorContainer = DangerContainer,
    onErrorContainer = Color(0xFFFFB3B5),

    outline = Color(0xFF2F3C58),
    outlineVariant = Divider,
    scrim = Color.Black,
)

/** Uygulama sadece koyu temada çalışır (karar #13). Sistem teması ve dynamic color dikkate alınmaz. */
@Composable
fun GrandLiftBarbellTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalExtendedColors provides Extended) {
        MaterialTheme(
            colorScheme = ColorScheme,
            typography = Typography,
            shapes = Shapes,
            content = content,
        )
    }
}

object GrandLiftTheme {
    val colors: ExtendedColors
        @Composable get() = LocalExtendedColors.current
}
