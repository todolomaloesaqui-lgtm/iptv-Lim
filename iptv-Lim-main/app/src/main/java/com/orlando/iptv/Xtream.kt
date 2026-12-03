package com.orlando.iptv

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.io.File
import java.net.URLEncoder

enum class Kind { MOVIE, SERIES, LIVE }
data class Item(val kind: Kind, val id: String, val name: String, val img: String, val ext: String = "mp4", val rating: String = "", val url: String = "", val epg: String = "")
data class Category(val id: String, val name: String)
data class Episode(val id: String, val title: String, val ext: String, val season: Int, val num: Int, val img: String = "", val duration: String = "")
data class Detail(
    val plot: String, val episodes: List<Episode>, val backdrop: String = "", val genre: String = "", val year: String = "",
    val rating: String = "", val duration: String = "", val cast: String = "", val director: String = ""
)

fun cleanEp(t: String, num: Int): String {
    val r = t.replace(Regex("^.*?\\b[Ss]\\d{1,2}[Ee]\\d{1,3}\\b[\\s:._-]*"), "").trim()
    return r.ifBlank { t.trim().ifBlank { "Episodio $num" } }
}
data class Prog(val title: String, val start: Long, val stop: Long)

fun md5(s: String): String = java.security.MessageDigest.getInstance("MD5").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }

interface Source {
    fun login(): Boolean
    fun categories(kind: Kind): List<Category>
    fun items(kind: Kind, cat: String): List<Item>
    fun detail(item: Item): Detail
    fun url(item: Item): String
    fun episodeUrl(e: Episode): String
    fun all(kind: Kind): List<Item>
    fun epg(item: Item): List<Prog> = emptyList()
}

class Xtream(raw: String, val user: String, val pass: String) : Source {
    val base: String = raw.trim().trimEnd('/').let { if (it.startsWith("http")) it else "http://$it" }
    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")
    private val acct = md5("$base|$user").take(10)

    companion object {
        val refreshing: MutableSet<String> = java.util.Collections.synchronizedSet(HashSet<String>())
    }

    private fun get(action: String?, vararg params: Pair<String, String>): String {
        val q = StringBuilder("$base/player_api.php?username=${enc(user)}&password=${enc(pass)}")
        if (action != null) q.append("&action=$action")
        params.forEach { q.append("&${it.first}=${enc(it.second)}") }
        val c = URL(q.toString()).openConnection() as HttpURLConnection
        c.connectTimeout = 15000
        c.readTimeout = 40000
        c.setRequestProperty("User-Agent", "Mozilla/5.0")
        return c.inputStream.bufferedReader().use { it.readText() }
    }

    /** Devuelve lo guardado en disco al instante; si está viejo, lo actualiza en segundo plano. */
    private fun cached(action: String, vararg params: Pair<String, String>): String {
        val key = md5(action + "|" + params.joinToString("&") { it.first + "=" + it.second })
        val f = File(Store.cacheDir, "api/$acct/$key.json")
        if (f.exists() && f.length() > 2) {
            val h = Store.refreshHours()
            if (h > 0 && System.currentTimeMillis() - f.lastModified() > h * 3_600_000L && refreshing.add(f.path)) {
                Thread {
                    try {
                        val t = get(action, *params)
                        if (t.isNotBlank() && (t[0] == '[' || t[0] == '{')) f.writeText(t)
                    } catch (e: Exception) {
                    } finally {
                        refreshing.remove(f.path)
                    }
                }.start()
            }
            return f.readText()
        }
        val t = get(action, *params)
        if (t.isBlank() || (t[0] != '[' && t[0] != '{')) throw java.io.IOException("Respuesta no válida")
        f.parentFile?.mkdirs()
        f.writeText(t)
        return t
    }

    override fun login(): Boolean = JSONObject(get(null)).optJSONObject("user_info")?.optString("auth") == "1"

    private val catCache = HashMap<Kind, List<Category>>()
    private val itemCache = HashMap<String, List<Item>>()
    @Synchronized override fun categories(kind: Kind): List<Category> = catCache.getOrPut(kind) { fetchCategories(kind) }
    @Synchronized override fun items(kind: Kind, cat: String): List<Item> = itemCache.getOrPut("$kind|$cat") { fetchItems(kind, cat) }

