package com.orlando.iptv

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory

data class NextDl(val url: String, val title: String)

val RESIZE_LABELS = listOf("Automático", "Ajustar", "Zoom", "Estirar")

/** Estado de navegación que sobrevive al abrir y cerrar pantallas (para volver a la misma sección). */
object Nav {
    var sec by mutableStateOf(Section.LIVE)
    var searching by mutableStateOf(false)
    var searchQ by mutableStateOf("")
    var liveCat by mutableStateOf<String?>(null)
    var liveQuery by mutableStateOf("")
    var liveSearch by mutableStateOf(false)
    var liveAz by mutableStateOf(false)
    var guide by mutableStateOf(false)
    var navExpanded by mutableStateOf(true)
    var retry by mutableStateOf(0)
    var backSec: Section? = null   // sección a la que volver al minimizar un canal en vivo
    var miniPos: androidx.compose.ui.geometry.Offset? = null
    var miniW: Float? = null
    val shelfCats = mutableStateMapOf<String, String>()
    private val states = HashMap<String, LazyListState>()
    fun listState(k: String): LazyListState = states.getOrPut(k) { LazyListState() }
    fun reset() {
        sec = Section.LIVE; searching = false; searchQ = ""; liveCat = null; liveQuery = ""; liveSearch = false; liveAz = false; guide = false; navExpanded = true; shelfCats.clear(); miniPos = null; miniW = null; backSec = null
        states.clear()
    }
}

/** Un único reproductor para toda la app: sigue sonando en miniatura mientras navegas. */
object Playback {
    var exo: ExoPlayer? = null
    var current by mutableStateOf<Play?>(null)
    var expanded by mutableStateOf(false)
    var fs by mutableStateOf(false)
    var playing by mutableStateOf(false)
    var title by mutableStateOf("")
    var note by mutableStateOf("")
    var plot by mutableStateOf("")
    var minimizing by mutableStateOf(false)
    var miniAnim by mutableStateOf(false)   // animación de encogerse hacia la ventana flotante
    var dragT by mutableStateOf(0f)   // 0 = pantalla completa, 1 = mini (arrastre tipo YouTube)
    var banner by mutableStateOf("")
    var resize by mutableStateOf(0)
    var ctrl by mutableStateOf(true)
    var tick by mutableStateOf(0)
    var bright by mutableStateOf(-1f)
    var buffering by mutableStateOf(false)
    var wantPlay by mutableStateOf(true)
    var nextPrompt by mutableStateOf<NextDl?>(null)
    var curIndex = 0
    /** Giro de pantalla completa: progreso 0..1, sentido (-1 entrar, 1 salir) y si está en curso. */
    var rot by mutableStateOf(0f)
    var rotDir by mutableStateOf(0)
    var rotating by mutableStateOf(false)
    /** Mientras es true la actividad queda bloqueada en vertical hasta que el teléfono se ponga derecho. */
    var toPortrait = false
    private var oriListener: android.view.OrientationEventListener? = null

    private fun releasePortraitLock(act: android.app.Activity?, restore: Boolean) {
        oriListener?.disable(); oriListener = null
        toPortrait = false
        if (restore) act?.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }

    /** Pasa de pantalla completa a la vista vertical (video arriba + lista de canales) y bloquea vertical hasta que el teléfono se ponga derecho. */
    fun rotateToPortrait(c: Context) {
        val act = c as? android.app.Activity
        if (act == null || isTv(c)) { exitFullscreen(c); return }
        oriListener?.disable()
        toPortrait = true
        act.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        fs = false
        val l = object : android.view.OrientationEventListener(c.applicationContext) {
            override fun onOrientationChanged(o: Int) {
                if (o == ORIENTATION_UNKNOWN) return
                if (fs) { releasePortraitLock(act, false); return }
                if (o <= 25 || o >= 335 || o in 155..205) releasePortraitLock(act, true)
            }
        }
        oriListener = l
        if (l.canDetectOrientation()) l.enable() else releasePortraitLock(act, true)
    }

