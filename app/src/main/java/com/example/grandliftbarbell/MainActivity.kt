package com.example.grandliftbarbell

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.grandliftbarbell.ui.GrandLiftApp
import com.example.grandliftbarbell.ui.theme.GrandLiftBarbellTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Uygulama hep koyu; sistem açık temada olsa da durum çubuğu ikonları açık renk kalmalı.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            GrandLiftBarbellTheme {
                GrandLiftApp()
            }
        }
    }
}