    private fun fetchCategories(kind: Kind): List<Category> {
        val a = JSONArray(cached(when (kind) { Kind.MOVIE -> "get_vod_categories"; Kind.SERIES -> "get_series_categories"; Kind.LIVE -> "get_live_categories" }))
        return (0 until a.length()).map { val o = a.getJSONObject(it); Category(o.optString("category_id"), o.optString("category_name")) }
    }

    private fun fetchItems(kind: Kind, cat: String): List<Item> {
        val r = fetchItemsRaw(kind, cat)
        if (kind != Kind.LIVE) ImgFix.note(r.map { it.img })
        return r
    }

    private fun fetchItemsRaw(kind: Kind, cat: String): List<Item> {
        val action = when (kind) { Kind.MOVIE -> "get_vod_streams"; Kind.SERIES -> "get_series"; Kind.LIVE -> "get_live_streams" }
        val a = JSONArray(if (cat.isEmpty()) cached(action) else cached(action, "category_id" to cat))
        return (0 until a.length()).map {
            val o = a.getJSONObject(it)
            when (kind) {
                Kind.MOVIE -> Item(kind, o.optString("stream_id"), o.optString("name"), o.optString("stream_icon"), o.optString("container_extension", "mp4"), o.optString("rating"))
                Kind.SERIES -> Item(kind, o.optString("series_id"), o.optString("name"), o.optString("cover"), "mp4", o.optString("rating"))
                Kind.LIVE -> Item(kind, o.optString("stream_id"), o.optString("name"), o.optString("stream_icon"), epg = o.optString("epg_channel_id"))
            }
        }
    }

    private fun firstUrl(o: JSONObject, key: String): String {
        val a = o.optJSONArray(key)
        return if (a != null && a.length() > 0) a.optString(0) else o.optString(key, "")
    }

    private fun fmtDur(secs: Int, text: String): String {
        var m = secs / 60
        if (m <= 0 && text.isNotBlank()) {
            val p = text.split(":").mapNotNull { it.trim().toIntOrNull() }
            if (p.size == 3) m = p[0] * 60 + p[1] else if (p.size == 2) m = p[0]
        }
        return if (m <= 0) "" else if (m >= 60) "${m / 60}h ${m % 60}m" else "${m}m"
    }

    private fun yearOf(s: String): String = Regex("\\d{4}").find(s)?.value ?: ""

    override fun detail(item: Item): Detail {
        if (item.kind != Kind.SERIES) {
            val o = JSONObject(cached("get_vod_info", "vod_id" to item.id))
            val i = o.optJSONObject("info") ?: JSONObject()
            return Detail(
                plot = i.optString("plot", "").ifBlank { i.optString("description", "") },
                episodes = emptyList(),
                backdrop = firstUrl(i, "backdrop_path"),
                genre = i.optString("genre", ""),
                year = yearOf(i.optString("releasedate", "").ifBlank { i.optString("release_date", "") }),
                rating = i.optString("rating", ""),
                duration = fmtDur(i.optInt("duration_secs", 0), i.optString("duration", "")),
                cast = i.optString("cast", "").ifBlank { i.optString("actors", "") },
                director = i.optString("director", "")
            )
        }
        val o = JSONObject(cached("get_series_info", "series_id" to item.id))
        val i = o.optJSONObject("info") ?: JSONObject()
        val eps = mutableListOf<Episode>()
        val e = o.optJSONObject("episodes")
        e?.keys()?.forEach { s ->
            val arr = e.optJSONArray(s) ?: return@forEach
            for (k in 0 until arr.length()) {
                val ep = arr.getJSONObject(k)
                val xi = ep.optJSONObject("info")
                val num = ep.optInt("episode_num")
                eps += Episode(
                    ep.optString("id"), cleanEp(ep.optString("title"), num), ep.optString("container_extension", "mp4"), s.toIntOrNull() ?: 0, num,
                    xi?.optString("movie_image", "") ?: "", fmtDur(xi?.optInt("duration_secs", 0) ?: 0, xi?.optString("duration", "") ?: "")
                )
            }
        }
        return Detail(
            plot = i.optString("plot", ""),
            episodes = eps.sortedWith(compareBy({ it.season }, { it.num })),
            backdrop = firstUrl(i, "backdrop_path"),
            genre = i.optString("genre", ""),
            year = yearOf(i.optString("releaseDate", "").ifBlank { i.optString("releasedate", "").ifBlank { i.optString("release_date", "") } }),
            rating = i.optString("rating", ""),
            duration = fmtDur(i.optInt("episode_run_time", 0) * 60, ""),
            cast = i.optString("cast", ""),
            director = i.optString("director", "")
        )
    }

