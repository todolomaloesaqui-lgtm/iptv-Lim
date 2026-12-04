package com.orlando.iptv.anim

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** progress: 0f = mini-reproductor, 1f = expandido. */
@Stable
class PlayerSheetState(private val scope: CoroutineScope) {
    val progress = Animatable(0f)
    var visible by mutableStateOf(false)
        private set
    var isPlaying by mutableStateOf(true)

    private val spec = spring<Float>(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)

    /** Llamar al tocar un video de la lista (animación "expandir"). */
    fun open() {
        visible = true
        scope.launch { progress.animateTo(1f, spec) }
    }
    fun expand() { scope.launch { progress.animateTo(1f, spec) } }
    fun minimize() { scope.launch { progress.animateTo(0f, spec) } }
    fun close() {
        scope.launch {
            progress.animateTo(0f, spec)
            visible = false
        }
    }
    internal fun drag(deltaFraction: Float) {
        scope.launch { progress.snapTo((progress.value - deltaFraction).coerceIn(0f, 1f)) }
    }
    internal fun settle(velocityY: Float) {
        val target = when {
            velocityY > 900f -> 0f
            velocityY < -900f -> 1f
            progress.value > 0.5f -> 1f
            else -> 0f
        }
        scope.launch { progress.animateTo(target, spec, initialVelocity = -velocityY / 1000f) }
    }
}

@Composable
fun rememberPlayerSheetState(): PlayerSheetState {
    val scope = rememberCoroutineScope()
    return remember { PlayerSheetState(scope) }
}

/**
 * Reproductor que se expande desde la lista, se arrastra hacia abajo para
 * minimizar y queda como mini-reproductor sobre la barra inferior.
 *
 * @param player       tu PlayerView/ExoPlayer; recibe el Modifier con el tamaño animado.
 * @param isLoading    true muestra el esqueleto con shimmer, false el contenido.
 * @param bottomBarHeight alto de tu barra de navegación inferior.
 */
@Composable
fun ExpandablePlayerSheet(
    state: PlayerSheetState,
    title: String,
    isLoading: Boolean,
    modifier: Modifier = Modifier,
    bottomBarHeight: Dp = 80.dp,
    miniHeight: Dp = 64.dp,
    miniThumbWidth: Dp = 112.dp,
    player: @Composable (Modifier) -> Unit,
    expandedContent: @Composable () -> Unit,
) {
    if (!state.visible) return
    BoxWithConstraints(modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val p = state.progress.value
        val screenH = maxHeight
        val screenW = maxWidth
        val miniTop = screenH - bottomBarHeight - miniHeight
        val travelPx = with(density) { (miniTop).toPx() }.coerceAtLeast(1f)

        val sheetTop = lerp(miniTop.value, 0f, p).dp
        val sheetHeight = lerp(miniHeight.value, screenH.value, p).dp
        val playerW = lerp(miniThumbWidth.value, screenW.value, p).dp
        val playerH = lerp(miniHeight.value, screenW.value * 9f / 16f, p).dp

        Box(
            Modifier
                .offset(y = sheetTop)
                .fillMaxWidth()
                .height(sheetHeight)
                .background(Color(0xFF0F0F0F))
                .draggable(
                    orientation = Orientation.Vertical,
                    state = rememberDraggableState { dy ->
                        // dy > 0 es hacia abajo -> reduce progress
                        state.drag(dy / travelPx)
                    },
                    onDragStopped = { v -> state.settle(v) }
                )
                .clickable(enabled = p < 0.1f) { state.expand() }
        ) {
            // Reproductor: crece de miniatura a 16:9 a todo el ancho
            Box(Modifier.width(playerW).height(playerH)) { player(Modifier.fillMaxSize()) }

            // Controles del mini-reproductor (se desvanecen al expandir)
            Row(
                Modifier
                    .padding(start = miniThumbWidth)
                    .height(miniHeight)
                    .fillMaxWidth()
                    .graphicsLayer { alpha = (1f - p * 3f).coerceIn(0f, 1f) },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    title, color = Color.White, maxLines = 1,
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                )
                IconButton(onClick = { state.isPlaying = !state.isPlaying }) {
                    Icon(
                        if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = null, tint = Color.White
                    )
                }
                IconButton(onClick = { state.close() }) {
                    Icon(Icons.Filled.Close, contentDescription = null, tint = Color.White)
                }
            }

            // Contenido inferior: esqueleto -> contenido real
            Box(
                Modifier
                    .padding(top = playerH)
                    .fillMaxSize()
                    .graphicsLayer { alpha = ((p - 0.4f) / 0.6f).coerceIn(0f, 1f) }
            ) {
                Crossfade(targetState = isLoading, label = "skeleton") { loading ->
                    if (loading) PlayerSkeleton() else expandedContent()
                }
            }
        }
    }
}
