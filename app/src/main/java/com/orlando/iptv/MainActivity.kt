package com.orlando.iptv

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

val BG = Color(0xFF040714)
val CARD = Color(0xFF1A1D29)
val BLUE = Color(0xFF0063E5)
val GRAY = Color(0xFFCACACA)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = BLUE, background = BG, surface = BG)) {
                App(this)
            }
        }
    }
}

@Composable
fun App(ctx: Context) {
    val prefs = remember { ctx.getSharedPreferences("iptv", Context.MODE_PRIVATE) }
    var api by remember {
        mutableStateOf(prefs.getString("url", null)?.let {
            Xtream(it, prefs.getString("user", "") ?: "", prefs.getString("pass", "") ?: "")
        })
    }
    var playing by remember { mutableStateOf<String?>(null) }
    var detail by remember { mutableStateOf<Item?>(null) }
    BackHandler(enabled = playing != null || detail != null) {
        if (playing != null) playing = null else detail = null
    }
    Surface(Modifier.fillMaxSize(), color = BG, contentColor = Color.White) {
        val a = api
        val p = playing
        val d = detail
        if (a == null) {
            Login { u, us, pw ->
                prefs.edit().putString("url", u).putString("user", us).putString("pass", pw).apply()
                api = Xtream(u, us, pw)
            }
        } else if (p != null) {
            Player(p)
        } else if (d != null) {
            DetailScreen(a, d, { detail = null }) { playing = it }
        } else {
            Home(a, { i -> if (i.kind == Kind.LIVE) playing = a.url(i) else detail = i }) {
                prefs.edit().clear().apply()
                api = null
            }
        }
    }
}

@Composable
fun Login(onOk: (String, String, String) -> Unit) {
    var url by remember { mutableStateOf("") }
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var err by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("IPTV", fontSize = 44.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(url, { url = it }, label = { Text("Servidor (http://host:puerto)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(user, { user = it }, label = { Text("Usuario") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(pass, { pass = it }, label = { Text("Contraseña") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
                busy = true
                err = ""
                scope.launch {
                    val ok = withContext(Dispatchers.IO) { runCatching { Xtream(url, user, pass).login() }.getOrDefault(false) }
                    busy = false
                    if (ok) onOk(url, user, pass) else err = "No se pudo iniciar sesión. Revisa los datos."
                }
            },
            enabled = !busy && url.isNotBlank(),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) { Text(if (busy) "Conectando..." else "ENTRAR", fontWeight = FontWeight.Bold) }
        if (err.isNotEmpty()) Text(err, color = Color(0xFFFF6B6B), modifier = Modifier.padding(top = 12.dp))
    }
}

@Composable
fun Home(api: Xtream, onOpen: (Item) -> Unit, onLogout: () -> Unit) {
    var tab by remember { mutableStateOf(Kind.MOVIE) }
    Scaffold(
        containerColor = BG,
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF0F1224)) {
                listOf(Kind.MOVIE to ("🎬" to "Películas"), Kind.SERIES to ("📺" to "Series"), Kind.LIVE to ("🔴" to "En vivo"))
                    .forEach { (k, v) ->
                        NavigationBarItem(selected = tab == k, onClick = { tab = k }, icon = { Text(v.first) }, label = { Text(v.second) })
                    }
            }
        }
    ) { pad -> Box(Modifier.padding(pad)) { Shelf(api, tab, onOpen, onLogout) } }
}

@Composable
fun Shelf(api: Xtream, kind: Kind, onOpen: (Item) -> Unit, onLogout: () -> Unit) {
    val cats by produceState<List<Category>?>(null, kind) {
        value = null
        value = withContext(Dispatchers.IO) { runCatching { api.categories(kind) }.getOrDefault(emptyList()) }
    }
    val list = cats
    if (list == null) {
        Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        return
    }
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("IPTV", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
                TextButton(onClick = onLogout) { Text("Salir", color = GRAY) }
            }
        }
        itemsIndexed(list) { idx, c -> CategoryRow(api, kind, c, idx == 0, onOpen) }
    }
}

