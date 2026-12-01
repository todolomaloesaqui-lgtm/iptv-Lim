@file:Suppress("unused")

package com.orlando.iptv.player.ui


import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
    val pill = Color(0xFF222326)

    Surface(modifier = modifier.fillMaxSize(), color = Color.Black) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top row: channel title + actions
            Row(verticalAlignment = Alignment.CenterVertically) {
                PlayerIcon(Icons.Default.ArrowBack, "Volver", onBack, 42.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(channelName, color = white, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text(channelDescription, color = dim, fontSize = 14.sp, maxLines = 1)
                }
                PlayerIcon(Icons.Default.Info, "Información", onInfo)
                PlayerIcon(Icons.Default.Download, "Descargar", onDownload)
                PlayerIcon(if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, "Favorito", onFavorite)
                PlayerIcon(Icons.Default.Fullscreen, "Pantalla completa", onFullscreen)
                PlayerIcon(Icons.Default.ClosedCaption, "Subtítulos", onSubtitles)
                PlayerIcon(Icons.Default.AspectRatio, "Relación de aspecto", onAspectRatio)
                PlayerIcon(Icons.Default.Settings, "Configuración", onSettings)
            }

            // Center playback controls + audio/volume indicators
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                AudioAutoPill(Modifier.weight(1f), onSubtitles)
                Row(Modifier.weight(3f), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    PlayerIcon(Icons.Default.SkipPrevious, "Canal anterior", onPreviousChannel, 58.dp)
                    PlayerIcon(Icons.Default.Replay5, "Retroceder 5 segundos", onSeekBack5, 58.dp)
                    PlayerIcon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, if (isPlaying) "Pausar" else "Reproducir", onPlayPause, 72.dp)
                    PlayerIcon(Icons.Default.FastForward, "Avanzar 15 segundos", onSeekForward15, 58.dp)
                    PlayerIcon(Icons.Default.SkipNext, "Canal siguiente", onNextChannel, 58.dp)
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    VolumePill(volume, onVolumeChange)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        PlayerIcon(if (isLocked) Icons.Default.Lock else Icons.Default.LockOpen, "Bloquear controles", onLock, 36.dp)
                        PlayerIcon(if (isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp, "Silenciar", onMute, 36.dp)
                        PlayerIcon(Icons.Default.ViewWeek, "Multiview", onMultiview, 36.dp)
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
                        Icon(Icons.Default.VideoLibrary, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Más canales")
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(onClick = onGoLive, shape = RoundedCornerShape(30.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFE8586B))) {
                        Icon(Icons.Default.LiveTv, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Ir al directo")
                    }
                }
            }
        }
    }
}


@Composable
private fun PlayerIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit, size: androidx.compose.ui.unit.Dp = 44.dp) {
    IconButton(onClick = onClick, modifier = Modifier.size(size)) {
        Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(size * 0.52f))
    }
}


@Composable
private fun StatusPill(text: String) {
    Box(Modifier.background(Color(0xFF202124), RoundedCornerShape(24.dp)).padding(horizontal = 14.dp, vertical = 8.dp)) {
        Text(text, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}


@Composable
private fun AudioAutoPill(modifier: Modifier, onClick: () -> Unit) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.background(Color.White, RoundedCornerShape(28.dp)).padding(horizontal = 18.dp, vertical = 20.dp).clickable(onClick),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Default.Audiotrack, contentDescription = "Audio", tint = Color.Black, modifier = Modifier.size(28.dp))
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
        Icon(Icons.Default.VolumeUp, contentDescription = "Volumen", tint = Color.Black, modifier = Modifier.size(26.dp))
        Slider(value = volume.coerceIn(0f, 1f), onValueChange = onVolumeChange, colors = SliderDefaults.colors(thumbColor = Color.Black, activeTrackColor = Color.Black, inactiveTrackColor = Color.LightGray))
        Text("${(volume.coerceIn(0f, 1f) * 100).toInt()}%", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}
