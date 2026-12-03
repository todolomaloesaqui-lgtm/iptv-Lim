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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.animation.core.FastOutSlowInEasing
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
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

/** Botón de volver: círculo oscuro con aro, igual que el resto de botones, para que se lea sobre cualquier fondo. */
@Composable
fun BackCircle(size: Dp = 44.dp, mod: Modifier = Modifier, onClick: () -> Unit) {
    CircBtn(Icons.Rounded.ArrowBack, "Volver", size, bg = Color(0x99000000), mod = mod) { onClick() }
}

/** Chip informativo (no clicable), mismo aro que los botones. */
@Composable
private fun InfoChip(text: String, accent: Boolean = false) {
    val shape = RoundedCornerShape(22.dp)
    Text(
        text, color = if (accent) LRed else Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
        modifier = Modifier.clip(shape).background(Color(0x66000000))
            .border(1.5.dp, LRing, shape).padding(horizontal = 14.dp, vertical = 8.dp)
    )
}

/** Botón en forma de píldora (Más canales, Ir al directo). */
@Composable
private fun PillBtn(icon: ImageVector, text: String, accent: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val sc by animateFloatAsState(if (pressed) 0.94f else 1f, label = "pill")
    val base = if (accent) LRed else Color.White
    val c = if (enabled) base else base.copy(alpha = 0.4f)
    val shape = RoundedCornerShape(22.dp)
    Row(
        Modifier.scale(sc).clip(shape).background(Color(0x66000000))
            .background(if (pressed && enabled) LRed.copy(alpha = 0.25f) else Color.Transparent)
            .border(if (accent) 2.dp else 1.5.dp, if (accent) c else LRing, shape)
            .focusBorder(shape).clickable(interactionSource = src, indication = null, enabled = enabled) { Playback.tick++; onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = c, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, color = c, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/**
 * Giro de pantalla completa: el video gira 90° (encogiéndose o agrandándose) y al terminar se cambia la
 * orientación real. enter = true: de la vista vertical a pantalla completa. enter = false: de pantalla
 * completa a la vista vertical con la lista de canales.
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

/**
 * Controles de pantalla completa para VOD y TV en vivo.
 * Distribución (igual que la referencia):
 *   arriba: atrás · · · info, descargar, PiP, favorito, candado
 *   abajo, fila 1: tiempo + anterior + siguiente | −10 · play/pausa · +10 | audio, ajustes, subtítulos, pantalla, volumen
 *   abajo, fila 2: barra de progreso a lo ancho
 *   abajo, fila 3: resolución + timeshift | más canales + ir al directo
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

    // tamaños según el ancho de pantalla (en teléfonos estrechos se compacta para que todo quepa en una fila)
    val compact = LocalConfiguration.current.screenWidthDp < 760
    val bs = if (compact) 36.dp else 42.dp     // botones secundarios
    val ps = if (compact) 54.dp else 62.dp     // play / pausa
    val gap = if (compact) 6.dp else 8.dp

    fun leaveFullscreen() { if (tv) Playback.exitFullscreen(ctx) else scope.launch { spinFullscreen(ctx, false) } }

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

            // ── arriba: atrás (izq.) + acciones (der.) ──
            Row(Modifier.align(Alignment.TopStart).padding(start = 16.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                BackCircle(bs + 4.dp) { Playback.exitFullscreen(ctx) }
            }
            Row(
                Modifier.align(Alignment.TopEnd).padding(end = 16.dp, top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically
            ) {
                CircBtn(Icons.Rounded.Info, "Información", bs) { showInfo = true }
                if (!live) {
                    val dlUrl = cur?.urls?.getOrNull(Playback.curIndex)
                    if (dlUrl != null) CircBtn(Icons.Rounded.Download, "Descargar", bs) {
                        Dl.download(ctx, dlUrl, Playback.title)
                        Toast.makeText(ctx, "Descargando: " + Playback.title, Toast.LENGTH_SHORT).show()
                    }
                }
                if (Build.VERSION.SDK_INT >= 26 && !tv) CircBtn(Icons.Rounded.PictureInPictureAlt, "Imagen en imagen", bs) {
                    runCatching { (ctx as? Activity)?.enterPictureInPictureMode(PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).build()) }
                        .onFailure { Toast.makeText(ctx, "Imagen en imagen no disponible", Toast.LENGTH_SHORT).show() }
                }
                if (item != null) FavHeart(isFav, bs - 4.dp) { Store.toggleFav(item) }
                CircBtn(Icons.Rounded.Lock, "Bloquear controles", bs) { locked = true }
            }

            // ── título (arriba a la izquierda, junto a la barra de brillo) ──
            Column(Modifier.align(Alignment.TopStart).padding(start = 64.dp, top = 76.dp, end = 120.dp)) {
                Text(title, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Text(subtitle, color = Color(0xFFE6E6E6), fontSize = 15.sp)
                val desc = if (live) (epg ?: "") else Playback.plot
                if (desc.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(desc, color = Color(0xFFCCCCCC), fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 420.dp))
                }
            }

            // ── brillo (izq.) y volumen (der.), por encima de la fila de botones ──
            Column(Modifier.align(Alignment.CenterStart).padding(start = 8.dp, bottom = 80.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                VBar(bright, Modifier.height(96.dp), icon = { Icon(Icons.Rounded.BrightnessMedium, "Brillo", tint = Color(0xFF2C2C2E), modifier = Modifier.size(20.dp)) }) {
                    Playback.bright = it.coerceIn(0.02f, 1f); Playback.tick++
                }
                Spacer(Modifier.height(4.dp))
                if (Playback.bright < 0f) Text("AUTO", color = LRed, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                else Text("${(bright * 100).roundToInt()}%", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.focusBorder().clickable { Playback.bright = -1f; Playback.tick++ })
            }
            Column(Modifier.align(Alignment.CenterEnd).padding(end = 8.dp, bottom = 80.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                VBar(vol, Modifier.height(96.dp), icon = { Icon(Icons.Rounded.VolumeUp, "Volumen", tint = Color(0xFF2C2C2E), modifier = Modifier.size(20.dp)) }) {
                    vol = it
                    am.setStreamVolume(AudioManager.STREAM_MUSIC, (it * maxVol).roundToInt(), 0)
                    Playback.tick++
                }
            }

            // ── abajo: tres filas a todo el ancho ──
            LaunchedEffect(Unit) { if (tv) { delay(120); runCatching { playFocus.requestFocus() } } }
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val canSeek = e != null && (!live || timeshift)

                // fila 1: [tiempo · anterior · siguiente]  [−10 · play · +10]  [audio · ajustes · subtítulos · pantalla · volumen]
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(gap)) {
                        if (showBar) Text(fmtTime(pos) + " / " + fmtTime(dur), color = Color.White, fontSize = 13.sp, maxLines = 1, softWrap = false, modifier = Modifier.padding(end = 4.dp))
                        else Text("EN VIVO", color = LRed, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, modifier = Modifier.padding(end = 4.dp))
                        CircBtn(Icons.Rounded.SkipPrevious, if (live) "Canal anterior" else "Anterior", bs, ring = LRed) { miniSkip(ctx, -1) }
                        CircBtn(Icons.Rounded.SkipNext, if (live) "Canal siguiente" else "Siguiente", bs, ring = LRed) { miniSkip(ctx, 1) }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (compact) 14.dp else 20.dp)) {
                        CircBtn(Icons.Rounded.Replay10, "Retroceder", bs, enabled = canSeek) {
                            e?.seekTo((e.currentPosition - (if (live) 5_000L else 10_000L)).coerceAtLeast(0L))
                        }
                        CircBtn(
                            if (Playback.wantPlay) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Reproducir o pausar", ps,
                            ring = Color.Transparent, bg = LPlayBg, mod = Modifier.focusRequester(playFocus)
                        ) { e?.let { it.playWhenReady = !it.playWhenReady } }
                        CircBtn(Icons.Rounded.Forward10, "Adelantar", bs, enabled = canSeek) {
                            e?.let { p ->
                                val t = p.currentPosition + (if (live) 15_000L else 10_000L)
                                p.seekTo(if (p.duration > 0) t.coerceAtMost(p.duration) else t)
                            }
                        }
                    }
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(gap, Alignment.End)) {
                        if (!live) CircBtn(Icons.Rounded.Repeat, "Repetir", bs, ring = if (repeatOne) LRed else LRing) {
                            repeatOne = !repeatOne
                            e?.repeatMode = if (repeatOne) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
                        }
                        CircBtn(Icons.Rounded.MusicNote, "Audio", bs) { trackMode = "audio" }
                        CircBtn(Icons.Rounded.Tune, "Ajustes (incluye el formato de imagen)", bs) { trackMode = "settings" }
                        CircBtn(Icons.Rounded.ClosedCaption, "Subtítulos", bs) { trackMode = "subs" }
                        // pantalla completa: gira hacia la vista vertical con la lista de canales
                        CircBtn(Icons.Rounded.FullscreenExit, "Salir de pantalla completa", bs) { leaveFullscreen() }
                        Box {
                            CircBtn(if (muted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp, "Silenciar", bs) {
                                muted = !muted; e?.volume = if (muted) 0f else 1f
                            }
                            Text(
                                "${(vol * 100).roundToInt()}%", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-10).dp)
                            )
                        }
                    }
                }

                // fila 2: barra de progreso a lo ancho (VOD y en vivo con timeshift)
                if (showBar && e != null) {
                    Slider(
                        value = if (dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f,
                        onValueChange = { seeking = true; pos = (it * dur).toLong(); Playback.tick++ },
                        onValueChangeFinished = { e.seekTo(pos); seeking = false },
                        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = Color(0x55FFFFFF)),
                        modifier = Modifier.fillMaxWidth().height(28.dp)
                    )
                } else Spacer(Modifier.height(6.dp))

                // fila 3: datos reales a la izquierda, accesos a la derecha
                val info = listOf(resLabel, fpsLabel).filter { it.isNotEmpty() }.joinToString(" · ")
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (info.isNotEmpty()) InfoChip(info)
                        if (timeshift) InfoChip("Timeshift en reproducción")
                    }
                    if (live) Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (Playback.channels.isNotEmpty()) PillBtn(Icons.Rounded.FormatListBulleted, "Más canales") { Playback.chanList = true }
                        PillBtn(Icons.Rounded.Sensors, "Ir al directo", accent = true, enabled = timeshift) { e?.seekToDefaultPosition() }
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
