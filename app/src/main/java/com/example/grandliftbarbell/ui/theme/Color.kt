package com.example.grandliftbarbell.ui.theme

import androidx.compose.ui.graphics.Color

// Uygulama sadece koyu temada çalışır. Lacivert tonlu zeminler + tek vurgu rengi (mavi).
// Yeni renk eklemeden önce buradakilerden biri işe yarıyor mu bakın; palet bilerek dar tutuldu.

// Zemin katmanları (en koyudan açığa)
val Background = Color(0xFF0B111E)
val Surface = Color(0xFF121A2B)
val SurfaceRaised = Color(0xFF19243A)
val SurfaceHigh = Color(0xFF22304B)
val Divider = Color(0xFF1F2A40)

// Metin
val TextPrimary = Color(0xFFEEF2F8)
val TextSecondary = Color(0xFF94A1B8)
val TextTertiary = Color(0xFF5E6B84)

// Vurgu
val Accent = Color(0xFF4A8BFF)
val AccentPressed = Color(0xFF356FE0)
val AccentContainer = Color(0xFF16294D)
val OnAccent = Color(0xFFFFFFFF)

// Durum renkleri (sadece anlam taşıdıklarında kullanılır)
val Success = Color(0xFF34B87A) // tamamlanan set
val SuccessContainer = Color(0xFF112A20)
val Danger = Color(0xFFEF5A5F) // silme, hata
val DangerContainer = Color(0xFF3B1621)
