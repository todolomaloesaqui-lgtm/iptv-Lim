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

const val APP_NAME = "Lumio"
val BG = Color(0xFF000000)
val CARD = Color(0xFF121212)
val BLUE = Color(0xFF0063E5)
val GRAY = Color(0xFFCACACA)
val ORANGE = Color(0xFFFF6A00)
val LocalWide = compositionLocalOf { false }

enum class Section(val icon: String, val label: String) {
    LIVE("📺", "TV en vivo"), MOVIES("🎬", "Películas"), SERIES("🎞️", "Series"), DOWNLOADS("⬇️", "Descargas"), SETTINGS("⚙️", "Ajustes")
}

fun Section.kind() = when (this) { Section.MOVIES -> Kind.MOVIE; Section.SERIES -> Kind.SERIES; else -> Kind.LIVE }
data class Play(val urls: List<String>, val titles: List<String>, val index: Int, val item: Item?, val startMs: Long = 0, val live: Boolean = false)

class MainActivity : ComponentActivity() {
    private val notif = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.init(this)
        Playback.resize = Store.resizeMode()
        if (Build.VERSION.SDK_INT >= 28) {
            window.attributes = window.attributes.apply { layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES }
        }
        if (Build.VERSION.SDK_INT >= 33) notif.launch(Manifest.permission.POST_NOTIFICATIONS)
        setContent { MaterialTheme(colorScheme = darkColorScheme(primary = BLUE, background = BG, surface = BG)) { App() } }
    }

    override fun onUserLeaveHint() {
        if (Playback.current != null && Store.pipOnLeave() && Build.VERSION.SDK_INT >= 26) {
            enterPictureInPictureMode(PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).build())
        }
    }

    override fun onStart() {
        super.onStart()
        Playback.setVideoEnabled(true)
    }

    override fun onStop() {
        super.onStop()
        if (isInPictureInPictureMode) {
            Playback.stop()
        } else if (Store.bgPlay()) {
            Playback.setVideoEnabled(false)
        } else {
            Playback.exo?.playWhenReady = false
        }
    }

    override fun onDestroy() {
        if (isFinishing) Playback.stop()
        super.onDestroy()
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
    val ctx = LocalContext.current
    val act = ctx as? Activity
    val cfg = LocalConfiguration.current
    val tv = (cfg.uiMode and Configuration.UI_MODE_TYPE_MASK) == Configuration.UI_MODE_TYPE_TELEVISION
    val wide = tv || cfg.screenWidthDp >= 840
    val landscapePhone = !wide && cfg.screenWidthDp > cfg.screenHeightDp
    var src by remember { mutableStateOf(Store.loadSource()) }
    var detail by remember { mutableStateOf<Item?>(null) }
    var multi by remember { mutableStateOf(false) }
    val cur = Playback.current
    val fsNow = cur != null && (Playback.fs || (landscapePhone && Playback.expanded))
    SideEffect { Playback.src = src }
    LaunchedEffect(cur != null) { if (cur != null) while (true) { delay(5000); Playback.saveHist() } }
    LaunchedEffect(Playback.fs) {
        act?.requestedOrientation = if (Playback.fs) ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE else ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }
    LaunchedEffect(fsNow) {
        val w = act?.window
        if (w != null) {
            val ctl = WindowCompat.getInsetsController(w, w.decorView)
            if (fsNow) {
                ctl.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                ctl.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                ctl.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }
    BackHandler(enabled = Playback.chanList || Playback.fs || Playback.expanded || detail != null || multi) {
        if (Playback.chanList) Playback.chanList = false
        else if (Playback.fs) Playback.fs = false
        else if (Playback.expanded) Playback.collapse()
        else if (detail != null) detail = null
        else multi = false
    }
    CompositionLocalProvider(LocalWide provides wide) {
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
    if (LocalWide.current) {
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
            if (!liveOpen) FloatingNav(sections, Nav.sec) { Nav.sec = it; Nav.searching = false }
        }
    }
}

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
fun FloatingNav(sections: List<Section>, sel: Section, onSel: (Section) -> Unit) {
    val expanded = Nav.navExpanded
    val screenW = LocalConfiguration.current.screenWidthDp
    val fullW = sections.size * 52 + 16
    val target = if (expanded) ((screenW - fullW) / 2).coerceAtLeast(8) else 16
    val start by animateDpAsState(target.dp, label = "navStart")
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomStart) {
        Row(
            Modifier.padding(start = start, bottom = 12.dp).navigationBarsPadding()
                .clip(RoundedCornerShape(36.dp)).background(Color(0xEE0A0A0A)).border(1.dp, Color(0xFF242424), RoundedCornerShape(36.dp)).padding(6.dp),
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
                        Modifier.width(52.dp).clip(RoundedCornerShape(28.dp)).background(if (on) Color(0xFF262626) else Color.Transparent)
                            .clickable { if (!expanded) Nav.navExpanded = true else onSel(t) }.padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) { NavIcon(t, if (on) Color.White else Color(0xFF8A8A8A)) }
                }
            }
        }
    }
}

