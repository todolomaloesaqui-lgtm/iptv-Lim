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
fun Shelf(src: Source, kind: Kind, onOpen: (Item) -> Unit, onPlay: (Play) -> Unit, onSearch: () -> Unit) {
    val ctx = LocalContext.current
    val cfg = LocalConfiguration.current
    val cats by produceState<List<Category>?>(null, kind) {
        value = null
        value = withContext(Dispatchers.IO) { runCatching { src.categories(kind) }.getOrDefault(emptyList()) }
    }
    val list = cats?.filter { "${kind.name}|${it.id}" !in Store.hidden }
    val hiddenCount = Store.hidden.count { it.startsWith("${kind.name}|") }
    val sel = Nav.shelfCats[kind.name] ?: ""
    val chosen = list?.firstOrNull { it.id == sel }
    val order = listOf("") + (list?.map { it.id } ?: emptyList())
    val selIdx = if (chosen == null) 0 else order.indexOf(chosen.id).coerceAtLeast(0)
    BackHandler(enabled = chosen != null) { Nav.shelfCats[kind.name] = "" }
    val grid by produceState<List<Item>?>(null, chosen?.id) {
        value = null
        val c = chosen
        if (c != null) value = withContext(Dispatchers.IO) { runCatching { src.items(kind, c.id) }.getOrDefault(emptyList()) }
    }
    val resume = Store.hist.filter { it.item.kind == kind }
    val favs = Store.favs.filter { it.kind == kind }
    val side = if (LocalTv.current) 72 else if (LocalWide.current) 80 else 0
    val cols = if (LocalTv.current) (if (cfg.screenWidthDp >= 760) 6 else 5) else if (LocalWide.current) 6 else 3
    val gw = ((cfg.screenWidthDp - side - 32 - 10 * (cols - 1)) / cols).dp
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(APP_NAME.uppercase(), fontSize = 24.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp, color = BLUE)
            if (LocalWide.current) RoundBtn("🔍", onSearch)
        }
        if (list != null && list.isNotEmpty()) ChipBar(listOf("Todas") + list.map { it.name }, selIdx) { Nav.shelfCats[kind.name] = order[it] }
        LazyColumn(Modifier.fillMaxWidth().weight(1f), state = Nav.listState("${kind.name}|${chosen?.id ?: ""}")) {
            if (chosen == null) {
                if (resume.isNotEmpty()) item { ResumeRow(resume, onPlay) }
                if (favs.isNotEmpty()) item { ItemRow("Mis favoritos", favs, onOpen) }
                if (list == null) item { Box(Modifier.fillMaxWidth().height(240.dp), Alignment.Center) { CircularProgressIndicator() } }
                else if (list.isEmpty()) item { Text("No hay contenido en esta sección.", color = GRAY, modifier = Modifier.padding(16.dp)) }
                else itemsIndexed(list) { idx, c ->
                    CategoryRow(
                        src, kind, c, idx == 0, onOpen,
                        onHide = {
                            Store.hide("${kind.name}|${c.id}")
                            Toast.makeText(ctx, "Categoría oculta", Toast.LENGTH_SHORT).show()
                        },
                        onMore = { Nav.shelfCats[kind.name] = c.id }
                    )
                }
                if (hiddenCount > 0) item {
                    TextButton(onClick = { Store.unhide("${kind.name}|") }, modifier = Modifier.padding(8.dp)) { Text("Mostrar $hiddenCount categorías ocultas", color = GRAY) }
                }
            } else {
                val g = grid
                if (g == null) item { Box(Modifier.fillMaxWidth().height(240.dp), Alignment.Center) { CircularProgressIndicator() } }
                else if (g.isEmpty()) item { Text("Esta categoría está vacía.", color = GRAY, modifier = Modifier.padding(16.dp)) }
                else items(g.chunked(cols)) { row ->
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { Poster(it, onOpen, gw) }
                    }
                }
            }
            item { Spacer(Modifier.height(100.dp)) }
        }
    }
}

