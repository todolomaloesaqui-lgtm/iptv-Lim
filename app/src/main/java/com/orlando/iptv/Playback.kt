package com.orlando.iptv

import android.content.Context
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
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory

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
    val shelfCats = mutableStateMapOf<String, String>()
    private val states = HashMap<String, LazyListState>()
    fun listState(k: String): LazyListState = states.getOrPut(k) { LazyListState() }
    fun reset() {
        sec = Section.LIVE; searching = false; searchQ = ""; liveCat = null; liveQuery = ""; liveSearch = false; liveAz = false; guide = false; navExpanded = true; shelfCats.clear()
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
    var banner by mutableStateOf("")
    var resize by mutableStateOf(0)
    var ctrl by mutableStateOf(true)
    var chanList by mutableStateOf(false)
    var videoRatio by mutableStateOf(0f)
    var src: Source? = null
    var channels: List<Item> = emptyList()

    fun player(c: Context): ExoPlayer {
        exo?.let { return it }
        val rf = DefaultRenderersFactory(c.applicationContext)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
            .setEnableDecoderFallback(true)
        val p = ExoPlayer.Builder(c.applicationContext, rf)
            .setMediaSourceFactory(DefaultMediaSourceFactory(Dl.cacheFactory(c)))
            .build()
        p.trackSelectionParameters = p.trackSelectionParameters.buildUpon().setPreferredAudioLanguage("es").setPreferredTextLanguage("es").build()
        p.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { playing = isPlaying }
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                mediaItem?.mediaMetadata?.title?.toString()?.let { title = it }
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
        val e = player(c)
        note = ""
        e.setMediaItems(
            p.urls.mapIndexed { i, u -> MediaItem.Builder().setUri(u).setMediaMetadata(MediaMetadata.Builder().setTitle(p.titles.getOrElse(i) { "" }).build()).build() },
            p.index, if (p.live) C.TIME_UNSET else p.startMs
        )
        e.prepare()
        e.playWhenReady = true
        title = p.titles.getOrElse(p.index) { "" }
        current = p
        if (expand) expanded = true
    }

    fun collapse() { expanded = false; fs = false; chanList = false }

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
        current = null; expanded = false; fs = false; chanList = false; playing = false; note = ""; banner = ""
    }
}
