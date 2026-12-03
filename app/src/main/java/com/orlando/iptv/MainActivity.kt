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
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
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
import coil.Coil
import coil.ImageLoader
import coil.compose.AsyncImage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val APP_NAME = "Lumio"
// Colores del tema: en Android 12+ se llenan con Monet (colores del fondo de pantalla).
var BG: Color by mutableStateOf(Color(0xFF000000))
var CARD: Color by mutableStateOf(Color(0xFF121212))
var BLUE: Color by mutableStateOf(Color(0xFFE50914))      // acento
var ORANGE: Color by mutableStateOf(Color(0xFFE50914))    // acento
var ONACC: Color by mutableStateOf(Color.White)           // texto sobre el acento
var SURF: Color by mutableStateOf(Color(0xFF140707))      // chips / fondos de tarjetas
var LINE: Color by mutableStateOf(Color(0xFF351215))      // bordes
var SEL: Color by mutableStateOf(Color(0xFF2A1013))       // elemento seleccionado
var PLAYBG: Color by mutableStateOf(Color(0xFF8E2A1F))    // botón play
val GRAY = Color(0xFFCACACA)

fun applyMonet(c: Context) {
    if (Build.VERSION.SDK_INT < 31) return
    val s = androidx.compose.material3.dynamicDarkColorScheme(c)
    BG = s.background; CARD = s.surfaceContainer
    BLUE = s.primary; ORANGE = s.primary; ONACC = s.onPrimary
    SURF = s.surfaceContainerHigh; LINE = s.outlineVariant; SEL = s.secondaryContainer
    PLAYBG = s.primaryContainer
}

@Composable
fun lumioScheme(): androidx.compose.material3.ColorScheme =
    if (Build.VERSION.SDK_INT >= 31) androidx.compose.material3.dynamicDarkColorScheme(LocalContext.current)
    else darkColorScheme(primary = BLUE, background = BG, surface = BG)
val LocalWide = compositionLocalOf { false }
val LocalLand = compositionLocalOf { false }   // teléfono/tablet girado en horizontal

fun isTv(c: Context) = (c.resources.configuration.uiMode and Configuration.UI_MODE_TYPE_MASK) == Configuration.UI_MODE_TYPE_TELEVISION

enum class Section(val icon: String, val label: String) {
    HOME("⌂", "Inicio"), LIVE("📺", "TV en vivo"), MOVIES("🎬", "Películas"), SERIES("🎞️", "Series"), DOWNLOADS("⬇️", "Descargas"), SETTINGS("⚙️", "Ajustes")
}

fun Section.kind() = when (this) { Section.MOVIES -> Kind.MOVIE; Section.SERIES -> Kind.SERIES; else -> Kind.LIVE }
data class Play(val urls: List<String>, val titles: List<String>, val index: Int, val item: Item?, val startMs: Long = 0, val live: Boolean = false)

class MainActivity : ComponentActivity() {
    private val notif = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) Playback.lastRot = android.os.SystemClock.uptimeMillis()
        Store.init(this)
        Playback.resize = Store.resizeMode()
        Coil.setImageLoader(
            ImageLoader.Builder(this)
                .okHttpClient {
                    okhttp3.OkHttpClient.Builder()
                        .addInterceptor { ch -> ch.proceed(ch.request().newBuilder().header("User-Agent", "Mozilla/5.0").build()) }
                        .build()
                }
                .crossfade(true)
                .build()
        )
        window.attributes = window.attributes.apply { rotationAnimation = WindowManager.LayoutParams.ROTATION_ANIMATION_JUMPCUT }
        if (Build.VERSION.SDK_INT >= 28) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = if (Build.VERSION.SDK_INT >= 30) WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                else WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        if (Build.VERSION.SDK_INT >= 33) notif.launch(Manifest.permission.POST_NOTIFICATIONS)
        applyMonet(this)
        setContent { MaterialTheme(colorScheme = lumioScheme()) { App() } }
        // quita la barra superior con el nombre de la app que añade el tema
        actionBar?.hide()
    }

    /** Control remoto / teclas multimedia (Android TV, Bluetooth, auriculares). */
    override fun dispatchKeyEvent(ev: android.view.KeyEvent): Boolean {
        // Cualquier pulsación de mando activa los aros de foco de la interfaz.
        if (ev.action == android.view.KeyEvent.ACTION_DOWN) Remote.key()
        if (ev.action == android.view.KeyEvent.ACTION_DOWN && Playback.current != null && handleRemote(ev.keyCode)) return true
        return super.dispatchKeyEvent(ev)
    }

    /** Al tocar la pantalla se ocultan los aros de foco del modo mando. */
    override fun dispatchTouchEvent(ev: android.view.MotionEvent): Boolean {
        if (ev.actionMasked == android.view.MotionEvent.ACTION_DOWN) Remote.touch()
        return super.dispatchTouchEvent(ev)
    }

    private fun handleRemote(code: Int): Boolean {
        val e = Playback.exo ?: return false
        val live = Playback.current?.live == true
        // con los controles visibles, mover el foco con las flechas reinicia el temporizador de ocultado
        val dpadKey = code == android.view.KeyEvent.KEYCODE_DPAD_UP || code == android.view.KeyEvent.KEYCODE_DPAD_DOWN ||
            code == android.view.KeyEvent.KEYCODE_DPAD_LEFT || code == android.view.KeyEvent.KEYCODE_DPAD_RIGHT ||
            code == android.view.KeyEvent.KEYCODE_DPAD_CENTER || code == android.view.KeyEvent.KEYCODE_ENTER
        if (dpadKey && Playback.fs && Playback.ctrl) Playback.tick++
        fun seek(ms: Long) {
            if (live && !e.isCurrentMediaItemSeekable) return
            e.seekTo((e.currentPosition + ms).coerceAtLeast(0L))
            Playback.banner = if (ms > 0) "+${ms / 1000} s" else "${ms / 1000} s"
        }
        when (code) {
            android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, android.view.KeyEvent.KEYCODE_HEADSETHOOK ->
                { e.playWhenReady = !e.playWhenReady; return true }
            android.view.KeyEvent.KEYCODE_MEDIA_PLAY -> { e.playWhenReady = true; return true }
            android.view.KeyEvent.KEYCODE_MEDIA_STOP -> { Playback.stop(); return true }
            android.view.KeyEvent.KEYCODE_MEDIA_PAUSE -> { e.playWhenReady = false; return true }
            android.view.KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> { seek(30_000); return true }
            android.view.KeyEvent.KEYCODE_MEDIA_REWIND -> { seek(-30_000); return true }
            android.view.KeyEvent.KEYCODE_MEDIA_NEXT -> { if (live) Playback.zap(this, 1) else e.seekToNextMediaItem(); return true }
            android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS -> { if (live) Playback.zap(this, -1) else e.seekToPreviousMediaItem(); return true }
            android.view.KeyEvent.KEYCODE_CHANNEL_UP -> { if (live) { Playback.zap(this, 1); return true } }
            android.view.KeyEvent.KEYCODE_CHANNEL_DOWN -> { if (live) { Playback.zap(this, -1); return true } }
        }
        // Pantalla completa con controles ocultos: las flechas controlan el video directamente.
        if (Playback.fs && !Playback.ctrl && !Playback.chanList) {
            when (code) {
                android.view.KeyEvent.KEYCODE_DPAD_CENTER, android.view.KeyEvent.KEYCODE_ENTER, android.view.KeyEvent.KEYCODE_NUMPAD_ENTER ->
                    { Playback.ctrl = true; Playback.tick++; return true }
                android.view.KeyEvent.KEYCODE_DPAD_LEFT -> { seek(-10_000); return true }
                android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> { seek(10_000); return true }
                android.view.KeyEvent.KEYCODE_DPAD_UP -> { if (live) Playback.zap(this, 1) else { Playback.ctrl = true; Playback.tick++ }; return true }
                android.view.KeyEvent.KEYCODE_DPAD_DOWN -> { if (live) Playback.zap(this, -1) else { Playback.ctrl = true; Playback.tick++ }; return true }
            }
        }
        return false
    }

    /** Girar el teléfono: se anota el momento para que no se confunda con el gesto de minimizar. */
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        Playback.lastRot = android.os.SystemClock.uptimeMillis()
    }

    override fun onUserLeaveHint() {
        if (Playback.current != null && Store.pipOnLeave() && Build.VERSION.SDK_INT >= 26 && !isTv(this)) {
            // si el manifest no declara supportsPictureInPicture esto lanzaba IllegalStateException y cerraba la app
            runCatching { enterPictureInPictureMode(PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).build()) }
        }
    }

    override fun onStart() {
        super.onStart()
        Playback.setVideoEnabled(true)
    }

    override fun onStop() {
        super.onStop()
        // al girar la pantalla la actividad se recrea: no hay que pausar ni detener la reproducción
        if (isChangingConfigurations) return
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
fun Modifier.focusBorder(shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(8.dp)): Modifier {
    var f by remember { mutableStateOf(false) }
    // El aro solo se ve con mando/TV: en táctil no queremos marcar el primer elemento.
    val show = Remote.active || isTv(LocalContext.current)
    return this.onFocusChanged { f = it.isFocused }
        .border(if (f && show) 3.dp else 2.dp, if (f && show) Color.White else Color.Transparent, shape)
}

@Composable
fun App() {
    val ctx = LocalContext.current
    val act = ctx as? Activity
    val cfg = LocalConfiguration.current
    val tv = (cfg.uiMode and Configuration.UI_MODE_TYPE_MASK) == Configuration.UI_MODE_TYPE_TELEVISION
    val wide = tv || cfg.smallestScreenWidthDp >= 600
    val land = !tv && cfg.screenWidthDp > cfg.screenHeightDp
    val landscapePhone = !wide && land
    var src by remember { mutableStateOf(Store.loadSource()) }
    var detail by remember { mutableStateOf<Item?>(null) }
    var multi by remember { mutableStateOf(false) }
    val cur = Playback.current
    val fsNow = cur != null && (Playback.fs || ((landscapePhone || (tv && cur.live)) && Playback.expanded))
    SideEffect { Playback.src = src }
    LaunchedEffect(cur != null) { if (cur != null) while (true) { delay(5000); Playback.saveHist() } }
    LaunchedEffect(Playback.fs) {
        act?.requestedOrientation = if (Playback.fs) ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE else ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }
    LaunchedEffect(fsNow, BG) {
        val w = act?.window
        if (w != null) {
            val c = if (fsNow) android.graphics.Color.BLACK else BG.toArgb()
            w.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(c))
            runCatching { w.navigationBarColor = c; w.statusBarColor = c }
        }
    }
    LaunchedEffect(fsNow) {
        val w = act?.window
        if (w != null) {
            act.actionBar?.hide()
            WindowCompat.setDecorFitsSystemWindows(w, !fsNow)
            val ctl = WindowCompat.getInsetsController(w, w.decorView)
            if (fsNow) {
                ctl.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                ctl.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                ctl.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }
    LaunchedEffect(fsNow, multi) { if ((fsNow || multi) && Playback.miniAnim) Playback.miniAnim = false }
    val playerUi = cur != null && (Playback.expanded || fsNow)
    LaunchedEffect(Playback.bright, playerUi) {
        val w = act?.window
        if (w != null) w.attributes = w.attributes.apply {
            screenBrightness = if (playerUi && Playback.bright >= 0f) Playback.bright else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        }
    }
    BackHandler(enabled = Playback.chanList || Playback.fs || Playback.expanded || detail != null || multi) {
        if (Playback.chanList) Playback.chanList = false
        else if (Playback.fs) Playback.exitFullscreen(ctx)
        else if (Playback.expanded) Playback.collapse(true)
        else if (detail != null) detail = null
        else multi = false
    }
    CompositionLocalProvider(LocalWide provides wide, LocalLand provides land) {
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
                    DetailScreen(s, dm) { if (Playback.expanded) Playback.collapse(true) else detail = null }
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
                    MiniPlayer(intro = Playback.miniAnim) {
                        // al expandir un canal en vivo recordamos la sección actual para volver a ella al minimizar
                        if (cur.live && Nav.sec != Section.LIVE) Nav.backSec = Nav.sec
                        Playback.expanded = true
                    }
                }
            }
        }
    }
}

