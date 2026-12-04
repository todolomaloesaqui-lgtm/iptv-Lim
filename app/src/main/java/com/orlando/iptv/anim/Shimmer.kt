package com.orlando.iptv.anim

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.composed
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Brillo animado para el esqueleto de carga (animación 1b del video). */
fun Modifier.shimmer(): Modifier = composed {
    val t = rememberInfiniteTransition(label = "shimmer")
    val x by t.animateFloat(
        initialValue = -400f,
        targetValue = 1200f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
        label = "shimmerX"
    )
    background(
        Brush.linearGradient(
            colors = listOf(Color(0xFF1E1E1E), Color(0xFF3A3A3A), Color(0xFF1E1E1E)),
            start = androidx.compose.ui.geometry.Offset(x, 0f),
            end = androidx.compose.ui.geometry.Offset(x + 400f, 0f)
        )
    )
}

/** Esqueleto: título, barra de acciones y tarjetas, como en el video. */
@Composable
fun PlayerSkeleton(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(12.dp)) {
        Box2(Modifier.fillMaxWidth(0.9f).height(18.dp))
        Spacer(Modifier.height(8.dp))
        Box2(Modifier.fillMaxWidth(0.5f).height(12.dp))
        Spacer(Modifier.height(16.dp))
        Row {
            repeat(4) {
                Box2(Modifier.padding(end = 8.dp).size(width = 72.dp, height = 32.dp), 16)
            }
        }
        Spacer(Modifier.height(16.dp))
        repeat(2) {
            Row(Modifier.padding(vertical = 8.dp)) {
                Box2(Modifier.size(40.dp).clip(CircleShape), 20)
                Spacer(Modifier.size(12.dp))
                Column {
                    Box2(Modifier.fillMaxWidth(0.7f).height(12.dp))
                    Spacer(Modifier.height(6.dp))
                    Box2(Modifier.fillMaxWidth(0.4f).height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun Box2(modifier: Modifier, radius: Int = 6) {
    androidx.compose.foundation.layout.Box(
        modifier.clip(RoundedCornerShape(radius.dp)).shimmer()
    )
}
