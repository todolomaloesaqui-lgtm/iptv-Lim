package com.orlando.iptv

import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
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
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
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
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

val LRed = Color(0xFFE50914)
val LPlayBg = Color(0xFF8E2A1F)
val LRing = Color(0x66FFFFFF)

/** Botón circular del reproductor: aro, destello suave rojo al pulsar y leve reducción. */
@Composable
fun CircBtn(
    icon: ImageVector, desc: String, size: Dp = 40.dp, ring: Color = LRing,
    bg: Color = Color.Transparent, enabled: Boolean = true, modifier: Modifier = Modifier, onClick: () -> Unit
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val sc by animateFloatAsState(if (pressed) 0.92f else 1f, label = "cb")
    val glow = if (pressed && enabled) Color(0x55E50914) else Color.Transparent
    Box(
        modifier.size(size).scale(sc).clip(CircleShape).background(bg).background(glow)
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

/** Botón de volver: círculo oscuro con aro, igual que el resto de botones, para que se lea sobre cualquier fondo. */
@Composable
fun BackCircle(size: Dp = 44.dp, modifier: Modifier = Modifier, onClick: () -> Unit) {
    CircBtn(Icons.Rounded.ArrowBack, "Volver", size, bg = Color(0x99000000), modifier = modifier) { onClick() }
}

/** true en Android TV (ahí no hay giro de pantalla). */
fun isTelevisionUi(c: Context): Boolean =
    (c.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_TYPE_MASK) == android.content.res.Configuration.UI_MODE_TYPE_TELEVISION

/**
 * Giro de pantalla completa: el video gira 90° (encogiéndose o agrandándose) y al terminar se cambia la
 * orientación real. enter = true: de la vista vertical a pantalla completa. enter = false: de pantalla
 * completa a la vista vertical.
 */
suspend fun spinFullscreen(c: Context, enter: Boolean) {
    if (Playback.rotating) return
    Playback.rotating = true
    Playback.rotDir = if (enter) -1 else 1
    Playback.rot = 0f
    try {
        animate(0f, 1f, animationSpec = tween(380, easing = FastOutSlowInEasing)) { v, _ -> Playback.rot = v }
        if (enter) Playback.fs = true else Playback.rotateToPortrait(c)
    } finally {
        // el estado del giro se queda hasta que la otra vista ya está en pantalla
        withContext(NonCancellable) {
            delay(900)
            Playback.rot = 0f; Playback.rotDir = 0; Playback.rotating = false
        }
    }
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
    val playFocus = remember { FocusRequester() }
    // con mando: al mostrar los controles el foco cae en Reproducir/Pausar
    LaunchedEffect(Playback.ctrl) {
        if (Playback.ctrl && AppState.keyNav) { delay(120); runCatching { playFocus.requestFocus() } }
    }

    val am = remember { ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVol = remember { am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var vol by remember { mutableStateOf(am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol) }
    val sysBright = remember { Settings.System.getInt(ctx.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128) / 255f }
    val bright = if (Playback.bright >= 0f) Playback.bright else sysBright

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
    LaunchedEffect(Playback.ctrl, Playback.tick, Playback.wantPlay, showTracks, locked) {
        if (Playback.ctrl && Playback.wantPlay && !showTracks) { delay(if (locked) 2000 else 4000); Playback.ctrl = false }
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
                detectVerticalDragGestures(
                    onDragEnd = {
                        val up = acc < -90f
                        val down = acc > 90f
                        acc = 0f
                        if (down && Playback.ctrl && !locked) {
                            Playback.minimize()
                        } else if (!locked && live) {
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
                BackCircle(42.dp) { Playback.fs = false }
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
                if (Build.VERSION.SDK_INT >= 26) CircBtn(Icons.Rounded.PictureInPictureAlt, "Imagen en imagen", 40.dp) {
                    (ctx as? Activity)?.enterPictureInPictureMode(PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).build())
                }
                if (item != null) FavHeart(isFav, 36.dp) { Store.toggleFav(item) }
                CircBtn(Icons.Rounded.Lock, "Bloquear controles", 40.dp) { locked = true }
            }

            // ── título (izquierda, a media altura) ──
            Column(Modifier.align(Alignment.CenterStart).padding(start = 32.dp, end = 120.dp, bottom = 110.dp)) {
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
                Icon(Icons.Rounded.BrightnessMedium, "Brillo", tint = Color.White, modifier = Modifier.size(20.dp))
                Spacer(Modifier.height(8.dp))
                VBar(bright, Modifier.height(110.dp)) { Playback.bright = it.coerceIn(0.02f, 1f); Playback.tick++ }
                Spacer(Modifier.height(6.dp))
                if (Playback.bright < 0f) Text("AUTO", color = LRed, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                else Text("${(bright * 100).roundToInt()}%", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.focusBorder().clickable { Playback.bright = -1f; Playback.tick++ })
            }
            Column(Modifier.align(Alignment.CenterEnd).padding(end = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.VolumeUp, "Volumen", tint = Color.White, modifier = Modifier.size(20.dp))
                Spacer(Modifier.height(8.dp))
                VBar(vol, Modifier.height(110.dp)) {
                    vol = it
                    am.setStreamVolume(AudioManager.STREAM_MUSIC, (it * maxVol).roundToInt(), 0)
                    Playback.tick++
                }
                Spacer(Modifier.height(6.dp))
                Text("${(vol * 100).roundToInt()}%", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            }

            // ── abajo ──
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp)) {
                Box(Modifier.fillMaxWidth()) {
                    // izquierda: tiempo + anterior/siguiente
                    Row(Modifier.align(Alignment.CenterStart), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (showBar) Text(fmtTime(pos) + " / " + fmtTime(dur), color = Color.White, fontSize = 13.sp)
                        else Text("EN VIVO", color = LRed, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        CircBtn(Icons.Rounded.SkipPrevious, if (live) "Canal anterior" else "Anterior", 40.dp, ring = LRed) { miniSkip(ctx, -1) }
                        CircBtn(Icons.Rounded.SkipNext, if (live) "Canal siguiente" else "Siguiente", 40.dp, ring = LRed) { miniSkip(ctx, 1) }
                    }
                    // centro: atrás / play / adelante
                    Row(Modifier.align(Alignment.Center), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        val canSeek = e != null && (!live || timeshift)
                        CircBtn(Icons.Rounded.Replay10, "Retroceder", 38.dp, enabled = canSeek) {
                            e?.seekTo((e.currentPosition - (if (live) 5_000L else 10_000L)).coerceAtLeast(0L))
                        }
                        CircBtn(
                            if (Playback.wantPlay) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Reproducir o pausar", 58.dp,
                            ring = Color.Transparent, bg = LPlayBg, modifier = Modifier.focusRequester(playFocus)
                        ) { e?.let { it.playWhenReady = !it.playWhenReady } }
                        CircBtn(Icons.Rounded.Forward10, "Adelantar", 38.dp, enabled = canSeek) {
                            e?.let { p ->
                                val t = p.currentPosition + (if (live) 15_000L else 10_000L)
                                p.seekTo(if (p.duration > 0) t.coerceAtMost(p.duration) else t)
                            }
                        }
                    }
                    // derecha: audio, ajustes, repetir, subtítulos, aspecto
                    Row(Modifier.align(Alignment.CenterEnd), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircBtn(Icons.Rounded.MusicNote, "Audio", 38.dp) { trackMode = "audio" }
                        CircBtn(Icons.Rounded.Tune, "Ajustes", 38.dp) { trackMode = "settings" }
                        if (!live) CircBtn(Icons.Rounded.Repeat, "Repetir", 38.dp, ring = if (repeatOne) LRed else LRing) {
                            repeatOne = !repeatOne
                            e?.repeatMode = if (repeatOne) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
                        }
                        CircBtn(Icons.Rounded.ClosedCaption, "Subtítulos", 38.dp) { trackMode = "subs" }
                        // pantalla completa: gira hacia la vista vertical (el formato de imagen sigue en Ajustes > Aspecto)
                        CircBtn(Icons.Rounded.FullscreenExit, "Salir de pantalla completa", 38.dp) {
                            if (isTelevisionUi(ctx)) Playback.fs = false else scope.launch { spinFullscreen(ctx, false) }
                        }
                        CircBtn(if (muted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp, "Silenciar", 38.dp) {
                            muted = !muted; e?.volume = if (muted) 0f else 1f
                        }
                    }
                }
                // barra de progreso
                if (showBar && e != null) {
                    Slider(
                        value = if (dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f,
                        onValueChange = { seeking = true; pos = (it * dur).toLong(); Playback.tick++ },
                        onValueChangeFinished = { e.seekTo(pos); seeking = false },
                        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = Color(0x55FFFFFF)),
                        modifier = Modifier.fillMaxWidth().height(28.dp)
                    )
                } else Spacer(Modifier.height(10.dp))
                // chips (solo en vivo, y solo con datos reales)
                if (live) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (resLabel.isNotEmpty()) InfoChip(resLabel)
                    if (fpsLabel.isNotEmpty()) InfoChip(fpsLabel)
                    if (timeshift) InfoChip("Timeshift en reproducción")
                    Spacer(Modifier.weight(1f))
                    if (Playback.channels.isNotEmpty()) {
                        Row(
                            Modifier.clip(RoundedCornerShape(20.dp)).border(1.5.dp, LRing, RoundedCornerShape(20.dp))
                                .focusBorder().clickable { Playback.tick++; Playback.chanList = true }.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.FormatListBulleted, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Más canales", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Row(
                        Modifier.clip(RoundedCornerShape(20.dp)).border(1.5.dp, LRed, RoundedCornerShape(20.dp))
                            .focusBorder().clickable(enabled = timeshift) { Playback.tick++; e?.seekToDefaultPosition() }.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Sensors, null, tint = if (timeshift) LRed else Color(0x66E50914), modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Ir al directo", color = if (timeshift) LRed else Color(0x66E50914), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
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
