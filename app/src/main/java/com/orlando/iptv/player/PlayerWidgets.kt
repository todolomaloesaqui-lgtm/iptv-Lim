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

fun fmtTime(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    val h = s / 3600
    val mi = (s % 3600) / 60
    val ss = s % 60
    return if (h > 0) "%d:%02d:%02d".format(h, mi, ss) else "%d:%02d".format(mi, ss)
}

enum class Ic { PREV, NEXT, PLAY, PAUSE, CLOSE, FULL, FULL_EXIT, SUN, VOL, DOWNLOAD }

@Composable
fun LineIcon(ic: Ic, color: Color = Color.White, dp: Dp = 26.dp) {
    Canvas(Modifier.size(dp)) {
        val u = this.size.minDimension / 24f
        val w = 2f * u
        val st = Stroke(width = w, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun o(x: Float, y: Float) = Offset(x * u, y * u)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) = drawLine(color, o(x1, y1), o(x2, y2), w, StrokeCap.Round)
        fun pg(vararg p: Float) {
            val path = Path().apply {
                moveTo(p[0] * u, p[1] * u)
                var i = 2
                while (i < p.size) { lineTo(p[i] * u, p[i + 1] * u); i += 2 }
                close()
            }
            drawPath(path, color, style = st)
        }
        fun pl(vararg p: Float) {
            val path = Path().apply {
                moveTo(p[0] * u, p[1] * u)
                var i = 2
                while (i < p.size) { lineTo(p[i] * u, p[i + 1] * u); i += 2 }
            }
            drawPath(path, color, style = st)
        }
        when (ic) {
            Ic.PLAY -> pg(8f, 5f, 19f, 12f, 8f, 19f)
            Ic.PAUSE -> { line(8f, 5f, 8f, 19f); line(16f, 5f, 16f, 19f) }
            Ic.PREV -> { line(6f, 5f, 6f, 19f); pg(19f, 5f, 9f, 12f, 19f, 19f) }
            Ic.NEXT -> { line(18f, 5f, 18f, 19f); pg(5f, 5f, 15f, 12f, 5f, 19f) }
            Ic.CLOSE -> { line(6f, 6f, 18f, 18f); line(18f, 6f, 6f, 18f) }
            Ic.FULL -> { pl(4f, 9f, 4f, 4f, 9f, 4f); pl(15f, 4f, 20f, 4f, 20f, 9f); pl(4f, 15f, 4f, 20f, 9f, 20f); pl(20f, 15f, 20f, 20f, 15f, 20f) }
            Ic.FULL_EXIT -> { pl(9f, 4f, 9f, 9f, 4f, 9f); pl(15f, 4f, 15f, 9f, 20f, 9f); pl(4f, 15f, 9f, 15f, 9f, 20f); pl(20f, 15f, 15f, 15f, 15f, 20f) }
            Ic.SUN -> {
                drawCircle(color, 4f * u, o(12f, 12f), style = st)
                for (k in 0 until 8) {
                    val a = Math.toRadians(k * 45.0)
                    val c = Math.cos(a).toFloat()
                    val s = Math.sin(a).toFloat()
                    line(12f + 7f * c, 12f + 7f * s, 12f + 9.5f * c, 12f + 9.5f * s)
                }
            }
            Ic.VOL -> {
                pg(4f, 10f, 8f, 10f, 13f, 6f, 13f, 18f, 8f, 14f, 4f, 14f)
                drawArc(color, -45f, 90f, false, o(9f, 8f), Size(8f * u, 8f * u), style = st)
                drawArc(color, -45f, 90f, false, o(6f, 5f), Size(14f * u, 14f * u), style = st)
            }
            Ic.DOWNLOAD -> { line(12f, 4f, 12f, 15f); pl(7.5f, 10.5f, 12f, 15f, 16.5f, 10.5f); line(5f, 20f, 19f, 20f) }
        }
    }
}

@Composable
fun IconTap(ic: Ic, dp: Dp = 40.dp, onClick: () -> Unit) {
    Box(Modifier.size(dp).clip(CircleShape).focusBorder().clickable(onClick = onClick), Alignment.Center) { LineIcon(ic, Color.White, dp * 0.62f) }
}

@Composable
fun CtlChip(label: String, onClick: () -> Unit) {
    Text(
        label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(horizontal = 3.dp).clip(RoundedCornerShape(16.dp)).background(Color(0x66000000))
            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(16.dp)).focusBorder().clickable { Playback.tick++; onClick() }.padding(horizontal = 10.dp, vertical = 6.dp)
    )
}

@Composable
fun VBar(frac: Float, modifier: Modifier, onChange: (Float) -> Unit) {
    Box(
        modifier.width(34.dp)
            .pointerInput(Unit) { detectTapGestures { o -> onChange(1f - (o.y / size.height).coerceIn(0f, 1f)) } }
            .pointerInput(Unit) { detectVerticalDragGestures { change, _ -> onChange(1f - (change.position.y / size.height).coerceIn(0f, 1f)) } },
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(Modifier.width(6.dp).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(Color(0x55FFFFFF)))
        Box(Modifier.width(6.dp).fillMaxHeight(frac.coerceIn(0f, 1f)).clip(RoundedCornerShape(3.dp)).background(Color.White))
    }
}