@Composable
fun SettingHeader(t: String) {
    Text(t.uppercase(), color = ORANGE, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.padding(top = 26.dp, bottom = 8.dp))
}

@Composable
fun SettingSwitch(label: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Color.White, modifier = Modifier.weight(1f))
        Switch(checked = on, onCheckedChange = onChange)
    }
}

@Composable
fun OptChip(label: String, on: Boolean, onClick: () -> Unit) {
    Text(
        label, color = if (on) Color.White else GRAY, fontSize = 13.sp,
        modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(if (on) BLUE else Color(0xFF111111)).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp)
    )
}

@Composable
fun SettingsScreen(onRefresh: () -> Unit, onLogout: () -> Unit) {
    val ctx = LocalContext.current
    var buf by remember { mutableStateOf(Store.bufferSec()) }
    var ref by remember { mutableStateOf(Store.refreshHours()) }
    var auto by remember { mutableStateOf(Store.autoDlNext()) }
    var wifi by remember { mutableStateOf(Store.wifiOnly()) }
    var bg by remember { mutableStateOf(Store.bgPlay()) }
    var pip by remember { mutableStateOf(Store.pipOnLeave()) }
    var swUp by remember { mutableStateOf(Store.swipeUpNext()) }
    var aud by remember { mutableStateOf(Store.audioLang()) }
    var sub by remember { mutableStateOf(Store.subLang()) }
    var fmt by remember { mutableStateOf(Playback.resize) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("Ajustes", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)

        SettingHeader("Reproducción")
        Text("Tiempo de búfer: " + (if (buf == 0) "automático" else "$buf s"), color = Color.White)
        Slider(
            value = buf.toFloat(), onValueChange = { buf = (it / 10f).roundToInt() * 10 }, valueRange = 0f..180f, steps = 17,
            onValueChangeFinished = { Store.setBufferSec(buf); Playback.rebuildIfIdle() }
        )
        Text("Se aplica al iniciar el siguiente contenido.", color = GRAY, fontSize = 12.sp)
        Spacer(Modifier.height(12.dp))
        Text("Idioma de audio", color = Color.White)
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Español" to "es", "Inglés" to "en", "Original" to "").forEach { (n, v) ->
                OptChip(n, aud == v) { aud = v; Store.setAudioLang(v); Playback.applyTrackPrefs() }
            }
        }
        Text("Subtítulos", color = Color.White)
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Español" to "es", "Inglés" to "en", "Ninguno" to "").forEach { (n, v) ->
                OptChip(n, sub == v) { sub = v; Store.setSubLang(v); Playback.applyTrackPrefs() }
            }
        }
        Text("Formato en pantalla completa", color = Color.White)
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RESIZE_LABELS.forEachIndexed { i, n -> OptChip(n, fmt == i) { fmt = i; Playback.resize = i; Store.setResizeMode(i) } }
        }
        SettingSwitch("Seguir reproduciendo en segundo plano", bg) { bg = it; Store.setBgPlay(it) }
        SettingSwitch("Imagen en imagen al salir de la app", pip) { pip = it; Store.setPipOnLeave(it) }
        SettingSwitch("Deslizar hacia arriba = siguiente canal", swUp) { swUp = it; Store.setSwipeUpNext(it) }

        SettingHeader("Descargas")
        SettingSwitch("Descargar el siguiente episodio automáticamente", auto) { auto = it; Store.setAutoDlNext(it) }
        SettingSwitch("Descargar solo con Wi-Fi", wifi) { wifi = it; Store.setWifiOnly(it); Dl.applyRequirements(ctx) }
        OutlinedButton(onClick = {
            Dl.removeAll(ctx)
            Toast.makeText(ctx, "Descargas borradas", Toast.LENGTH_SHORT).show()
        }) { Text("Borrar todas las descargas") }

        SettingHeader("Lista y contenido")
        Text("Actualizar la lista automáticamente", color = Color.White)
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Nunca" to 0, "1 h" to 1, "6 h" to 6, "12 h" to 12, "24 h" to 24, "48 h" to 48).forEach { (n, v) ->
                OptChip(n, ref == v) { ref = v; Store.setRefreshHours(v) }
            }
        }
        Spacer(Modifier.height(8.dp))
        Button(onClick = {
            onRefresh()
            Toast.makeText(ctx, "Actualizando contenido…", Toast.LENGTH_SHORT).show()
        }) { Text("Actualizar contenido ahora") }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = {
            Store.unhide("")
            Toast.makeText(ctx, "Categorías restauradas", Toast.LENGTH_SHORT).show()
        }) { Text("Mostrar categorías ocultas") }

        SettingHeader("Cuenta")
        Button(onClick = onLogout) { Text("Cerrar sesión") }
        Spacer(Modifier.height(16.dp))
        Text("$APP_NAME 1.2.2", color = GRAY, fontSize = 12.sp)
        Spacer(Modifier.height(100.dp))
    }
}

