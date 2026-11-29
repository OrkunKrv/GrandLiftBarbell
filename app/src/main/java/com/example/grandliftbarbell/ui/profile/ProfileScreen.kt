package com.example.grandliftbarbell.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.grandliftbarbell.R
import com.example.grandliftbarbell.domain.model.UserProfile
import com.example.grandliftbarbell.domain.model.WeightUnit
import com.example.grandliftbarbell.ui.common.TabHeader
import com.example.grandliftbarbell.ui.common.formatWeight
import com.example.grandliftbarbell.ui.common.unitLabel
import com.example.grandliftbarbell.ui.preview.PreviewData
import com.example.grandliftbarbell.ui.theme.GrandLiftBarbellTheme
import com.example.grandliftbarbell.ui.theme.Spacing
import com.example.grandliftbarbell.ui.theme.tabular

/**
 * Profil sekmesi. Şimdilik sadece boy/kilo; sonraki adımlarda istatistik (altıgen grafik),
 * hareket kütüphanesi, takvim ve ayarlar girişleri buraya eklenecek (Hevy'deki gibi).
 */
@Composable
fun ProfileRoute(viewModel: ProfileViewModel = viewModel(factory = ProfileViewModel.Factory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ProfileScreen(state = state)
}

@Composable
fun ProfileScreen(state: ProfileUiState, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize()) {
        TabHeader(title = stringResource(R.string.profile_title))
        state.profile?.let { profile ->
            BodyStats(
                profile = profile,
                weightUnit = state.weightUnit,
                modifier = Modifier.padding(horizontal = Spacing.screen, vertical = Spacing.s),
            )
        }
    }
}

@Composable
private fun BodyStats(profile: UserProfile, weightUnit: WeightUnit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
    ) {
        Row(
            modifier = Modifier.padding(Spacing.l),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xxl),
        ) {
            BodyStat(
                label = stringResource(R.string.profile_height),
                value = "${profile.heightCm} ${stringResource(R.string.unit_cm)}",
            )
            BodyStat(
                label = stringResource(R.string.profile_body_weight),
                value = "${formatWeight(profile.bodyWeightKg, weightUnit)} ${unitLabel(weightUnit)}",
            )
        }
    }
}

@Composable
private fun BodyStat(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text = value, style = MaterialTheme.typography.titleMedium.tabular)
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B111E)
@Composable
private fun ProfileScreenPreview() {
    GrandLiftBarbellTheme {
        ProfileScreen(ProfileUiState(profile = PreviewData.profile))
    }
}
