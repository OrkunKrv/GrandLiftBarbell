package com.example.grandliftbarbell.ui.common

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.example.grandliftbarbell.ui.theme.GrandLiftBarbellTheme
import com.example.grandliftbarbell.ui.theme.GrandLiftTheme
import com.example.grandliftbarbell.ui.theme.Spacing
import com.example.grandliftbarbell.ui.theme.tabular

/**
 * Sekme ekranlarının üstündeki büyük başlık. Sağ tarafa opsiyonel aksiyon konabilir.
 *
 * Başlık üç sekmede de sabit durur (listeyle birlikte kaymaz), böylece hangi sekmede olunduğu
 * kaydırılınca da görünür. [scrolled] verilirse altına bir saç teli bölücü **yumuşak geçişle**
 * girer: liste başındayken ekran sade kalır, içerik başlığın altına girdiğinde sınır belirir.
 */
@Composable
fun TabHeader(
    title: String,
    modifier: Modifier = Modifier,
    scrolled: Boolean = false,
    action: @Composable (() -> Unit)? = null,
) {
    val divider = GrandLiftTheme.colors.divider
    val dividerColor by animateColorAsState(
        targetValue = if (scrolled) divider else Color.Transparent,
        animationSpec = tween(durationMillis = 180),
        label = "tabHeaderDivider",
    )
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Spacing.screen, end = Spacing.s, top = Spacing.l, bottom = Spacing.s),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = title, style = MaterialTheme.typography.headlineMedium)
            action?.invoke()
        }
        HorizontalDivider(color = dividerColor)
    }
}

/** Liste bölümlerinin başlığı ("Rutinler"). */
@Composable
fun SectionTitle(
    text: String,
    modifier: Modifier = Modifier,
    action: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        action?.invoke()
    }
}

/**
 * Etiketli tek ölçü (süre, hacim, set, boy, kilo). Antrenman kartı, aktif antrenman, istatistik ve
 * profil aynı bileşeni kullanır; dördü de kendi kopyasını taşıyordu ve ölçüler ekrandan ekrana
 * farklı boyda çıkıyordu.
 *
 * Sayı etiketten belirgin biçimde büyük: uygulamanın içeriği zaten sayılar, ikisi aynı boyda olunca
 * ekranda hiçbir şey öne çıkmıyordu. Etiket, set tablosunun sütun başlıklarıyla (SET · KG · TEKRAR)
 * aynı stilde — büyük harf ve hafif aralıklı.
 *
 * Büyük harfe çevirme cihaz diline göre yapılır: Türkçede "Kilo" → "KİLO" olmalı, `Locale.ROOT`
 * bunu "KILO" yazardı.
 */
@Composable
fun StatBlock(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = GrandLiftTheme.colors.textTertiary,
            maxLines = 1,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.tabular,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

/** Tek seçimli chip (grafik ölçüsü, dönem seçici). Kenarlıksız; seçili olan vurgu zemininde. */
@Composable
fun ChoiceChip(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(text) },
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = Color.Transparent,
            selectedBorderColor = Color.Transparent,
        ),
    )
}

/** Liste boşken gösterilir. İkon/illüstrasyon bilerek yok; kısa ve net metin yeterli. */
@Composable
fun EmptyState(
    title: String,
    modifier: Modifier = Modifier,
    body: String? = null,
) {
    Column(
        modifier = modifier.padding(horizontal = Spacing.xxl, vertical = Spacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(text = title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        if (body != null) {
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = Spacing.xs),
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B111E)
@Composable
private fun EmptyStatePreview() {
    GrandLiftBarbellTheme {
        EmptyState(title = "No workouts yet", body = "Workouts you finish will show up here.")
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B111E)
@Composable
private fun StatBlockPreview() {
    GrandLiftBarbellTheme {
        Row(
            modifier = Modifier.padding(Spacing.l),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xl),
        ) {
            StatBlock(label = "Duration", value = "1h 12m", highlight = true)
            StatBlock(label = "Volume", value = "7,480 kg")
            StatBlock(label = "Sets", value = "18")
        }
    }
}
