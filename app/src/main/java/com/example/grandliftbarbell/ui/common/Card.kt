package com.example.grandliftbarbell.ui.common

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.grandliftbarbell.ui.theme.GrandLiftBarbellTheme
import com.example.grandliftbarbell.ui.theme.GrandLiftTheme
import com.example.grandliftbarbell.ui.theme.Spacing

/**
 * Uygulamadaki kartların tek gövdesi: koyu zemin + **saç teli kenarlık**.
 *
 * Kenarlık süs değil: kart zemini (`surfaceContainer`) ekran zemininden sadece bir ton açık, o yüzden
 * kenarlıksız kart koyu temada sınırını kaybediyor ve ekran "tek parça koyu leke" gibi duruyordu.
 * Bölücüyle aynı renk kullanılıyor (`divider`), yani palet karar 13'ün dışına çıkmıyor.
 *
 * Dokunulabilir kart basılınca hafifçe küçülür. Ölçü bilerek küçük (%1,5): kartın tıklandığı
 * anlaşılsın ama liste zıplıyor gibi durmasın.
 */
@Composable
fun GlCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.985f else 1f,
        animationSpec = tween(durationMillis = 90),
        label = "cardPress",
    )
    val shape = MaterialTheme.shapes.medium
    val border = BorderStroke(1.dp, GrandLiftTheme.colors.divider)
    val color = MaterialTheme.colorScheme.surfaceContainer

    if (onClick == null) {
        Surface(modifier = modifier, shape = shape, color = color, border = border) {
            Column(content = content)
        }
    } else {
        Surface(
            onClick = onClick,
            modifier = modifier.scale(scale),
            shape = shape,
            color = color,
            border = border,
            interactionSource = interactionSource,
        ) {
            Column(content = content)
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B111E)
@Composable
private fun GlCardPreview() {
    GrandLiftBarbellTheme {
        Column(
            modifier = Modifier.padding(Spacing.screen),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            GlCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(Spacing.l)) {
                    Text("Statik kart", style = MaterialTheme.typography.titleMedium)
                }
            }
            GlCard(modifier = Modifier.fillMaxWidth(), onClick = {}) {
                Column(Modifier.padding(Spacing.l)) {
                    Text("Dokunulabilir kart", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}