    override fun url(item: Item): String = when (item.kind) {
        Kind.MOVIE -> "$base/movie/$user/$pass/${item.id}.${item.ext}"
        Kind.LIVE -> "$base/live/$user/$pass/${item.id}.m3u8"
        Kind.SERIES -> ""
    }

    override fun episodeUrl(e: Episode) = "$base/series/$user/$pass/${e.id}.${e.ext}"

    private val allCache = HashMap<Kind, List<Item>>()
    @Synchronized
    override fun all(kind: Kind): List<Item> = allCache.getOrPut(kind) { items(kind, "") }

    private fun dec(s: String) = runCatching { String(android.util.Base64.decode(s, android.util.Base64.DEFAULT)) }.getOrDefault(s)

    private fun shortEpg(item: Item): List<Prog> {
        val arr = JSONObject(get("get_short_epg", "stream_id" to item.id, "limit" to "8")).optJSONArray("epg_listings") ?: return emptyList()
        val now = System.currentTimeMillis() / 1000
        return (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Prog(dec(o.optString("title")), o.optString("start_timestamp").toLongOrNull() ?: 0L, o.optString("stop_timestamp").toLongOrNull() ?: 0L)
        }.filter { it.stop == 0L || it.stop > now }
    }

    /** Guía corta del servidor; si viene vacía o falla, usa la guía completa (xmltv.php). */
    override fun epg(item: Item): List<Prog> {
        if (item.kind != Kind.LIVE) return emptyList()
        val s = try { shortEpg(item) } catch (e: Exception) { emptyList() }
        if (s.isNotEmpty()) return s
        if (item.epg.isBlank()) return emptyList()
        return Xmltv.forChannel("$base/xmltv.php?username=${enc(user)}&password=${enc(pass)}", item.epg)
    }
}

/** Lista M3U/M3U8 por URL. Canales = En vivo; nombres con S01E02 o 1x02 = Series; enlaces /movie/ o .mp4/.mkv = Películas. */
class M3u(raw: String) : Source {
    private val listUrl = raw.trim().let { if (it.startsWith("http")) it else "http://$it" }

    private class SeriesData(val group: String, val item: Item, val eps: MutableList<Episode> = mutableListOf())

    private var loaded = false
    private val flat = ArrayList<Pair<String, Item>>()
    private val series = LinkedHashMap<String, SeriesData>()
    private val urls = HashMap<String, String>()
    private var epgUrl: String = ""

    private fun download(f: File) {
        val c = URL(listUrl).openConnection() as HttpURLConnection
        c.connectTimeout = 15000
        c.readTimeout = 60000
        c.setRequestProperty("User-Agent", "Mozilla/5.0")
        f.parentFile?.mkdirs()
        val tmp = File(f.path + ".tmp")
        c.inputStream.use { i -> tmp.outputStream().use { o -> i.copyTo(o) } }
        tmp.renameTo(f)
    }

