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

fun left(p: Prog, nowSec: Long): String {
    val m = ((p.stop - nowSec) / 60).coerceAtLeast(0)
    return if (m >= 60) "${m / 60}h ${m % 60}m" else "${m}m"
}

@Composable
fun LiveScreen(src: Source, onMulti: () -> Unit) {
    val ctx = LocalContext.current
    var showCats by remember { mutableStateOf(false) }
    val catId = Nav.liveCat
    val cats by produceState<List<Category>>(emptyList()) {
        value = withContext(Dispatchers.IO) { runCatching { src.categories(Kind.LIVE) }.getOrDefault(emptyList()) }
    }
    val loaded by produceState<List<Item>?>(null, catId) {
        val c = catId
        value = null
        value = if (c == "FAV") emptyList() else withContext(Dispatchers.IO) {
            runCatching { if (c == null) src.all(Kind.LIVE) else src.items(Kind.LIVE, c) }.getOrDefault(emptyList())
        }
    }
    val base = if (catId == "FAV") Store.favs.filter { it.kind == Kind.LIVE } else loaded
    val shown = base?.let { l ->
        val f = if (Nav.liveQuery.isBlank()) l else l.filter { Nav.liveQuery.trim().lowercase() in it.name.lowercase() }
        if (Nav.liveAz) f.sortedBy { it.name.lowercase() } else f
    }
    SideEffect { if (shown != null) Playback.channels = shown }
    val catName = when (catId) { null -> "Todos los canales"; "FAV" -> "Favoritos"; else -> cats.firstOrNull { it.id == catId }?.name ?: "Canales" }
    val order = listOf<String?>(null, "FAV") + cats.map { it.id }
    val cur = Playback.current
    val s: Item? = if (Playback.expanded && cur != null && cur.live) cur.item else null
    BackHandler(enabled = s != null) { if (Playback.fs) Playback.fs = false else { Playback.collapse(); Nav.guide = false } }
    val sh = shown
    fun play(c: Item) = Playback.start(ctx, Play(listOf(src.url(c)), listOf(c.name), 0, c, live = true))
    if (LocalTv.current && s != null) {
        TvLivePane(src, s, sh, catName, onShowCats = { showCats = true }, onMulti = onMulti) { c -> play(c) }
    } else Column(Modifier.fillMaxSize()) {
        if (s != null) {
            VideoArea(onCollapse = { Playback.collapse(); Nav.guide = false })
            val num = (sh?.indexOfFirst { it.id == s.id } ?: -1) + 1
            Row(Modifier.fillMaxWidth().background(Color(0xFF140707)).padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                if (num > 0) {
                    Box(Modifier.background(ORANGE, RoundedCornerShape(8.dp)).padding(horizontal = 10.dp, vertical = 4.dp)) {
                        Text("$num", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(12.dp))
                }
                Text(s.name.uppercase(), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text(
                    "＋▦", color = GRAY, fontSize = 16.sp,
                    modifier = Modifier.focusBorder().clickable {
                        val msg = when {
                            Store.mv.any { it.id == s.id } -> "Ya está en Multiview"
                            Store.mv.size >= 4 -> "Multiview admite hasta 4 canales"
                            else -> { Store.mv.add(s); "Añadido a Multiview (${Store.mv.size}/4)" }
                        }
                        Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
                    }.padding(8.dp)
                )
                Row(Modifier.background(Color(0xFF2A1013), RoundedCornerShape(24.dp)).padding(4.dp)) {
                    ToggleIcon("📺", !Nav.guide) { Nav.guide = false }
                    ToggleIcon("🗓️", Nav.guide) { Nav.guide = true }
                }
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                RoundBtn("☰") { showCats = true }
                Spacer(Modifier.width(12.dp))
                if (Nav.liveSearch) {
                    OutlinedTextField(Nav.liveQuery, { Nav.liveQuery = it }, singleLine = true, placeholder = { Text("Buscar canal") }, modifier = Modifier.weight(1f))
                } else {
                    Column(Modifier.weight(1f)) {
                        Text(catName, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${sh?.size ?: 0} canales", color = GRAY, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.width(8.dp))
                if (LocalWide.current) RoundBtn("🔍") { Nav.liveSearch = !Nav.liveSearch; if (!Nav.liveSearch) Nav.liveQuery = "" }
                Spacer(Modifier.width(8.dp))
                RoundBtn("⇅") { Nav.liveAz = !Nav.liveAz }
                if (Store.mv.isNotEmpty()) { Spacer(Modifier.width(8.dp)); RoundBtn("▦") { onMulti() } }
            }
        }
        if (s == null && cats.isNotEmpty()) ChipBar(listOf("Todos", "Favoritos") + cats.map { it.name }, order.indexOf(catId).coerceAtLeast(0)) { Nav.liveCat = order[it] }
        if (Nav.guide && s != null) {
            GuideList(src, s, Modifier.weight(1f))
        } else if (sh == null) {
            Box(Modifier.fillMaxWidth().weight(1f), Alignment.Center) { CircularProgressIndicator(color = ORANGE) }
        } else if (sh.isEmpty()) {
            Text("No hay canales.", color = GRAY, modifier = Modifier.padding(16.dp))
        } else {
            LazyColumn(Modifier.fillMaxWidth().weight(1f), state = Nav.listState("LIVE")) {
                itemsIndexed(sh) { idx, c ->
                    if (s == null) ChannelCard(src, c, idx + 1) { play(c) }
                    else ChannelCompact(c, c.id == s.id) { play(c) }
                }
                item { Spacer(Modifier.height(100.dp)) }
            }
        }
    }
    if (showCats) {
        AlertDialog(
            onDismissRequest = { showCats = false },
            confirmButton = { TextButton(onClick = { showCats = false }) { Text("Cerrar") } },
            title = { Text("Categorías") },
            text = {
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    item { CatRow("Todos los canales", catId == null) { Nav.liveCat = null; showCats = false } }
                    item { CatRow("Favoritos", catId == "FAV") { Nav.liveCat = "FAV"; showCats = false } }
                    items(cats) { c -> CatRow(c.name, catId == c.id) { Nav.liveCat = c.id; showCats = false } }
                }
            }
        )
    }
}

@Composable
fun CatRow(name: String, on: Boolean, onClick: () -> Unit) {
    Text(name, color = if (on) ORANGE else Color.White, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
        modifier = Modifier.fillMaxWidth().focusBorder().clickable(onClick = onClick).padding(vertical = 12.dp))
}

@Composable
fun ChannelCard(src: Source, c: Item, num: Int, onClick: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    val progs by produceState<List<Prog>>(EpgCache.get(c.id) ?: emptyList(), c.id) {
        val cached = EpgCache.get(c.id)
        if (cached != null) value = cached else {
            val r = withContext(Dispatchers.IO) { runCatching { src.epg(c) }.getOrDefault(emptyList()) }
            EpgCache.put(c.id, r)
            value = r
        }
    }
    val fav = Store.favs.any { it.kind == Kind.LIVE && it.id == c.id }
    val now = progs.firstOrNull()
    val nowSec = System.currentTimeMillis() / 1000
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().clip(shape).border(1.dp, Color(0xFF351215), shape)
            .background(Color(0xFF080303)).focusBorder().clickable(onClick = onClick).padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AsyncImage(model = c.img, contentDescription = null, contentScale = ContentScale.Fit,
                    modifier = Modifier.size(84.dp).clip(RoundedCornerShape(16.dp)).background(CARD))
                Text("$num", color = GRAY, fontSize = 12.sp)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(c.name.uppercase(), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (now != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(now.title, color = GRAY, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        Spacer(Modifier.width(8.dp))
                        Text(left(now, nowSec), color = GRAY, fontSize = 12.sp)
                    }
                    Spacer(Modifier.height(8.dp))
                    val frac = ((nowSec - now.start).toFloat() / (now.stop - now.start).coerceAtLeast(1)).coerceIn(0f, 1f)
                    LinearProgressIndicator(progress = { frac }, modifier = Modifier.fillMaxWidth().height(3.dp), color = ORANGE, trackColor = Color(0xFF2A1013))
                } else {
                    Text("En vivo", color = ORANGE, fontSize = 13.sp)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                FavHeart(fav, 28.dp) { Store.toggleFav(c) }
                if (progs.size > 1) Text(if (open) "⌃" else "⌄", color = GRAY, fontSize = 20.sp, modifier = Modifier.focusBorder().clickable { open = !open }.padding(4.dp))
            }
        }
        if (open) progs.drop(1).forEach { Text("${hm(it.start)}   ${it.title}", color = GRAY, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp)) }
    }
}

@Composable
fun ChannelCompact(c: Item, selected: Boolean, onClick: () -> Unit) {
    val fav = Store.favs.any { it.kind == Kind.LIVE && it.id == c.id }
    val nowTitle = EpgCache.get(c.id)?.firstOrNull()?.title
    Row(
        Modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(if (selected) Color(0xFF2A1013) else Color.Transparent).focusBorder().clickable(onClick = onClick).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(model = c.img, contentDescription = null, contentScale = ContentScale.Fit,
            modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)).background(CARD))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(c.name.uppercase(), color = if (selected) ORANGE else Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                if (selected) { Spacer(Modifier.width(12.dp)); Text("● EN VIVO", color = ORANGE, fontSize = 13.sp) }
            }
            if (nowTitle != null) Text(nowTitle, color = GRAY, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        FavHeart(fav, 32.dp, Modifier.padding(6.dp)) { Store.toggleFav(c) }
    }
}

@Composable
fun GuideList(src: Source, c: Item, modifier: Modifier) {
    val progs by produceState<List<Prog>?>(null, c.id) {
        value = withContext(Dispatchers.IO) { runCatching { src.epg(c) }.getOrDefault(emptyList()) }
    }
    val l = progs
    LazyColumn(modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
        if (l == null) item { CircularProgressIndicator(color = ORANGE) }
        else if (l.isEmpty()) item { Text("Sin guía disponible para este canal.", color = GRAY) }
        else items(l) { p ->
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Text("${hm(p.start)}–${hm(p.stop)}", color = ORANGE, fontSize = 14.sp, modifier = Modifier.width(110.dp))
                Text(p.title, color = Color.White, fontSize = 15.sp)
            }
        }
    }
}

@Composable
fun ChipBar(names: List<String>, selIndex: Int, onPick: (Int) -> Unit) {
    val st = rememberLazyListState()
    LaunchedEffect(selIndex) { st.animateScrollToItem(selIndex.coerceAtLeast(0)) }
    LazyRow(state = st, contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
        itemsIndexed(names) { i, n ->
            val on = i == selIndex
            Text(
                n, color = if (on) Color.White else GRAY, fontSize = 13.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal, maxLines = 1,
                modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(if (on) BLUE else Color(0xFF140707)).focusBorder().clickable { onPick(i) }.padding(horizontal = 14.dp, vertical = 8.dp)
            )
        }
    }
}
