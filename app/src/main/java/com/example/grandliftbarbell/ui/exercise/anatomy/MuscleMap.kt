package com.example.grandliftbarbell.ui.exercise.anatomy

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.grandliftbarbell.R
import com.example.grandliftbarbell.domain.model.Muscle
import com.example.grandliftbarbell.ui.theme.GrandLiftBarbellTheme
import com.example.grandliftbarbell.ui.theme.GrandLiftTheme
import com.example.grandliftbarbell.ui.theme.Spacing

/** İkincil kasın rengi: pasif kas renginden vurgu rengine bu oranda yaklaşır. */
private const val SECONDARY_MIX = 0.45f

/**
 * Hareketin çalıştırdığı kaslar, ön ve arka vücut üzerinde. Birincil kaslar vurgu renginde,
 * ikincil kaslar daha soluk; diğerleri pasif.
 *
 * Kasların adları ayrıca metin olarak (etiketlerde) gösterildiği için görsel ekran okuyucuya kapalı.
 */
@Composable
fun MuscleMap(
    primary: Set<Muscle>,
    secondary: Set<Muscle>,
    modifier: Modifier = Modifier,
) {
    val muscleColor = MaterialTheme.colorScheme.outline
    val colors = MapColors(
        body = MaterialTheme.colorScheme.surfaceContainerHighest,
        muscle = muscleColor,
        primary = MaterialTheme.colorScheme.primary,
        secondary = lerp(muscleColor, MaterialTheme.colorScheme.primary, SECONDARY_MIX),
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.l, Alignment.CenterHorizontally),
    ) {
        Figure(
            figure = ParsedFigures.front,
            label = stringResource(R.string.anatomy_front),
            primary = primary,
            secondary = secondary,
            colors = colors,
            modifier = Modifier.weight(1f),
        )
        Figure(
            figure = ParsedFigures.back,
            label = stringResource(R.string.anatomy_back),
            primary = primary,
            secondary = secondary,
            colors = colors,
            modifier = Modifier.weight(1f),
        )
    }
}

private data class MapColors(val body: Color, val muscle: Color, val primary: Color, val secondary: Color)

@Composable
private fun Figure(
    figure: ParsedFigure,
    label: String,
    primary: Set<Muscle>,
    secondary: Set<Muscle>,
    colors: MapColors,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        val visibleHeight = BodyMapPaths.BOTTOM - BodyMapPaths.TOP
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(BodyMapPaths.WIDTH / visibleHeight),
        ) {
            val s = size.width / BodyMapPaths.WIDTH
            scale(s, pivot = Offset.Zero) {
                translate(top = -BodyMapPaths.TOP) {
                    drawMirrored(figure.body, colors.body)
                    drawMirrored(figure.other, colors.muscle)
                    figure.muscles.forEach { (muscle, paths) ->
                        val color = when (muscle) {
                            in primary -> colors.primary
                            in secondary -> colors.secondary
                            else -> colors.muscle
                        }
                        drawMirrored(paths, color)
                    }
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = GrandLiftTheme.colors.textTertiary,
            modifier = Modifier.padding(top = Spacing.s),
        )
    }
}

/** Sağ yarıyı çizer, sonra orta çizgiye (x = 100) göre aynalayıp sol yarıyı çizer. */
private fun DrawScope.drawMirrored(paths: List<Path>, color: Color) {
    paths.forEach { drawPath(it, color) }
    scale(scaleX = -1f, scaleY = 1f, pivot = Offset(BodyMapPaths.WIDTH / 2, 0f)) {
        paths.forEach { drawPath(it, color) }
    }
}

private class ParsedFigure(val body: List<Path>, val other: List<Path>, val muscles: Map<Muscle, List<Path>>)

/** Path metinleri bir kez ayrıştırılır; çizimde yalnızca okunur. */
private object ParsedFigures {
    val front by lazy { parse(BodyMapPaths.front) }
    val back by lazy { parse(BodyMapPaths.back) }

    private fun parse(figure: BodyFigure) = ParsedFigure(
        body = figure.body.map(::toPath),
        other = figure.other.map(::toPath),
        muscles = figure.muscles.mapValues { (_, paths) -> paths.map(::toPath) },
    )

    private fun toPath(data: String): Path = PathParser().parsePathString(data).toPath()
}

@Preview(showBackground = true, backgroundColor = 0xFF121A2B)
@Composable
private fun MuscleMapPreview() {
    GrandLiftBarbellTheme {
        MuscleMap(
            primary = setOf(Muscle.CHEST),
            secondary = setOf(Muscle.FRONT_DELTS, Muscle.TRICEPS),
            modifier = Modifier.padding(Spacing.l),
        )
    }
}
