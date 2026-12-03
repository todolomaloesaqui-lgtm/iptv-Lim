package com.orlando.iptv

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import android.util.Rational
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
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
val LPillBg = Color(0x99141418)

/** Botón circular unificado con estética translúcida y borde fino. */
@Composable
fun CircBtn(
    icon: ImageVector, desc: String, size: Dp = 40.dp, ring: Color = LRing,
    bg: Color = LPillBg, enabled: Boolean = true, mod: Modifier = Modifier, onClick: () -> Unit
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val sc by animateFloatAsState(if (pressed) 0.91f else 1f, label = "cb")
    val glow = if (pressed && enabled) LRed.copy(alpha = 0.34f) else Color.Transparent
    Box(
        Modifier.size(size).then(mod).scale(sc).clip(CircleShape).background(bg).background(glow)
            .border(if (ring == LRed) 1.5.dp else 1.dp, if (enabled) ring else Color(0x26FFFFFF), CircleShape)
            .focusBorder(CircleShape)
            .clickable(interactionSource = src, indication = null, enabled = enabled) { Playback.tick++; onClick() },
        Alignment.Center
    ) {
        Icon(icon, desc, tint = if (enabled) Color.White else Color(0x55FFFFFF), modifier = Modifier.size(size * 0.52f))
    }
}

/** Corazón de favoritos con la misma estética de los botones de la interfaz. */
@Composable
fun FavHeart(fav: Boolean, size: Dp = 40.dp, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val scale = remember { Animatable(1f) }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(fav) {
        if (first) { first = false; return@LaunchedEffect }
        scale.snapTo(0.65f)
        scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessMedium))
    }
    Box(
        modifier.size(size).scale(scale.value).clip(CircleShape).background(LPillBg)
            .border(1.dp, if (fav) LRed else LRing, CircleShape)
            .focusBorder(CircleShape)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onClick() },
        Alignment.Center
    ) {
        Icon(
            if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            if (fav) "Quitar de favoritos" else "Añadir a favoritos",
            tint = if (fav) LRed else Color.White,
            modifier = Modifier.size(size * 0.52f)
        )
    }
}

/** Flecha de volver mejorada: idéntica estéticamente al resto de botones translúcidos. */
@Composable
fun BackCircle(size: Dp = 40.dp, modifier: Modifier = Modifier, onClick: () -> Unit) {
    CircBtn(
        icon = Icons.Rounded.ArrowBack,
        desc = "Volver",
        size = size,
        ring = LRing,
        bg = LPillBg,
        mod = modifier,
        onClick = onClick
    )
}

@Composable
private fun InfoChip(text: String, borderCol: Color = Color(0x4DFFFFFF), textCol: Color = Color.White) {
    Text(
        text, color = textCol, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis,
        modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(LPillBg)
            .border(1.dp, borderCol, RoundedCornerShape(20.dp)).padding(horizontal = 13.dp, vertical = 6.dp)
    )
}

