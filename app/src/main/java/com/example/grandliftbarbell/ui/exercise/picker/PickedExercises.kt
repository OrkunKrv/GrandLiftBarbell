package com.example.grandliftbarbell.ui.exercise.picker

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.flow.filterNotNull

/**
 * Seçicinin sonucu: seçilen hareket id'leri (LongArray, seçim sırasıyla), çağıran ekranın
 * NavBackStackEntry'sinin SavedStateHandle'ına bu anahtarla yazılır.
 */
const val PICKED_EXERCISES_KEY = "picked_exercise_ids"

/**
 * Çağıran ekranın route composable'ında kullanılır; seçici her kapandığında gelen id'leri bir kez [onPicked]'e verir.
 *
 * [resultHandle] mutlaka `NavBackStackEntry.savedStateHandle` olmalı. ViewModel'e `createSavedStateHandle()` ile
 * gelen handle bu değil: Navigation girdinin handle'ını ayrı bir ViewModel'de tutar, ikisi farklı nesnelerdir.
 * Seçici `previousBackStackEntry.savedStateHandle`'a yazdığı için okuma da girdinin handle'ından yapılır.
 */
@Composable
fun PickedExercisesEffect(resultHandle: SavedStateHandle, onPicked: (List<Long>) -> Unit) {
    val currentOnPicked by rememberUpdatedState(onPicked)
    LaunchedEffect(resultHandle) {
        resultHandle.getStateFlow<LongArray?>(PICKED_EXERCISES_KEY, null).filterNotNull().collect { ids ->
            resultHandle.remove<LongArray>(PICKED_EXERCISES_KEY)
            if (ids.isNotEmpty()) currentOnPicked(ids.toList())
        }
    }
}
