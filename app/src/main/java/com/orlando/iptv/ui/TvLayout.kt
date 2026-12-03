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


// ─────────────────────────────────────────────────────────────────────────────
// Diseño estilo Android TV para celulares en horizontal (y TV reales):
// barra lateral de iconos + contenido; en TV en vivo, lista de canales a la izquierda
// y video con guía a la derecha.
// ─────────────────────────────────────────────────────────────────────────────

/** Etiquetas cortas para que quepan bajo el icono de la barra lateral. */
val Section.short: String
    get() = when (this) {
        Section.LIVE -> "TV"
        Section.MOVIES -> "Cine"
        Section.SERIES -> "Series"
        Section.DOWNLOADS -> "Descargas"
        Section.SETTINGS -> "Ajustes"
    }

@Composable
private fun TvNavItem(label: String, on: Boolean, onClick: () -> Unit, icon: @Composable (Color) -> Unit) {
    val c = if (on) Color.White else Color(0xFF8A8A8A)
    Column(
        Modifier.width(60.dp).clip(RoundedCornerShape(12.dp)).background(if (on) Color(0xFF341216) else Color.Transparent)
            .focusBorder(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        icon(c)
        Text(label, color = c, fontSize = 9.sp, maxLines = 1, modifier = Modifier.padding(top = 2.dp))
    }
}

/** Barra lateral compacta: cabe en pantallas de ~360 dp de alto y se desplaza si hace falta. */
@Composable
fun TvSidebar(sections: List<Section>, sel: Section, onSearch: () -> Unit, onSel: (Section) -> Unit) {
    Column(
        Modifier.fillMaxHeight().width(72.dp).background(Color(0xFF050505)).verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (sel != Section.DOWNLOADS && sel != Section.SETTINGS) {
            TvNavItem("Buscar", false, onSearch) { c -> Icon(Icons.Rounded.RiSearch, "Buscar", tint = c, modifier = Modifier.size(24.dp)) }
        }
        sections.forEach { t -> TvNavItem(t.short, t == sel, { onSel(t) }) { c -> NavIcon(t, c) } }
    }
}

/** TV en vivo en horizontal: canales a la izquierda; video, datos del canal y guía a la derecha. */
@Composable
fun TvLivePane(
    src: Source, s: Item, sh: List<Item>?, catName: String,
    onShowCats: () -> Unit, onMulti: () -> Unit, play: (Item) -> Unit
) {
    val ctx = LocalContext.current
    Row(Modifier.fillMaxSize()) {
        Column(Modifier.weight(0.5f).fillMaxHeight()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                RoundBtn("☰") { onShowCats() }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(catName, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${sh?.size ?: 0} canales", color = GRAY, fontSize = 11.sp)
                }
                RoundBtn("⇅") { Nav.liveAz = !Nav.liveAz }
                if (Store.mv.isNotEmpty()) { Spacer(Modifier.width(8.dp)); RoundBtn("▦") { onMulti() } }
            }
            when {
                sh == null -> Box(Modifier.fillMaxWidth().weight(1f), Alignment.Center) { CircularProgressIndicator(color = ORANGE) }
                sh.isEmpty() -> Text("No hay canales.", color = GRAY, modifier = Modifier.padding(16.dp))
                else -> LazyColumn(Modifier.fillMaxWidth().weight(1f), state = Nav.listState("LIVE")) {
                    itemsIndexed(sh) { _, c -> ChannelCompact(c, c.id == s.id) { play(c) } }
                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
        Column(Modifier.weight(0.5f).fillMaxHeight()) {
            VideoArea(onCollapse = { Playback.collapse(); Nav.guide = false })
            val num = (sh?.indexOfFirst { it.id == s.id } ?: -1) + 1
            Row(Modifier.fillMaxWidth().background(Color(0xFF140707)).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (num > 0) {
                    Box(Modifier.background(ORANGE, RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 2.dp)) {
                        Text("$num", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                    Spacer(Modifier.width(10.dp))
                }
                Text(s.name.uppercase(), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text(
                    "＋▦", color = GRAY, fontSize = 15.sp,
                    modifier = Modifier.focusBorder().clickable {
                        val msg = when {
                            Store.mv.any { it.id == s.id } -> "Ya está en Multiview"
                            Store.mv.size >= 4 -> "Multiview admite hasta 4 canales"
                            else -> { Store.mv.add(s); "Añadido a Multiview (${Store.mv.size}/4)" }
                        }
                        Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
                    }.padding(8.dp)
                )
            }
            GuideList(src, s, Modifier.weight(1f))
        }
    }
}
