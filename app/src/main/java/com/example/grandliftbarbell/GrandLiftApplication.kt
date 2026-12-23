package com.example.grandliftbarbell

import android.app.Application
import com.example.grandliftbarbell.di.AppContainer
import com.example.grandliftbarbell.di.RoomAppContainer

class GrandLiftApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        // Örnek veriyle denemek için: FakeAppContainer() (veri uygulama kapanınca kaybolur).
        container = RoomAppContainer(this)
    }
}
