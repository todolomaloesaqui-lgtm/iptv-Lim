@file:Suppress("unused")

package com.orlando.iptv.player.ui


import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * UI draft for a fullscreen IPTV player overlay.
 * This is intentionally UI-only: connect callbacks to the existing player state/actions
 * in FullscreenView/PlayerControls before integrating it into the app.
 */
@Composable
fun FullscreenPlayerOverlay(
    channelName: String,
    channelDescription: String = "Sin información",
    isPlaying: Boolean,
    isMuted: Boolean,
    isFavorite: Boolean,
    isLocked: Boolean,
    progress: Float, // 0f..1f; use 0 for live streams without seek support
    currentTime: String,
    duration: String,
    volume: Float, // 0f..1f
    resolutionLabel: String = "HD",
    fpsLabel: String = "— FPS",
    timeshiftLabel: String = "Timeshift no disponible",
    seekEnabled: Boolean = false,
    showProgress: Boolean = true,
    onBack: () -> Unit,
    onInfo: () -> Unit,
    onDownload: () -> Unit,
    onFavorite: () -> Unit,
    onFullscreen: () -> Unit,
    onSubtitles: () -> Unit,
    onAspectRatio: () -> Unit,
    onSettings: () -> Unit,
    onPreviousChannel: () -> Unit,
    onSeekBack5: () -> Unit,
    onPlayPause: () -> Unit,
    onSeekForward15: () -> Unit,
    onNextChannel: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onLock: () -> Unit,
    onMute: () -> Unit,
    onMultiview: () -> Unit,
    onMoreChannels: () -> Unit,
    onGoLive: () -> Unit,
    onProgressChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val white = Color.White
    val dim = Color(0xFFBDBDBD)
    val pill = Color(0xFF1D2025)

    Surface(modifier = modifier.fillMaxSize(), color = Color(0xFF08090B)) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top row: channel title + actions
            Row(verticalAlignment = Alignment.CenterVertically) {
                PlayerIcon("‹", "Volver", onBack, 42.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(channelName, color = white, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text(channelDescription, color = dim, fontSize = 14.sp, maxLines = 1)
                }
                PlayerIcon("ⓘ", "Información", onInfo)
                PlayerIcon("↓", "Descargar", onDownload)
                PlayerIcon(if (isFavorite) "♥" else "♡", "Favorito", onFavorite)
                PlayerIcon("□", "Pantalla completa", onFullscreen)
                PlayerIcon("CC", "Subtítulos", onSubtitles)
                PlayerIcon("▭", "Relación de aspecto", onAspectRatio)
                PlayerIcon("⚙", "Configuración", onSettings)
            }

            // Center playback controls + audio/volume indicators
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                AudioAutoPill(Modifier.weight(1f), onSubtitles)
                Row(Modifier.weight(3f), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    PlayerIcon("|◀", "Canal anterior", onPreviousChannel, 58.dp)
                    PlayerIcon("↶5", "Retroceder 5 segundos", onSeekBack5, 58.dp)
                    PlayerIcon(if (isPlaying) "Ⅱ" else "▶", if (isPlaying) "Pausar" else "Reproducir", onPlayPause, 72.dp)
                    PlayerIcon("↷15", "Avanzar 15 segundos", onSeekForward15, 58.dp)
                    PlayerIcon("▶|", "Canal siguiente", onNextChannel, 58.dp)
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    VolumePill(volume, onVolumeChange)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        PlayerIcon(if (isLocked) "▣" else "□", "Bloquear controles", onLock, 36.dp)
                        PlayerIcon(if (isMuted) "×" else "♫", "Silenciar", onMute, 36.dp)
                        PlayerIcon("▦", "Multiview", onMultiview, 36.dp)
                    }
                }
            }

            // Timeline and bottom status/actions
            Column {
                if (showProgress) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(currentTime, color = white, fontWeight = FontWeight.SemiBold)
                        Text("  /  $duration", color = dim, fontWeight = FontWeight.SemiBold)
                    }
                    Slider(
                        value = progress.coerceIn(0f, 1f),
                        onValueChange = onProgressChange,
                        enabled = seekEnabled,
                        modifier = Modifier.fillMaxWidth().height(32.dp),
                        colors = SliderDefaults.colors(
                            thumbColor = white,
                            activeTrackColor = Color(0xFFE8586B),
                            inactiveTrackColor = Color(0xFF555555)
                        )
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(resolutionLabel)
                    Spacer(Modifier.width(8.dp))
                    StatusPill(fpsLabel)
                    Spacer(Modifier.width(8.dp))
                    StatusPill(timeshiftLabel)
                    Spacer(Modifier.weight(1f))
                    OutlinedButton(onClick = onMoreChannels, shape = RoundedCornerShape(30.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = white)) {
                        Text("▤", fontSize = 18.sp)
                        Spacer(Modifier.width(8.dp))
                        Text("Más canales")
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(onClick = onGoLive, shape = RoundedCornerShape(30.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFE8586B))) {
                        Text("●", fontSize = 18.sp)
                        Spacer(Modifier.width(8.dp))
                        Text("Ir al directo")
                    }
                }
            }
        }
    }
}


@Composable
private fun PlayerIcon(glyph: String, label: String, onClick: () -> Unit, size: androidx.compose.ui.unit.Dp = 44.dp) {
    IconButton(onClick = onClick, modifier = Modifier.size(size)) {
        Text(glyph, color = Color.White, fontSize = (size.value * 0.46f).sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}


@Composable
private fun StatusPill(text: String) {
    Box(Modifier.background(Color(0xFF1D2025), RoundedCornerShape(24.dp)).padding(horizontal = 14.dp, vertical = 8.dp)) {
        Text(text, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}


@Composable
private fun AudioAutoPill(modifier: Modifier, onClick: () -> Unit) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.background(Color.White, RoundedCornerShape(28.dp)).padding(horizontal = 18.dp, vertical = 20.dp).clickable(enabled = true, onClickLabel = "Audio automático", role = androidx.compose.ui.semantics.Role.Button, onClick = onClick),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("♫", color = Color.Black, fontSize = 28.sp)
            Spacer(Modifier.height(12.dp))
            Text("AUTO", color = Color.Black, fontWeight = FontWeight.Bold)
        }
    }
}


@Composable
private fun VolumePill(volume: Float, onVolumeChange: (Float) -> Unit) {
    Column(
        modifier = Modifier.width(92.dp).background(Color.White, RoundedCornerShape(26.dp)).padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("◖♪", color = Color.Black, fontSize = 24.sp)
        Slider(value = volume.coerceIn(0f, 1f), onValueChange = onVolumeChange, colors = SliderDefaults.colors(thumbColor = Color.Black, activeTrackColor = Color.Black, inactiveTrackColor = Color.LightGray))
        Text("${(volume.coerceIn(0f, 1f) * 100).toInt()}%", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}
