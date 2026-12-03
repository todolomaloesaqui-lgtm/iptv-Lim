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
fun DetailHero(media: Item, d: Detail?, rating: String, onBack: () -> Unit) {
    val year = d?.year ?: ""
    val dur = d?.duration ?: ""
    Box(Modifier.fillMaxWidth().height(380.dp)) {
        AsyncImage(
            model = (d?.backdrop ?: "").ifBlank { media.img }, contentDescription = null, contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.4f to Color.Transparent, 1f to BG)))
        Box(
            Modifier.padding(top = 14.dp, start = 16.dp).size(48.dp).clip(CircleShape).background(Color(0x99000000)).focusBorder().clickable(onClick = onBack),
            Alignment.Center
        ) { Text("←", color = Color.White, fontSize = 22.sp) }
        Row(Modifier.align(Alignment.BottomStart).padding(16.dp), verticalAlignment = Alignment.Bottom) {
            AsyncImage(
                model = media.img, contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.width(120.dp).height(180.dp).clip(RoundedCornerShape(14.dp)).background(CARD)
            )
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(media.name, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold, maxLines = 3, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (year.isNotBlank()) Text(year, color = GRAY, fontSize = 16.sp)
                    if (rating.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("★", color = Color(0xFFE50914), fontSize = 16.sp)
                            Spacer(Modifier.width(4.dp))
                            Text(rating, color = GRAY, fontSize = 16.sp)
                        }
                    }
                    if (dur.isNotBlank()) Text(dur, color = GRAY, fontSize = 16.sp)
                }
            }
        }
    }
}

@Composable
fun MetaRow(label: String, value: String) {
    if (value.isBlank()) return
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, color = Color(0xFF8A8A8A), fontSize = 13.sp, modifier = Modifier.width(96.dp))
        Text(value, color = GRAY, fontSize = 13.sp, modifier = Modifier.weight(1f))
    }
}

@Composable
fun EpisodeRow(media: Item, e: Episode, cur: Boolean, onPlay: () -> Unit, onDownload: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().focusBorder().clickable(onClick = onPlay).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = e.img.ifBlank { media.img }, contentDescription = null, contentScale = ContentScale.Crop,
            modifier = Modifier.width(128.dp).height(72.dp).clip(RoundedCornerShape(12.dp)).background(CARD)
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "E${e.num} · ${e.title}", color = if (cur) ORANGE else Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            if (e.duration.isNotBlank()) Text(e.duration, color = GRAY, fontSize = 13.sp)
        }
        DownloadButton(null, compact = true, modifier = Modifier.padding(horizontal = 8.dp), onClick = onDownload)
        Box(Modifier.size(34.dp).clip(CircleShape).background(Color(0xFFBDBDBD)), Alignment.Center) {
            Text("▶", color = Color.Black, fontSize = 13.sp)
        }
    }
}

@Composable
fun DetailScreen(src: Source, media: Item, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val curP = Playback.current
    val playingHere = Playback.expanded && curP != null && !curP.live && curP.item?.id == media.id && curP.item?.kind == media.kind
    val info by produceState<Detail?>(null, media.id) {
        value = withContext(Dispatchers.IO) { runCatching { src.detail(media) }.getOrDefault(Detail("", emptyList())) }
    }
    val d = info
    val fav = Store.favs.any { it.kind == media.kind && it.id == media.id }
    val eps = d?.episodes ?: emptyList()
    val seasons = eps.groupBy { it.season }
    val rating = (d?.rating ?: "").ifBlank { media.rating }.replace(',', '.').toDoubleOrNull()
        ?.takeIf { it > 0 }?.let { String.format(Locale.getDefault(), "%.1f", it) } ?: ""
    fun download(url: String, title: String) {
        Dl.download(ctx, url, title)
        Toast.makeText(ctx, "Descargando: $title", Toast.LENGTH_SHORT).show()
    }
    fun playFrom(i: Int) { Playback.plot = d?.plot.orEmpty(); Playback.start(
        ctx, Play(eps.map { src.episodeUrl(it) }, eps.map { "T${it.season}·E${it.num} ${it.title}" }, i, media)
    ) }
    Column(Modifier.fillMaxSize()) {
        if (playingHere) VideoArea(onCollapse = onBack)
        LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
            if (!playingHere) item { DetailHero(media, d, rating, onBack) }
            item {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    if (playingHere) {
                        Text(media.name, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(10.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (media.kind == Kind.MOVIE) {
                            Button(
                                onClick = { Playback.plot = d?.plot.orEmpty(); Playback.start(ctx, Play(listOf(src.url(media)), listOf(media.name), 0, media)) },
                                modifier = Modifier.height(46.dp)
                            ) { Text("▶  Reproducir", fontWeight = FontWeight.Bold) }
                            DownloadButton("Descargar") { download(src.url(media), media.name) }
                        } else if (eps.isNotEmpty()) {
                            Button(onClick = { playFrom(0) }, modifier = Modifier.height(46.dp)) { Text("▶  Ver ahora", fontWeight = FontWeight.Bold) }
                        }
                        FavHeart(fav, 34.dp, Modifier.padding(horizontal = 4.dp)) { Store.toggleFav(media) }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(d?.plot?.ifBlank { "Sin descripción." } ?: "Cargando...", color = GRAY, fontSize = 15.sp, lineHeight = 22.sp)
                    Spacer(Modifier.height(14.dp))
                    MetaRow("Género:", d?.genre ?: "")
                    MetaRow("Reparto:", d?.cast ?: "")
                    MetaRow("Director:", d?.director ?: "")
                }
            }
            seasons.forEach { (s, list) ->
                if (seasons.size > 1) item {
                    Text("Temporada $s", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(16.dp, 12.dp, 16.dp, 4.dp))
                }
                items(list) { e ->
                    EpisodeRow(
                        media, e, playingHere && Playback.title == "T${e.season}·E${e.num} ${e.title}",
                        onPlay = { playFrom(eps.indexOf(e)) },
                        onDownload = { download(src.episodeUrl(e), "${media.name} T${e.season}E${e.num}") }
                    )
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