@Composable
fun CategoryRow(api: Xtream, kind: Kind, cat: Category, hero: Boolean, onOpen: (Item) -> Unit) {
    val state by produceState<List<Item>?>(null, cat.id) {
        value = withContext(Dispatchers.IO) { runCatching { api.items(kind, cat.id) }.getOrDefault(emptyList()) }
    }
    val loaded = state ?: return
    if (loaded.isEmpty()) return
    Column {
        if (hero && kind != Kind.LIVE) Hero(loaded.firstOrNull { it.img.isNotBlank() } ?: loaded.first(), onOpen)
        Text(cat.name, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(loaded.take(40)) { Poster(it, onOpen) }
        }
    }
}

@Composable
fun Hero(media: Item, onOpen: (Item) -> Unit) {
    Box(Modifier.fillMaxWidth().height(420.dp)) {
        AsyncImage(model = media.img, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to BG)))
        Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
            Text(media.name, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(12.dp))
            Button(onClick = { onOpen(media) }, colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black)) {
                Text("▶  VER AHORA", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun Poster(media: Item, onOpen: (Item) -> Unit) {
    val live = media.kind == Kind.LIVE
    Column(Modifier.width(if (live) 140.dp else 120.dp).clickable { onOpen(media) }) {
        AsyncImage(
            model = media.img,
            contentDescription = media.name,
            contentScale = if (live) ContentScale.Fit else ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(if (live) 80.dp else 180.dp).clip(RoundedCornerShape(8.dp)).background(CARD)
        )
        Text(media.name, color = GRAY, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
fun DetailScreen(api: Xtream, media: Item, onBack: () -> Unit, onPlay: (String) -> Unit) {
    val info by produceState<Detail?>(null, media.id) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                if (media.kind == Kind.SERIES) api.series(media.id) else Detail(api.movieDetail(media.id), emptyList())
            }.getOrDefault(Detail("", emptyList()))
        }
    }
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Box(Modifier.fillMaxWidth().height(380.dp)) {
                AsyncImage(model = media.img, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.4f to Color.Transparent, 1f to BG)))
                TextButton(onClick = onBack, modifier = Modifier.align(Alignment.TopStart).padding(top = 24.dp, start = 4.dp)) {
                    Text("←  Atrás", color = Color.White)
                }
            }
        }
        item {
            Column(Modifier.padding(16.dp)) {
                Text(media.name, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                if (media.rating.isNotBlank()) Text("★ ${media.rating}", color = GRAY, modifier = Modifier.padding(top = 4.dp))
                if (media.kind == Kind.MOVIE) {
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { onPlay(api.url(media)) }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text("▶  REPRODUCIR", fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(info?.plot?.ifBlank { "Sin descripción." } ?: "Cargando...", color = GRAY)
            }
        }
        info?.episodes?.groupBy { it.season }?.forEach { (s, eps) ->
            item { Text("Temporada $s", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(16.dp, 12.dp, 16.dp, 4.dp)) }
            items(eps) { e ->
                Text(
                    "${e.num}. ${e.title}",
                    color = GRAY,
                    modifier = Modifier.fillMaxWidth().clickable { onPlay(api.episodeUrl(e)) }.padding(16.dp, 10.dp)
                )
            }
        }
    }
}

@Composable
fun Player(url: String) {
    val ctx = LocalContext.current
    val exo = remember(url) {
        ExoPlayer.Builder(ctx)
            .setMediaSourceFactory(DefaultMediaSourceFactory(DefaultHttpDataSource.Factory().setAllowCrossProtocolRedirects(true).setUserAgent("Mozilla/5.0")))
            .build().apply {
                setMediaItem(MediaItem.fromUri(url))
                prepare()
                playWhenReady = true
            }
    }
    DisposableEffect(exo) {
        val act = ctx as? Activity
        act?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        onDispose {
            exo.release()
            act?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }
    AndroidView(
        factory = { c -> PlayerView(c).apply { player = exo; keepScreenOn = true } },
        modifier = Modifier.fillMaxSize().background(Color.Black)
    )
}
