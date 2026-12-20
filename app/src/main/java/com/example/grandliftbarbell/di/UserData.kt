package com.example.grandliftbarbell.di

import com.example.grandliftbarbell.data.media.ExerciseVideoStore
import com.example.grandliftbarbell.domain.repository.ExerciseRepository
import com.example.grandliftbarbell.domain.repository.RoutineRepository
import com.example.grandliftbarbell.domain.repository.UserProfileRepository
import com.example.grandliftbarbell.domain.repository.WorkoutRepository

/**
 * Tek bir hesabın verisi: hareketleri, rutinleri, antrenmanları, profili ve videoları.
 *
 * Hesap başına ayrı bir veritabanı dosyası var (karar 52), dolayısıyla "hangi hesabın hareketleri"
 * sorusunun cevabı depo seviyesinde veriliyor — sorgular ya da tablolar hesap kimliği taşımıyor.
 * Çıkış yapıp başka bir hesapla girildiğinde buradaki her şey değişir.
 *
 * Cihaza ait olup hesaba ait olmayanlar burada **yok**: oturumun kendisi ve ayarlar (ağırlık birimi)
 * [AppContainer] üzerinde duruyor.
 */
interface UserData {
    val exerciseRepository: ExerciseRepository
    val routineRepository: RoutineRepository
    val workoutRepository: WorkoutRepository
    val userProfileRepository: UserProfileRepository

    /** Hareket videolarının dosya deposu; repository'ler sadece jetonu saklar. */
    val exerciseVideoStore: ExerciseVideoStore
}
