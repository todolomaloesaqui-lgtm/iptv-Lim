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

fun miniSkip(ctx: android.content.Context, d: Int) {
    val e = Playback.exo ?: return
    val cur = Playback.current ?: return
    if (cur.live) Playback.zap(ctx, d)
    else if (d > 0 && e.hasNextMediaItem()) e.seekToNextMediaItem()
    else if (d < 0 && e.hasPreviousMediaItem()) e.seekToPreviousMediaItem()
    else e.seekTo((e.currentPosition + d * 10_000L).coerceAtLeast(0L))
}

@Composable
fun MiniBtn(label: String, big: Boolean = false, onClick: () -> Unit) {
    Box(Modifier.size(if (big) 46.dp else 38.dp).clip(CircleShape).background(Color(0x77000000)).focusBorder().clickable(onClick = onClick), Alignment.Center) {
        Text(label, color = Color.White, fontSize = if (big) 22.sp else 17.sp)
    }
}

@Composable
fun MiniPlayer(onExpand: () -> Unit) {
    val e = Playback.exo ?: return
    val ctx = LocalContext.current
    val cfg = LocalConfiguration.current
    val d = LocalDensity.current.density
    val sw = cfg.screenWidthDp * d
    val sh = cfg.screenHeightDp * d
    val minW = 160f
    val maxW = minOf(380f, cfg.screenWidthDp - 16f).coerceAtLeast(minW)
    var wDp by remember { mutableStateOf((Nav.miniW ?: 240f).coerceIn(minW, maxW)) }
    val mw = wDp * d
    val mh = mw * 9f / 16f
    var pos by remember { mutableStateOf(Nav.miniPos ?: Offset(sw - mw - 16f * d, sh - mh - 96f * d)) }
    val vis = remember { MutableTransitionState(false).apply { targetState = true } }
    var show by remember { mutableStateOf(true) }
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(show, tick) { if (show) { delay(3000); show = false } }
    val px = pos.x.coerceIn(0f, (sw - mw).coerceAtLeast(0f))
    val py = pos.y.coerceIn(0f, (sh - mh).coerceAtLeast(0f))
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visibleState = vis,
            modifier = Modifier.offset { IntOffset(px.roundToInt(), py.roundToInt()) }.pointerInput(sw, sh, maxW) {
                // un dedo = mover, dos dedos = agrandar o achicar
                detectTransformGestures { _, pan, zoom, _ ->
                    val nw = (wDp * zoom).coerceIn(minW, maxW)
                    val nmw = nw * d
                    val nmh = nmw * 9f / 16f
                    wDp = nw
                    pos = Offset(
                        (pos.x + pan.x).coerceIn(0f, (sw - nmw).coerceAtLeast(0f)),
                        (pos.y + pan.y).coerceIn(0f, (sh - nmh).coerceAtLeast(0f))
                    )
                    Nav.miniW = nw
                    Nav.miniPos = pos
                    if (zoom != 1f) tick++
                }
            },
            enter = fadeIn() + scaleIn(initialScale = 0.5f, transformOrigin = TransformOrigin(1f, 1f))
        ) {
            Box(
                Modifier.width(wDp.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(14.dp)).background(Color.Black)
                    .border(1.dp, Color(0xFF351215), RoundedCornerShape(14.dp))
            ) {
                PlayerSurface(Modifier.fillMaxSize(), controller = false)
                Box(Modifier.fillMaxSize().focusBorder().clickable { if (!show) show = true else onExpand() })
                AnimatedVisibility(visible = show, modifier = Modifier.fillMaxSize(), enter = fadeIn(), exit = fadeOut()) {
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x88000000), Color(0x33000000), Color(0xCC000000))))) {
                        Row(Modifier.align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            CircBtn(Icons.Rounded.RiPrev, "Anterior", 30.dp, ring = LRed) { tick++; miniSkip(ctx, -1) }
                            CircBtn(
                                if (Playback.playing) Icons.Rounded.RiPause else Icons.Rounded.RiPlay, "Reproducir o pausar", 42.dp,
                                ring = Color.Transparent, bg = LPlayBg
                            ) { tick++; e.playWhenReady = !e.playWhenReady }
                            CircBtn(Icons.Rounded.RiNext, "Siguiente", 30.dp, ring = LRed) { tick++; miniSkip(ctx, 1) }
                        }
                        Box(Modifier.align(Alignment.TopEnd).padding(6.dp)) {
                            CircBtn(Icons.Rounded.RiClose, "Cerrar", 26.dp) { Playback.stop() }
                        }
                        Text(
                            Playback.title, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GenericExpanded() {
    Column(Modifier.fillMaxSize()) {
        VideoArea(onCollapse = { Playback.collapse() })
        Column(Modifier.padding(16.dp)) {
            Text(Playback.title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(16.dp))
            OutlinedButton(onClick = { Playback.stop() }) { Text("Cerrar reproducción") }
        }
    }
}
