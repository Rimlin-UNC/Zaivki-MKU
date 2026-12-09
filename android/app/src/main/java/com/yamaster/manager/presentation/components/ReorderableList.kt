package com.yamaster.manager.presentation.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.zIndex

/**
 * Список с перетаскиванием элементов (drag-and-drop).
 *
 * Долгое нажатие «подхватывает» элемент; при пересечении половины высоты
 * соседнего элемента вызывается [onReorder] — порядок меняется на лету.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun <T> ReorderableList(
    items: List<T>,
    keyOf: (T) -> Any,
    onReorder: (from: Int, to: Int) -> Unit,
    modifier: Modifier = Modifier,
    itemContent: @Composable (item: T, index: Int, isDragging: Boolean, itemModifier: Modifier) -> Unit
) {
    var draggingIndex by remember { mutableIntStateOf(-1) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val itemHeights = remember { mutableStateMapOf<Int, Int>() }

    LazyColumn(modifier = modifier) {
        itemsIndexed(items = items, key = { _, item -> keyOf(item) }) { index, item ->
            val isDragging = index == draggingIndex
            val itemModifier = Modifier
                .onGloballyPositioned { coordinates -> itemHeights[index] = coordinates.size.height }
                .animateItemPlacement()
                .then(
                    if (isDragging) {
                        Modifier
                            .zIndex(1f)
                            .graphicsLayer { translationY = dragOffset }
                    } else Modifier
                )
                .pointerInput(index) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = {
                            draggingIndex = index
                            dragOffset = 0f
                        },
                        onDragEnd = {
                            draggingIndex = -1
                            dragOffset = 0f
                        },
                        onDragCancel = {
                            draggingIndex = -1
                            dragOffset = 0f
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            dragOffset += dragAmount.y
                            val height = itemHeights[index] ?: 0
                            if (height == 0) return@detectDragGesturesAfterLongPress
                            when {
                                dragOffset > height && index < items.lastIndex -> {
                                    onReorder(index, index + 1)
                                    dragOffset -= height
                                    draggingIndex = index + 1
                                }

                                dragOffset < -height && index > 0 -> {
                                    val prevHeight = itemHeights[index - 1] ?: height
                                    onReorder(index, index - 1)
                                    dragOffset += prevHeight
                                    draggingIndex = index - 1
                                }
                            }
                        }
                    )
                }
            itemContent(item, index, isDragging, itemModifier)
        }
    }
}
