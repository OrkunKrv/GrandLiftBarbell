package com.example.grandliftbarbell.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.grandliftbarbell.R
import kotlinx.serialization.Serializable

/**
 * Navigation hedefleri (type-safe). Parametreli ekranlar `data class` olur, örn.
 * `@Serializable data class ExerciseDetail(val exerciseId: Long)`.
 */
object Routes {
    // Hesap akışı (oturum yokken; kendi NavHost'unda, bkz. ui/auth/AuthNavHost.kt)
    @Serializable data object Welcome
    @Serializable data object SignIn
    @Serializable data object SignUp
    @Serializable data object PasswordReset

    @Serializable data object Home
    @Serializable data object Workout
    @Serializable data object Profile
    @Serializable data object Settings

    // Geçmiş ve istatistik (Profil menüsünden)
    @Serializable data object Calendar
    @Serializable data object Stats

    // Hareket kütüphanesi
    @Serializable data object ExerciseList
    @Serializable data class ExerciseDetail(val exerciseId: Long)

    /** [exerciseId] = [NEW] ise yeni hareket formu, değilse düzenleme. */
    @Serializable data class ExerciseEdit(val exerciseId: Long = NEW) {
        companion object {
            const val NEW = 0L
        }
    }
    @Serializable data object DeletedExercises

    /**
     * Form analizi kamera ekranı (Faz 7). Hareket detayından açılır; hangi hareketin analiz
     * edileceğini [exerciseId] söylüyor — ileride kurallar harekete göre seçilecek.
     */
    @Serializable data class FormAnalysis(val exerciseId: Long)

    /** Çoklu hareket seçici. Sonucu çağıran ekrana `PICKED_EXERCISES_KEY` ile döner. */
    @Serializable data object ExercisePicker

    // Rutinler ve antrenman kaydı

    /** [routineId] = [NEW] ise yeni rutin, değilse düzenleme. */
    @Serializable data class RoutineEdit(val routineId: Long = NEW) {
        companion object {
            const val NEW = 0L
        }
    }

    /**
     * Antrenman kaydı ekranı, iki modda:
     * - Yeni antrenman: [routineId] = [EMPTY] ise boş, değilse o rutinden başlatılır.
     * - Düzenleme: [workoutId] doluysa kaydedilmiş antrenman açılır; sayaç yok, "Kaydet" günceller.
     */
    @Serializable data class ActiveWorkout(val routineId: Long = EMPTY, val workoutId: Long = EMPTY) {
        val isEdit: Boolean get() = workoutId != EMPTY

        companion object {
            const val EMPTY = 0L
        }
    }

    @Serializable data class WorkoutDetail(val workoutId: Long)
}

/** Alt bardaki sekmeler, Hevy'deki gibi: Ana Sayfa · Antrenman · Profil. */
enum class TopLevelDestination(
    val route: Any,
    @param:DrawableRes val icon: Int,
    @param:StringRes val label: Int,
) {
    HOME(Routes.Home, R.drawable.ic_tab_home, R.string.tab_home),
    WORKOUT(Routes.Workout, R.drawable.ic_tab_workout, R.string.tab_workout),
    PROFILE(Routes.Profile, R.drawable.ic_tab_profile, R.string.tab_profile),
}