@Composable
fun Login(onOk: (Source) -> Unit) {
    val ctx = LocalContext.current
    val first = rememberInitialFocus("login", enabled = isTv(ctx))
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
        OutlinedTextField(url, { url = it }, label = { Text(if (m3u) "URL de la lista (.m3u)" else "Servidor (http://host:puerto)") }, singleLine = true, modifier = Modifier.fillMaxWidth().focusRequester(first))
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
fun HomeDashboard(onOpen: (Item) -> Unit, onPlay: (Play) -> Unit, onNavigate: (Section) -> Unit) {
    val first = rememberInitialFocus("home")
    val history = Store.hist.toList().take(12)
    val favorites = Store.favs.toList().take(20)
    val recentItems = history.map { it.item }.distinctBy { it.kind to it.id }
    Column(Modifier.fillMaxSize().background(BG)) {
        LazyColumn(contentPadding = PaddingValues(bottom = 104.dp)) {
            item {
                Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 20.dp)) {
                    Text("LUMIO", color = ORANGE, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                    Text("Inicio", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    Text("Retoma lo que estabas viendo o explora tu biblioteca", color = GRAY, fontSize = 13.sp)
                }
            }
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HomeShortcut("TV en vivo", "◉", Section.LIVE, onNavigate, Modifier.weight(1f).focusRequester(first))
                    HomeShortcut("Películas", "▣", Section.MOVIES, onNavigate, Modifier.weight(1f))
                    HomeShortcut("Series", "▤", Section.SERIES, onNavigate, Modifier.weight(1f))
                }
            }
            if (history.isNotEmpty()) item {
                Text("CONTINUAR VIENDO", color = ORANGE, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.padding(start = 16.dp, top = 22.dp, bottom = 8.dp))
                ResumeRow(history, onPlay)
            }
            if (recentItems.isNotEmpty()) item {
                Text("VISTO RECIENTEMENTE", color = ORANGE, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.padding(start = 16.dp, top = 20.dp, bottom = 8.dp))
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(recentItems) { Poster(it, onOpen) }
                }
            }
            if (favorites.isNotEmpty()) item {
                Text("TUS FAVORITOS", color = ORANGE, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.padding(start = 16.dp, top = 20.dp, bottom = 8.dp))
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(favorites) { Poster(it, onOpen) }
                }
            }
            if (history.isEmpty() && favorites.isEmpty()) item {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Tu Inicio se llenará con tu historial y favoritos", color = GRAY, fontSize = 14.sp)
                    Text("Explora TV en vivo, películas y series para comenzar", color = Color(0xFF777777), fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
    }
}

@Composable
private fun HomeShortcut(title: String, glyph: String, section: Section, onNavigate: (Section) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(SURF).border(1.dp, LINE, RoundedCornerShape(14.dp)).focusBorder().clickable { onNavigate(section) }.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(glyph, color = Color.White, fontSize = 21.sp)
        Text(title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 5.dp), maxLines = 1)
    }
}

