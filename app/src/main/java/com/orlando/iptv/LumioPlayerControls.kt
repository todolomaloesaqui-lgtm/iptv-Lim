package com.orlando.iptv

import android.content.Context
import android.media.AudioManager
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.draw.scale
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import android.app.PictureInPictureParams
import android.app.Activity
import android.os.Build
import android.util.Rational
import android.widget.Toast
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

val LRed: Color get() = BLUE
val LPlayBg: Color get() = PLAYBG
val LRing = Color(0x66FFFFFF)

/** Botón circular del reproductor: aro, destello suave rojo al pulsar y leve reducción. */
@Composable
fun CircBtn(
    icon: ImageVector, desc: String, size: Dp = 40.dp, ring: Color = LRing,
    bg: Color = Color.Transparent, enabled: Boolean = true, mod: Modifier = Modifier, onClick: () -> Unit
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val sc by animateFloatAsState(if (pressed) 0.92f else 1f, label = "cb")
    val glow = if (pressed && enabled) LRed.copy(alpha = 0.33f) else Color.Transparent
    Box(
        Modifier.size(size).then(mod).scale(sc).clip(CircleShape).background(bg).background(glow)
            .border(if (ring == LRed) 2.dp else 1.5.dp, if (enabled) ring else Color(0x22FFFFFF), CircleShape)
            .focusBorder(CircleShape).clickable(interactionSource = src, indication = null, enabled = enabled) { Playback.tick++; onClick() },
        Alignment.Center
    ) {
        Icon(icon, desc, tint = if (enabled) Color.White else Color(0x55FFFFFF), modifier = Modifier.size(size * 0.55f))
    }
}

/** Corazón de favoritos: grande, relleno rojo si es favorito y con rebote al tocarlo. */
@Composable
fun FavHeart(fav: Boolean, size: Dp = 32.dp, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val scale = remember { Animatable(1f) }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(fav) {
        if (first) { first = false; return@LaunchedEffect }
        scale.snapTo(0.6f)
        scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessMedium))
    }
    Icon(
        if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
        if (fav) "Quitar de favoritos" else "Añadir a favoritos",
        tint = if (fav) LRed else Color(0xFFBBBBBB),
        modifier = modifier.size(size).scale(scale.value)
            .focusBorder(CircleShape).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onClick() }
    )
}

/** Botón de volver: círculo oscuro para que se lea sobre cualquier video. */
@Composable
fun BackCircle(size: Dp = 42.dp, onClick: () -> Unit) {
    Box(
        Modifier.size(size).clip(CircleShape).background(Color(0xB3000000)).border(1.5.dp, LRing, CircleShape)
            .focusBorder(CircleShape).clickable { Playback.tick++; onClick() },
        Alignment.Center
    ) { Icon(Icons.Rounded.ArrowBack, "Volver", tint = Color.White, modifier = Modifier.size(size * 0.55f)) }
}

@Composable
private fun InfoChip(text: String, accent: Boolean = false) {
    Text(
        text, color = if (accent) LRed else Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.clip(RoundedCornerShape(18.dp)).background(Color(0x66000000))
            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(18.dp)).padding(horizontal = 12.dp, vertical = 6.dp)
    )
}

/**
 * Controles de pantalla completa para VOD y TV en vivo.
 * Se usa solo en FullscreenView; el reproductor en línea (no fullscreen) conserva PlayerControls.
 */
