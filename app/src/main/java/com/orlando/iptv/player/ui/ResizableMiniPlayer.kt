package com.orlando.iptv.player.ui


import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.graphics.Color
import kotlin.math.roundToInt

/** Floating mini-player frame with matching dark-glass/coral styling. Playback remains owned by host. */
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
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .offset { IntOffset(offset.x.roundToInt(), offset.y.roundToInt()) }
            .size(width = initialWidth * scale, height = (initialWidth * 9 / 16) * scale)
            .clip(shape)
            .background(Color(0xEE101114))
            .border(1.dp, Color(0x55E85A6B), shape)
            .pointerInput(Unit) {
                detectTransformGestures(onGesture = { _, pan, zoom, _ ->
                    scale = (scale * zoom).coerceIn(minScale, maxScale)
                    offset += pan
                })
            }
    ) { content(scale) }
}