@Composable
fun RoundBtn(icon: String, onClick: () -> Unit) {
    Box(Modifier.size(44.dp).clip(CircleShape).background(Color(0xFF111111)).clickable(onClick = onClick), Alignment.Center) { Text(icon, fontSize = 18.sp) }
}

@Composable
fun ToggleIcon(icon: String, on: Boolean, onClick: () -> Unit) {
    Box(Modifier.clip(RoundedCornerShape(20.dp)).background(if (on) ORANGE else Color.Transparent).clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 8.dp)) {
        Text(icon, fontSize = 18.sp)
    }
}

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
    Column(Modifier.fillMaxSize()) {
        if (s != null) {
            VideoArea(onCollapse = { Playback.collapse(); Nav.guide = false })
            val num = (sh?.indexOfFirst { it.id == s.id } ?: -1) + 1
            Row(Modifier.fillMaxWidth().background(Color(0xFF111111)).padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                if (num > 0) {
                    Box(Modifier.background(ORANGE, RoundedCornerShape(8.dp)).padding(horizontal = 10.dp, vertical = 4.dp)) {
                        Text("$num", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(12.dp))
                }
                Text(s.name.uppercase(), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text(
                    "＋▦", color = GRAY, fontSize = 16.sp,
                    modifier = Modifier.clickable {
                        val msg = when {
                            Store.mv.any { it.id == s.id } -> "Ya está en Multiview"
                            Store.mv.size >= 4 -> "Multiview admite hasta 4 canales"
                            else -> { Store.mv.add(s); "Añadido a Multiview (${Store.mv.size}/4)" }
                        }
                        Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
                    }.padding(8.dp)
                )
                Row(Modifier.background(Color(0xFF1C1C1C), RoundedCornerShape(24.dp)).padding(4.dp)) {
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
                RoundBtn("🔍") { Nav.liveSearch = !Nav.liveSearch; if (!Nav.liveSearch) Nav.liveQuery = "" }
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
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp))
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
        Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().clip(shape).border(1.dp, Color(0xFF242424), shape)
            .background(Color(0xFF050505)).focusBorder().clickable(onClick = onClick).padding(14.dp)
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
                    LinearProgressIndicator(progress = { frac }, modifier = Modifier.fillMaxWidth().height(3.dp), color = Color.White, trackColor = Color(0xFF1C1C1C))
                } else {
                    Text("En vivo", color = ORANGE, fontSize = 13.sp)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(if (fav) "♥" else "♡", color = if (fav) ORANGE else GRAY, fontSize = 22.sp, modifier = Modifier.clickable { Store.toggleFav(c) }.padding(4.dp))
                if (progs.size > 1) Text(if (open) "⌃" else "⌄", color = GRAY, fontSize = 20.sp, modifier = Modifier.clickable { open = !open }.padding(4.dp))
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
            .background(if (selected) Color(0xFF1C1C1C) else Color.Transparent).focusBorder().clickable(onClick = onClick).padding(10.dp),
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
        Text(if (fav) "♥" else "♡", color = if (fav) ORANGE else GRAY, fontSize = 24.sp, modifier = Modifier.clickable { Store.toggleFav(c) }.padding(8.dp))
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
                modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(if (on) BLUE else Color(0xFF111111)).clickable { onPick(i) }.padding(horizontal = 14.dp, vertical = 8.dp)
            )
        }
    }
}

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
    val cols = if (LocalWide.current) 6 else 3
    val gw = ((cfg.screenWidthDp - 32 - 10 * (cols - 1)) / cols).dp
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(APP_NAME.uppercase(), fontSize = 24.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp, color = BLUE)
            RoundBtn("🔍", onSearch)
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
    val s = if (LocalWide.current) 1.3f else 1f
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
                modifier = (if (onLong != null) Modifier.combinedClickable(onClick = {}, onLongClick = onLong) else Modifier).weight(1f)
            )
            if (more) Text("Ver más ›", color = BLUE, fontSize = 13.sp, modifier = Modifier.clickable { onMore?.invoke() }.padding(4.dp))
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(if (more) list.take(6) else list.take(60)) { Poster(it, onOpen) }
            if (more) item { MoreTile { onMore?.invoke() } }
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
fun Poster(media: Item, onOpen: (Item) -> Unit, width: Dp? = null) {
    val ctx = LocalContext.current
    val s = if (LocalWide.current) 1.3f else 1f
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
            Modifier.padding(top = 14.dp, start = 16.dp).size(48.dp).clip(CircleShape).background(Color(0x99000000)).clickable(onClick = onBack),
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
                            Text("★", color = Color(0xFFFFB300), fontSize = 16.sp)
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
        GlassButton("⬇", compact = true, modifier = Modifier.padding(horizontal = 8.dp), onClick = onDownload)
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
    fun playFrom(i: Int) = Playback.start(
        ctx, Play(eps.map { src.episodeUrl(it) }, eps.map { "T${it.season}·E${it.num} ${it.title}" }, i, media)
    )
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
                                onClick = { Playback.start(ctx, Play(listOf(src.url(media)), listOf(media.name), 0, media)) },
                                modifier = Modifier.height(46.dp)
                            ) { Text("▶  Reproducir", fontWeight = FontWeight.Bold) }
                            GlassButton("⬇  Descargar") { download(src.url(media), media.name) }
                        } else if (eps.isNotEmpty()) {
                            Button(onClick = { playFrom(0) }, modifier = Modifier.height(46.dp)) { Text("▶  Ver ahora", fontWeight = FontWeight.Bold) }
                        }
                        OutlinedButton(onClick = { Store.toggleFav(media) }, modifier = Modifier.height(46.dp)) { Text(if (fav) "♥" else "♡") }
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
        item { Spacer(Modifier.height(100.dp)) }
    }
}