    @Synchronized
    private fun load() {
        if (loaded) return
        val f = File(Store.cacheDir, "m3u/${md5(listUrl)}.m3u")
        if (f.exists() && f.length() > 10) {
            val h = Store.refreshHours()
            if (h > 0 && System.currentTimeMillis() - f.lastModified() > h * 3_600_000L && Xtream.refreshing.add(f.path)) {
                Thread {
                    try { download(f) } catch (e: Exception) { } finally { Xtream.refreshing.remove(f.path) }
                }.start()
            }
        } else {
            download(f)
        }
        val attr = Regex("([A-Za-z0-9_-]+)=\"([^\"]*)\"")
        val vod = Regex("\\.(mp4|mkv|avi)(\\?.*)?$", RegexOption.IGNORE_CASE)
        val ep = Regex("^(.*?)[\\s._-]*(?:[Ss](\\d{1,2})[\\s._-]*[Ee](\\d{1,3})|(\\d{1,2})[xX](\\d{1,3}))\\b[\\s._:-]*(.*)$")
        flat.clear(); series.clear(); urls.clear()
        var name = ""; var logo = ""; var group = "Sin categoría"; var tvgId = ""
        f.bufferedReader().useLines { lines ->
            for (raw2 in lines) {
                val l = raw2.trim()
                if (l.startsWith("#EXTM3U")) {
                    val h = attr.findAll(l).associate { it.groupValues[1].lowercase() to it.groupValues[2] }
                    epgUrl = h["url-tvg"] ?: h["x-tvg-url"] ?: ""
                } else if (l.startsWith("#EXTINF")) {
                    val m = attr.findAll(l).associate { it.groupValues[1].lowercase() to it.groupValues[2] }
                    logo = m["tvg-logo"] ?: ""
                    tvgId = m["tvg-id"] ?: ""
                    group = (m["group-title"] ?: "").ifBlank { "Sin categoría" }
                    name = l.substringAfterLast(',').trim().ifBlank { m["tvg-name"] ?: "Canal" }
                } else if (l.isNotEmpty() && !l.startsWith("#")) {
                    val ext = l.substringAfterLast('.').substringBefore('?').take(4)
                    val m = ep.matchEntire(name)
                    val title = m?.groupValues?.get(1)?.trim()?.trim('-', '.', '_', ' ') ?: ""
                    if (m != null && title.isNotBlank()) {
                        val sn = m.groupValues[2].ifEmpty { m.groupValues[4] }.toInt()
                        val en = m.groupValues[3].ifEmpty { m.groupValues[5] }.toInt()
                        val rest = m.groupValues[6].trim()
                        val key = "$group|${title.lowercase()}"
                        val sd = series.getOrPut(key) { SeriesData(group, Item(Kind.SERIES, key, title, logo)) }
                        val id = "e${urls.size}"
                        urls[id] = l
                        sd.eps += Episode(id, rest.ifBlank { "Episodio $en" }, ext, sn, en)
                    } else {
                        val kind = if ("/movie/" in l || "/series/" in l || vod.containsMatchIn(l)) Kind.MOVIE else Kind.LIVE
                        flat += group to Item(kind, flat.size.toString(), name.ifBlank { "Canal" }, logo, ext, "", l, tvgId)
                    }
                    name = ""; logo = ""; tvgId = ""
                }
            }
        }
        loaded = true
    }

    fun hasSeries(): Boolean { load(); return series.isNotEmpty() }

    override fun all(kind: Kind): List<Item> {
        load()
        return if (kind == Kind.SERIES) series.values.map { it.item } else flat.filter { it.second.kind == kind }.map { it.second }
    }

    override fun login(): Boolean { load(); return flat.isNotEmpty() || series.isNotEmpty() }

    override fun categories(kind: Kind): List<Category> {
        load()
        val names = if (kind == Kind.SERIES) series.values.map { it.group } else flat.filter { it.second.kind == kind }.map { it.first }
        return names.distinct().map { Category(it, it) }
    }

    override fun items(kind: Kind, cat: String): List<Item> {
        load()
        return if (kind == Kind.SERIES) series.values.filter { it.group == cat }.map { it.item }
        else flat.filter { it.second.kind == kind && it.first == cat }.map { it.second }
    }

    override fun detail(item: Item): Detail {
        load()
        val eps = series[item.id]?.eps ?: emptyList<Episode>()
        return Detail("", eps.sortedWith(compareBy({ it.season }, { it.num })))
    }

    override fun epg(item: Item): List<Prog> {
        load()
        if (item.kind != Kind.LIVE || epgUrl.isBlank()) return emptyList()
        return Xmltv.forChannel(epgUrl, item.epg)
    }

    override fun url(item: Item) = item.url
    override fun episodeUrl(e: Episode) = urls[e.id] ?: ""
}
