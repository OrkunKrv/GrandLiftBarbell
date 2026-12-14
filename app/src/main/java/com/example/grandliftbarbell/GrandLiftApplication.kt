package com.example.grandliftbarbell

import android.app.Application
import com.example.grandliftbarbell.di.AppContainer
import com.example.grandliftbarbell.di.RoomAppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class GrandLiftApplication : Application() {

    lateinit var container: AppContainer
        private set

    /** Ekranlardan bağımsız, uygulama ömrü boyunca süren işler için. */
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        // Örnek veriyle denemek için: FakeAppContainer(this) (veri uygulama kapanınca kaybolur).
        container = RoomAppContainer(this)
        pruneOrphanVideos()
    }

    /**
     * Hareket formu açıkken uygulama öldürülürse kopyalanmış ama hiçbir harekete bağlanmamış video
     * diskte kalır (form process ölümünden sonra veritabanından yeniden yükleniyor, seçim kayboluyor).
     * Açılışta bu dosyalar siliniyor.
     */
    private fun pruneOrphanVideos() {
        applicationScope.launch {
            val repository = container.exerciseRepository
            val inUse = repository.observeActiveExercises().first() +
                repository.observeDeletedExercises().first()
            container.exerciseVideoStore.pruneOrphans(inUse.map { it.videoUri })
        }
    }
}