fun hm(sec: Long): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(sec * 1000))

@Composable
fun Search(src: Source, onOpen: (Item) -> Unit, onClose: () -> Unit) {
    val q = Nav.searchQ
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
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onClose) { Text("←", color = Color.White, fontSize = 20.sp) }
                OutlinedTextField(q, { Nav.searchQ = it }, label = { Text("Buscar películas, series y canales") }, singleLine = true, modifier = Modifier.weight(1f))
            }
        }
        if (busy) item { Text("Buscando...", color = GRAY) }
        else if (r == null) item { Text("Escribe al menos 2 letras.", color = GRAY) }
        else if (r.isEmpty()) item { Text("Sin resultados.", color = GRAY) }
        else items(r.chunked(cols)) { row -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { row.forEach { Poster(it, onOpen) } } }
        item { Spacer(Modifier.height(100.dp)) }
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
        ExoPlayer.Builder(ctx, DefaultRenderersFactory(ctx).setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)).setMediaSourceFactory(DefaultMediaSourceFactory(Dl.http())).build().apply {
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


@Composable
fun PlayerSurface(modifier: Modifier, controller: Boolean = true, swipe: Boolean = false, fullscreen: Boolean = false) {
    val ctx = LocalContext.current
    val cfg = LocalConfiguration.current
    val e = Playback.exo ?: Playback.player(ctx)
    AndroidView(
        factory = { c ->
            val live = Playback.current?.live == true
            val det = GestureDetector(c, object : GestureDetector.SimpleOnGestureListener() {
                override fun onFling(e1: MotionEvent?, e2: MotionEvent, velocityX: Float, velocityY: Float): Boolean {
                    if (e1 == null) return false
                    val dy = e2.y - e1.y
                    val dx = e2.x - e1.x
                    if (Math.abs(dy) > 120 && Math.abs(dy) > Math.abs(dx) * 1.5f && Math.abs(velocityY) > 300) {
                        Playback.zap(c, if ((dy < 0) == Store.swipeUpNext()) 1 else -1)
                        return true
                    }
                    return false
                }
            })
            PlayerView(c).apply {
                player = e
                keepScreenOn = true
                setShowSubtitleButton(true)
                setShowNextButton(!live)
                setShowPreviousButton(!live)
                setRepeatToggleModes(RepeatModeUtil.REPEAT_TOGGLE_MODE_ONE or RepeatModeUtil.REPEAT_TOGGLE_MODE_ALL)
                setFullscreenButtonClickListener { Playback.fs = !Playback.fs }
                if (swipe && live) setOnTouchListener { _, ev -> det.onTouchEvent(ev) }
                if (controller) {
                    Playback.ctrl = false
                    setControllerVisibilityListener(PlayerView.ControllerVisibilityListener { v -> Playback.ctrl = v == View.VISIBLE })
                    post { showController() }
                }
            }
        },
        update = {
            it.useController = controller && !AppState.inPip
            it.player = e
            val vr = Playback.videoRatio
            val sr = cfg.screenWidthDp.toFloat() / cfg.screenHeightDp.coerceAtLeast(1)
            it.resizeMode = if (!fullscreen) AspectRatioFrameLayout.RESIZE_MODE_FIT else when (Playback.resize) {
                1 -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                2 -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                3 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                else -> if (vr > 0f && Math.abs(vr / sr - 1f) < 0.25f) AspectRatioFrameLayout.RESIZE_MODE_ZOOM else AspectRatioFrameLayout.RESIZE_MODE_FIT
            }
        },
        modifier = modifier
    )
}

@Composable
fun BoxScope.VideoOverlays() {
    val b = Playback.banner
    LaunchedEffect(b) { if (b.isNotEmpty()) { delay(2500); Playback.banner = "" } }
    if (b.isNotEmpty()) {
        Text(b, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 20.dp).background(Color(0x99000000), RoundedCornerShape(12.dp)).padding(horizontal = 14.dp, vertical = 6.dp))
    }
    val np = Playback.nextPrompt
    val pctx = LocalContext.current
    LaunchedEffect(np) { if (np != null) { delay(15000); if (Playback.nextPrompt == np) Playback.nextPrompt = null } }
    if (np != null) {
        Column(
            Modifier.align(Alignment.TopStart).padding(12.dp).background(Color(0xCC000000), RoundedCornerShape(14.dp))
                .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(14.dp)).padding(12.dp)
        ) {
            Text("¿Descargar el siguiente episodio?", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(np.title, color = GRAY, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 240.dp))
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassButton("⬇ Sí", compact = true) { Playback.downloadNext(pctx) }
                GlassButton("No", compact = true) { Playback.nextPrompt = null }
                GlassButton("Siempre", compact = true) { Store.setAutoDlNext(true); Playback.downloadNext(pctx) }
            }
        }
    }
    val n = Playback.note
    if (n.isNotEmpty()) {
        Text(n, color = Color(0xFFFFB74D), fontSize = 12.sp,
            modifier = Modifier.align(Alignment.BottomStart).padding(8.dp).background(Color(0xAA000000), RoundedCornerShape(6.dp)).padding(6.dp))
    }
}

