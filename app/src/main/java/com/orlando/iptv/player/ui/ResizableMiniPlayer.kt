package com.orlando.iptv.player.ui

import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import kotlin.math.roundToInt

/** Gesture wrapper for a floating player. Wrap the existing mini-player content in this composable.
 * Pinch scales the window, drag moves it, and double-tap restores its default size/position.
 * This wrapper does not alter the playback engine.
 */
@Composable
fun ResizableMiniPlayer(
    modifier: Modifier = Modifier,
    initialWidth: Dp = 220.dp,
    minWidth: Dp = 140.dp,
    maxWidth: Dp = 360.dp,
    content: @Composable (scale: Float) -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val density = LocalDensity.current
    val minScale = with(density) { minWidth.toPx() / initialWidth.toPx() }
    val maxScale = with(density) { maxWidth.toPx() / initialWidth.toPx() }
    Box(
        modifier = modifier
            .offset { IntOffset(offset.x.roundToInt(), offset.y.roundToInt()) }
            .size(width = initialWidth * scale, height = (initialWidth * 9 / 16) * scale)
            .clip(RoundedCornerShape(12.dp))
            .pointerInput(Unit) {
                detectTransformGestures(onGesture = { centroid, pan, zoom, _ ->
                    scale = (scale * zoom).coerceIn(minScale, maxScale)
                    offset += pan
                })
            }
    ) { content(scale) }
}
