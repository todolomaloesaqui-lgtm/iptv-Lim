package com.orlando.iptv

import android.Manifest
import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.GestureDetector
import android.view.MotionEvent
import android.media.AudioManager
import android.provider.Settings
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.material.icons.Icons
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.rounded.ClosedCaption as RiCc
import androidx.compose.material.icons.rounded.Replay10 as RiBack10
import androidx.compose.material.icons.rounded.Forward10 as RiFwd10
import androidx.compose.material.icons.rounded.Fullscreen as RiFull
import androidx.compose.material.icons.rounded.FullscreenExit as RiFullExit
import androidx.compose.material.icons.rounded.SkipPrevious as RiPrev
import androidx.compose.material.icons.rounded.SkipNext as RiNext
import androidx.compose.material.icons.rounded.Pause as RiPause
import androidx.compose.material.icons.rounded.PlayArrow as RiPlay
import androidx.compose.material.icons.rounded.Close as RiClose
import androidx.compose.material.icons.rounded.Search as RiSearch
import androidx.media3.common.C
import androidx.media3.common.TrackSelectionOverride
import android.view.View
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import android.view.WindowManager
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.lazy.rememberLazyListState
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.RepeatModeUtil
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun BoxScope.PlayerControls(full: Boolean, onClose: (() -> Unit)?, onCollapse: () -> Unit = {}) {
    val ctx = LocalContext.current
    val cur = Playback.current
    val live = cur?.live == true
    val e = Playback.exo
    val spinScope = rememberCoroutineScope()
    fun setFs(enter: Boolean) { if (isTelevisionUi(ctx)) Playback.fs = enter else spinScope.launch { spinFullscreen(ctx, enter) } }
    var showTracks by remember { mutableStateOf(false) }
    val am = remember { ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVol = remember { am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var vol by remember { mutableStateOf(am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol) }
    val sysBright = remember { Settings.System.getInt(ctx.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128) / 255f }
    val bright = if (Playback.bright >= 0f) Playback.bright else sysBright

    LaunchedEffect(Playback.ctrl, Playback.tick, Playback.wantPlay, showTracks) {
        if (Playback.ctrl && Playback.wantPlay && !showTracks) { delay(3500); Playback.ctrl = false }
    }
    LaunchedEffect(Playback.ctrl) {
        while (Playback.ctrl) { vol = am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol; delay(500) }
    }

    // capa de gestos: toque = mostrar/ocultar controles; deslizar arriba/abajo
    Box(
        Modifier.matchParentSize()
            .pointerInput(Unit) { detectTapGestures(onTap = { Playback.ctrl = !Playback.ctrl; Playback.tick++ }) }
            .pointerInput(full, live) {
                var acc = 0f
                detectVerticalDragGestures(
                    onDragEnd = {
                        val up = acc < -90f
                        val down = acc > 90f
                        acc = 0f
                        if (!full) {
                            if (up) setFs(true) else if (down) onCollapse()
                        } else if (live) {
                            val upNext = Store.swipeUpNext()
                            if (up) Playback.zap(ctx, if (upNext) 1 else -1) else if (down) Playback.zap(ctx, if (upNext) -1 else 1)
                        }
                    },
                    onDragCancel = { acc = 0f }
                ) { _, dy -> acc += dy }
            }
    )
    if (Playback.buffering) CircularProgressIndicator(Modifier.align(Alignment.Center).size(44.dp), color = Color.White, strokeWidth = 3.dp)

    AnimatedVisibility(visible = Playback.ctrl, modifier = Modifier.fillMaxSize(), enter = fadeIn(), exit = fadeOut()) {
        Box(Modifier.fillMaxSize().background(Color(0x66000000))) {
            Text(
                Playback.title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.TopStart).padding(start = 16.dp, top = 14.dp, end = 170.dp)
            )
            Row(Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (full && live && Playback.channels.isNotEmpty()) CtlChip("☰ Canales") { Playback.chanList = true }
                if (full) CtlChip("⤢ " + RESIZE_LABELS[Playback.resize]) { Playback.cycleResize() }
                CircBtn(Icons.Rounded.RiCc, "Subtítulos", 34.dp) { showTracks = true }
                if (onClose != null) { Spacer(Modifier.width(6.dp)); CircBtn(Icons.Rounded.RiClose, "Cerrar", 34.dp) { onClose() } }
            }
            // brillo (izquierda)
            Column(Modifier.align(Alignment.CenterStart).padding(start = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                LineIcon(Ic.SUN, Color.White, 22.dp)
                Spacer(Modifier.height(8.dp))
                VBar(bright, Modifier.height(if (full) 150.dp else 70.dp)) { Playback.bright = it.coerceIn(0.02f, 1f); Playback.tick++ }
            }
            // volumen (derecha)
            Column(Modifier.align(Alignment.CenterEnd).padding(end = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                LineIcon(Ic.VOL, Color.White, 22.dp)
                Spacer(Modifier.height(8.dp))
                VBar(vol, Modifier.height(if (full) 150.dp else 70.dp)) {
                    vol = it
                    am.setStreamVolume(AudioManager.STREAM_MUSIC, (it * maxVol).roundToInt(), 0)
                    Playback.tick++
                }
            }
            // controles centrales (mismo estilo que pantalla completa)
            Row(Modifier.align(Alignment.Center), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CircBtn(Icons.Rounded.RiPrev, "Anterior", 34.dp, ring = LRed) { miniSkip(ctx, -1) }
                if (!live) CircBtn(Icons.Rounded.RiBack10, "Retroceder", 32.dp) { e?.seekTo((e.currentPosition - 10_000L).coerceAtLeast(0L)) }
                CircBtn(
                    if (Playback.wantPlay) Icons.Rounded.RiPause else Icons.Rounded.RiPlay, "Reproducir o pausar", 50.dp,
                    ring = Color.Transparent, bg = LPlayBg
                ) { e?.let { it.playWhenReady = !it.playWhenReady } }
                if (!live) CircBtn(Icons.Rounded.RiFwd10, "Adelantar", 32.dp) {
                    e?.let { pl -> val t = pl.currentPosition + 10_000L; pl.seekTo(if (pl.duration > 0) t.coerceAtMost(pl.duration) else t) }
                }
                CircBtn(Icons.Rounded.RiNext, "Siguiente", 34.dp, ring = LRed) { miniSkip(ctx, 1) }
            }
            // barra de progreso (películas y episodios)
            if (!live && e != null) {
                var pos by remember { mutableStateOf(0L) }
                var dur by remember { mutableStateOf(0L) }
                var seeking by remember { mutableStateOf(false) }
                LaunchedEffect(Playback.ctrl) {
                    while (Playback.ctrl) {
                        if (!seeking) { pos = e.currentPosition; dur = e.duration.coerceAtLeast(0L) }
                        delay(500)
                    }
                }
                Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 12.dp, end = 52.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(fmtTime(pos), color = Color.White, fontSize = 11.sp)
                    Slider(
                        value = if (dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f,
                        onValueChange = { seeking = true; pos = (it * dur).toLong(); Playback.tick++ },
                        onValueChangeFinished = { e.seekTo(pos); seeking = false },
                        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = Color(0x55FFFFFF)),
                        modifier = Modifier.weight(1f).padding(horizontal = 6.dp)
                    )
                    Text(fmtTime(dur), color = Color.White, fontSize = 11.sp)
                }
            }
            Box(Modifier.align(Alignment.BottomEnd).padding(end = 6.dp, bottom = 2.dp)) {
                CircBtn(if (full) Icons.Rounded.RiFullExit else Icons.Rounded.RiFull, "Pantalla completa", 34.dp) { setFs(!full) }
            }
        }
    }
    if (showTracks) TracksDialog { showTracks = false }
}

@Composable
fun TrackRow(label: String, on: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().focusBorder().clickable(enabled = enabled, onClick = onClick).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(if (on) "●" else "○", color = if (on) ORANGE else GRAY)
        Spacer(Modifier.width(10.dp))
        Text(label, color = if (enabled) Color.White else Color(0xFF666666), maxLines = 2)
    }
}

fun trackName(f: androidx.media3.common.Format, i: Int): String {
    val lang = f.language?.let { runCatching { Locale(it).displayLanguage }.getOrNull() }
    return listOfNotNull(f.label, lang?.takeIf { it.isNotBlank() }, f.sampleMimeType?.substringAfter('/')?.uppercase())
        .distinct().joinToString(" · ").ifBlank { "Pista ${i + 1}" }
}

@Composable
fun TracksDialog(mode: String = "all", onClose: () -> Unit) {
    val e = Playback.exo ?: return
    val tracks = e.currentTracks
    val audio = tracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
    val text = tracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }
    val textOn = text.any { it.isSelected }
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClick = onClose) { Text("Cerrar") } },
        title = { Text(when (mode) { "audio" -> "Audio"; "subs" -> "Subtítulos"; "settings" -> "Ajustes"; else -> "Audio y subtítulos" }) },
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                if (mode == "all" || mode == "audio") item { Text("AUDIO", color = ORANGE, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                if ((mode == "all" || mode == "audio") && audio.isEmpty()) item { Text("Sin pistas de audio", color = GRAY) }
                if (mode == "all" || mode == "audio") audio.forEach { g ->
                    for (i in 0 until g.length) {
                        item {
                            TrackRow(trackName(g.getTrackFormat(i), i), g.isTrackSelected(i), g.isTrackSupported(i)) {
                                e.trackSelectionParameters = e.trackSelectionParameters.buildUpon()
                                    .setOverrideForType(TrackSelectionOverride(g.mediaTrackGroup, i)).build()
                                onClose()
                            }
                        }
                    }
                }
                if (mode == "all" || mode == "subs") item { Column { Spacer(Modifier.height(12.dp)); Text("SUBTÍTULOS", color = ORANGE, fontSize = 12.sp, fontWeight = FontWeight.Bold) } }
                if (mode == "all" || mode == "subs") item {
                    TrackRow("Desactivados", !textOn) {
                        e.trackSelectionParameters = e.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true).build()
                        onClose()
                    }
                }
                if (mode == "all" || mode == "subs") text.forEach { g ->
                    for (i in 0 until g.length) {
                        item {
                            TrackRow(trackName(g.getTrackFormat(i), i), g.isTrackSelected(i)) {
                                e.trackSelectionParameters = e.trackSelectionParameters.buildUpon()
                                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                    .setOverrideForType(TrackSelectionOverride(g.mediaTrackGroup, i)).build()
                                onClose()
                            }
                        }
                    }
                }
                if (mode == "all" || mode == "settings") item { Column { Spacer(Modifier.height(12.dp)); Text("VELOCIDAD", color = ORANGE, fontSize = 12.sp, fontWeight = FontWeight.Bold) } }
                if (mode == "settings") {
                    item { Text("ASPECTO", color = ORANGE, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    itemsIndexed(RESIZE_LABELS) { i, n -> TrackRow(n, Playback.resize == i) { Playback.resize = i; Store.setResizeMode(i); onClose() } }
                }
                if (mode == "all" || mode == "settings") items(listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)) { sp ->
                    TrackRow("${sp}x", e.playbackParameters.speed == sp) { e.setPlaybackSpeed(sp); onClose() }
                }
            }
        }
    )
}