@Composable
fun VideoArea(onCollapse: () -> Unit) {
    var drag by remember { mutableStateOf(0f) }
    Column(Modifier.fillMaxWidth().background(Color.Black)) {
        Row(
            Modifier.fillMaxWidth().height(36.dp)
                .pointerInput(Unit) { detectVerticalDragGestures(onDragEnd = { if (drag > 60f) onCollapse(); drag = 0f }) { _, dy -> drag += dy } }
                .clickable(onClick = onCollapse),
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
        ) { Text("⌄", color = GRAY, fontSize = 22.sp) }
        Box(Modifier.fillMaxWidth(), Alignment.Center) {
            Box(Modifier.widthIn(max = 680.dp).fillMaxWidth().aspectRatio(16f / 9f)) {
                PlayerSurface(Modifier.fillMaxSize(), swipe = true)
                VideoOverlays()
                ZapButtons()
            }
        }
    }
}

@Composable
fun BoxScope.ZapButtons() {
    val cur = Playback.current
    if (cur == null || !cur.live || !Playback.ctrl || Playback.channels.isEmpty()) return
    val ctx = LocalContext.current
    Box(Modifier.align(Alignment.CenterStart).padding(start = 12.dp)) { MiniBtn("⏮") { Playback.zap(ctx, -1) } }
    Box(Modifier.align(Alignment.CenterEnd).padding(end = 12.dp)) { MiniBtn("⏭") { Playback.zap(ctx, 1) } }
}

