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
import android.widget.Toast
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

const val APP_NAME = "Lumio"
val BG = Color(0xFF040714)
val CARD = Color(0xFF1A1D29)
val BLUE = Color(0xFF0063E5)
val GRAY = Color(0xFFCACACA)
val LocalWide = compositionLocalOf { false }

enum class Section(val icon: String, val label: String) {
    MOVIES("🎬", "Películas"), SERIES("📺", "Series"), LIVE("🔴", "En vivo"), SEARCH("🔍", "Buscar"), DOWNLOADS("⬇️", "Descargas")
}

fun Section.kind() = when (this) { Section.MOVIES -> Kind.MOVIE; Section.SERIES -> Kind.SERIES; else -> Kind.LIVE }
data class Play(val urls: List<String>, val titles: List<String>, val index: Int, val item: Item?, val startMs: Long = 0, val live: Boolean = false)

class MainActivity : ComponentActivity() {
    private val notif = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.init(this)
        if (Build.VERSION.SDK_INT >= 33) notif.launch(Manifest.permission.POST_NOTIFICATIONS)
        setContent { MaterialTheme(colorScheme = darkColorScheme(primary = BLUE, background = BG, surface = BG)) { App() } }
    }

    override fun onUserLeaveHint() {
        if (AppState.playing && Build.VERSION.SDK_INT >= 26) {
            enterPictureInPictureMode(PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).build())
        }
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        AppState.inPip = isInPictureInPictureMode
    }
}

@Composable
fun Modifier.focusBorder(): Modifier {
    var f by remember { mutableStateOf(false) }
    return this.onFocusChanged { f = it.isFocused }.border(2.dp, if (f) Color.White else Color.Transparent, RoundedCornerShape(8.dp))
}

@Composable
fun App() {
    val cfg = LocalConfiguration.current
    val tv = (cfg.uiMode and Configuration.UI_MODE_TYPE_MASK) == Configuration.UI_MODE_TYPE_TELEVISION
    val wide = tv || cfg.screenWidthDp >= 840
    var src by remember { mutableStateOf(Store.loadSource()) }
    var play by remember { mutableStateOf<Play?>(null) }
    var detail by remember { mutableStateOf<Item?>(null) }
    var multi by remember { mutableStateOf(false) }
    BackHandler(enabled = play != null || detail != null || multi) { if (play != null) play = null else if (detail != null) detail = null else multi = false }
    CompositionLocalProvider(LocalWide provides wide) {
        Surface(Modifier.fillMaxSize(), color = BG, contentColor = Color.White) {
            val s = src
            val p = play
            val d = detail
            if (s == null) {
                Login { src = it }
            } else if (p != null) {
                Player(p, s)
            } else if (multi) {
                Multiview(s) { multi = false }
            } else if (d != null) {
                DetailScreen(s, d, { detail = null }) { play = it }
            } else {
                Home(s, { i -> if (i.kind == Kind.LIVE) play = Play(listOf(s.url(i)), listOf(i.name), 0, i, live = true) else detail = i }, { play = it }, { multi = true }) {
                    Store.logout(); src = null
                }
            }
        }
    }
}

