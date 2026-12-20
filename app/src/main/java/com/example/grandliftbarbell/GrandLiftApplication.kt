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
     *
     * Sadece oturumdaki hesap için: hareketler de videolar da hesap başına ayrı (karar 52), başka
     * bir hesabın hareketlerine bakıp temizlik yapmak onun videolarını silerdi. Oturum yoksa hiçbir
     * şey yapılmıyor — giriş yapılana kadar ortada temizlenecek bir hesap klasörü de yok.
     */
    private fun pruneOrphanVideos() {
        val userId = container.authRepository.currentUserId ?: return
        applicationScope.launch {
            val userData = container.userData(userId)
            val repository = userData.exerciseRepository
            val inUse = repository.observeActiveExercises().first() +
                repository.observeDeletedExercises().first()
            userData.exerciseVideoStore.pruneOrphans(inUse.map { it.videoUri })
        }
    }
}
