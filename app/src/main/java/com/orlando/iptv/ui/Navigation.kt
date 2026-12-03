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

enum class Section(val icon: String, val label: String) {
    LIVE("📺", "TV en vivo"), MOVIES("🎬", "Películas"), SERIES("🎞️", "Series"), DOWNLOADS("⬇️", "Descargas"), SETTINGS("⚙️", "Ajustes")
}

fun Section.kind() = when (this) { Section.MOVIES -> Kind.MOVIE; Section.SERIES -> Kind.SERIES; else -> Kind.LIVE }

data class Play(val urls: List<String>, val titles: List<String>, val index: Int, val item: Item?, val startMs: Long = 0, val live: Boolean = false)

@Composable
fun NavIcon(sec: Section, color: Color, dp: Dp = 24.dp) {
    Canvas(Modifier.size(dp)) {
        val u = this.size.minDimension / 24f
        val st = Stroke(width = 1.8f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun o(x: Float, y: Float) = Offset(x * u, y * u)
        when (sec) {
            Section.LIVE -> {
                drawRoundRect(color, o(3f, 5f), Size(18f * u, 12f * u), CornerRadius(2.5f * u), style = st)
                drawLine(color, o(9f, 20.5f), o(15f, 20.5f), st.width, StrokeCap.Round)
            }
            Section.MOVIES -> {
                drawRoundRect(color, o(3f, 4f), Size(18f * u, 16f * u), CornerRadius(3f * u), style = st)
                val p = Path().apply { moveTo(10f * u, 9f * u); lineTo(10f * u, 15f * u); lineTo(15.5f * u, 12f * u); close() }
                drawPath(p, color, style = st)
            }
            Section.SERIES -> {
                drawRoundRect(color, o(3f, 8f), Size(14f * u, 13f * u), CornerRadius(2.5f * u), style = st)
                drawLine(color, o(7f, 4.5f), o(20f, 4.5f), st.width, StrokeCap.Round)
                drawLine(color, o(20f, 4.5f), o(20f, 16f), st.width, StrokeCap.Round)
            }
            Section.DOWNLOADS -> {
                drawLine(color, o(12f, 4f), o(12f, 15f), st.width, StrokeCap.Round)
                drawLine(color, o(7.5f, 10.5f), o(12f, 15f), st.width, StrokeCap.Round)
                drawLine(color, o(16.5f, 10.5f), o(12f, 15f), st.width, StrokeCap.Round)
                drawLine(color, o(5f, 20f), o(19f, 20f), st.width, StrokeCap.Round)
            }
            Section.SETTINGS -> {
                drawLine(color, o(4f, 8f), o(20f, 8f), st.width, StrokeCap.Round)
                drawLine(color, o(4f, 16f), o(20f, 16f), st.width, StrokeCap.Round)
                drawCircle(Color.Black, 2.7f * u, o(9f, 8f))
                drawCircle(color, 2.7f * u, o(9f, 8f), style = st)
                drawCircle(Color.Black, 2.7f * u, o(15f, 16f))
                drawCircle(color, 2.7f * u, o(15f, 16f), style = st)
            }
        }
    }
}

@Composable
fun FloatingNav(sections: List<Section>, sel: Section, onSearch: (() -> Unit)?, onSel: (Section) -> Unit) {
    val expanded = Nav.navExpanded
    val screenW = LocalConfiguration.current.screenWidthDp
    val fullW = sections.size * 52 + 16
    val target = if (expanded) ((screenW - fullW) / 2).coerceAtLeast(8) else 16
    val start by animateDpAsState(target.dp, label = "navStart")
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomStart) {
        val showSearch = onSearch != null && !Nav.searching &&
            (sel == Section.LIVE || sel == Section.MOVIES || sel == Section.SERIES)
        if (showSearch) {
            Box(Modifier.navigationBarsPadding().padding(start = 16.dp, bottom = 82.dp)) {
                CircBtn(Icons.Rounded.RiSearch, "Buscar", 48.dp, ring = Color(0xFF351215), bg = Color(0xEE0A0A0A)) { onSearch?.invoke() }
            }
        }
        Row(
            Modifier.padding(start = start, bottom = 12.dp).navigationBarsPadding()
                .clip(RoundedCornerShape(36.dp)).background(Color(0xEE0A0A0A)).border(1.dp, Color(0xFF351215), RoundedCornerShape(36.dp)).padding(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            sections.forEach { t ->
                AnimatedVisibility(
                    visible = expanded || t == sel,
                    enter = expandHorizontally() + fadeIn(),
                    exit = shrinkHorizontally() + fadeOut()
                ) {
                    val on = t == sel
                    Box(
                        Modifier.width(52.dp).clip(RoundedCornerShape(28.dp)).background(if (on) Color(0xFF341216) else Color.Transparent)
                            .focusBorder().clickable { if (!expanded) Nav.navExpanded = true else onSel(t) }.padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) { NavIcon(t, if (on) Color.White else Color(0xFF8A8A8A)) }
                }
            }
        }
    }
}
