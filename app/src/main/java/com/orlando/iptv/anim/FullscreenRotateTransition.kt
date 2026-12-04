package com.orlando.iptv.anim

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp

/**
 * Transición a pantalla completa: el video gira 90° y se ajusta a la pantalla.
 * Úsalo dentro de un contenedor que ocupe toda la pantalla cuando fullscreen = true.
 * (Si además quieres girar la actividad, hazlo en tu onClick con
 * requestedOrientation; esto solo anima la parte visual.)
 */
@Composable
fun FullscreenRotateTransition(
    fullscreen: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable (Modifier) -> Unit,
) {
    val t by animateFloatAsState(
        targetValue = if (fullscreen) 1f else 0f,
        animationSpec = tween(380, easing = FastOutSlowInEasing),
        label = "fullscreenT"
    )
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val w = maxWidth
        val h = maxHeight
        val normalH = w * 9f / 16f
        val containerH = lerp(normalH.value, h.value, t).dp
        Box(
            Modifier.fillMaxWidth().height(containerH).background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            val cw = lerp(w.value, h.value, t).dp
            val ch = lerp(normalH.value, w.value, t).dp
            Box(
                Modifier.requiredSize(cw, ch).graphicsLayer { rotationZ = 90f * t }
            ) { content(Modifier.requiredSize(cw, ch)) }
        }
    }
}
