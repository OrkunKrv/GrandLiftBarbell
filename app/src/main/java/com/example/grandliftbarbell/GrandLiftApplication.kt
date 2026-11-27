package com.example.grandliftbarbell

import android.app.Application
import com.example.grandliftbarbell.di.AppContainer
import com.example.grandliftbarbell.di.FakeAppContainer

class GrandLiftApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        // TODO(backend): Room implementasyonu hazır olunca burada gerçek container verilecek.
        container = FakeAppContainer()
    }
}