/**
 * Controles de pantalla completa con distribución limpia, acceso directo a audio/ajustes/CC/aspecto y chips inferiores.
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

    LaunchedEffect(Playback.ctrl, Playback.tick, Playback.wantPlay, showTracks, locked, Playback.chanList) {
        if (Playback.ctrl && Playback.wantPlay && !showTracks && !Playback.chanList) {
            delay(if (locked) 2000 else 4200)
            Playback.ctrl = false
        }
    }

    LaunchedEffect(Playback.ctrl, e) {
        while (Playback.ctrl && e != null) {
            if (!seeking) { pos = e.currentPosition; dur = e.duration.coerceAtLeast(0L) }
            seekable = e.isCurrentMediaItemSeekable
            vol = am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol
            muted = (e.volume <= 0.001f) || (am.getStreamVolume(AudioManager.STREAM_MUSIC) == 0)
            val vf = e.videoFormat
            if (vf != null && vf.width > 0 && vf.height > 0) {
                val tag = when { vf.height >= 2160 -> "4K"; vf.height >= 1080 -> "FHD"; vf.height >= 720 -> "HD"; else -> "SD" }
                resLabel = "${vf.width} × ${vf.height} ($tag)"
                fpsLabel = if (vf.frameRate > 0f) "${vf.frameRate.roundToInt()} FPS" else ""
            } else { resLabel = ""; fpsLabel = "" }
            delay(500)
        }
    }

    // Capa de gestos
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
                    if (follow) Playback.dragT = (acc / (size.height * 0.55f)).coerceIn(0f, 1f)
                }
            }
    )

    if (Playback.buffering) CircularProgressIndicator(Modifier.align(Alignment.Center).size(44.dp), color = Color.White, strokeWidth = 3.dp)

    AnimatedVisibility(visible = Playback.ctrl && Playback.dragT < 0.02f, modifier = Modifier.fillMaxSize(), enter = fadeIn(), exit = fadeOut()) {
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0xA6000000), Color(0x38000000), Color(0xE0000000)))
            )
        ) {
            if (locked) {
                Box(Modifier.align(Alignment.TopEnd).padding(16.dp)) {
                    CircBtn(Icons.Rounded.Lock, "Desbloquear", 44.dp, ring = LRed) { locked = false }
                }
                return@Box
            }

            // ── SUPERIOR IZQUIERDA: Flecha atrás ──
            Row(Modifier.align(Alignment.TopStart).padding(start = 18.dp, top = 14.dp)) {
                BackCircle(42.dp) { Playback.exitFullscreen(ctx) }
            }

            // ── SUPERIOR DERECHA: Info, Descargar (VOD), PiP, Favorito, Candado ──
            Row(
                Modifier.align(Alignment.TopEnd).padding(end = 18.dp, top = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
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
                if (item != null) FavHeart(isFav, 40.dp) { Store.toggleFav(item) }
                CircBtn(Icons.Rounded.Lock, "Bloquear controles", 40.dp) { locked = true }
            }

            // ── IZQUIERDA MEDIA: Barra de brillo + Título, modo y descripción ──
            Row(
                Modifier.align(Alignment.CenterStart).padding(start = 18.dp, bottom = 56.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.BrightnessMedium, "Brillo", tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.height(6.dp))
                    VBar(bright, Modifier.height(105.dp), width = 6.dp) {
                        Playback.bright = it.coerceIn(0.02f, 1f); Playback.tick++
                    }
                    Spacer(Modifier.height(6.dp))
                    if (Playback.bright < 0f) {
                        Text("AUTO", color = LRed, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    } else {
                        Text(
                            "${(bright * 100).roundToInt()}%", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable { Playback.bright = -1f; Playback.tick++ }
                        )
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.widthIn(max = 460.dp)) {
                    Text(title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(4.dp))
                    Text(subtitle, color = Color(0xFFE0E0E0), fontSize = 14.sp)
                    val desc = if (live) (epg ?: "") else Playback.plot
                    if (desc.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(desc, color = Color(0xFFC2C2C2), fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            // ── DERECHA MEDIA: Barra de volumen con % debajo y toque para silenciar ──
            Column(
                Modifier.align(Alignment.CenterEnd).padding(end = 18.dp, bottom = 56.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    if (muted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                    "Volumen",
                    tint = if (muted) LRed else Color.White,
                    modifier = Modifier.size(18.dp).clickable {
                        muted = !muted
                        e?.volume = if (muted) 0f else 1f
                        if (!muted && am.getStreamVolume(AudioManager.STREAM_MUSIC) == 0) {
                            am.setStreamVolume(AudioManager.STREAM_MUSIC, (maxVol * 0.5f).roundToInt().coerceAtLeast(1), 0)
                        }
                        vol = am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol
                        Playback.tick++
                    }
                )
                Spacer(Modifier.height(6.dp))
                VBar(vol, Modifier.height(105.dp), width = 6.dp) {
                    vol = it
                    muted = it <= 0.005f
                    e?.volume = if (muted) 0f else 1f
                    am.setStreamVolume(AudioManager.STREAM_MUSIC, (it * maxVol).roundToInt(), 0)
                    Playback.tick++
                }
                Spacer(Modifier.height(6.dp))
                Text(if (muted) "MUTE" else "${(vol * 100).roundToInt()}%", color = if (muted) LRed else Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            }

            // ── INFERIOR COMPLETA: Fila de controles + Barra progreso + Chips ──
            LaunchedEffect(Unit) { if (tv || Remote.active) { delay(120); runCatching { playFocus.requestFocus() } } }
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                val canSeek = e != null && (!live || timeshift)

                // 1) Fila de botones de transporte y ajustes
                Box(Modifier.fillMaxWidth()) {
                    // Izquierda: Tiempo + Anterior / Siguiente con aro acento
                    Row(
                        Modifier.align(Alignment.CenterStart),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (showBar && e != null) {
                            Text("${fmtTime(pos)} / ${fmtTime(dur)}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        } else {
                            Text("EN VIVO", color = LRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        CircBtn(Icons.Rounded.SkipPrevious, if (live) "Canal anterior" else "Anterior", 38.dp, ring = LRed) { miniSkip(ctx, -1) }
                        CircBtn(Icons.Rounded.SkipNext, if (live) "Canal siguiente" else "Siguiente", 38.dp, ring = LRed) { miniSkip(ctx, 1) }
                    }

                    // Centro: -10s · Play/Pause grande · +10s
                    Row(
                        Modifier.align(Alignment.Center),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        CircBtn(Icons.Rounded.Replay10, "Retroceder", 40.dp, enabled = canSeek) {
                            e?.seekTo((e.currentPosition - (if (live) 5_000L else 10_000L)).coerceAtLeast(0L))
                        }
                        CircBtn(
                            if (Playback.wantPlay) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            "Reproducir o pausar",
                            58.dp,
                            ring = Color.Transparent,
                            bg = LPlayBg,
                            mod = Modifier.focusRequester(playFocus)
                        ) { e?.let { it.playWhenReady = !it.playWhenReady } }
                        CircBtn(Icons.Rounded.Forward10, "Adelantar", 40.dp, enabled = canSeek) {
                            e?.let { p ->
                                val t = p.currentPosition + (if (live) 15_000L else 10_000L)
                                p.seekTo(if (p.duration > 0) t.coerceAtMost(p.duration) else t)
                            }
                        }
                    }

                    // Derecha: Audio · Ajustes · CC · Aspecto · Silenciar
                    Row(
                        Modifier.align(Alignment.CenterEnd),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircBtn(Icons.Rounded.MusicNote, "Audio", 36.dp) { trackMode = "audio" }
                        CircBtn(Icons.Rounded.Tune, "Ajustes", 36.dp) { trackMode = "settings" }
                        CircBtn(Icons.Rounded.ClosedCaption, "Subtítulos", 36.dp) { trackMode = "subs" }
                        CircBtn(Icons.Rounded.AspectRatio, "Aspecto: " + RESIZE_LABELS[Playback.resize], 36.dp) { Playback.cycleResize() }
                        CircBtn(
                            if (muted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                            "Silenciar",
                            36.dp,
                            ring = if (muted) LRed else LRing
                        ) {
                            muted = !muted
                            e?.volume = if (muted) 0f else 1f
                        }
                    }
                }

                // 2) Barra de progreso de extremo a extremo
                if (showBar && e != null) {
                    Slider(
                        value = if (dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f,
                        onValueChange = { seeking = true; pos = (it * dur).toLong(); Playback.tick++ },
                        onValueChangeFinished = { e.seekTo(pos); seeking = false },
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color.White,
                            inactiveTrackColor = Color(0x44FFFFFF)
                        ),
                        modifier = Modifier.fillMaxWidth().height(22.dp)
                    )
                } else {
                    Spacer(Modifier.height(10.dp))
                }

                // 3) Fila inferior de chips
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        val info = listOf(resLabel, fpsLabel).filter { it.isNotEmpty() }.joinToString(" · ")
                        if (info.isNotEmpty()) InfoChip(info)
                        if (live && timeshift) InfoChip("Timeshift en reproducción", borderCol = LRed)
                        if (!live) {
                            Row(
                                Modifier.clip(RoundedCornerShape(20.dp)).background(LPillBg)
                                    .border(1.dp, if (repeatOne) LRed else LRing, RoundedCornerShape(20.dp))
                                    .clickable {
                                        repeatOne = !repeatOne
                                        e?.repeatMode = if (repeatOne) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
                                    }.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Repeat, null, tint = if (repeatOne) LRed else Color.White, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Repetir", color = if (repeatOne) LRed else Color.White, fontSize = 11.5.sp)
                            }
                        }
                    }

                    if (live) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (Playback.channels.isNotEmpty()) {
                                Row(
                                    Modifier.clip(RoundedCornerShape(20.dp)).background(LPillBg)
                                        .border(1.dp, LRing, RoundedCornerShape(20.dp))
                                        .focusBorder(RoundedCornerShape(20.dp))
                                        .clickable { Playback.tick++; Playback.chanList = true }
                                        .padding(horizontal = 14.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.FormatListBulleted, null, tint = Color.White, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Más canales", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            Row(
                                Modifier.clip(RoundedCornerShape(20.dp)).background(LPillBg)
                                    .border(1.5.dp, LRed, RoundedCornerShape(20.dp))
                                    .focusBorder(RoundedCornerShape(20.dp))
                                    .clickable(enabled = timeshift) { Playback.tick++; e?.seekToDefaultPosition() }
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Sensors, null, tint = if (timeshift) LRed else LRed.copy(alpha = 0.45f), modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Ir al directo", color = if (timeshift) LRed else LRed.copy(alpha = 0.45f), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (trackMode != null) TracksDialog(trackMode!!) { trackMode = null }
    if (showInfo) InfoDialog(title, subtitle, epg, resLabel, fpsLabel, RESIZE_LABELS.getOrElse(Playback.resize) { "Automático" }) { showInfo = false }
}

@Composable
private fun InfoDialog(title: String, subtitle: String, epg: String?, res: String, fps: String, aspect: String, onClose: () -> Unit) {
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
                Text("Aspecto: $aspect")
            }
        }
    )
}
