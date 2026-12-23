package com.example.grandliftbarbell.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.grandliftbarbell.R
import com.example.grandliftbarbell.ui.common.EmptyState
import com.example.grandliftbarbell.ui.common.TabHeader
import com.example.grandliftbarbell.ui.common.WorkoutSummaryCard
import com.example.grandliftbarbell.ui.preview.PreviewData
import com.example.grandliftbarbell.ui.theme.GrandLiftBarbellTheme
import com.example.grandliftbarbell.ui.theme.Spacing

/** Ana sayfa: kullanıcının son antrenmanları, en yeni önce. (Hevy'deki akışın sosyal olmayan hali.) */
@Composable
fun HomeRoute(
    onWorkoutClick: (workoutId: Long) -> Unit,
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HomeScreen(state = state, onWorkoutClick = onWorkoutClick)
}

@Composable
fun HomeScreen(state: HomeUiState, onWorkoutClick: (workoutId: Long) -> Unit, modifier: Modifier = Modifier) {
    val listState = rememberLazyListState()
    // Yeni antrenman listenin başına eklenince LazyColumn eski ilk kartta kalır ve yeni kayıt ekranın
    // üstünde gizli kalır. En üstteki kayıt değiştiyse başa dön; sekmeye geri dönünce konum korunur.
    val topId = state.workouts.firstOrNull()?.id
    var lastTopId by rememberSaveable { mutableStateOf<Long?>(null) }
    LaunchedEffect(topId) {
        if (topId != null && lastTopId != null && topId != lastTopId) listState.scrollToItem(0)
        if (topId != null) lastTopId = topId
    }

    val scrolled by remember { derivedStateOf { listState.canScrollBackward } }

    Column(modifier = modifier.fillMaxSize()) {
        TabHeader(title = stringResource(R.string.home_title), scrolled = scrolled)
        when {
            state.isLoading -> Unit
            // Boş durum kalan alanın ortasında durur; başlığın hemen altına yapışınca
            // sayfa yarım kalmış gibi görünüyordu.
            state.workouts.isEmpty() -> EmptyState(
                title = stringResource(R.string.home_empty_title),
                body = stringResource(R.string.home_empty_body),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
            else -> LazyColumn(
                state = listState,
                contentPadding = PaddingValues(horizontal = Spacing.screen, vertical = Spacing.s),
                verticalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                items(state.workouts, key = { it.id }) { workout ->
                    WorkoutSummaryCard(
                        workout = workout,
                        weightUnit = state.weightUnit,
                        onClick = { onWorkoutClick(workout.id) },
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B111E)
@Composable
private fun HomeScreenPreview() {
    GrandLiftBarbellTheme {
        HomeScreen(HomeUiState(isLoading = false, workouts = PreviewData.workouts), onWorkoutClick = {})
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B111E)
@Composable
private fun HomeScreenEmptyPreview() {
    GrandLiftBarbellTheme {
        HomeScreen(HomeUiState(isLoading = false), onWorkoutClick = {})
    }
}