    /** Al volver a pantalla completa se cancela el bloqueo vertical (lo pone en horizontal LaunchedEffect de App). */
    fun cancelPortraitLock() { oriListener?.disable(); oriListener = null; toPortrait = false }
    /** Instante del último giro de pantalla: sirve para que girar el teléfono no se confunda con el gesto de minimizar. */
    var lastRot = 0L
    fun rotatedRecently(ms: Long = 900L) = android.os.SystemClock.uptimeMillis() - lastRot < ms
    var appCtx: Context? = null
    private var svcOn = false
    var chanList by mutableStateOf(false)
    var videoRatio by mutableStateOf(0f)
    var src: Source? = null
    var channels: List<Item> = emptyList()

    fun player(c: Context): ExoPlayer {
        exo?.let { return it }
        val rf = DefaultRenderersFactory(c.applicationContext)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
            .setEnableDecoderFallback(true)
        val sec = Store.bufferSec()
        val lc = if (sec >= 10) DefaultLoadControl.Builder().setBufferDurationsMs(sec * 1000, sec * 1000, 2500, 5000).build() else DefaultLoadControl()
        val p = ExoPlayer.Builder(c.applicationContext, rf)
            .setMediaSourceFactory(DefaultMediaSourceFactory(Dl.cacheFactory(c)))
            .setLoadControl(lc)
            .build()
        val tp = p.trackSelectionParameters.buildUpon()
        if (Store.audioLang().isNotEmpty()) tp.setPreferredAudioLanguage(Store.audioLang())
        if (Store.subLang().isNotEmpty()) tp.setPreferredTextLanguage(Store.subLang())
        p.trackSelectionParameters = tp.build()
        p.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { playing = isPlaying }
            override fun onPlaybackStateChanged(state: Int) { buffering = state == Player.STATE_BUFFERING }
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) { wantPlay = playWhenReady }
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                mediaItem?.mediaMetadata?.title?.toString()?.let { title = it }
                exo?.let { curIndex = it.currentMediaItemIndex }
                checkNext()
            }
            override fun onTracksChanged(tracks: Tracks) {
                val audio = tracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
                note = if (audio.isNotEmpty() && audio.none { it.isSupported })
                    "Audio no compatible: " + (audio[0].getTrackFormat(0).sampleMimeType ?: "?") else ""
            }
            override fun onPlayerError(error: PlaybackException) { note = "Error de reproducción (${error.errorCodeName})" }
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.height > 0) videoRatio = videoSize.width * videoSize.pixelWidthHeightRatio / videoSize.height
            }
        })
        exo = p
        return p
    }

    fun start(c: Context, p: Play, expand: Boolean = true) {
        saveHist()
        minimizing = false; dragT = 0f
        val e = player(c)
        note = ""
        e.setMediaItems(
            p.urls.mapIndexed { i, u -> MediaItem.Builder().setUri(u).setMediaMetadata(MediaMetadata.Builder().setTitle(p.titles.getOrElse(i) { "" }).build()).build() },
            p.index, if (p.live) C.TIME_UNSET else p.startMs
        )
        e.prepare()
        e.playWhenReady = true
        title = p.titles.getOrElse(p.index) { "" }
        appCtx = c.applicationContext
        curIndex = p.index
        current = p
        if (expand) {
            if (p.live && Nav.sec != Section.LIVE) Nav.backSec = Nav.sec
            expanded = true
        }
        startSvc(c.applicationContext)
        checkNext()
    }

    fun minimize() { ctrl = false; minimizing = true }

    /** Minimiza a la ventana flotante y regresa a la sección donde estabas. */
    fun collapse(animate: Boolean = false) {
        if (current?.live == true) { Nav.backSec?.let { Nav.sec = it }; Nav.backSec = null }
        miniAnim = animate && current != null
        expanded = false; fs = false; chanList = false; minimizing = false; dragT = 0f
    }

    /**
     * Salir de la pantalla completa (flecha atrás, gesto de deslizar hacia abajo o botón atrás).
     * - Pantalla completa pedida con el botón: se quita el bloqueo horizontal y, si el teléfono sigue
     *   en horizontal (giro automático), se minimiza a la ventana pequeña.
     * - Pantalla completa solo por tener el teléfono en horizontal: no existe vista intermedia, se minimiza.
     */
    fun exitFullscreen(c: Context) {
        val tv = isTv(c)
        if (!fs) { if (!tv) collapse(true); return }
        fs = false
        if (tv) return
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            val land = c.resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
            if (expanded && !fs && land && current != null) collapse(true)
        }, 700)
    }

    fun cycleResize() {
        resize = (resize + 1) % 4
        Store.setResizeMode(resize)
        banner = "Formato: " + RESIZE_LABELS[resize]
    }

    fun zap(c: Context, d: Int) {
        val cur = current ?: return
        if (!cur.live) return
        val s = src ?: return
        val list = channels
        if (list.isEmpty()) return
        val i = list.indexOfFirst { it.id == cur.item?.id }
        val n = if (i < 0) 0 else ((i + d) % list.size + list.size) % list.size
        val ch = list[n]
        start(c, Play(listOf(s.url(ch)), listOf(ch.name), 0, ch, live = true), expand = false)
        banner = "${n + 1}   ${ch.name}"
    }

    fun selectChannel(c: Context, ch: Item) {
        val s = src ?: return
        val n = channels.indexOfFirst { it.id == ch.id }
        start(c, Play(listOf(s.url(ch)), listOf(ch.name), 0, ch, live = true), expand = false)
        banner = "${n + 1}   ${ch.name}"
    }

    private fun startSvc(c: Context) {
        if (!svcOn) {
            try { ContextCompat.startForegroundService(c, Intent(c, PlaybackService::class.java)); svcOn = true } catch (e: Exception) { }
        }
    }

    fun setVideoEnabled(on: Boolean) {
        val e = exo ?: return
        e.trackSelectionParameters = e.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, !on).build()
    }

    fun applyTrackPrefs() {
        val e = exo ?: return
        val tp = e.trackSelectionParameters.buildUpon()
        tp.setPreferredAudioLanguage(Store.audioLang().ifEmpty { null })
        tp.setPreferredTextLanguage(Store.subLang().ifEmpty { null })
        e.trackSelectionParameters = tp.build()
    }

    fun rebuildIfIdle() {
        if (current == null) { exo?.release(); exo = null }
    }

    fun checkNext() {
        nextPrompt = null
        val p = current ?: return
        val item = p.item ?: return
        if (p.live || item.kind != Kind.SERIES) return
        val ni = curIndex + 1
        if (ni !in p.urls.indices) return
        val d = NextDl(p.urls[ni], (item.name + " " + p.titles.getOrElse(ni) { "" }).trim())
        val ctx = appCtx ?: return
        if (Store.autoDlNext()) {
            Dl.download(ctx, d.url, d.title)
            banner = "Descargando el siguiente episodio"
        } else {
            nextPrompt = d
        }
    }

    fun downloadNext(c: Context) {
        val d = nextPrompt ?: return
        Dl.download(c, d.url, d.title)
        nextPrompt = null
        banner = "Descargando: " + d.title
    }

    fun saveHist() {
        val p = current ?: return
        if (p.live) return
        val item = p.item ?: return
        val e = exo ?: return
        val cur = e.currentMediaItem ?: return
        val dur = e.duration
        if (dur <= 0) return
        Store.putHist(Hist(item, cur.localConfiguration?.uri.toString(), cur.mediaMetadata.title?.toString() ?: item.name, e.currentPosition, dur))
    }

    fun stop() {
        saveHist()
        exo?.release(); exo = null
        appCtx?.let { it.stopService(Intent(it, PlaybackService::class.java)) }
        svcOn = false
        Nav.backSec = null; miniAnim = false
        current = null; plot = ""; minimizing = false; dragT = 0f; expanded = false; fs = false; chanList = false; playing = false; note = ""; banner = ""; nextPrompt = null; bright = -1f; buffering = false
    }
}
