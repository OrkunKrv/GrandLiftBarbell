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
    @Serializable data object Home
    @Serializable data object Workout
    @Serializable data object Profile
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
