package com.example.grandliftbarbell.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val Base = TextStyle(letterSpacing = 0.sp)

val Typography = Typography(
    // Büyük sayılar (antrenman süresi, özet ekranındaki hacim)
    displaySmall = Base.copy(fontSize = 32.sp, lineHeight = 38.sp, fontWeight = FontWeight.Bold),

    // Sekme ekranlarının büyük başlığı ("Workout", "Profile")
    headlineMedium = Base.copy(fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold),
    headlineSmall = Base.copy(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold),

    // Üst bar başlığı, kart ve bölüm başlıkları
    titleLarge = Base.copy(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = Base.copy(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = Base.copy(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),

    bodyLarge = Base.copy(fontSize = 16.sp, lineHeight = 22.sp),
    bodyMedium = Base.copy(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = Base.copy(fontSize = 12.sp, lineHeight = 16.sp),

    labelLarge = Base.copy(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = Base.copy(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
    // Set tablosunun sütun başlıkları (SET, KG, TEKRAR) — büyük harf ve hafif aralıklı kullanılır
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp),
)

/**
 * Rakamları eşit genişlikte çizer; alt alta gelen ağırlık/tekrar değerleri kaymadan hizalanır.
 * Örnek: `style = MaterialTheme.typography.bodyLarge.tabular`
 */
val TextStyle.tabular: TextStyle
    get() = copy(fontFeatureSettings = "tnum")
