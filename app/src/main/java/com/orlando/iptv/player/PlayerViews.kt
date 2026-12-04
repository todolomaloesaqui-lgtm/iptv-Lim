package com.orlando.iptv

import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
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
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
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
fun PlayerSurface(modifier: Modifier, controller: Boolean = false, swipe: Boolean = false, fullscreen: Boolean = false, screenRatio: Float = 0f) {
    val ctx = LocalContext.current
    val e = Playback.exo ?: Playback.player(ctx)
    AndroidView(
        factory = { c -> PlayerView(c).apply { player = e; useController = false; keepScreenOn = true } },
        update = {
            it.useController = false
            it.player = e
            val vr = Playback.videoRatio
            val sr = if (screenRatio > 0f) screenRatio else 1.78f
            it.resizeMode = if (!fullscreen) AspectRatioFrameLayout.RESIZE_MODE_FIT else when (Playback.resize) {
                1 -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                2 -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                3 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                else -> if (vr > 0f && Math.abs(vr / sr - 1f) < 0.25f) AspectRatioFrameLayout.RESIZE_MODE_ZOOM else AspectRatioFrameLayout.RESIZE_MODE_FIT
            }
        },
        modifier = modifier
    )
}

@Composable
fun BoxScope.VideoOverlays() {
    val b = Playback.banner
    LaunchedEffect(b) { if (b.isNotEmpty()) { delay(2500); Playback.banner = "" } }
    if (b.isNotEmpty()) {
        Text(b, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 20.dp).background(Color(0x99000000), RoundedCornerShape(12.dp)).padding(horizontal = 14.dp, vertical = 6.dp))
    }
    val np = Playback.nextPrompt
    val pctx = LocalContext.current
    LaunchedEffect(np) { if (np != null) { delay(15000); if (Playback.nextPrompt == np) Playback.nextPrompt = null } }
    if (np != null) {
        Column(
            Modifier.align(Alignment.TopStart).padding(12.dp).background(Color(0xCC000000), RoundedCornerShape(14.dp))
                .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(14.dp)).padding(12.dp)
        ) {
            Text("¿Descargar el siguiente episodio?", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(np.title, color = GRAY, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 240.dp))
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassButton("Sí, descargar", compact = true) { Playback.downloadNext(pctx) }
                GlassButton("No", compact = true) { Playback.nextPrompt = null }
                GlassButton("Siempre", compact = true) { Store.setAutoDlNext(true); Playback.downloadNext(pctx) }
            }
        }
    }
    val n = Playback.note
    if (n.isNotEmpty()) {
        Text(n, color = Color(0xFFE50914), fontSize = 12.sp,
            modifier = Modifier.align(Alignment.BottomStart).padding(8.dp).background(Color(0xAA000000), RoundedCornerShape(6.dp)).padding(6.dp))
    }
}

@Composable
fun VideoArea(onCollapse: () -> Unit) {
    Box(Modifier.fillMaxWidth().background(Color.Black).zIndex(if (Playback.rotDir == -1) 1f else 0f), Alignment.Center) {
        Box(
            Modifier.widthIn(max = 680.dp).fillMaxWidth().aspectRatio(16f / 9f).graphicsLayer {
                if (Playback.rotDir == -1) {
                    val r = Playback.rot
                    rotationZ = -90f * r
                    val k = 1f + 0.8f * r
                    scaleX = k; scaleY = k
                    alpha = 1f - ((r - 0.65f) / 0.35f).coerceIn(0f, 1f)
                }
            }
        ) {
            PlayerSurface(Modifier.fillMaxSize())
            PlayerControls(full = false, onClose = { Playback.stop() }, onCollapse = onCollapse)
            VideoOverlays()
        }
    }
}

@Composable
fun ChannelPanel(modifier: Modifier) {
    val ctx = LocalContext.current
    val list = Playback.channels
    val curId = Playback.current?.item?.id
    val idx = list.indexOfFirst { it.id == curId }
    val state = rememberLazyListState(initialFirstVisibleItemIndex = (idx - 2).coerceAtLeast(0))
    val focusCur = remember { FocusRequester() }
    // con mando: ocultar los controles (para que el foco quede solo en la lista) y enfocar el canal actual
    LaunchedEffect(Unit) {
        Playback.ctrl = false
        if (AppState.keyNav) { delay(150); runCatching { focusCur.requestFocus() } }
    }
    Column(modifier.fillMaxHeight().width(300.dp).background(Color(0xF2000000))) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Canales", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            TextButton(onClick = { Playback.chanList = false }) { Text("✕", color = GRAY) }
        }
        LazyColumn(state = state) {
            itemsIndexed(list) { i, c ->
                val on = c.id == curId
                Row(
                    Modifier.fillMaxWidth().background(if (on) Color(0xFF2A1013) else Color.Transparent)
                        .then(if (on) Modifier.focusRequester(focusCur) else Modifier).focusBorder().clickable { Playback.selectChannel(ctx, c) }.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${i + 1}", color = GRAY, fontSize = 12.sp, modifier = Modifier.width(30.dp))
                    AsyncImage(model = c.img, contentDescription = null, contentScale = ContentScale.Fit,
                        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).background(CARD))
                    Spacer(Modifier.width(10.dp))
                    Text(c.name.uppercase(), color = if (on) ORANGE else Color.White, fontSize = 14.sp,
                        fontWeight = if (on) FontWeight.Bold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
fun FullscreenView() {
    val cur = Playback.current
    val live = cur != null && cur.live
    val out = Playback.minimizing
    var entered by remember { mutableStateOf(Playback.rotDir == -1) }
    LaunchedEffect(Unit) { entered = true }
    // si venimos del giro de la vista vertical, esta vista termina de girar hasta quedar derecha
    val spinIn = remember { Animatable(if (Playback.rotDir == -1) 1f else 0f) }
    LaunchedEffect(Unit) { if (spinIn.value > 0f) spinIn.animateTo(0f, tween(380, easing = FastOutSlowInEasing)) }
    // t: 0 = tamaño mini, 1 = pantalla completa
    val t by animateFloatAsState(if (entered && !out) 1f else 0f, tween(300), label = "fsAnim")
    LaunchedEffect(out) { if (out) { delay(310); Playback.collapse() } }
    BoxWithConstraints(Modifier.fillMaxSize().background(BG)) {
        val ratio = maxWidth.value / maxHeight.value.coerceAtLeast(1f)
        val minK = (maxHeight.value / maxWidth.value.coerceAtLeast(1f)).coerceIn(0.2f, 1f) * 0.92f
        val f = 0.3f + 0.7f * t
        Box(
            Modifier.align(Alignment.BottomEnd).fillMaxWidth(f).fillMaxHeight(f)
                .graphicsLayer {
                    val ex = if (Playback.rotDir == 1) Playback.rot else 0f
                    val si = spinIn.value
                    val x = ex + si
                    if (x > 0f) {
                        rotationZ = 90f * x
                        val k = 1f - (1f - minK) * x
                        scaleX = k; scaleY = k
                        alpha = if (ex > 0f) 1f - ((ex - 0.65f) / 0.35f).coerceIn(0f, 1f) else 1f - si
                    }
                }
                .clip(RoundedCornerShape((16f * (1f - t)).dp)).background(Color.Black)
        ) {
            PlayerSurface(Modifier.fillMaxSize(), fullscreen = true, screenRatio = ratio)
            LumioFullscreenControls()
            VideoOverlays()
            if (live && Playback.chanList) ChannelPanel(Modifier.align(Alignment.CenterEnd))
        }
    }
}
