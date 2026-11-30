package com.example.grandliftbarbell.ui.common

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

/**
 * Tutamaçtan sürüklenerek sıralanabilen liste. Kısa listeler için (rutindeki hareketler gibi) düz bir
 * Column'dur; uzun listelerde Lazy bir çözüm gerekir.
 *
 * Sürüklenen öğe parmağı takip eder; komşusunun yarısını geçince [onMove] çağrılır ve sıra değişir.
 * [itemContent]'e verilen `handle` modifier'ı sürükleme tutamacına (ikon) uygulanmalı; satırın geri kalanı
 * normal dokunuşları almaya devam eder.
 */
@Composable
fun <T> ReorderableColumn(
    items: List<T>,
    keyOf: (T) -> Any,
    onMove: (from: Int, to: Int) -> Unit,
    modifier: Modifier = Modifier,
    spacing: Dp = 0.dp,
    itemContent: @Composable (item: T, isDragging: Boolean, handle: Modifier) -> Unit,
) {
    var draggingKey by remember { mutableStateOf<Any?>(null) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    val heights = remember { mutableStateMapOf<Any, Int>() }
    val currentItems by rememberUpdatedState(items)
    val currentOnMove by rememberUpdatedState(onMove)
    val spacingPx = with(LocalDensity.current) { spacing.toPx() }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(spacing)) {
        items.forEach { item ->
            val itemKey = keyOf(item)
            key(itemKey) {
                val isDragging = draggingKey == itemKey
                val handle = Modifier.pointerInput(itemKey) {
                    // Sıra, yeniden çizim beklenmeden burada da tutulur; hızlı sürüklemede aynı
                    // taşıma iki kez yapılmasın diye.
                    var order = emptyList<Any>()
                    detectDragGestures(
                        onDragStart = {
                            order = currentItems.map(keyOf)
                            draggingKey = itemKey
                            offsetY = 0f
                        },
                        onDragEnd = {
                            draggingKey = null
                            offsetY = 0f
                        },
                        onDragCancel = {
                            draggingKey = null
                            offsetY = 0f
                        },
                        onDrag = { change, amount ->
                            change.consume()
                            offsetY += amount.y
                            val index = order.indexOf(itemKey)
                            val next = order.getOrNull(index + 1)?.let { heights[it] }
                            val prev = order.getOrNull(index - 1)?.let { heights[it] }
                            if (offsetY > 0 && next != null && offsetY > next / 2f) {
                                order = order.swap(index, index + 1)
                                offsetY -= next + spacingPx
                                currentOnMove(index, index + 1)
                            } else if (offsetY < 0 && prev != null && -offsetY > prev / 2f) {
                                order = order.swap(index, index - 1)
                                offsetY += prev + spacingPx
                                currentOnMove(index, index - 1)
                            }
                        },
                    )
                }
                Box(
                    modifier = Modifier
                        .onSizeChanged { heights[itemKey] = it.height }
                        .zIndex(if (isDragging) 1f else 0f)
                        .graphicsLayer { translationY = if (isDragging) offsetY else 0f },
                ) {
                    itemContent(item, isDragging, handle)
                }
            }
        }
    }
}

private fun <E> List<E>.swap(i: Int, j: Int): List<E> =
    toMutableList().also { java.util.Collections.swap(it, i, j) }
