package com.orlando.iptv

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

enum class Kind { MOVIE, SERIES, LIVE }
data class Item(val kind: Kind, val id: String, val name: String, val img: String, val ext: String = "mp4", val rating: String = "")
data class Category(val id: String, val name: String)
data class Episode(val id: String, val title: String, val ext: String, val season: Int, val num: Int)
data class Detail(val plot: String, val episodes: List<Episode>)

class Xtream(raw: String, val user: String, val pass: String) {
    val base: String = raw.trim().trimEnd('/').let { if (it.startsWith("http")) it else "http://$it" }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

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

    fun login(): Boolean =
        JSONObject(get(null)).optJSONObject("user_info")?.optString("auth") == "1"

    fun categories(kind: Kind): List<Category> {
        val action = when (kind) {
            Kind.MOVIE -> "get_vod_categories"
            Kind.SERIES -> "get_series_categories"
            Kind.LIVE -> "get_live_categories"
        }
        val a = JSONArray(get(action))
        return (0 until a.length()).map {
            val o = a.getJSONObject(it)
            Category(o.optString("category_id"), o.optString("category_name"))
        }
    }

    fun items(kind: Kind, cat: String): List<Item> {
        val action = when (kind) {
            Kind.MOVIE -> "get_vod_streams"
            Kind.SERIES -> "get_series"
            Kind.LIVE -> "get_live_streams"
        }
        val a = JSONArray(get(action, "category_id" to cat))
        return (0 until a.length()).map {
            val o = a.getJSONObject(it)
            when (kind) {
                Kind.MOVIE -> Item(kind, o.optString("stream_id"), o.optString("name"), o.optString("stream_icon"), o.optString("container_extension", "mp4"), o.optString("rating"))
                Kind.SERIES -> Item(kind, o.optString("series_id"), o.optString("name"), o.optString("cover"), "mp4", o.optString("rating"))
                Kind.LIVE -> Item(kind, o.optString("stream_id"), o.optString("name"), o.optString("stream_icon"))
            }
        }
    }

    fun movieDetail(id: String): String =
        JSONObject(get("get_vod_info", "vod_id" to id)).optJSONObject("info")?.optString("plot") ?: ""

    fun series(id: String): Detail {
        val o = JSONObject(get("get_series_info", "series_id" to id))
        val plot = o.optJSONObject("info")?.optString("plot") ?: ""
        val eps = mutableListOf<Episode>()
        val e = o.optJSONObject("episodes")
        e?.keys()?.forEach { s ->
            val arr = e.optJSONArray(s) ?: return@forEach
            for (i in 0 until arr.length()) {
                val x = arr.getJSONObject(i)
                eps += Episode(x.optString("id"), x.optString("title"), x.optString("container_extension", "mp4"), s.toIntOrNull() ?: 0, x.optInt("episode_num"))
            }
        }
        return Detail(plot, eps.sortedWith(compareBy({ it.season }, { it.num })))
    }

    fun url(i: Item): String = when (i.kind) {
        Kind.MOVIE -> "$base/movie/$user/$pass/${i.id}.${i.ext}"
        Kind.LIVE -> "$base/live/$user/$pass/${i.id}.m3u8"
        Kind.SERIES -> ""
    }

    fun episodeUrl(e: Episode) = "$base/series/$user/$pass/${e.id}.${e.ext}"
}