@Composable
fun CategoryRow(src: Source, kind: Kind, cat: Category, hero: Boolean, onOpen: (Item) -> Unit, onHide: () -> Unit, onMore: () -> Unit) {
    val state by produceState<List<Item>?>(null, cat.id) {
        value = withContext(Dispatchers.IO) { runCatching { src.items(kind, cat.id) }.getOrDefault(emptyList()) }
    }
    val loaded = state ?: return
    if (loaded.isEmpty()) return
    Column {
        if (hero && kind != Kind.LIVE) Hero(loaded.firstOrNull { it.img.isNotBlank() } ?: loaded.first(), onOpen)
        ItemRow(cat.name, loaded, onOpen, onHide, onMore)
    }
}

@Composable
fun MoreTile(onClick: () -> Unit) {
    val s = if (LocalTv.current && LocalConfiguration.current.screenWidthDp < 840) 1f else if (LocalWide.current) 1.3f else 1f
    Box(
        Modifier.width((120 * s).dp).height((180 * s).dp).clip(RoundedCornerShape(8.dp)).background(CARD)
            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(8.dp)).focusBorder().clickable(onClick = onClick),
        Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("›", fontSize = 34.sp, color = Color.White)
            Text("Ver más", color = GRAY, fontSize = 13.sp)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ItemRow(title: String, list: List<Item>, onOpen: (Item) -> Unit, onLong: (() -> Unit)? = null, onMore: (() -> Unit)? = null) {
    val more = onMore != null && list.size > 6
    Column {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = (if (onLong != null) Modifier.focusBorder().combinedClickable(onClick = {}, onLongClick = onLong) else Modifier).weight(1f)
            )
            if (more) Text("Ver más ›", color = BLUE, fontSize = 13.sp, modifier = Modifier.focusBorder().clickable { onMore?.invoke() }.padding(4.dp))
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(if (more) list.take(6) else list.take(60)) { Poster(it, onOpen) }
            if (more) item { MoreTile { onMore?.invoke() } }
        }
    }
}

@Composable
fun ResumeRow(list: List<Hist>, onPlay: (Play) -> Unit) {
    val s = if (LocalTv.current && LocalConfiguration.current.screenWidthDp < 840) 1f else if (LocalWide.current) 1.3f else 1f
    Column {
        Text("Continuar viendo", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(list) { h ->
                Column(Modifier.width((170 * s).dp).focusBorder().clickable { onPlay(Play(listOf(h.url), listOf(h.title), 0, h.item, h.pos)) }) {
                    AsyncImage(model = h.item.img, contentDescription = null, contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height((96 * s).dp).clip(RoundedCornerShape(8.dp)).background(CARD))
                    LinearProgressIndicator(progress = { (h.pos.toFloat() / h.dur.coerceAtLeast(1)).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(3.dp), color = BLUE, trackColor = CARD)
                    Text(h.title.ifBlank { h.item.name }, color = GRAY, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}

@Composable
fun Hero(media: Item, onOpen: (Item) -> Unit) {
    val wide = LocalWide.current
    Box(Modifier.fillMaxWidth().height(if (LocalTv.current) 230.dp else if (wide) 360.dp else 420.dp)) {
        AsyncImage(model = media.img, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to BG)))
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth(if (wide) 0.5f else 1f).padding(16.dp)) {
            Text(media.name, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(12.dp))
            Button(onClick = { onOpen(media) }, colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black)) {
                Text("▶  VER AHORA", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Poster(media: Item, onOpen: (Item) -> Unit, width: Dp? = null) {
    val ctx = LocalContext.current
    val s = if (LocalTv.current && LocalConfiguration.current.screenWidthDp < 840) 1f else if (LocalWide.current) 1.3f else 1f
    val live = media.kind == Kind.LIVE
    Column(
        Modifier.width(width ?: ((if (live) 140 else 120) * s).dp).focusBorder().combinedClickable(
            onClick = { onOpen(media) },
            onLongClick = {
                val on = Store.toggleFav(media)
                Toast.makeText(ctx, if (on) "Agregado a favoritos" else "Quitado de favoritos", Toast.LENGTH_SHORT).show()
            })
    ) {
        AsyncImage(
            model = media.img, contentDescription = media.name,
            contentScale = if (live) ContentScale.Fit else ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(if (width != null && !live) width * 1.5f else ((if (live) 80 else 180) * s).dp).clip(RoundedCornerShape(8.dp)).background(CARD)
        )
        Text(media.name, color = GRAY, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
    }
}