@Composable
fun Home(src: Source, onOpen: (Item) -> Unit, onPlay: (Play) -> Unit, onMulti: () -> Unit, onRefresh: () -> Unit, onLogout: () -> Unit) {
    val hasSeries by produceState(src !is M3u, src) {
        value = withContext(Dispatchers.IO) { runCatching { (src as? M3u)?.hasSeries() ?: true }.getOrDefault(false) }
    }
    val sections = Section.values().filter { it != Section.HOME && (hasSeries || it != Section.SERIES) }
    val liveOpen = Playback.expanded && Playback.current?.live == true
    BackHandler(enabled = Nav.searching) { Nav.searching = false }
    LaunchedEffect(Playback.expanded, Playback.current) {
        if (Playback.expanded && Playback.current?.live == true) { Nav.sec = Section.LIVE; Nav.searching = false }
    }
    val content: @Composable () -> Unit = {
        if (Nav.searching) Search(src, onOpen) { Nav.searching = false }
        else when (Nav.sec) {
            Section.HOME -> HomeDashboard(onOpen, onPlay) { Nav.sec = it; Nav.searching = false }
            Section.LIVE -> LiveScreen(src, onMulti)
            Section.DOWNLOADS -> Downloads(onPlay)
            Section.SETTINGS -> SettingsScreen(onRefresh, onLogout)
            else -> Shelf(src, Nav.sec.kind(), onOpen, onPlay) { Nav.searching = true }
        }
    }
    if (LocalWide.current) {
        Row(Modifier.fillMaxSize()) {
            NavigationRail(containerColor = BG) {
                Spacer(Modifier.height(24.dp))
                sections.forEach { t ->
                    NavigationRailItem(selected = Nav.sec == t, onClick = { Nav.sec = t; Nav.searching = false }, icon = { NavIcon(t, Color.White) }, label = { Text(t.label) })
                }
            }
            Box(Modifier.weight(1f)) { content() }
        }
    } else if (LocalLand.current) {
        Row(Modifier.fillMaxSize()) {
            LandscapeRail(sections, Nav.sec) { Nav.sec = it; Nav.searching = false }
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

/** Barra lateral compacta para teléfonos en horizontal (la barra flotante inferior come demasiado alto). */
@Composable
fun LandscapeRail(sections: List<Section>, sel: Section, onSel: (Section) -> Unit) {
    Column(
        Modifier.fillMaxHeight().width(64.dp).background(BG).verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally
    ) {
        sections.forEach { t ->
            val on = t == sel
            Box(
                Modifier.padding(vertical = 2.dp).size(48.dp).clip(RoundedCornerShape(16.dp))
                    .background(if (on) SEL else Color.Transparent)
                    .focusBorder(RoundedCornerShape(16.dp)).clickable { onSel(t) },
                Alignment.Center
            ) { NavIcon(t, if (on) Color.White else Color(0xFF8A8A8A)) }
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
            Section.HOME -> {
                val p = Path().apply { moveTo(3f * u, 11f * u); lineTo(12f * u, 3.5f * u); lineTo(21f * u, 11f * u); lineTo(18.5f * u, 11f * u); lineTo(18.5f * u, 20f * u); lineTo(5.5f * u, 20f * u); lineTo(5.5f * u, 11f * u); close() }
                drawPath(p, color, style = st)
                drawRoundRect(color, o(9f, 13f), Size(6f * u, 7f * u), CornerRadius(1f * u), style = st)
            }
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
            (sel == Section.HOME || sel == Section.LIVE || sel == Section.MOVIES || sel == Section.SERIES)
        if (showSearch) {
            Box(Modifier.navigationBarsPadding().padding(start = 16.dp, bottom = 82.dp)) {
                CircBtn(Icons.Rounded.RiSearch, "Buscar", 48.dp, ring = LINE, bg = BG.copy(alpha = 0.93f)) { onSearch?.invoke() }
            }
        }
        Row(
            Modifier.padding(start = start, bottom = 12.dp).navigationBarsPadding()
                .clip(RoundedCornerShape(36.dp)).background(BG.copy(alpha = 0.93f)).border(1.dp, LINE, RoundedCornerShape(36.dp)).padding(6.dp),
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
                        Modifier.width(52.dp).clip(RoundedCornerShape(28.dp)).background(if (on) SEL else Color.Transparent)
                            .focusBorder().clickable { if (!expanded) Nav.navExpanded = true else onSel(t) }.padding(vertical = 12.dp),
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
        label, color = if (on) ONACC else GRAY, fontSize = 13.sp,
        modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(if (on) BLUE else SURF).focusBorder().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp)
    )
}

@Composable
fun SettingsScreen(onRefresh: () -> Unit, onLogout: () -> Unit) {
    val ctx = LocalContext.current
    val first = rememberInitialFocus("settings")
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
    var online by remember { mutableStateOf(Store.onlinePosters()) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("Ajustes", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)

        SettingHeader("Reproducción")
        Text("Tiempo de búfer: " + (if (buf == 0) "automático" else "$buf s"), color = Color.White)
        Slider(
            value = buf.toFloat(), onValueChange = { buf = (it / 10f).roundToInt() * 10 }, valueRange = 0f..180f, steps = 17,
            onValueChangeFinished = { Store.setBufferSec(buf); Playback.rebuildIfIdle() },
            modifier = Modifier.focusRequester(first)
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

        SettingSwitch("Buscar carátulas en línea si faltan o se repiten", online) { online = it; Store.setOnlinePosters(it) }

        SettingHeader("Cuenta")
        Button(onClick = onLogout) { Text("Cerrar sesión") }
        Spacer(Modifier.height(16.dp))
        Text("$APP_NAME 1.2.2", color = GRAY, fontSize = 12.sp)
        Spacer(Modifier.height(100.dp))
    }
}

@Composable
fun RoundBtn(icon: String, onClick: () -> Unit) {
    Box(Modifier.size(44.dp).clip(CircleShape).background(SURF).focusBorder(CircleShape).clickable(onClick = onClick), Alignment.Center) { Text(icon, fontSize = 18.sp) }
}

@Composable
fun ToggleIcon(icon: String, on: Boolean, onClick: () -> Unit) {
    Box(Modifier.clip(RoundedCornerShape(20.dp)).background(if (on) ORANGE else Color.Transparent).focusBorder().clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 8.dp)) {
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
    var liveErr by remember { mutableStateOf<String?>(null) }
    val loaded by produceState<List<Item>?>(null, catId, Nav.retry) {
        val c = catId
        value = null
        if (c == "FAV") {
            value = emptyList()
        } else {
            val r = withContext(Dispatchers.IO) { runCatching { if (c == null) src.all(Kind.LIVE) else src.items(Kind.LIVE, c) } }
            liveErr = r.exceptionOrNull()?.let { it.message ?: "Error de conexión" }
            value = r.getOrDefault(emptyList())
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
    BackHandler(enabled = s != null) { if (Playback.fs) Playback.fs = false else { Playback.collapse(true); Nav.guide = false } }
    val sh = shown
    val first = rememberInitialFocus("live|${sh?.isNotEmpty() == true}")
    fun play(c: Item) = Playback.start(ctx, Play(listOf(src.url(c)), listOf(c.name), 0, c, live = true))
    // encabezado que se oculta al bajar por la lista y reaparece al subir
    var headerVisible by remember { mutableStateOf(true) }
    val lsState = Nav.listState("LIVE")
    val atTop by remember { derivedStateOf { lsState.firstVisibleItemIndex == 0 && lsState.firstVisibleItemScrollOffset == 0 } }
    val headerShow = headerVisible || atTop || Nav.liveSearch
    val headerConn = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < -8f) headerVisible = false else if (available.y > 8f) headerVisible = true
                return Offset.Zero
            }
        }
    }
    Column(Modifier.fillMaxSize().nestedScroll(headerConn)) {
        if (s != null) {
            VideoArea(onCollapse = { Playback.collapse(true); Nav.guide = false })
            val num = (sh?.indexOfFirst { it.id == s.id } ?: -1) + 1
            Row(Modifier.fillMaxWidth().background(SURF).padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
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
                Row(Modifier.background(SEL, RoundedCornerShape(24.dp)).padding(4.dp)) {
                    ToggleIcon("📺", !Nav.guide) { Nav.guide = false }
                    ToggleIcon("🗓️", Nav.guide) { Nav.guide = true }
                }
            }
        } else {
            AnimatedVisibility(visible = headerShow, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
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
                if (LocalWide.current || LocalLand.current) RoundBtn("🔍") { Nav.liveSearch = !Nav.liveSearch; if (!Nav.liveSearch) Nav.liveQuery = "" }
                Spacer(Modifier.width(8.dp))
                RoundBtn("⇅") { Nav.liveAz = !Nav.liveAz }
                if (Store.mv.isNotEmpty()) { Spacer(Modifier.width(8.dp)); RoundBtn("▦") { onMulti() } }
            }
            }
        }
        if (s == null && cats.isNotEmpty()) ChipBar(listOf("Todos", "Favoritos") + cats.map { it.name }, order.indexOf(catId).coerceAtLeast(0)) { Nav.liveCat = order[it] }
        if (Nav.guide && s != null) {
            GuideList(src, s, Modifier.weight(1f))
        } else if (sh == null) {
            Box(Modifier.fillMaxWidth().weight(1f), Alignment.Center) { CircularProgressIndicator(color = ORANGE) }
        } else if (sh.isEmpty()) {
            if (liveErr != null) ErrorBox(liveErr ?: "") { Nav.retry++ } else Text("No hay canales.", color = GRAY, modifier = Modifier.padding(16.dp))
        } else {
            val gridCols = if (s == null && (LocalWide.current || LocalLand.current)) (LocalConfiguration.current.screenWidthDp / 380).coerceIn(2, 3) else 1
            LazyColumn(Modifier.fillMaxWidth().weight(1f), state = Nav.listState("LIVE")) {
                if (gridCols > 1) {
                    itemsIndexed(sh.chunked(gridCols)) { ri, row ->
                        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                            row.forEachIndexed { ci, c ->
                                val m = if (ri == 0 && ci == 0) Modifier.weight(1f).focusRequester(first) else Modifier.weight(1f)
                                ChannelCard(src, c, ri * gridCols + ci + 1, m) { play(c) }
                            }
                            repeat(gridCols - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                } else {
                    itemsIndexed(sh) { idx, c ->
                        val m = if (idx == 0) Modifier.focusRequester(first) else Modifier
                        if (s == null) ChannelCard(src, c, idx + 1, m) { play(c) }
                        else ChannelCompact(src, c, c.id == s.id, m) { play(c) }
                    }
                }
                item { Spacer(Modifier.height(if (gridCols > 1) 24.dp else 100.dp)) }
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
fun ChannelCard(src: Source, c: Item, num: Int, mod: Modifier = Modifier, onClick: () -> Unit) {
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
    val nowSec = System.currentTimeMillis() / 1000
    // el programa que está al aire en este momento (no simplemente el primero de la lista)
    val now = progs.firstOrNull { it.start <= nowSec && it.stop > nowSec } ?: progs.firstOrNull()
    val next = now?.let { n -> progs.firstOrNull { it.start >= n.stop } }
    val shape = RoundedCornerShape(16.dp)
    Column(
        mod.padding(horizontal = 12.dp, vertical = 4.dp).fillMaxWidth().clip(shape).border(1.dp, LINE, shape)
            .background(CARD).focusBorder(shape).clickable(onClick = onClick).padding(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AsyncImage(model = c.img, contentDescription = null, contentScale = ContentScale.Fit,
                    modifier = Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)).background(CARD))
                Text("$num", color = GRAY, fontSize = 10.sp)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(c.name.uppercase(), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (now != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("AHORA", color = ORANGE, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(6.dp))
                        Text(now.title, color = GRAY, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        Spacer(Modifier.width(6.dp))
                        Text(left(now, nowSec), color = GRAY, fontSize = 11.sp)
                    }
                    Spacer(Modifier.height(4.dp))
                    val frac = ((nowSec - now.start).toFloat() / (now.stop - now.start).coerceAtLeast(1)).coerceIn(0f, 1f)
                    LinearProgressIndicator(progress = { frac }, modifier = Modifier.fillMaxWidth().height(3.dp), color = ORANGE, trackColor = SEL)
                    if (next != null) Text("${hm(next.start)}  ${next.title}", color = Color(0xFF8A8A8A), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp))
                } else {
                    Text("En vivo", color = ORANGE, fontSize = 12.sp)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                FavHeart(fav, 24.dp) { Store.toggleFav(c) }
                if (progs.size > 1) Text(if (open) "⌃" else "⌄", color = GRAY, fontSize = 18.sp, modifier = Modifier.focusBorder().clickable { open = !open }.padding(4.dp))
            }
        }
        if (open && now != null) progs.filter { it.start >= now.stop }.drop(1).forEach { Text("${hm(it.start)}   ${it.title}", color = GRAY, fontSize = 12.sp, modifier = Modifier.padding(top = 5.dp)) }
    }
}

@Composable
fun ChannelCompact(src: Source, c: Item, selected: Boolean, mod: Modifier = Modifier, onClick: () -> Unit) {
    val fav = Store.favs.any { it.kind == Kind.LIVE && it.id == c.id }
    val progs by produceState<List<Prog>>(EpgCache.get(c.id) ?: emptyList(), c.id) {
        val cached = EpgCache.get(c.id)
        if (cached != null) value = cached else {
            val r = withContext(Dispatchers.IO) { runCatching { src.epg(c) }.getOrDefault(emptyList()) }
            EpgCache.put(c.id, r)
            value = r
        }
    }
    val nowTitle = progs.firstOrNull()?.title
    Row(
        mod.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(if (selected) SEL else Color.Transparent).focusBorder().clickable(onClick = onClick).padding(10.dp),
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
                Text(p.title, color = if (p.start <= System.currentTimeMillis() / 1000 && p.stop > System.currentTimeMillis() / 1000) ORANGE else Color.White, fontSize = 15.sp)
            }
        }
    }
}

@Composable
fun ChipBar(names: List<String>, selIndex: Int, onPick: (Int) -> Unit, first: FocusRequester? = null) {
    val st = rememberLazyListState()
    LaunchedEffect(selIndex) { st.animateScrollToItem(selIndex.coerceAtLeast(0)) }
    LazyRow(state = st, contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
        itemsIndexed(names) { i, n ->
            val on = i == selIndex
            val base = Modifier.clip(RoundedCornerShape(20.dp)).background(if (on) BLUE else SURF).focusBorder().clickable { onPick(i) }.padding(horizontal = 14.dp, vertical = 8.dp)
            Text(
                n, color = if (on) Color.White else GRAY, fontSize = 13.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal, maxLines = 1,
                modifier = if (i == 0 && first != null) base.focusRequester(first) else base
            )
        }
    }
}

@Composable
fun Shelf(src: Source, kind: Kind, onOpen: (Item) -> Unit, onPlay: (Play) -> Unit, onSearch: () -> Unit) {
    val ctx = LocalContext.current
    val cfg = LocalConfiguration.current
    var shelfErr by remember { mutableStateOf<String?>(null) }
    val cats by produceState<List<Category>?>(null, kind, Nav.retry) {
        value = null
        val r = withContext(Dispatchers.IO) { runCatching { src.categories(kind) } }
        shelfErr = r.exceptionOrNull()?.let { it.message ?: "Error de conexión" }
        value = r.getOrDefault(emptyList())
    }
    val list = cats?.filter { "${kind.name}|${it.id}" !in Store.hidden }
    val hiddenCount = Store.hidden.count { it.startsWith("${kind.name}|") }
    val sel = Nav.shelfCats[kind.name] ?: ""
    val chosen = list?.firstOrNull { it.id == sel }
    val order = listOf("") + (list?.map { it.id } ?: emptyList())
    val selIdx = if (chosen == null) 0 else order.indexOf(chosen.id).coerceAtLeast(0)
    val first = rememberInitialFocus("shelf|$kind|${list?.isNotEmpty() == true}")
    BackHandler(enabled = chosen != null) { Nav.shelfCats[kind.name] = "" }
    val grid by produceState<List<Item>?>(null, chosen?.id) {
        value = null
        val c = chosen
        if (c != null) value = withContext(Dispatchers.IO) { runCatching { src.items(kind, c.id) }.getOrDefault(emptyList()) }
    }
    val resume = Store.hist.filter { it.item.kind == kind }
    val favs = Store.favs.filter { it.kind == kind }
    val cols = if (LocalWide.current) 6 else if (LocalLand.current) 5 else 3
    val railW = if (LocalWide.current) 80 else if (LocalLand.current) 64 else 0
    val gw = ((cfg.screenWidthDp - railW - 32 - 10 * (cols - 1)) / cols).dp
    // encabezado que se oculta al bajar y reaparece al subir
    val shelfState = Nav.listState("${kind.name}|${chosen?.id ?: ""}")
    var headerOn by remember { mutableStateOf(true) }
    val atTop by remember(shelfState) { derivedStateOf { shelfState.firstVisibleItemIndex == 0 && shelfState.firstVisibleItemScrollOffset == 0 } }
    val shelfConn = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < -8f) headerOn = false else if (available.y > 8f) headerOn = true
                return Offset.Zero
            }
        }
    }
    Column(Modifier.fillMaxSize().nestedScroll(shelfConn)) {
        AnimatedVisibility(visible = headerOn || atTop, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(APP_NAME.uppercase(), fontSize = 24.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp, color = BLUE)
                    if (LocalWide.current || LocalLand.current) RoundBtn("🔍", onSearch)
                }
                if (list != null && list.isNotEmpty()) ChipBar(listOf("Todas") + list.map { it.name }, selIdx, { Nav.shelfCats[kind.name] = order[it] }, first)
            }
        }
        LazyColumn(Modifier.fillMaxWidth().weight(1f), state = shelfState) {
            if (chosen == null) {
                if (resume.isNotEmpty()) item { ResumeRow(resume, onPlay) }
                if (favs.isNotEmpty()) item { ItemRow("Mis favoritos", favs, onOpen) }
                if (list == null) item { Box(Modifier.fillMaxWidth().height(240.dp), Alignment.Center) { CircularProgressIndicator() } }
                else if (list.isEmpty()) item { if (shelfErr != null) ErrorBox(shelfErr ?: "") { Nav.retry++ } else Text("No hay contenido en esta sección.", color = GRAY, modifier = Modifier.padding(16.dp)) }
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
    val s = if (LocalWide.current) 1.3f else 1f
    Column {
        Text("Continuar viendo", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(list) { h ->
                Column(Modifier.width((170 * s).dp).focusBorder().clickable { onPlay(Play(listOf(h.url), listOf(h.title), 0, h.item, h.pos)) }) {
                    AsyncImage(model = rememberImg(h.item), contentDescription = null, contentScale = ContentScale.Crop,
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
    Box(Modifier.fillMaxWidth().height(if (LocalLand.current) 190.dp else if (wide) 280.dp else 300.dp)) {
        AsyncImage(model = rememberImg(media), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to BG)))
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth(if (wide) 0.5f else 1f).padding(16.dp)) {
            Text(media.name, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(8.dp))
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
            model = rememberImg(media), contentDescription = media.name,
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
            model = (d?.backdrop ?: "").ifBlank { rememberImg(media) }, contentDescription = null, contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.4f to Color.Transparent, 1f to BG)))
        Box(
            Modifier.padding(top = 14.dp, start = 16.dp).size(48.dp).clip(CircleShape).background(Color(0x99000000)).focusBorder(CircleShape).clickable(onClick = onBack),
            Alignment.Center
        ) { Text("←", color = Color.White, fontSize = 22.sp) }
        Row(Modifier.align(Alignment.BottomStart).padding(16.dp), verticalAlignment = Alignment.Bottom) {
            AsyncImage(
                model = rememberImg(media), contentDescription = null, contentScale = ContentScale.Crop,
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
                            Text("★", color = BLUE, fontSize = 16.sp)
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
            model = e.img.ifBlank { rememberImg(media) }, contentDescription = null, contentScale = ContentScale.Crop,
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
    val first = rememberInitialFocus("detail|${media.kind}|${media.id}|${eps.isNotEmpty()}")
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
                                modifier = Modifier.height(46.dp).focusRequester(first)
                            ) { Text("▶  Reproducir", fontWeight = FontWeight.Bold) }
                            DownloadButton("Descargar") { download(src.url(media), media.name) }
                        } else if (eps.isNotEmpty()) {
                            Button(onClick = { playFrom(0) }, modifier = Modifier.height(46.dp).focusRequester(first)) { Text("▶  Ver ahora", fontWeight = FontWeight.Bold) }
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
    val first = rememberInitialFocus("downloads|${list.isNotEmpty()}")
    val dlState = Nav.listState("DOWNLOADS")
    var headerOn by remember { mutableStateOf(true) }
    val atTop by remember(dlState) { derivedStateOf { dlState.firstVisibleItemIndex == 0 && dlState.firstVisibleItemScrollOffset == 0 } }
    val dlConn = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < -8f) headerOn = false else if (available.y > 8f) headerOn = true
                return Offset.Zero
            }
        }
    }
    Column(Modifier.fillMaxSize().nestedScroll(dlConn)) {
    AnimatedVisibility(visible = headerOn || atTop, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
        Text("Descargas", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(16.dp))
    }
    LazyColumn(Modifier.fillMaxWidth().weight(1f), state = dlState) {
        if (list.isEmpty()) item { Text("Aún no hay descargas. Abre una película o episodio y toca ⬇.", color = GRAY, modifier = Modifier.padding(16.dp)) }
        itemsIndexed(list) { idx, d ->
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
                }.then(if (idx == 0) Modifier.focusRequester(first) else Modifier).padding(start = 16.dp, top = 8.dp, bottom = 8.dp),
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
}

fun hm(sec: Long): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(sec * 1000))

