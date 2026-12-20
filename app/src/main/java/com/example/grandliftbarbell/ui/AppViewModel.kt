package com.example.grandliftbarbell.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.grandliftbarbell.di.AppContainer
import com.example.grandliftbarbell.ui.common.appContainer
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Açılışta hangi akışın gösterileceği. */
sealed interface AppStart {

    /** Oturum (ve varsa profil) okunana kadar. */
    data object Loading : AppStart

    /** Oturum yok: karşılama, kayıt, giriş. */
    data object Auth : AppStart

    /**
     * Oturum var ama profil yok.
     *
     * [userId] ekranın hangi hesap için açıldığını söyler. Onboarding'in ViewModel'i bu kimlikle
     * anahtarlanıyor: ekran navigasyon grafiğinin dışında, Activity'nin ViewModel deposunda duruyor,
     * yani çıkış yapıp başka bir hesapla girildiğinde kendiliğinden yenilenmiyordu. Önceki
     * kullanıcının yazdığı boy/kilo kutularda kalıyor, kayıttan sonra sıfırlanmayan `isSaving`
     * yüzünden buton kilitli geliyor ve kaydedilse önceki hesabın veritabanına yazılıyordu.
     */
    data class Onboarding(val userId: String) : AppStart

    /** Oturum da profil de var. */
    data object Ready : AppStart
}

/**
 * Açılışta hangi akışın gösterileceğine karar verir. Sıra: oturum yoksa hesap ekranları,
 * oturum var ama profil yoksa onboarding, ikisi de varsa ana uygulama.
 *
 * Hesap ile profil bilerek ayrı: hesap kimliği doğruluyor, onboarding boy/kiloyu soruyor (karar 45).
 *
 * Profil deposu baştan alınmıyor, her oturum için yeniden isteniyor ([flatMapLatest]): profil hesaba
 * ait ve hesap başına ayrı veritabanında (karar 52). Çıkış yapıp başka bir hesapla girildiğinde bu
 * ViewModel ayakta kaldığı için, depo bir kez yakalansaydı yeni kullanıcıya öncekinin profili
 * gösterilir ve onboarding atlanırdı.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(container: AppContainer) : ViewModel() {

    val start: StateFlow<AppStart> =
        container.authRepository.observeSession()
            .flatMapLatest { user ->
                when (user) {
                    null -> flowOf(AppStart.Auth)
                    else -> container.userData(user.id).userProfileRepository.observeProfile()
                        .map { profile ->
                            if (profile == null) AppStart.Onboarding(user.id) else AppStart.Ready
                        }
                }
            }
            .distinctUntilChanged()
            // Oturum ve profil okunana kadar Loading kalır; giriş ekranı bir an görünüp kaybolmasın.
            .stateIn(viewModelScope, SharingStarted.Eagerly, AppStart.Loading)

    companion object {
        val Factory = viewModelFactory {
            initializer { AppViewModel(appContainer()) }
        }
    }
}