@Composable
fun Login(onOk: (Source) -> Unit) {
    var m3u by remember { mutableStateOf(false) }
    var url by remember { mutableStateOf("") }
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var err by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(32.dp).widthIn(max = 480.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(APP_NAME.uppercase(), fontSize = 40.sp, fontWeight = FontWeight.Black, letterSpacing = 6.sp, color = BLUE)
        Spacer(Modifier.height(16.dp))
        TabRow(selectedTabIndex = if (m3u) 1 else 0, containerColor = Color.Transparent) {
            Tab(selected = !m3u, onClick = { m3u = false }, text = { Text("Xtream") })
            Tab(selected = m3u, onClick = { m3u = true }, text = { Text("Lista M3U") })
        }
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(url, { url = it }, label = { Text(if (m3u) "URL de la lista (.m3u)" else "Servidor (http://host:puerto)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        if (!m3u) {
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(user, { user = it }, label = { Text("Usuario") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(pass, { pass = it }, label = { Text("Contraseña") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
                busy = true; err = ""
                scope.launch {
                    val s: Source = if (m3u) M3u(url) else Xtream(url, user, pass)
                    val ok = withContext(Dispatchers.IO) { runCatching { s.login() }.getOrDefault(false) }
                    busy = false
                    if (ok) { Store.saveSource(if (m3u) "m3u" else "xtream", url, user, pass); onOk(s) } else err = "No se pudo conectar. Revisa los datos."
                }
            },
            enabled = !busy && url.isNotBlank(),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) { Text(if (busy) "Conectando..." else "ENTRAR", fontWeight = FontWeight.Bold) }
        if (err.isNotEmpty()) Text(err, color = Color(0xFFFF6B6B), modifier = Modifier.padding(top = 12.dp))
    }
}

@Composable
fun Home(src: Source, onOpen: (Item) -> Unit, onPlay: (Play) -> Unit, onMulti: () -> Unit, onLogout: () -> Unit) {
    val hasSeries by produceState(src !is M3u, src) {
        value = withContext(Dispatchers.IO) { runCatching { (src as? M3u)?.hasSeries() ?: true }.getOrDefault(false) }
    }
    val sections = Section.values().filter { hasSeries || it != Section.SERIES }
    var sec by remember { mutableStateOf(sections[0]) }
    val content: @Composable () -> Unit = {
        when (sec) {
            Section.DOWNLOADS -> Downloads(onPlay)
            Section.SEARCH -> Search(src, onOpen)
            else -> Shelf(src, sec.kind(), onOpen, onPlay, onMulti, onLogout)
        }
    }
    if (LocalWide.current) {
        Row(Modifier.fillMaxSize()) {
            NavigationRail(containerColor = Color(0xFF0F1224)) {
                Spacer(Modifier.height(24.dp))
                sections.forEach { t -> NavigationRailItem(selected = sec == t, onClick = { sec = t }, icon = { Text(t.icon) }, label = { Text(t.label) }) }
            }
            Box(Modifier.weight(1f)) { content() }
        }
    } else {
        Scaffold(
            containerColor = BG,
            bottomBar = {
                NavigationBar(containerColor = Color(0xFF0F1224)) {
                    sections.forEach { t -> NavigationBarItem(selected = sec == t, onClick = { sec = t }, icon = { Text(t.icon) }, label = { Text(t.label) }) }
                }
            }
        ) { pad -> Box(Modifier.padding(pad)) { content() } }
    }
}

@Composable
fun Shelf(src: Source, kind: Kind, onOpen: (Item) -> Unit, onPlay: (Play) -> Unit, onMulti: () -> Unit, onLogout: () -> Unit) {
    val ctx = LocalContext.current
    val cats by produceState<List<Category>?>(null, kind) {
        value = null
        value = withContext(Dispatchers.IO) { runCatching { src.categories(kind) }.getOrDefault(emptyList()) }
    }
    val list = cats?.filter { "${kind.name}|${it.id}" !in Store.hidden }
    val hiddenCount = Store.hidden.count { it.startsWith("${kind.name}|") }
    val mvCount = Store.mv.size
    val resume = Store.hist.filter { it.item.kind == kind }
    val favs = Store.favs.filter { it.kind == kind }
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(APP_NAME.uppercase(), fontSize = 24.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp, color = BLUE)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (kind == Kind.LIVE && mvCount > 0) TextButton(onClick = onMulti) { Text("Multiview ($mvCount)", color = BLUE) }
                    TextButton(onClick = onLogout) { Text("Salir", color = GRAY) }
                }
            }
        }
        if (resume.isNotEmpty()) item { ResumeRow(resume, onPlay) }
        if (favs.isNotEmpty()) item { ItemRow("Mis favoritos", favs, onOpen) }
        if (list == null) item { Box(Modifier.fillMaxWidth().height(240.dp), Alignment.Center) { CircularProgressIndicator() } }
        else if (list.isEmpty()) item { Text("No hay contenido en esta sección.", color = GRAY, modifier = Modifier.padding(16.dp)) }
        else itemsIndexed(list) { idx, c ->
            CategoryRow(src, kind, c, idx == 0, onOpen) {
                Store.hide("${kind.name}|${c.id}")
                Toast.makeText(ctx, "Categoría oculta", Toast.LENGTH_SHORT).show()
            }
        }
        if (hiddenCount > 0) item {
            TextButton(onClick = { Store.unhide("${kind.name}|") }, modifier = Modifier.padding(8.dp)) { Text("Mostrar $hiddenCount categorías ocultas", color = GRAY) }
        }
    }
}

@Composable
fun CategoryRow(src: Source, kind: Kind, cat: Category, hero: Boolean, onOpen: (Item) -> Unit, onHide: () -> Unit) {
    val state by produceState<List<Item>?>(null, cat.id) {
        value = withContext(Dispatchers.IO) { runCatching { src.items(kind, cat.id) }.getOrDefault(emptyList()) }
    }
    val loaded = state ?: return
    if (loaded.isEmpty()) return
    Column {
        if (hero && kind != Kind.LIVE) Hero(loaded.firstOrNull { it.img.isNotBlank() } ?: loaded.first(), onOpen)
        ItemRow(cat.name, loaded, onOpen, onHide)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ItemRow(title: String, list: List<Item>, onOpen: (Item) -> Unit, onLong: (() -> Unit)? = null) {
    Column {
        Text(
            title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold,
            modifier = (if (onLong != null) Modifier.combinedClickable(onClick = {}, onLongClick = onLong) else Modifier).padding(start = 16.dp, top = 16.dp, bottom = 8.dp)
        )
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(list.take(60)) { Poster(it, onOpen) }
        }
    }
}

@Composable
fun ResumeRow(list: List<Hist>, onPlay: (Play) -> Unit) {
    val s = if (LocalWide.current) 1.3f else 1f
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
    Box(Modifier.fillMaxWidth().height(if (wide) 360.dp else 420.dp)) {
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
fun Poster(media: Item, onOpen: (Item) -> Unit) {
    val ctx = LocalContext.current
    val s = if (LocalWide.current) 1.3f else 1f
    val live = media.kind == Kind.LIVE
    Column(
        Modifier.width(((if (live) 140 else 120) * s).dp).focusBorder().combinedClickable(
            onClick = { onOpen(media) },
            onLongClick = {
                val on = Store.toggleFav(media)
                Toast.makeText(ctx, if (on) "Agregado a favoritos" else "Quitado de favoritos", Toast.LENGTH_SHORT).show()
            })
    ) {
        AsyncImage(
            model = media.img, contentDescription = media.name,
            contentScale = if (live) ContentScale.Fit else ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(((if (live) 80 else 180) * s).dp).clip(RoundedCornerShape(8.dp)).background(CARD)
        )
        Text(media.name, color = GRAY, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
fun DetailScreen(src: Source, media: Item, onBack: () -> Unit, onPlay: (Play) -> Unit) {
    val ctx = LocalContext.current
    val info by produceState<Detail?>(null, media.id) {
        value = withContext(Dispatchers.IO) { runCatching { src.detail(media) }.getOrDefault(Detail("", emptyList())) }
    }
    val fav = Store.favs.any { it.kind == media.kind && it.id == media.id }
    val eps = info?.episodes ?: emptyList()
    fun download(url: String, title: String) {
        Dl.download(ctx, url, title)
        Toast.makeText(ctx, "Descargando: $title", Toast.LENGTH_SHORT).show()
    }
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Box(Modifier.fillMaxWidth().height(380.dp)) {
                AsyncImage(model = media.img, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.4f to Color.Transparent, 1f to BG)))
                TextButton(onClick = onBack, modifier = Modifier.align(Alignment.TopStart).padding(top = 24.dp, start = 4.dp)) { Text("←  Atrás", color = Color.White) }
            }
        }
        item {
            Column(Modifier.padding(16.dp)) {
                Text(media.name, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                if (media.rating.isNotBlank()) Text("★ ${media.rating}", color = GRAY, modifier = Modifier.padding(top = 4.dp))
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (media.kind == Kind.MOVIE) {
                        Button(onClick = { onPlay(Play(listOf(src.url(media)), listOf(media.name), 0, media)) }, modifier = Modifier.height(48.dp)) { Text("▶  REPRODUCIR", fontWeight = FontWeight.Bold) }
                        OutlinedButton(onClick = { download(src.url(media), media.name) }, modifier = Modifier.height(48.dp)) { Text("⬇ Descargar") }
                    }
                    OutlinedButton(onClick = { Store.toggleFav(media) }, modifier = Modifier.height(48.dp)) { Text(if (fav) "♥" else "♡") }
                }
                Spacer(Modifier.height(12.dp))
                Text(info?.plot?.ifBlank { "Sin descripción." } ?: "Cargando...", color = GRAY)
            }
        }
        eps.groupBy { it.season }.forEach { (s, list) ->
            item { Text("Temporada $s", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(16.dp, 12.dp, 16.dp, 4.dp)) }
            items(list) { e ->
                Row(
                    Modifier.fillMaxWidth().focusBorder().clickable {
                        onPlay(Play(eps.map { src.episodeUrl(it) }, eps.map { "T${it.season}·E${it.num} ${it.title}" }, eps.indexOf(e), media))
                    }.padding(start = 16.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${e.num}. ${e.title}", color = GRAY, modifier = Modifier.weight(1f))
                    TextButton(onClick = { download(src.episodeUrl(e), "${media.name} T${e.season}E${e.num}") }) { Text("⬇") }
                }
            }
        }
    }
}

@Composable
fun Downloads(onPlay: (Play) -> Unit) {
    val ctx = LocalContext.current
    var list by remember { mutableStateOf(emptyList<Download>()) }
    LaunchedEffect(Unit) {
        while (true) {
            list = withContext(Dispatchers.IO) { runCatching { Dl.list(ctx) }.getOrDefault(emptyList()) }
            delay(1000)
        }
    }
    LazyColumn(Modifier.fillMaxSize()) {
        item { Text("Descargas", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(16.dp)) }
        if (list.isEmpty()) item { Text("Aún no hay descargas. Abre una película o episodio y toca ⬇.", color = GRAY, modifier = Modifier.padding(16.dp)) }
        items(list) { d ->
            val title = String(d.request.data)
            val done = d.state == Download.STATE_COMPLETED
            val status = when (d.state) {
                Download.STATE_COMPLETED -> "Listo · toca para ver"
                Download.STATE_DOWNLOADING -> "Descargando ${d.percentDownloaded.toInt().coerceAtLeast(0)}%"
                Download.STATE_QUEUED -> "En cola"
                Download.STATE_FAILED -> "Error"
                else -> "Pausado"
            }
            Row(
                Modifier.fillMaxWidth().focusBorder().clickable(enabled = done) {
                    onPlay(Play(listOf(d.request.uri.toString()), listOf(title), 0, null))
                }.padding(start = 16.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(title, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(status, color = GRAY, fontSize = 12.sp)
                }
                TextButton(onClick = { Dl.remove(ctx, d.request.id) }) { Text("✕", color = GRAY) }
            }
        }
    }
}

fun hm(sec: Long): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(sec * 1000))

@Composable
fun Player(p: Play, src: Source) {
    val ctx = LocalContext.current
    val exo = remember(p) {
        ExoPlayer.Builder(ctx).setMediaSourceFactory(DefaultMediaSourceFactory(Dl.cacheFactory(ctx))).build().apply {
            trackSelectionParameters = trackSelectionParameters.buildUpon().setPreferredAudioLanguage("es").setPreferredTextLanguage("es").build()
            setMediaItems(
                p.urls.mapIndexed { i, u -> MediaItem.Builder().setUri(u).setMediaMetadata(MediaMetadata.Builder().setTitle(p.titles.getOrElse(i) { "" }).build()).build() },
                p.index, p.startMs
            )
            prepare()
            playWhenReady = true
        }
    }
    fun save() {
        if (p.live) return
        val item = p.item ?: return
        val cur = exo.currentMediaItem ?: return
        val dur = exo.duration
        if (dur <= 0) return
        Store.putHist(Hist(item, cur.localConfiguration?.uri.toString(), cur.mediaMetadata.title?.toString() ?: item.name, exo.currentPosition, dur))
    }
    val progs by produceState(emptyList<Prog>(), p) {
        val ch = p.item
        value = if (p.live && ch != null) withContext(Dispatchers.IO) { runCatching { src.epg(ch) }.getOrDefault(emptyList()) } else emptyList()
    }
    var info by remember { mutableStateOf(true) }
    LaunchedEffect(progs) { info = true; delay(8000); info = false }
    DisposableEffect(exo) {
        AppState.playing = true
        val act = ctx as? Activity
        act?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        onDispose {
            save(); exo.release(); AppState.playing = false
            act?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }
    LaunchedEffect(exo) { while (true) { delay(5000); save() } }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            factory = { c ->
                PlayerView(c).apply {
                    player = exo
                    keepScreenOn = true
                    setShowSubtitleButton(true)
                    setShowNextButton(!p.live)
                    setShowPreviousButton(!p.live)
                    setRepeatToggleModes(RepeatModeUtil.REPEAT_TOGGLE_MODE_ONE or RepeatModeUtil.REPEAT_TOGGLE_MODE_ALL)
                }
            },
            update = { it.useController = !AppState.inPip },
            modifier = Modifier.fillMaxSize()
        )
        val now = progs.firstOrNull()
        val next = progs.getOrNull(1)
        if (p.live && !AppState.inPip) {
            if (info && now != null) {
                Column(Modifier.align(Alignment.TopStart).padding(16.dp).background(Color(0x99000000), RoundedCornerShape(8.dp)).padding(10.dp)) {
                    Text("Ahora · ${hm(now.start)}–${hm(now.stop)}", color = GRAY, fontSize = 11.sp)
                    Text(now.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    if (next != null) Text("Luego · ${hm(next.start)} ${next.title}", color = GRAY, fontSize = 12.sp, maxLines = 1)
                }
            }
            TextButton(
                onClick = {
                    val ch = p.item
                    val msg = when {
                        ch == null -> ""
                        Store.mv.any { it.id == ch.id } -> "Ya está en Multiview"
                        Store.mv.size >= 4 -> "Multiview admite hasta 4 canales"
                        else -> { Store.mv.add(ch); "Añadido a Multiview (${Store.mv.size}/4)" }
                    }
                    if (msg.isNotEmpty()) Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
            ) { Text("＋ Multiview", color = Color.White.copy(alpha = 0.7f)) }
        }
    }
}

@Composable
fun Search(src: Source, onOpen: (Item) -> Unit) {
    var q by remember { mutableStateOf("") }
    var res by remember { mutableStateOf<List<Item>?>(null) }
    var busy by remember { mutableStateOf(false) }
    val cols = (LocalConfiguration.current.screenWidthDp / (if (LocalWide.current) 160 else 130)).coerceAtLeast(2)
    LaunchedEffect(q) {
        if (q.trim().length < 2) { res = null; busy = false; return@LaunchedEffect }
        delay(500)
        busy = true
        res = withContext(Dispatchers.IO) {
            runCatching {
                val t = q.trim().lowercase()
                Kind.values().flatMap { src.all(it) }.filter { t in it.name.lowercase() }.take(120)
            }.getOrDefault(emptyList())
        }
        busy = false
    }
    val r = res
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { OutlinedTextField(q, { q = it }, label = { Text("Buscar películas, series y canales") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
        if (busy) item { Text("Buscando...", color = GRAY) }
        else if (r == null) item { Text("Escribe al menos 2 letras.", color = GRAY) }
        else if (r.isEmpty()) item { Text("Sin resultados.", color = GRAY) }
        else items(r.chunked(cols)) { row -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { row.forEach { Poster(it, onOpen) } } }
    }
}

@Composable
fun Multiview(src: Source, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var active by remember { mutableStateOf(0) }
    DisposableEffect(Unit) {
        val act = ctx as? Activity
        act?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        onDispose { act?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
    }
    val list = Store.mv.toList()
    if (list.isEmpty()) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Column(Modifier.fillMaxSize()) {
            list.chunked(2).forEach { row ->
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    row.forEach { m ->
                        key(m.id) {
                            Tile(src.url(m), m.name, list.indexOf(m) == active, { active = list.indexOf(m) },
                                { Store.mv.remove(m); active = 0 }, Modifier.weight(1f).fillMaxHeight())
                        }
                    }
                    if (row.size == 1 && list.size > 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        TextButton(onClick = onBack, modifier = Modifier.align(Alignment.TopStart).padding(top = 8.dp)) { Text("← Salir", color = Color.White) }
        Text("Toca para activar el audio · mantén pulsado para quitar", color = GRAY, fontSize = 11.sp, modifier = Modifier.align(Alignment.BottomCenter).padding(4.dp))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Tile(url: String, name: String, active: Boolean, onClick: () -> Unit, onRemove: () -> Unit, modifier: Modifier) {
    val ctx = LocalContext.current
    val exo = remember(url) {
        ExoPlayer.Builder(ctx).setMediaSourceFactory(DefaultMediaSourceFactory(Dl.http())).build().apply {
            setMediaItem(MediaItem.fromUri(url)); prepare(); playWhenReady = true
        }
    }
    DisposableEffect(exo) { onDispose { exo.release() } }
    LaunchedEffect(active, exo) { exo.volume = if (active) 1f else 0f }
    Box(modifier.border(2.dp, if (active) BLUE else Color.Transparent)) {
        AndroidView(factory = { c -> PlayerView(c).apply { player = exo; useController = false } }, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().combinedClickable(onClick = onClick, onLongClick = onRemove))
        Text(name, color = Color.White, fontSize = 12.sp, maxLines = 1, modifier = Modifier.align(Alignment.BottomStart).background(Color(0x99000000)).padding(horizontal = 6.dp, vertical = 2.dp))
    }
}
