package com.orlando.iptv

import android.app.Notification
import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.media3.exoplayer.offline.DownloadNotificationHelper
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import androidx.media3.exoplayer.scheduler.Scheduler
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.Executors

data class Hist(val item: Item, val url: String, val title: String, val pos: Long, val dur: Long)

object AppState {
    var playing by mutableStateOf(false)
    var inPip by mutableStateOf(false)
    var liveSplit by mutableStateOf(false)
}

object EpgCache {
    private val map = HashMap<String, Pair<Long, List<Prog>>>()
    @Synchronized fun get(id: String): List<Prog>? = map[id]?.takeIf { System.currentTimeMillis() - it.first < 5 * 60_000 }?.second
    @Synchronized fun put(id: String, l: List<Prog>) { map[id] = System.currentTimeMillis() to l }
}

fun Item.json(): JSONObject = JSONObject().put("k", kind.name).put("id", id).put("n", name).put("i", img).put("e", ext).put("r", rating).put("u", url)
fun itemOf(o: JSONObject) = Item(Kind.valueOf(o.getString("k")), o.getString("id"), o.getString("n"), o.optString("i"), o.optString("e", "mp4"), o.optString("r"), o.optString("u"))

object Store {
    private lateinit var p: SharedPreferences
    val favs = mutableStateListOf<Item>()
    val hist = mutableStateListOf<Hist>()
    val hidden = mutableStateListOf<String>()
    val mv = mutableStateListOf<Item>()

    fun init(c: Context) {
        p = c.getSharedPreferences("iptv", Context.MODE_PRIVATE)
        favs.clear(); hist.clear(); hidden.clear(); mv.clear()
        runCatching { val a = JSONArray(p.getString("hidden", "[]")); for (i in 0 until a.length()) hidden.add(a.getString(i)) }
        runCatching { val a = JSONArray(p.getString("favs", "[]")); for (i in 0 until a.length()) favs.add(itemOf(a.getJSONObject(i))) }
        runCatching {
            val a = JSONArray(p.getString("hist", "[]"))
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                hist.add(Hist(itemOf(o.getJSONObject("item")), o.getString("url"), o.getString("title"), o.getLong("pos"), o.getLong("dur")))
            }
        }
    }

    fun loadSource(): Source? {
        val url = p.getString("url", null) ?: return null
        return if (p.getString("type", "xtream") == "m3u") M3u(url) else Xtream(url, p.getString("user", "") ?: "", p.getString("pass", "") ?: "")
    }

    fun saveSource(type: String, url: String, user: String, pass: String) {
        p.edit().putString("type", type).putString("url", url).putString("user", user).putString("pass", pass).apply()
    }

    fun resizeMode(): Int = p.getInt("resize", 0)
    fun setResizeMode(v: Int) { p.edit().putInt("resize", v).apply() }

    fun logout() { p.edit().clear().apply(); favs.clear(); hist.clear(); hidden.clear(); mv.clear() }

    private fun saveHidden() { p.edit().putString("hidden", JSONArray(hidden.toList()).toString()).apply() }
    fun hide(key: String) { if (key !in hidden) hidden.add(key); saveHidden() }
    fun unhide(prefix: String) { hidden.removeAll { it.startsWith(prefix) }; saveHidden() }

    fun toggleFav(i: Item): Boolean {
        val ex = favs.firstOrNull { it.kind == i.kind && it.id == i.id }
        if (ex != null) favs.remove(ex) else favs.add(0, i)
        p.edit().putString("favs", JSONArray(favs.map { it.json() }).toString()).apply()
        return ex == null
    }

    fun putHist(h: Hist) {
        hist.removeAll { it.url == h.url }
        if (h.pos > 10_000 && h.pos < h.dur * 0.95) hist.add(0, h)
        while (hist.size > 30) hist.removeAt(hist.size - 1)
        p.edit().putString("hist", JSONArray(hist.map { JSONObject().put("item", it.item.json()).put("url", it.url).put("title", it.title).put("pos", it.pos).put("dur", it.dur) }).toString()).apply()
    }
}

object Dl {
    private var cache: SimpleCache? = null
    private var mgr: DownloadManager? = null
    private var db: StandaloneDatabaseProvider? = null

    fun http() = DefaultHttpDataSource.Factory().setAllowCrossProtocolRedirects(true).setUserAgent("Mozilla/5.0")

    @Synchronized private fun database(c: Context): StandaloneDatabaseProvider {
        if (db == null) db = StandaloneDatabaseProvider(c.applicationContext)
        return db!!
    }

    @Synchronized fun cache(c: Context): SimpleCache {
        if (cache == null) cache = SimpleCache(File(c.getExternalFilesDir(null) ?: c.filesDir, "downloads"), NoOpCacheEvictor(), database(c))
        return cache!!
    }

    @Synchronized fun manager(c: Context): DownloadManager {
        if (mgr == null) mgr = DownloadManager(c.applicationContext, database(c), cache(c), http(), Executors.newFixedThreadPool(2))
        return mgr!!
    }

    fun cacheFactory(c: Context) = CacheDataSource.Factory().setCache(cache(c)).setUpstreamDataSourceFactory(http()).setCacheWriteDataSinkFactory(null)

    fun notifications(c: Context) = DownloadNotificationHelper(c, "dl")

    fun download(c: Context, url: String, title: String) {
        val req = DownloadRequest.Builder(url, Uri.parse(url)).setData(title.toByteArray()).build()
        DownloadService.sendAddDownload(c, DlService::class.java, req, false)
    }

    fun remove(c: Context, id: String) = DownloadService.sendRemoveDownload(c, DlService::class.java, id, false)

    fun list(c: Context): List<Download> {
        val out = ArrayList<Download>()
        manager(c).downloadIndex.getDownloads().use { cur -> while (cur.moveToNext()) out.add(cur.download) }
        return out
    }
}

class DlService : DownloadService(1, DownloadService.DEFAULT_FOREGROUND_NOTIFICATION_UPDATE_INTERVAL, "dl", R.string.dl_channel, R.string.dl_desc) {
    override fun getDownloadManager(): DownloadManager = Dl.manager(this)
    override fun getScheduler(): Scheduler? = null
    override fun getForegroundNotification(downloads: MutableList<Download>, notMetRequirements: Int): Notification =
        Dl.notifications(this).buildProgressNotification(this, android.R.drawable.stat_sys_download, null, null, downloads, notMetRequirements)
}
