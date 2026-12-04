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
fun App() {
    val ctx = LocalContext.current
    val act = ctx as? Activity
    val cfg = LocalConfiguration.current
    val tv = (cfg.uiMode and Configuration.UI_MODE_TYPE_MASK) == Configuration.UI_MODE_TYPE_TELEVISION
    val landscape = cfg.screenWidthDp > cfg.screenHeightDp
    // modo "TV": TV real o celular en horizontal
    val tvLayout = tv || (landscape && cfg.screenWidthDp >= 560)
    val wide = tvLayout || cfg.screenWidthDp >= 840
    // películas y series en horizontal en un celular pequeño: pantalla completa automática (en vivo usa el diseño dividido)
    val landscapePhone = !tv && landscape && cfg.screenWidthDp < 840 && Playback.current?.live != true
    var src by remember { mutableStateOf(Store.loadSource()) }
    var detail by remember { mutableStateOf<Item?>(null) }
    var multi by remember { mutableStateOf(false) }
    val cur = Playback.current
    val fsNow = cur != null && (Playback.fs || (landscapePhone && Playback.expanded))
    SideEffect { Playback.src = src; AppState.fsNow = fsNow; AppState.multi = multi }
    LaunchedEffect(cur != null) { if (cur != null) while (true) { delay(5000); Playback.saveHist() } }
    LaunchedEffect(Playback.fs) {
        if (Playback.fs) {
            Playback.cancelPortraitLock()
            act?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else if (!Playback.toPortrait) {
            act?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }
    val immersive = fsNow || (tvLayout && landscape)
    LaunchedEffect(fsNow, immersive) {
        val w = act?.window
        if (w != null) {
            WindowCompat.setDecorFitsSystemWindows(w, !fsNow)
            val ctl = WindowCompat.getInsetsController(w, w.decorView)
            if (immersive) {
                ctl.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                ctl.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                ctl.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }
    val playerUi = cur != null && (Playback.expanded || fsNow)
    LaunchedEffect(Playback.bright, playerUi) {
        val w = act?.window
        if (w != null) w.attributes = w.attributes.apply {
            screenBrightness = if (playerUi && Playback.bright >= 0f) Playback.bright else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        }
    }
    BackHandler(enabled = Playback.chanList || Playback.fs || Playback.expanded || detail != null || multi) {
        if (Playback.chanList) Playback.chanList = false
        else if (Playback.fs) Playback.fs = false
        else if (Playback.expanded) Playback.collapse()
        else if (detail != null) detail = null
        else multi = false
    }
    CompositionLocalProvider(LocalWide provides wide, LocalTv provides tvLayout) {
        Surface(Modifier.fillMaxSize(), color = BG, contentColor = Color.White) {
            val s = src
            val d = detail
            val vodMedia = if (cur != null && Playback.expanded && !cur.live) cur.item else null
            val dm = vodMedia ?: d
            val liveOpen = cur != null && cur.live && Playback.expanded
            Box(Modifier.fillMaxSize()) {
                if (s == null) {
                    Login { src = it }
                } else if (cur != null && (AppState.inPip || fsNow)) {
                    if (AppState.inPip) PlayerSurface(Modifier.fillMaxSize().background(Color.Black), controller = false) else FullscreenView()
                } else if (multi) {
                    Multiview(s) { multi = false }
                } else if (dm != null && !liveOpen) {
                    DetailScreen(s, dm) { if (Playback.expanded) Playback.collapse() else detail = null }
                } else if (cur != null && Playback.expanded && !cur.live) {
                    GenericExpanded()
                } else {
                    key(s) { Home(
                        s,
                        { i -> if (i.kind == Kind.LIVE) Playback.start(ctx, Play(listOf(s.url(i)), listOf(i.name), 0, i, live = true)) else detail = i },
                        { Playback.start(ctx, it) },
                        { Playback.stop(); multi = true },
                        { Playback.stop(); Store.clearApiCache(); Nav.reset(); src = Store.loadSource() }
                    ) { Playback.stop(); Store.logout(); Nav.reset(); src = null } }
                }
                if (s != null && cur != null && !Playback.expanded && !AppState.inPip && !fsNow && !multi) {
                    MiniPlayer { if (cur.live) detail = null; Playback.expanded = true }
                }
            }
        }
    }
}
