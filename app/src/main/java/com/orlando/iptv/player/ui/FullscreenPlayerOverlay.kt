@file:Suppress("unused")

package com.orlando.iptv.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Cinematic-style fullscreen controls UI draft. Wire callbacks to the existing playback engine. */
@Composable
fun FullscreenPlayerOverlay(
    channelName: String,
    channelDescription: String = "Sin información",
    isPlaying: Boolean,
    isMuted: Boolean,
    isFavorite: Boolean,
    isLocked: Boolean,
    progress: Float,
    currentTime: String,
    duration: String,
    volume: Float,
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
    val white = Color(0xFFF7F7F8)
    val muted = Color(0xFFB9BBC1)
    val accent = Color(0xFFE85A6B)
    val glass = Color(0x990D0E11)

    Box(modifier = modifier.fillMaxSize().background(Color.Transparent)) {
        // Top information and action strip
        Row(
            modifier = Modifier.align(Alignment.TopStart).fillMaxWidth()
                .background(glass, RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayerIcon("‹", "Volver", onBack, 42.dp, accent = accent, prominent = false)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(channelName, color = white, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(channelDescription, color = muted, fontSize = 13.sp, maxLines = 1)
            }
            PlayerIcon("ⓘ", "Información", onInfo)
            PlayerIcon("⇩", "Descargar", onDownload)
            PlayerIcon(if (isFavorite) "♥" else "♡", "Favorito", onFavorite, accent = accent)
            PlayerIcon("⛶", "Pantalla completa", onFullscreen)
            PlayerIcon("CC", "Subtítulos", onSubtitles)
            PlayerIcon("▣", "Relación de aspecto", onAspectRatio)
            PlayerIcon("⚙", "Configuración", onSettings)
        }

        // Main controls centered across the video
        Row(
            modifier = Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayerIcon("|◀", "Canal anterior", onPreviousChannel, 52.dp, accent, false)
            Spacer(Modifier.width(12.dp))
            PlayerIcon("◀◀", "Retroceder 5 segundos", onSeekBack5, 48.dp, accent, false)
            Spacer(Modifier.width(14.dp))
            PlayerIcon(if (isPlaying) "Ⅱ" else "▶", if (isPlaying) "Pausar" else "Reproducir", onPlayPause, 72.dp, accent, true)
            Spacer(Modifier.width(14.dp))
            PlayerIcon("▶▶", "Avanzar 15 segundos", onSeekForward15, 48.dp, accent, false)
            Spacer(Modifier.width(12.dp))
            PlayerIcon("▶|", "Canal siguiente", onNextChannel, 52.dp, accent, false)
        }

        // Bottom progress and utility controls
        Column(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .background(glass, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(currentTime, color = white, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                Text(" / $duration", color = muted, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                Spacer(Modifier.weight(1f))
                PlayerIcon("♫", "Audio", onAspectRatio, 36.dp, accent, false)
                PlayerIcon("☷", "Opciones de reproducción", onSettings, 36.dp, accent, false)
                PlayerIcon("⇄", "Multiview", onMultiview, 36.dp, accent, false)
                PlayerIcon("CC", "Subtítulos", onSubtitles, 36.dp, accent, false)
                PlayerIcon("⛶", "Pantalla completa", onFullscreen, 36.dp, accent, false)
            }
            if (showProgress) {
                Slider(
                    value = progress.coerceIn(0f, 1f), onValueChange = onProgressChange,
                    enabled = seekEnabled, modifier = Modifier.fillMaxWidth().height(30.dp),
                    colors = SliderDefaults.colors(thumbColor = white, activeTrackColor = accent, inactiveTrackColor = Color(0xFF55565A)
                ))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusPill(resolutionLabel)
                Spacer(Modifier.width(6.dp)); StatusPill(fpsLabel)
                Spacer(Modifier.width(6.dp)); StatusPill(timeshiftLabel)
                Spacer(Modifier.weight(1f))
                PlayerIcon(if (isLocked) "▣" else "□", "Bloquear controles", onLock, 34.dp, accent, false)
                PlayerIcon(if (isMuted) "×" else "♫", "Silenciar", onMute, 34.dp, accent, false)
                VolumeControl(volume, onVolumeChange)
                Spacer(Modifier.width(8.dp))
                OutlinedButton(onClick = onMoreChannels, shape = RoundedCornerShape(28.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = white)) {
                    Text("▤"); Spacer(Modifier.width(5.dp)); Text("Más canales")
                }
                Spacer(Modifier.width(6.dp))
                OutlinedButton(onClick = onGoLive, shape = RoundedCornerShape(28.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = accent)) {
                    Text("●"); Spacer(Modifier.width(5.dp)); Text("Ir al directo")
                }
            }
        }
    }
}


@Composable
private fun PlayerIcon(
    glyph: String, label: String, onClick: () -> Unit,
    size: androidx.compose.ui.unit.Dp = 42.dp,
    accent: Color = Color(0xFFE85A6B), prominent: Boolean = false
) {
    IconButton(onClick = onClick, modifier = Modifier.size(size)) {
        Box(
            Modifier.fillMaxSize().background(
                if (prominent) accent.copy(alpha = 0.85f) else Color(0x660A0B0D),
                CircleShape
            ), contentAlignment = Alignment.Center
        ) {
            Text(glyph, color = Color.White, fontSize = (size.value * 0.38f).sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}


@Composable
private fun StatusPill(text: String) {
    Box(Modifier.background(Color(0xAA25262A), RoundedCornerShape(24.dp)).padding(horizontal = 10.dp, vertical = 6.dp)) {
        Text(text, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}


@Composable
private fun VolumeControl(volume: Float, onVolumeChange: (Float) -> Unit) {
    Column(Modifier.width(76.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("◖♪", color = Color.White, fontSize = 18.sp)
        Slider(value = volume.coerceIn(0f, 1f), onValueChange = onVolumeChange,
            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color(0xFFE85A6B), inactiveTrackColor = Color(0xFF5A5B60)))
        Text("${(volume.coerceIn(0f, 1f) * 100).toInt()}%", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 10.sp)
    }
}