@Composable
fun BoxScope.LumioFullscreenControls() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val cur = Playback.current
    val live = cur?.live == true
    val e = Playback.exo
    var trackMode by remember { mutableStateOf<String?>(null) }
    val showTracks = trackMode != null
    var showInfo by remember { mutableStateOf(false) }
    var locked by remember { mutableStateOf(false) }
    var muted by remember { mutableStateOf(false) }
    var repeatOne by remember { mutableStateOf(false) }
    var pos by remember { mutableStateOf(0L) }
    var dur by remember { mutableStateOf(0L) }
    var seeking by remember { mutableStateOf(false) }
    var seekable by remember { mutableStateOf(false) }
    var resLabel by remember { mutableStateOf("") }
    var fpsLabel by remember { mutableStateOf("") }

    val am = remember { ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVol = remember { am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var vol by remember { mutableStateOf(am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol) }
    val sysBright = remember { Settings.System.getInt(ctx.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128) / 255f }
    val bright = if (Playback.bright >= 0f) Playback.bright else sysBright

    val playFocus = remember { FocusRequester() }
    val tv = remember { isTv(ctx) }
    val item = cur?.item
    val isFav = item != null && Store.favs.any { it.kind == item.kind && it.id == item.id }
    val subtitle = when {
        live -> "En vivo"
        item?.kind == Kind.SERIES -> "Series"
        else -> "Película"
    }
    val title = if (!live && item?.kind == Kind.SERIES) (item?.name ?: "") + " - " + Playback.title else Playback.title
    val epg = if (live && item != null) EpgCache.get(item.id)?.firstOrNull()?.title else null
    val timeshift = live && seekable && dur > 5_000L
    val showBar = !live || timeshift

    // ocultar controles tras inactividad
    LaunchedEffect(Playback.ctrl, Playback.tick, Playback.wantPlay, showTracks, locked, Playback.chanList) {
        if (Playback.ctrl && Playback.wantPlay && !showTracks && !Playback.chanList) { delay(if (locked) 2000 else 4000); Playback.ctrl = false }
    }
    // progreso, volumen y datos reales del video
    LaunchedEffect(Playback.ctrl, e) {
        while (Playback.ctrl && e != null) {
            if (!seeking) { pos = e.currentPosition; dur = e.duration.coerceAtLeast(0L) }
            seekable = e.isCurrentMediaItemSeekable
            vol = am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol
            val vf = e.videoFormat
            if (vf != null && vf.width > 0 && vf.height > 0) {
                val tag = when { vf.height >= 2160 -> "4K"; vf.height >= 1080 -> "FHD"; vf.height >= 720 -> "HD"; else -> "SD" }
                resLabel = "${vf.width} × ${vf.height} ($tag)"
                fpsLabel = if (vf.frameRate > 0f) "${vf.frameRate.roundToInt()} FPS" else ""
            } else { resLabel = ""; fpsLabel = "" }
            delay(500)
        }
    }

    // capa de gestos: toque = mostrar/ocultar; deslizar vertical = cambiar de canal (en vivo)
    Box(
        Modifier.matchParentSize()
            .pointerInput(Unit) { detectTapGestures(onTap = { Playback.ctrl = !Playback.ctrl; Playback.tick++ }) }
            .pointerInput(live, locked) {
                var acc = 0f
                var follow = false
                detectVerticalDragGestures(
                    onDragStart = { acc = 0f; follow = Playback.ctrl && !locked && !Playback.rotatedRecently() },
                    onDragEnd = {
                        val up = acc < -90f
                        val down = acc > 90f
                        acc = 0f
                        val upNext = Store.swipeUpNext()
                        if (follow) {
                            follow = false
                            val from = Playback.dragT
                            if (from > 0.25f) scope.launch {
                                animate(from, 1f, animationSpec = tween(180)) { v, _ -> Playback.dragT = v }
                                // de pantalla completa a la vista pequeña (no se dispara si acaba de girar la pantalla)
                                if (Playback.rotatedRecently()) { Playback.dragT = 0f } else {
                                    Playback.dragT = 0f
                                    Playback.exitFullscreen(ctx)
                                }
                            } else {
                                scope.launch { animate(from, 0f, animationSpec = tween(180)) { v, _ -> Playback.dragT = v } }
                                if (up && live) Playback.zap(ctx, if (upNext) 1 else -1)
                            }
                        } else if (!locked && live) {
                            if (up) Playback.zap(ctx, if (upNext) 1 else -1) else if (down) Playback.zap(ctx, if (upNext) -1 else 1)
                        }
                    },
                    onDragCancel = {
                        acc = 0f
                        if (follow) {
                            follow = false
                            val from = Playback.dragT
                            scope.launch { animate(from, 0f, animationSpec = tween(180)) { v, _ -> Playback.dragT = v } }
                        }
                    }
                ) { _, dy ->
                    acc += dy
                    // el video sigue al dedo: se encoge hacia la esquina inferior derecha
                    if (follow) Playback.dragT = (acc / (size.height * 0.55f)).coerceIn(0f, 1f)
                }
            }
    )
    if (Playback.buffering) CircularProgressIndicator(Modifier.align(Alignment.Center).size(44.dp), color = Color.White, strokeWidth = 3.dp)

    AnimatedVisibility(visible = Playback.ctrl && Playback.dragT < 0.02f, modifier = Modifier.fillMaxSize(), enter = fadeIn(), exit = fadeOut()) {
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0x99000000), Color(0x44000000), Color(0xCC000000)))
            )
        ) {
            if (locked) {
                // modo bloqueado: solo el candado
                Box(Modifier.align(Alignment.TopEnd).padding(16.dp)) { CircBtn(Icons.Rounded.Lock, "Desbloquear", 48.dp, ring = LRed) { locked = false } }
                return@Box
            }

            // ── arriba: atrás + acciones ──
            Row(Modifier.align(Alignment.TopStart).padding(start = 16.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                BackCircle(42.dp) { Playback.exitFullscreen(ctx) }
            }
            Row(
                Modifier.align(Alignment.TopEnd).padding(end = 16.dp, top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically
            ) {
                CircBtn(Icons.Rounded.Info, "Información", 40.dp) { showInfo = true }
                if (!live) {
                    val dlUrl = cur?.urls?.getOrNull(Playback.curIndex)
                    if (dlUrl != null) CircBtn(Icons.Rounded.Download, "Descargar", 40.dp) {
                        Dl.download(ctx, dlUrl, Playback.title)
                        Toast.makeText(ctx, "Descargando: " + Playback.title, Toast.LENGTH_SHORT).show()
                    }
                }
                if (Build.VERSION.SDK_INT >= 26 && !tv) CircBtn(Icons.Rounded.PictureInPictureAlt, "Imagen en imagen", 40.dp) {
                    runCatching { (ctx as? Activity)?.enterPictureInPictureMode(PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).build()) }
                        .onFailure { Toast.makeText(ctx, "Imagen en imagen no disponible", Toast.LENGTH_SHORT).show() }
                }
                if (item != null) FavHeart(isFav, 36.dp) { Store.toggleFav(item) }
                CircBtn(Icons.Rounded.Lock, "Bloquear controles", 40.dp) { locked = true }
            }

            // ── título (izquierda, a media altura) ──
            Column(Modifier.align(Alignment.CenterStart).padding(start = 76.dp, end = 120.dp, bottom = 150.dp)) {
                Text(title, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(6.dp))
                Text(subtitle, color = Color(0xFFE6E6E6), fontSize = 15.sp)
                val desc = if (live) (epg ?: "") else Playback.plot
                if (desc.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(desc, color = Color(0xFFCCCCCC), fontSize = 11.sp, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 420.dp))
                }
            }

            // ── brillo (izq.) y volumen (der.) ──
            Column(Modifier.align(Alignment.CenterStart).padding(start = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                VBar(bright, Modifier.height(100.dp), icon = { Icon(Icons.Rounded.BrightnessMedium, "Brillo", tint = Color(0xFF2C2C2E), modifier = Modifier.size(20.dp)) }) {
                    Playback.bright = it.coerceIn(0.02f, 1f); Playback.tick++
                }
                Spacer(Modifier.height(5.dp))
                if (Playback.bright < 0f) Text("AUTO", color = LRed, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                else Text("${(bright * 100).roundToInt()}%", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.focusBorder().clickable { Playback.bright = -1f; Playback.tick++ })
            }
            Column(Modifier.align(Alignment.CenterEnd).padding(end = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                VBar(vol, Modifier.height(100.dp), icon = { Icon(Icons.Rounded.VolumeUp, "Volumen", tint = Color(0xFF2C2C2E), modifier = Modifier.size(20.dp)) }) {
                    vol = it
                    am.setStreamVolume(AudioManager.STREAM_MUSIC, (it * maxVol).roundToInt(), 0)
                    Playback.tick++
                }
                Spacer(Modifier.height(5.dp))
                Text("${(vol * 100).roundToInt()}%", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            }

            // ── abajo: bloque centrado y compacto (mismo estilo que el resto de la interfaz) ──
            LaunchedEffect(Unit) { if (tv) { delay(120); runCatching { playFocus.requestFocus() } } }
            Column(
                Modifier.align(Alignment.BottomCenter).widthIn(max = 600.dp).fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // progreso con los tiempos a los lados
                if (showBar && e != null) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(fmtTime(pos), color = Color.White, fontSize = 12.sp)
                        Slider(
                            value = if (dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f,
                            onValueChange = { seeking = true; pos = (it * dur).toLong(); Playback.tick++ },
                            onValueChangeFinished = { e.seekTo(pos); seeking = false },
                            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = Color(0x55FFFFFF)),
                            modifier = Modifier.weight(1f).height(24.dp).padding(horizontal = 6.dp)
                        )
                        Text(fmtTime(dur), color = Color.White, fontSize = 12.sp)
                    }
                } else {
                    Text("EN VIVO", color = LRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(4.dp))
                // transporte: anterior · -10 · play · +10 · siguiente (simétrico)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    val canSeek = e != null && (!live || timeshift)
                    CircBtn(Icons.Rounded.SkipPrevious, if (live) "Canal anterior" else "Anterior", 36.dp, ring = LRed) { miniSkip(ctx, -1) }
                    CircBtn(Icons.Rounded.Replay10, "Retroceder", 36.dp, enabled = canSeek) {
                        e?.seekTo((e.currentPosition - (if (live) 5_000L else 10_000L)).coerceAtLeast(0L))
                    }
                    CircBtn(
                        if (Playback.wantPlay) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Reproducir o pausar", 54.dp,
                        ring = Color.Transparent, bg = LPlayBg, mod = Modifier.focusRequester(playFocus)
                    ) { e?.let { it.playWhenReady = !it.playWhenReady } }
                    CircBtn(Icons.Rounded.Forward10, "Adelantar", 36.dp, enabled = canSeek) {
                        e?.let { p ->
                            val t = p.currentPosition + (if (live) 15_000L else 10_000L)
                            p.seekTo(if (p.duration > 0) t.coerceAtMost(p.duration) else t)
                        }
                    }
                    CircBtn(Icons.Rounded.SkipNext, if (live) "Canal siguiente" else "Siguiente", 36.dp, ring = LRed) { miniSkip(ctx, 1) }
                }
                Spacer(Modifier.height(6.dp))
                // ajustes: audio, subtítulos, aspecto, repetir, silencio, ajustes
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircBtn(Icons.Rounded.MusicNote, "Audio", 32.dp) { trackMode = "audio" }
                    CircBtn(Icons.Rounded.ClosedCaption, "Subtítulos", 32.dp) { trackMode = "subs" }
                    CircBtn(Icons.Rounded.AspectRatio, "Aspecto: " + RESIZE_LABELS[Playback.resize], 32.dp) { Playback.cycleResize() }
                    if (!live) CircBtn(Icons.Rounded.Repeat, "Repetir", 32.dp, ring = if (repeatOne) LRed else LRing) {
                        repeatOne = !repeatOne
                        e?.repeatMode = if (repeatOne) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
                    }
                    CircBtn(if (muted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp, "Silenciar", 32.dp) {
                        muted = !muted; e?.volume = if (muted) 0f else 1f
                    }
                    CircBtn(Icons.Rounded.Tune, "Ajustes", 32.dp) { trackMode = "settings" }
                }
                // en vivo: datos reales + accesos (solo con datos reales)
                if (live) {
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val info = listOf(resLabel, fpsLabel).filter { it.isNotEmpty() }.joinToString(" · ")
                        if (info.isNotEmpty()) InfoChip(info)
                        if (Playback.channels.isNotEmpty()) {
                            Row(
                                Modifier.clip(RoundedCornerShape(18.dp)).border(1.5.dp, LRing, RoundedCornerShape(18.dp))
                                    .focusBorder(RoundedCornerShape(18.dp)).clickable { Playback.tick++; Playback.chanList = true }.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.FormatListBulleted, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Canales", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Row(
                            Modifier.clip(RoundedCornerShape(18.dp)).border(1.5.dp, LRed, RoundedCornerShape(18.dp))
                                .focusBorder(RoundedCornerShape(18.dp)).clickable(enabled = timeshift) { Playback.tick++; e?.seekToDefaultPosition() }.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Sensors, null, tint = if (timeshift) LRed else LRed.copy(alpha = 0.4f), modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Directo", color = if (timeshift) LRed else LRed.copy(alpha = 0.4f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
    if (trackMode != null) TracksDialog(trackMode!!) { trackMode = null }
    if (showInfo) InfoDialog(title, subtitle, epg, resLabel, fpsLabel) { showInfo = false }
}


@Composable
private fun InfoDialog(title: String, subtitle: String, epg: String?, res: String, fps: String, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClick = onClose) { Text("Cerrar") } },
        title = { Text(title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(subtitle, color = LRed, fontWeight = FontWeight.SemiBold)
                if (!epg.isNullOrBlank()) Text("Ahora: $epg")
                if (Playback.plot.isNotBlank()) Text(Playback.plot, fontSize = 13.sp, maxLines = 8, overflow = TextOverflow.Ellipsis)
                if (res.isNotEmpty()) Text("Resolución: $res")
                if (fps.isNotEmpty()) Text("Cuadros: $fps")
            }
        }
    )
}
