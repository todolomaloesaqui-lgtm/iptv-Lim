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
fun SettingHeader(t: String) {
    Text(t.uppercase(), color = ORANGE, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.padding(top = 26.dp, bottom = 8.dp))
}

@Composable
fun SettingSwitch(label: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Color.White, modifier = Modifier.weight(1f))
        Switch(checked = on, onCheckedChange = onChange)
    }
}

@Composable
fun OptChip(label: String, on: Boolean, onClick: () -> Unit) {
    Text(
        label, color = if (on) Color.White else GRAY, fontSize = 13.sp,
        modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(if (on) BLUE else Color(0xFF140707)).focusBorder().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp)
    )
}

@Composable
fun SettingsScreen(onRefresh: () -> Unit, onLogout: () -> Unit) {
    val ctx = LocalContext.current
    var buf by remember { mutableStateOf(Store.bufferSec()) }
    var ref by remember { mutableStateOf(Store.refreshHours()) }
    var auto by remember { mutableStateOf(Store.autoDlNext()) }
    var wifi by remember { mutableStateOf(Store.wifiOnly()) }
    var bg by remember { mutableStateOf(Store.bgPlay()) }
    var pip by remember { mutableStateOf(Store.pipOnLeave()) }
    var swUp by remember { mutableStateOf(Store.swipeUpNext()) }
    var aud by remember { mutableStateOf(Store.audioLang()) }
    var sub by remember { mutableStateOf(Store.subLang()) }
    var fmt by remember { mutableStateOf(Playback.resize) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("Ajustes", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)

        SettingHeader("Reproducción")
        Text("Tiempo de búfer: " + (if (buf == 0) "automático" else "$buf s"), color = Color.White)
        Slider(
            value = buf.toFloat(), onValueChange = { buf = (it / 10f).roundToInt() * 10 }, valueRange = 0f..180f, steps = 17,
            onValueChangeFinished = { Store.setBufferSec(buf); Playback.rebuildIfIdle() }
        )
        Text("Se aplica al iniciar el siguiente contenido.", color = GRAY, fontSize = 12.sp)
        Spacer(Modifier.height(12.dp))
        Text("Idioma de audio", color = Color.White)
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Español" to "es", "Inglés" to "en", "Original" to "").forEach { (n, v) ->
                OptChip(n, aud == v) { aud = v; Store.setAudioLang(v); Playback.applyTrackPrefs() }
            }
        }
        Text("Subtítulos", color = Color.White)
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Español" to "es", "Inglés" to "en", "Ninguno" to "").forEach { (n, v) ->
                OptChip(n, sub == v) { sub = v; Store.setSubLang(v); Playback.applyTrackPrefs() }
            }
        }
        Text("Formato en pantalla completa", color = Color.White)
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (i in RESIZE_LABELS.indices) {
                val n: String = RESIZE_LABELS[i]
                OptChip(n, fmt == i) {
                    fmt = i
                    Playback.resize = i
                    Store.setResizeMode(i)
                }
            }
        }
        SettingSwitch("Seguir reproduciendo en segundo plano", bg) { bg = it; Store.setBgPlay(it) }
        SettingSwitch("Imagen en imagen al salir de la app", pip) { pip = it; Store.setPipOnLeave(it) }
        SettingSwitch("Deslizar hacia arriba = siguiente canal", swUp) { swUp = it; Store.setSwipeUpNext(it) }

        SettingHeader("Descargas")
        SettingSwitch("Descargar el siguiente episodio automáticamente", auto) { auto = it; Store.setAutoDlNext(it) }
        SettingSwitch("Descargar solo con Wi-Fi", wifi) { wifi = it; Store.setWifiOnly(it); Dl.applyRequirements(ctx) }
        OutlinedButton(onClick = {
            Dl.removeAll(ctx)
            Toast.makeText(ctx, "Descargas borradas", Toast.LENGTH_SHORT).show()
        }) { Text("Borrar todas las descargas") }

        SettingHeader("Lista y contenido")
        Text("Actualizar la lista automáticamente", color = Color.White)
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Nunca" to 0, "1 h" to 1, "6 h" to 6, "12 h" to 12, "24 h" to 24, "48 h" to 48).forEach { (n, v) ->
                OptChip(n, ref == v) { ref = v; Store.setRefreshHours(v) }
            }
        }
        Spacer(Modifier.height(8.dp))
        Button(onClick = {
            onRefresh()
            Toast.makeText(ctx, "Actualizando contenido…", Toast.LENGTH_SHORT).show()
        }) { Text("Actualizar contenido ahora") }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = {
            Store.unhide("")
            Toast.makeText(ctx, "Categorías restauradas", Toast.LENGTH_SHORT).show()
        }) { Text("Mostrar categorías ocultas") }

        SettingHeader("Controles del mando")
        listOf(
            "OK / A" to "Mostrar controles",
            "↑ ↓ (en vivo)" to "Canal siguiente / anterior",
            "← → (en vivo)" to "Abrir la lista de canales",
            "← → (películas)" to "Retroceder / adelantar 10 s (mantén pulsado para acelerar)",
            "0 – 9 (en vivo)" to "Ir a un canal por su número",
            "⏯  ⏭  ⏮  CH +/−" to "Teclas multimedia del mando",
            "Atrás / B" to "Salir o cerrar",
            "X · L1 / R1 · Start" to "Gamepad: formato de imagen · anterior / siguiente · pausa"
        ).forEach { (k, v) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                Text(k, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(150.dp))
                Text(v, color = GRAY, fontSize = 13.sp, modifier = Modifier.weight(1f))
            }
        }

        SettingHeader("Cuenta")
        Button(onClick = onLogout) { Text("Cerrar sesión") }
        Spacer(Modifier.height(16.dp))
        Text("$APP_NAME 1.2.2", color = GRAY, fontSize = 12.sp)
        Spacer(Modifier.height(100.dp))
    }
}