@Composable
fun Search(src: Source, onOpen: (Item) -> Unit, onClose: () -> Unit) {
    val first = rememberInitialFocus("search")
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
                OutlinedTextField(q, { Nav.searchQ = it }, label = { Text("Buscar películas, series y canales") }, singleLine = true, modifier = Modifier.weight(1f).focusRequester(first))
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
    val first = rememberInitialFocus("multi")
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
        TextButton(onClick = onBack, modifier = Modifier.align(Alignment.TopStart).padding(top = 8.dp).focusRequester(first)) { Text("← Salir", color = Color.White) }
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
fun PlayerSurface(modifier: Modifier, controller: Boolean = false, swipe: Boolean = false, fullscreen: Boolean = false, screenRatio: Float = 0f) {
    val ctx = LocalContext.current
    // no resucitar un reproductor al cerrar (antes se creaba uno nuevo vacío durante la recomposición)
    val e = Playback.exo ?: (if (Playback.current != null) Playback.player(ctx) else null)
    if (e == null) { Box(modifier.background(Color.Black)); return }
    AndroidView(
        factory = { c -> PlayerView(c).apply { player = e; useController = false; keepScreenOn = true; setShutterBackgroundColor(android.graphics.Color.TRANSPARENT) } },
        update = {
            it.useController = false
            it.player = e
            val vr = Playback.videoRatio
            val sr = if (screenRatio > 0f) screenRatio else 1.78f
            it.resizeMode = if (!fullscreen) AspectRatioFrameLayout.RESIZE_MODE_FIT else when (Playback.resize) {
                1 -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                2 -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                3 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                else -> if (vr > 0f && Math.abs(vr / sr - 1f) < 0.3f) AspectRatioFrameLayout.RESIZE_MODE_ZOOM else AspectRatioFrameLayout.RESIZE_MODE_FIT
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
                GlassButton("Sí, descargar", compact = true) { Playback.downloadNext(pctx) }
                GlassButton("No", compact = true) { Playback.nextPrompt = null }
                GlassButton("Siempre", compact = true) { Store.setAutoDlNext(true); Playback.downloadNext(pctx) }
            }
        }
    }
    val n = Playback.note
    if (n.isNotEmpty()) {
        Text(n, color = BLUE, fontSize = 12.sp,
            modifier = Modifier.align(Alignment.BottomStart).padding(8.dp).background(Color(0xAA000000), RoundedCornerShape(6.dp)).padding(6.dp))
    }
}

@Composable
fun VideoArea(onCollapse: () -> Unit) {
    Box(Modifier.fillMaxWidth().background(Color.Black), Alignment.Center) {
        Box(Modifier.widthIn(max = 680.dp).fillMaxWidth().aspectRatio(16f / 9f)) {
            PlayerSurface(Modifier.fillMaxSize())
            PlayerControls(full = false, onClose = { Playback.stop() }, onCollapse = onCollapse)
            VideoOverlays()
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
    val curFocus = remember { FocusRequester() }
    val tvMode = remember { isTv(ctx) }
    LaunchedEffect(Unit) { if (tvMode || Remote.active) { delay(150); runCatching { curFocus.requestFocus() } } }
    Column(modifier.fillMaxHeight().width(300.dp).background(Color(0xF2000000))) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Canales", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            TextButton(onClick = { Playback.chanList = false }) { Text("✕", color = GRAY) }
        }
        LazyColumn(state = state) {
            itemsIndexed(list) { i, c ->
                val on = c.id == curId
                Row(
                    Modifier.fillMaxWidth().background(if (on) SEL else Color.Transparent)
                        .then(if (on) Modifier.focusRequester(curFocus) else Modifier)
                        .focusBorder().clickable { Playback.selectChannel(ctx, c) }.padding(horizontal = 12.dp, vertical = 8.dp),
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
    val out = Playback.minimizing
    var entered by remember { mutableStateOf(Playback.rotatedRecently(1500L)) }
    val rotAnim = remember { androidx.compose.animation.core.Animatable(if (Playback.fs && !Playback.rotatedRecently(1500L)) -90f else 0f) }
    val scaleAnim = remember { androidx.compose.animation.core.Animatable(if (Playback.fs && !Playback.rotatedRecently(1500L)) 0.75f else 1f) }
    LaunchedEffect(Unit) {
        entered = true
        if (Playback.fs) {
            launch { rotAnim.animateTo(0f, androidx.compose.animation.core.spring(dampingRatio = 0.84f, stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow)) }
            launch { scaleAnim.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.84f, stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow)) }
        }
    }
    // t: 0 = tamaño mini, 1 = pantalla completa
    val t by animateFloatAsState(if (entered && !out) 1f else 0f, tween(300), label = "fsAnim")
    LaunchedEffect(out) { if (out) { delay(310); Playback.collapse() } }
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
        val ratio = maxWidth.value / maxHeight.value.coerceAtLeast(1f)
        val tt = t * (1f - Playback.dragT)
        val f = 0.3f + 0.7f * tt
        Box(
            Modifier.align(if (Playback.dragT > 0f) Alignment.TopCenter else Alignment.BottomEnd).fillMaxWidth(f).fillMaxHeight(f)
                .graphicsLayer {
                    rotationZ = rotAnim.value
                    scaleX = scaleAnim.value
                    scaleY = scaleAnim.value
                }
                .clip(RoundedCornerShape((16f * (1f - tt)).dp)).background(Color.Black)
        ) {
            PlayerSurface(Modifier.fillMaxSize(), fullscreen = true, screenRatio = ratio)
            LumioFullscreenControls()
            VideoOverlays()
            if (live && Playback.chanList) ChannelPanel(Modifier.align(Alignment.CenterEnd))
        }
    }
}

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
    Box(Modifier.size(dp).clip(CircleShape).focusBorder(CircleShape).clickable(onClick = onClick), Alignment.Center) { LineIcon(ic, Color.White, dp * 0.62f) }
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
fun VBar(frac: Float, modifier: Modifier, width: Dp = 44.dp, icon: (@Composable () -> Unit)? = null, onChange: (Float) -> Unit) {
    // estilo iPhone: pastilla ancha y redondeada, relleno blanco desde abajo y el icono dentro
    Box(
        modifier.width(width).clip(RoundedCornerShape(16.dp)).background(Color(0x66FFFFFF))
            .pointerInput(Unit) { detectTapGestures { o -> onChange(1f - (o.y / size.height).coerceIn(0f, 1f)) } }
            .pointerInput(Unit) { detectVerticalDragGestures { change, _ -> onChange(1f - (change.position.y / size.height).coerceIn(0f, 1f)) } },
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(Modifier.fillMaxWidth().fillMaxHeight(frac.coerceIn(0f, 1f)).background(Color.White))
        if (icon != null) Box(Modifier.padding(bottom = 9.dp)) { icon() }
    }
}

@Composable
fun BoxScope.PlayerControls(full: Boolean, onClose: (() -> Unit)?, onCollapse: () -> Unit = {}) {
    val ctx = LocalContext.current
    val cur = Playback.current
    val live = cur?.live == true
    val e = Playback.exo
    var showTracks by remember { mutableStateOf(false) }
    val am = remember { ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVol = remember { am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var vol by remember { mutableStateOf(am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol) }
    val sysBright = remember { Settings.System.getInt(ctx.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128) / 255f }
    val bright = if (Playback.bright >= 0f) Playback.bright else sysBright

    LaunchedEffect(Playback.ctrl, Playback.tick, Playback.wantPlay, showTracks) {
        if (Playback.ctrl && Playback.wantPlay && !showTracks) { delay(3500); Playback.ctrl = false }
    }
    LaunchedEffect(Playback.ctrl) {
        while (Playback.ctrl) { vol = am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol; delay(500) }
    }

    // capa de gestos: toque = mostrar/ocultar controles; deslizar arriba/abajo
    Box(
        Modifier.matchParentSize()
            .pointerInput(Unit) { detectTapGestures(onTap = { Playback.ctrl = !Playback.ctrl; Playback.tick++ }) }
            .pointerInput(full, live) {
                var acc = 0f
                detectVerticalDragGestures(
                    onDragEnd = {
                        val up = acc < -90f
                        val down = acc > 90f
                        acc = 0f
                        if (!full) {
                            if (up) Playback.fs = true else if (down) onCollapse()
                        } else if (live) {
                            val upNext = Store.swipeUpNext()
                            if (up) Playback.zap(ctx, if (upNext) 1 else -1) else if (down) Playback.zap(ctx, if (upNext) -1 else 1)
                        }
                    },
                    onDragCancel = { acc = 0f }
                ) { _, dy -> acc += dy }
            }
    )
    if (Playback.buffering) CircularProgressIndicator(Modifier.align(Alignment.Center).size(44.dp), color = Color.White, strokeWidth = 3.dp)

    AnimatedVisibility(visible = Playback.ctrl, modifier = Modifier.fillMaxSize(), enter = fadeIn(), exit = fadeOut()) {
        Box(Modifier.fillMaxSize().background(Color(0x66000000))) {
            Row(
                Modifier.align(Alignment.TopStart).padding(start = 10.dp, top = 6.dp, end = 170.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BackCircle(34.dp) { onCollapse() }
                Text(
                    Playback.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            Row(Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (full && live && Playback.channels.isNotEmpty()) CtlChip("☰ Canales") { Playback.chanList = true }
                if (full) CtlChip("⤢ " + RESIZE_LABELS[Playback.resize]) { Playback.cycleResize() }
                CircBtn(Icons.Rounded.RiCc, "Subtítulos", 34.dp) { showTracks = true }
                if (onClose != null) { Spacer(Modifier.width(6.dp)); CircBtn(Icons.Rounded.RiClose, "Cerrar", 34.dp) { onClose() } }
            }
            // brillo (izquierda)
            Column(Modifier.align(Alignment.CenterStart).padding(start = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                VBar(bright, Modifier.height(if (full) 110.dp else 72.dp), width = if (full) 44.dp else 36.dp,
                    icon = { LineIcon(Ic.SUN, Color(0xFF2C2C2E), 18.dp) }) { Playback.bright = it.coerceIn(0.02f, 1f); Playback.tick++ }
            }
            // volumen (derecha)
            Column(Modifier.align(Alignment.CenterEnd).padding(end = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                VBar(vol, Modifier.height(if (full) 110.dp else 72.dp), width = if (full) 44.dp else 36.dp,
                    icon = { LineIcon(Ic.VOL, Color(0xFF2C2C2E), 18.dp) }) {
                    vol = it
                    am.setStreamVolume(AudioManager.STREAM_MUSIC, (it * maxVol).roundToInt(), 0)
                    Playback.tick++
                }
            }
            // controles centrales (mismo estilo que pantalla completa)
            Row(Modifier.align(Alignment.Center), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CircBtn(Icons.Rounded.RiPrev, "Anterior", 34.dp, ring = LRed) { miniSkip(ctx, -1) }
                if (!live) CircBtn(Icons.Rounded.RiBack10, "Retroceder", 32.dp) { e?.seekTo((e.currentPosition - 10_000L).coerceAtLeast(0L)) }
                CircBtn(
                    if (Playback.wantPlay) Icons.Rounded.RiPause else Icons.Rounded.RiPlay, "Reproducir o pausar", 50.dp,
                    ring = Color.Transparent, bg = LPlayBg
                ) { e?.let { it.playWhenReady = !it.playWhenReady } }
                if (!live) CircBtn(Icons.Rounded.RiFwd10, "Adelantar", 32.dp) {
                    e?.let { pl -> val t = pl.currentPosition + 10_000L; pl.seekTo(if (pl.duration > 0) t.coerceAtMost(pl.duration) else t) }
                }
                CircBtn(Icons.Rounded.RiNext, "Siguiente", 34.dp, ring = LRed) { miniSkip(ctx, 1) }
            }
            // barra de progreso (películas y episodios)
            if (!live && e != null) {
                var pos by remember { mutableStateOf(0L) }
                var dur by remember { mutableStateOf(0L) }
                var seeking by remember { mutableStateOf(false) }
                LaunchedEffect(Playback.ctrl) {
                    while (Playback.ctrl) {
                        if (!seeking) { pos = e.currentPosition; dur = e.duration.coerceAtLeast(0L) }
                        delay(500)
                    }
                }
                Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 12.dp, end = 52.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(fmtTime(pos), color = Color.White, fontSize = 11.sp)
                    Slider(
                        value = if (dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f,
                        onValueChange = { seeking = true; pos = (it * dur).toLong(); Playback.tick++ },
                        onValueChangeFinished = { e.seekTo(pos); seeking = false },
                        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = Color(0x55FFFFFF)),
                        modifier = Modifier.weight(1f).padding(horizontal = 6.dp)
                    )
                    Text(fmtTime(dur), color = Color.White, fontSize = 11.sp)
                }
            }
            Box(Modifier.align(Alignment.BottomEnd).padding(end = 6.dp, bottom = 2.dp)) {
                CircBtn(if (full) Icons.Rounded.RiFullExit else Icons.Rounded.RiFull, "Pantalla completa", 34.dp) { Playback.fs = !Playback.fs }
            }
        }
    }
    if (showTracks) TracksDialog { showTracks = false }
}

@Composable
fun TrackRow(label: String, on: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().focusBorder().clickable(enabled = enabled, onClick = onClick).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(if (on) "●" else "○", color = if (on) ORANGE else GRAY)
        Spacer(Modifier.width(10.dp))
        Text(label, color = if (enabled) Color.White else Color(0xFF666666), maxLines = 2)
    }
}

fun trackName(f: androidx.media3.common.Format, i: Int): String {
    val lang = f.language?.let { runCatching { Locale(it).displayLanguage }.getOrNull() }
    return listOfNotNull(f.label, lang?.takeIf { it.isNotBlank() }, f.sampleMimeType?.substringAfter('/')?.uppercase())
        .distinct().joinToString(" · ").ifBlank { "Pista ${i + 1}" }
}

@Composable
fun TracksDialog(mode: String = "all", onClose: () -> Unit) {
    val e = Playback.exo ?: return
    val tracks = e.currentTracks
    val audio = tracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
    val text = tracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }
    val textOn = text.any { it.isSelected }
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClick = onClose) { Text("Cerrar") } },
        title = { Text(when (mode) { "audio" -> "Audio"; "subs" -> "Subtítulos"; "settings" -> "Ajustes"; else -> "Audio y subtítulos" }) },
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                if (mode == "all" || mode == "audio") item { Text("AUDIO", color = ORANGE, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                if ((mode == "all" || mode == "audio") && audio.isEmpty()) item { Text("Sin pistas de audio", color = GRAY) }
                if (mode == "all" || mode == "audio") audio.forEach { g ->
                    for (i in 0 until g.length) {
                        item {
                            TrackRow(trackName(g.getTrackFormat(i), i), g.isTrackSelected(i), g.isTrackSupported(i)) {
                                e.trackSelectionParameters = e.trackSelectionParameters.buildUpon()
                                    .setOverrideForType(TrackSelectionOverride(g.mediaTrackGroup, i)).build()
                                onClose()
                            }
                        }
                    }
                }
                if (mode == "all" || mode == "subs") item { Column { Spacer(Modifier.height(12.dp)); Text("SUBTÍTULOS", color = ORANGE, fontSize = 12.sp, fontWeight = FontWeight.Bold) } }
                if (mode == "all" || mode == "subs") item {
                    TrackRow("Desactivados", !textOn) {
                        e.trackSelectionParameters = e.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true).build()
                        onClose()
                    }
                }
                if (mode == "all" || mode == "subs") text.forEach { g ->
                    for (i in 0 until g.length) {
                        item {
                            TrackRow(trackName(g.getTrackFormat(i), i), g.isTrackSelected(i)) {
                                e.trackSelectionParameters = e.trackSelectionParameters.buildUpon()
                                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                    .setOverrideForType(TrackSelectionOverride(g.mediaTrackGroup, i)).build()
                                onClose()
                            }
                        }
                    }
                }
                if (mode == "all" || mode == "settings") item { Column { Spacer(Modifier.height(12.dp)); Text("VELOCIDAD", color = ORANGE, fontSize = 12.sp, fontWeight = FontWeight.Bold) } }
                if (mode == "settings") {
                    item { Text("ASPECTO", color = ORANGE, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    itemsIndexed(RESIZE_LABELS) { i, n -> TrackRow(n, Playback.resize == i) { Playback.resize = i; Store.setResizeMode(i); onClose() } }
                }
                if (mode == "all" || mode == "settings") items(listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)) { sp ->
                    TrackRow("${sp}x", e.playbackParameters.speed == sp) { e.setPlaybackSpeed(sp); onClose() }
                }
            }
        }
    )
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
    Box(Modifier.size(if (big) 46.dp else 38.dp).clip(CircleShape).background(Color(0x77000000)).focusBorder(CircleShape).clickable(onClick = onClick), Alignment.Center) {
        Text(label, color = Color.White, fontSize = if (big) 22.sp else 17.sp)
    }
}

/**
 * Ventana flotante. Si viene de minimizar (intro = true) el MISMO video se encoge hasta su sitio:
 * no se cambia de vista al terminar la animación, y por eso ya no parpadea.
 */
@Composable
fun MiniPlayer(intro: Boolean, onExpand: () -> Unit) {
    val e = Playback.exo ?: return
    val ctx = LocalContext.current
    val cfg = LocalConfiguration.current
    val d = LocalDensity.current.density
    val sw = cfg.screenWidthDp * d
    val sh = cfg.screenHeightDp * d
    val minW = 160f
    val maxW = minOf(380f, cfg.screenWidthDp - 16f).coerceAtLeast(minW)
    var wDp by remember { mutableStateOf((Nav.miniW ?: 240f).coerceIn(minW, maxW)) }
    val mw = wDp * d
    val mh = mw * 9f / 16f
    var pos by remember { mutableStateOf(Nav.miniPos ?: Offset(sw - mw - 16f * d, sh - mh - 96f * d)) }
    val fromAnim = remember { intro }
    val k = remember { androidx.compose.animation.core.Animatable(if (fromAnim) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (fromAnim) {
            k.animateTo(1f, tween(340, easing = androidx.compose.animation.core.FastOutSlowInEasing))
            Playback.miniAnim = false
        }
    }
    val vis = remember { MutableTransitionState(fromAnim).apply { targetState = true } }
    var show by remember { mutableStateOf(!fromAnim) }
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(show, tick) { if (show) { delay(3000); show = false } }
    val px = pos.x.coerceIn(0f, (sw - mw).coerceAtLeast(0f))
    val py = pos.y.coerceIn(0f, (sh - mh).coerceAtLeast(0f))
    val kv = k.value
    val startW = minOf(sw, 680f * d)
    val startX = (sw - startW) / 2f
    val curW = startW + (mw - startW) * kv
    val curX = startX + (px - startX) * kv
    val curY = py * kv
    val shape = RoundedCornerShape((14f * kv).dp)
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visibleState = vis,
            modifier = Modifier.offset { IntOffset(curX.roundToInt(), curY.roundToInt()) }.pointerInput(sw, sh, maxW) {
                // un dedo = mover, dos dedos = agrandar o achicar
                detectTransformGestures { _, pan, zoom, _ ->
                    if (k.value < 1f) return@detectTransformGestures
                    val nw = (wDp * zoom).coerceIn(minW, maxW)
                    val nmw = nw * d
                    val nmh = nmw * 9f / 16f
                    wDp = nw
                    pos = Offset(
                        (pos.x + pan.x).coerceIn(0f, (sw - nmw).coerceAtLeast(0f)),
                        (pos.y + pan.y).coerceIn(0f, (sh - nmh).coerceAtLeast(0f))
                    )
                    Nav.miniW = nw
                    Nav.miniPos = pos
                    if (zoom != 1f) tick++
                }
            },
            enter = if (fromAnim) androidx.compose.animation.EnterTransition.None else fadeIn() + scaleIn(initialScale = 0.5f, transformOrigin = TransformOrigin(1f, 1f))
        ) {
            Box(
                Modifier.width((curW / d).dp).aspectRatio(16f / 9f).clip(shape).background(Color.Black)
                    .border(1.dp, LINE.copy(alpha = kv), shape)
            ) {
                PlayerSurface(Modifier.fillMaxSize(), controller = false)
                Box(Modifier.fillMaxSize().focusBorder(shape).clickable { if (k.value >= 1f) { if (!show) show = true else onExpand() } })
                AnimatedVisibility(visible = show && kv >= 1f, modifier = Modifier.fillMaxSize(), enter = fadeIn(), exit = fadeOut()) {
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x88000000), Color(0x33000000), Color(0xCC000000))))) {
                        Row(Modifier.align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            CircBtn(Icons.Rounded.RiPrev, "Anterior", 30.dp, ring = LRed) { tick++; miniSkip(ctx, -1) }
                            CircBtn(
                                if (Playback.playing) Icons.Rounded.RiPause else Icons.Rounded.RiPlay, "Reproducir o pausar", 42.dp,
                                ring = Color.Transparent, bg = LPlayBg
                            ) { tick++; e.playWhenReady = !e.playWhenReady }
                            CircBtn(Icons.Rounded.RiNext, "Siguiente", 30.dp, ring = LRed) { tick++; miniSkip(ctx, 1) }
                        }
                        Box(Modifier.align(Alignment.TopEnd).padding(6.dp)) {
                            CircBtn(Icons.Rounded.RiClose, "Cerrar", 26.dp) { Playback.stop() }
                        }
                        Text(
                            Playback.title, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp)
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
        VideoArea(onCollapse = { Playback.collapse(true) })
        Column(Modifier.padding(16.dp)) {
            Text(Playback.title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(16.dp))
            OutlinedButton(onClick = { Playback.stop() }) { Text("Cerrar reproducción") }
        }
    }
}


@Composable
fun GlassButton(text: String, modifier: Modifier = Modifier, compact: Boolean = false, onClick: () -> Unit) {
    val shape = RoundedCornerShape(if (compact) 20.dp else 26.dp)
    Box(
        modifier.clip(shape).background(Color(0x1FFFFFFF)).border(1.dp, Color(0x40FFFFFF), shape).focusBorder().clickable(onClick = onClick)
            .padding(horizontal = if (compact) 12.dp else 18.dp, vertical = if (compact) 7.dp else 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = if (compact) 13.sp else 14.sp)
    }
}

@Composable
fun DownloadButton(label: String?, modifier: Modifier = Modifier, compact: Boolean = false, onClick: () -> Unit) {
    val shape = RoundedCornerShape(if (compact) 20.dp else 26.dp)
    Row(
        modifier.clip(shape).background(Color(0x1FFFFFFF)).border(1.dp, Color(0x40FFFFFF), shape).focusBorder().clickable(onClick = onClick)
            .padding(horizontal = if (label == null) 10.dp else 16.dp, vertical = if (compact) 8.dp else 11.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LineIcon(Ic.DOWNLOAD, Color.White, if (compact) 20.dp else 22.dp)
        if (label != null) Text(label, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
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


/** Si el proveedor no trae carátula, o repite la misma imagen en varios títulos, la busca en línea. */
@Composable
fun rememberImg(media: Item): String {
    val bad = media.kind != Kind.LIVE && Store.onlinePosters() && (media.img.isBlank() || ImgFix.isPlaceholder(media.img))
    if (!bad) return media.img
    val url by produceState(ImgFix.cached(media) ?: "", media.id, media.kind) {
        if (value.isEmpty()) value = withContext(Dispatchers.IO) { ImgFix.lookup(media) } ?: ""
    }
    return url
}

@Composable
fun ErrorBox(msg: String, onRetry: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("No se pudo cargar el contenido", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Spacer(Modifier.height(6.dp))
        Text(msg.take(120), color = GRAY, fontSize = 12.sp)
        Spacer(Modifier.height(14.dp))
        Button(onClick = onRetry) { Text("Reintentar") }
    }
}