@Composable
fun ChannelPanel(modifier: Modifier) {
    val ctx = LocalContext.current
    val list = Playback.channels
    val curId = Playback.current?.item?.id
    val idx = list.indexOfFirst { it.id == curId }
    val state = rememberLazyListState(initialFirstVisibleItemIndex = (idx - 2).coerceAtLeast(0))
    Column(modifier.fillMaxHeight().width(300.dp).background(Color(0xF2000000))) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Canales", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            TextButton(onClick = { Playback.chanList = false }) { Text("✕", color = GRAY) }
        }
        LazyColumn(state = state) {
            itemsIndexed(list) { i, c ->
                val on = c.id == curId
                Row(
                    Modifier.fillMaxWidth().background(if (on) Color(0xFF1C1C1C) else Color.Transparent)
                        .clickable { Playback.selectChannel(ctx, c) }.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${i + 1}", color = GRAY, fontSize = 12.sp, modifier = Modifier.width(30.dp))
                    AsyncImage(model = c.img, contentDescription = null, contentScale = ContentScale.Fit,
                        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).background(CARD))
                    Spacer(Modifier.width(10.dp))
                    Text(c.name.uppercase(), color = if (on) ORANGE else Color.White, fontSize = 14.sp,
                        fontWeight = if (on) FontWeight.Bold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
fun FullscreenView() {
    val cur = Playback.current
    val live = cur != null && cur.live
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        PlayerSurface(Modifier.fillMaxSize(), swipe = true, fullscreen = true)
        VideoOverlays()
        ZapButtons()
        if (Playback.ctrl) {
            Text(
                "⤢ " + RESIZE_LABELS[Playback.resize], color = Color.White, fontSize = 13.sp,
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 20.dp, end = 16.dp)
                    .background(Color(0x99000000), RoundedCornerShape(20.dp)).clickable { Playback.cycleResize() }.padding(horizontal = 14.dp, vertical = 8.dp)
            )
            if (live && Playback.channels.isNotEmpty()) {
                Text(
                    "☰ Canales", color = Color.White, fontSize = 13.sp,
                    modifier = Modifier.align(Alignment.TopStart).padding(top = 20.dp, start = 16.dp)
                        .background(Color(0x99000000), RoundedCornerShape(20.dp)).clickable { Playback.chanList = true }.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }
        if (Playback.ctrl) VolumePill(Modifier.align(Alignment.TopEnd).padding(top = 64.dp, end = 16.dp))
        if (live && Playback.chanList) ChannelPanel(Modifier.align(Alignment.CenterEnd))
    }
}

fun miniSkip(ctx: android.content.Context, d: Int) {
    val e = Playback.exo ?: return
    val cur = Playback.current ?: return
    if (cur.live) Playback.zap(ctx, d)
    else if (d > 0 && e.hasNextMediaItem()) e.seekToNextMediaItem()
    else if (d < 0 && e.hasPreviousMediaItem()) e.seekToPreviousMediaItem()
    else e.seekTo((e.currentPosition + d * 10_000L).coerceAtLeast(0L))
}

@Composable
fun MiniBtn(label: String, big: Boolean = false, onClick: () -> Unit) {
    Box(Modifier.size(if (big) 46.dp else 38.dp).clip(CircleShape).background(Color(0x77000000)).clickable(onClick = onClick), Alignment.Center) {
        Text(label, color = Color.White, fontSize = if (big) 22.sp else 17.sp)
    }
}

@Composable
fun MiniPlayer(onExpand: () -> Unit) {
    val e = Playback.exo ?: return
    val ctx = LocalContext.current
    val cfg = LocalConfiguration.current
    val d = LocalDensity.current.density
    val sw = cfg.screenWidthDp * d
    val sh = cfg.screenHeightDp * d
    val mw = 240f * d
    val mh = 135f * d
    var pos by remember { mutableStateOf(Nav.miniPos ?: Offset(sw - mw - 16f * d, sh - mh - 96f * d)) }
    val vis = remember { MutableTransitionState(false).apply { targetState = true } }
    var show by remember { mutableStateOf(true) }
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(show, tick) { if (show) { delay(3000); show = false } }
    val px = pos.x.coerceIn(0f, (sw - mw).coerceAtLeast(0f))
    val py = pos.y.coerceIn(0f, (sh - mh).coerceAtLeast(0f))
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visibleState = vis,
            modifier = Modifier.offset { IntOffset(px.roundToInt(), py.roundToInt()) }.pointerInput(sw, sh) {
                detectDragGestures(onDragEnd = { Nav.miniPos = pos }) { change, drag ->
                    change.consume()
                    pos = Offset(
                        (pos.x + drag.x).coerceIn(0f, (sw - mw).coerceAtLeast(0f)),
                        (pos.y + drag.y).coerceIn(0f, (sh - mh).coerceAtLeast(0f))
                    )
                }
            },
            enter = fadeIn() + scaleIn(initialScale = 0.3f, transformOrigin = TransformOrigin(0.5f, 0f)) + slideInVertically { -it / 3 }
        ) {
            Box(
                Modifier.width(240.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(14.dp)).background(Color.Black)
                    .border(1.dp, Color(0xFF242424), RoundedCornerShape(14.dp))
            ) {
                PlayerSurface(Modifier.fillMaxSize(), controller = false)
                Box(Modifier.fillMaxSize().clickable { if (!show) show = true else onExpand() })
                AnimatedVisibility(visible = show, modifier = Modifier.fillMaxSize(), enter = fadeIn(), exit = fadeOut()) {
                    Box(Modifier.fillMaxSize().background(Color(0x55000000))) {
                        Row(Modifier.align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            MiniBtn("⏮") { tick++; miniSkip(ctx, -1) }
                            MiniBtn(if (Playback.playing) "⏸" else "▶", big = true) { tick++; e.playWhenReady = !e.playWhenReady }
                            MiniBtn("⏭") { tick++; miniSkip(ctx, 1) }
                        }
                        Text("✕", color = Color.White, modifier = Modifier.align(Alignment.TopEnd).clickable { Playback.stop() }.padding(10.dp))
                        Text(
                            Playback.title, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().background(Color(0x77000000)).padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GenericExpanded() {
    Column(Modifier.fillMaxSize()) {
        VideoArea(onCollapse = { Playback.collapse() })
        Column(Modifier.padding(16.dp)) {
            Text(Playback.title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(16.dp))
            OutlinedButton(onClick = { Playback.stop() }) { Text("Cerrar reproducción") }
        }
    }
}


@Composable
fun GlassButton(text: String, modifier: Modifier = Modifier, compact: Boolean = false, onClick: () -> Unit) {
    val shape = RoundedCornerShape(if (compact) 18.dp else 24.dp)
    Box(
        modifier.clip(shape)
            .background(Brush.horizontalGradient(listOf(Color(0x66FF6A00), Color(0x440063E5))))
            .border(1.dp, Color(0x77FFFFFF), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = if (compact) 12.dp else 18.dp, vertical = if (compact) 6.dp else 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = if (compact) 13.sp else 14.sp)
    }
}

@Composable
fun VolumePill(modifier: Modifier) {
    val ctx = LocalContext.current
    val am = remember { ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val max = remember { am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var vol by remember { mutableStateOf(am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()) }
    LaunchedEffect(Unit) { while (true) { vol = am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat(); delay(600) } }
    Row(modifier.background(Color(0x99000000), RoundedCornerShape(24.dp)).padding(start = 14.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(if (vol <= 0f) "🔇" else if (vol < max / 2f) "🔉" else "🔊", fontSize = 16.sp)
        Slider(
            value = vol, onValueChange = { vol = it; am.setStreamVolume(AudioManager.STREAM_MUSIC, it.roundToInt(), 0) },
            valueRange = 0f..max.toFloat(), modifier = Modifier.width(150.dp)
        )
    }
}
