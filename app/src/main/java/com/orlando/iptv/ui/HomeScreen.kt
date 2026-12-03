package com.orlando.iptv

import androidx.compose.foundation.layout.displayCutoutPadding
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
fun Home(src: Source, onOpen: (Item) -> Unit, onPlay: (Play) -> Unit, onMulti: () -> Unit, onRefresh: () -> Unit, onLogout: () -> Unit) {
    val hasSeries by produceState(src !is M3u, src) {
        value = withContext(Dispatchers.IO) { runCatching { (src as? M3u)?.hasSeries() ?: true }.getOrDefault(false) }
    }
    val sections = Section.values().filter { hasSeries || it != Section.SERIES }
    val liveOpen = Playback.expanded && Playback.current?.live == true
    BackHandler(enabled = Nav.searching) { Nav.searching = false }
    LaunchedEffect(Playback.expanded, Playback.current) {
        if (Playback.expanded && Playback.current?.live == true) { Nav.sec = Section.LIVE; Nav.searching = false }
    }
    val content: @Composable () -> Unit = {
        if (Nav.searching) Search(src, onOpen) { Nav.searching = false }
        else when (Nav.sec) {
            Section.LIVE -> LiveScreen(src, onMulti)
            Section.DOWNLOADS -> Downloads(onPlay)
            Section.SETTINGS -> SettingsScreen(onRefresh, onLogout)
            else -> Shelf(src, Nav.sec.kind(), onOpen, onPlay) { Nav.searching = true }
        }
    }
    if (LocalTv.current) {
        Row(Modifier.fillMaxSize().displayCutoutPadding()) {
            TvSidebar(
                sections, Nav.sec,
                onSearch = {
                    if (Nav.sec == Section.LIVE) { Nav.liveSearch = !Nav.liveSearch; if (!Nav.liveSearch) Nav.liveQuery = "" }
                    else Nav.searching = true
                }
            ) { Nav.sec = it; Nav.searching = false }
            Box(Modifier.weight(1f)) { content() }
        }
    } else if (LocalWide.current) {
        Row(Modifier.fillMaxSize()) {
            NavigationRail(containerColor = Color(0xFF000000)) {
                Spacer(Modifier.height(24.dp))
                sections.forEach { t ->
                    NavigationRailItem(selected = Nav.sec == t, onClick = { Nav.sec = t; Nav.searching = false }, icon = { NavIcon(t, Color.White) }, label = { Text(t.label) })
                }
            }
            Box(Modifier.weight(1f)) { content() }
        }
    } else {
        val conn = remember {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    if (available.y > 2f) { if (!Nav.navExpanded) Nav.navExpanded = true }
                    else if (available.y < -2f) { if (Nav.navExpanded) Nav.navExpanded = false }
                    return Offset.Zero
                }
            }
        }
        var acc by remember { mutableStateOf(0f) }
        Box(
            Modifier.fillMaxSize().nestedScroll(conn).pointerInput(Nav.sec, liveOpen, Nav.searching, sections.size) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (!liveOpen && !Nav.searching) {
                            val i = sections.indexOf(Nav.sec)
                            if (acc < -100f && i in 0 until sections.size - 1) Nav.sec = sections[i + 1]
                            else if (acc > 100f && i > 0) Nav.sec = sections[i - 1]
                        }
                        acc = 0f
                    },
                    onDragCancel = { acc = 0f }
                ) { _, dx -> acc += dx }
            }
        ) {
            content()
            if (!liveOpen) FloatingNav(
                sections, Nav.sec,
                onSearch = {
                    if (Nav.sec == Section.LIVE) { Nav.liveSearch = !Nav.liveSearch; if (!Nav.liveSearch) Nav.liveQuery = "" }
                    else Nav.searching = true
                }
            ) { Nav.sec = it; Nav.searching = false }
        }
    }
}
