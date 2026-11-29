package com.example.grandliftbarbell.ui.exercise

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.grandliftbarbell.domain.model.Muscle
import com.example.grandliftbarbell.domain.model.MuscleGroup
import com.example.grandliftbarbell.ui.common.label
import com.example.grandliftbarbell.ui.theme.GrandLiftBarbellTheme
import com.example.grandliftbarbell.ui.theme.GrandLiftTheme
import com.example.grandliftbarbell.ui.theme.Spacing

enum class MuscleRole { PRIMARY, SECONDARY }

/**
 * Kas etiketi. Birincil: dolu mavi zemin, ikincil: sadece kenarlık.
 * Anatomi görselinde de aynı ayrım (dolu/soluk) kullanılacak.
 */
@Composable
fun MuscleTag(
    text: String,
    role: MuscleRole?,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val container = when (role) {
        MuscleRole.PRIMARY -> MaterialTheme.colorScheme.primary
        MuscleRole.SECONDARY -> MaterialTheme.colorScheme.primaryContainer
        null -> Color.Transparent
    }
    val content = when (role) {
        MuscleRole.PRIMARY -> MaterialTheme.colorScheme.onPrimary
        MuscleRole.SECONDARY -> MaterialTheme.colorScheme.onPrimaryContainer
        null -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val border = when (role) {
        MuscleRole.PRIMARY -> null
        MuscleRole.SECONDARY -> BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
        null -> BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    }
    val inner = @Composable {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = Spacing.m, vertical = Spacing.s - 2.dp),
        )
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = MaterialTheme.shapes.small,
            color = container,
            contentColor = content,
            border = border,
            content = inner,
        )
    } else {
        Surface(
            modifier = modifier,
            shape = MaterialTheme.shapes.small,
            color = container,
            contentColor = content,
            border = border,
            content = inner,
        )
    }
}

/** Salt okunur kas listesi (detay ekranı). */
@Composable
fun MuscleTagRow(muscles: Set<Muscle>, role: MuscleRole, modifier: Modifier = Modifier) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        muscles.sortedBy { it.ordinal }.forEach { MuscleTag(text = stringResource(it.label), role = role) }
    }
}

/**
 * Form için kas seçici: kaslar gruplarına göre listelenir, her dokunuşta
 * seçilmemiş → birincil → ikincil → seçilmemiş şeklinde döner.
 */
@Composable
fun MuscleRoleSelector(
    primary: Set<Muscle>,
    secondary: Set<Muscle>,
    onMuscleClick: (Muscle) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        MuscleGroup.entries.forEach { group ->
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs + 2.dp)) {
                Text(
                    text = stringResource(group.label),
                    style = MaterialTheme.typography.labelMedium,
                    color = GrandLiftTheme.colors.textTertiary,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                    verticalArrangement = Arrangement.spacedBy(Spacing.s),
                ) {
                    Muscle.entries.filter { it.group == group }.forEach { muscle ->
                        MuscleTag(
                            text = stringResource(muscle.label),
                            role = when (muscle) {
                                in primary -> MuscleRole.PRIMARY
                                in secondary -> MuscleRole.SECONDARY
                                else -> null
                            },
                            onClick = { onMuscleClick(muscle) },
                        )
                    }
                }
            }
        }
    }
}


@Preview(showBackground = true, backgroundColor = 0xFF0B111E)
@Composable
private fun MuscleRoleSelectorPreview() {
    GrandLiftBarbellTheme {
        MuscleRoleSelector(
            primary = setOf(Muscle.CHEST),
            secondary = setOf(Muscle.TRICEPS, Muscle.FRONT_DELTS),
            onMuscleClick = {},
            modifier = Modifier.padding(Spacing.l),
        )
    }
}
