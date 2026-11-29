package com.example.grandliftbarbell.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

// Köşeler bilerek küçük tutuldu; büyük yuvarlak köşeler uygulamayı oyuncak gibi gösteriyor.
val Shapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp), // set satırı giriş kutuları, chip'ler
    medium = RoundedCornerShape(10.dp), // kartlar, butonlar
    large = RoundedCornerShape(14.dp), // bottom sheet, dialog
    extraLarge = RoundedCornerShape(20.dp),
)

/** Ekranlarda tekrar eden boşluk değerleri. Rastgele dp yerine bunlar kullanılır. */
object Spacing {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp

    /** Ekran kenar boşluğu */
    val screen = 16.dp
}
