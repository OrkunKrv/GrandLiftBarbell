package com.example.grandliftbarbell.ui.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.grandliftbarbell.R
import com.example.grandliftbarbell.domain.model.UserProfile
import com.example.grandliftbarbell.domain.model.WeightUnit
import com.example.grandliftbarbell.ui.common.EmptyState
import com.example.grandliftbarbell.ui.common.GlCard
import com.example.grandliftbarbell.ui.common.SectionTitle
import com.example.grandliftbarbell.ui.common.StatBlock
import com.example.grandliftbarbell.ui.common.TabHeader
import com.example.grandliftbarbell.ui.common.WorkoutSummaryCard
import com.example.grandliftbarbell.ui.common.formatWeight
import com.example.grandliftbarbell.ui.common.unitLabel
import com.example.grandliftbarbell.ui.preview.PreviewData
import com.example.grandliftbarbell.ui.theme.GrandLiftBarbellTheme
import com.example.grandliftbarbell.ui.theme.GrandLiftTheme
import com.example.grandliftbarbell.ui.theme.Spacing

/**
 * Profil sekmesi: boy/kilo, alt ekranlara girişler (İstatistikler, Takvim, Hareketler, Ayarlar)
 * ve geçmişteki tüm antrenmanlar.
 */
@Composable
fun ProfileRoute(
    onOpenExercises: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenCalendar: () -> Unit,
    onWorkoutClick: (workoutId: Long) -> Unit,
    viewModel: ProfileViewModel = viewModel(factory = ProfileViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ProfileScreen(
        state = state,
        onOpenExercises = onOpenExercises,
        onOpenSettings = onOpenSettings,
        onOpenStats = onOpenStats,
        onOpenCalendar = onOpenCalendar,
        onWorkoutClick = onWorkoutClick,
    )
}

@Composable
fun ProfileScreen(
    state: ProfileUiState,
    onOpenExercises: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenCalendar: () -> Unit,
    onWorkoutClick: (workoutId: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val scrolled by remember { derivedStateOf { listState.canScrollBackward } }

    Column(modifier = modifier.fillMaxSize()) {
        TabHeader(title = stringResource(R.string.profile_title), scrolled = scrolled)
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = Spacing.l),
        ) {
            state.profile?.let { profile ->
                item {
                    BodyStats(
                        profile = profile,
                        weightUnit = state.weightUnit,
                        modifier = Modifier.padding(horizontal = Spacing.screen, vertical = Spacing.s),
                    )
                }
            }

            item {
                GlCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.screen, vertical = Spacing.s),
                ) {
                    val rows = listOf(
                        R.string.stats_title to onOpenStats,
                        R.string.calendar_title to onOpenCalendar,
                        R.string.profile_exercises to onOpenExercises,
                        R.string.settings_title to onOpenSettings,
                    )
                    rows.forEachIndexed { index, (title, onClick) ->
                        if (index > 0) {
                            HorizontalDivider(
                                color = GrandLiftTheme.colors.divider,
                                modifier = Modifier.padding(start = Spacing.l),
                            )
                        }
                        MenuRow(title = stringResource(title), onClick = onClick)
                    }
                }
            }

            if (state.isLoading) return@LazyColumn

            item {
                SectionTitle(
                    text = stringResource(R.string.profile_workouts),
                    modifier = Modifier.padding(
                        start = Spacing.screen,
                        end = Spacing.screen,
                        top = Spacing.l,
                        bottom = Spacing.xs,
                    ),
                )
            }

            if (state.workouts.isEmpty()) {
                item {
                    EmptyState(
                        title = stringResource(R.string.home_empty_title),
                        body = stringResource(R.string.home_empty_body),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                items(state.workouts, key = { it.id }) { workout ->
                    WorkoutSummaryCard(
                        workout = workout,
                        weightUnit = state.weightUnit,
                        onClick = { onWorkoutClick(workout.id) },
                        modifier = Modifier.padding(horizontal = Spacing.screen, vertical = Spacing.xs + 2.dp),
                    )
                }
            }
        }
    }
}

/** Profil menüsündeki bir satır. Satırlar arasına bölücü koymak çağıranın işi. */
@Composable
private fun MenuRow(title: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.l, vertical = Spacing.l),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = GrandLiftTheme.colors.textTertiary,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun BodyStats(profile: UserProfile, weightUnit: WeightUnit, modifier: Modifier = Modifier) {
    GlCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(Spacing.l),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xxl),
        ) {
            StatBlock(
                label = stringResource(R.string.profile_height),
                value = "${profile.heightCm} ${stringResource(R.string.unit_cm)}",
            )
            StatBlock(
                label = stringResource(R.string.profile_body_weight),
                value = "${formatWeight(profile.bodyWeightKg, weightUnit)} ${unitLabel(weightUnit)}",
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B111E)
@Composable
private fun ProfileScreenPreview() {
    GrandLiftBarbellTheme {
        ProfileScreen(
            ProfileUiState(isLoading = false, profile = PreviewData.profile, workouts = PreviewData.workouts),
            onOpenExercises = {},
            onOpenSettings = {},
            onOpenStats = {},
            onOpenCalendar = {},
            onWorkoutClick = {},
        )
    }
}
