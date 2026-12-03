package com.orlando.iptv

import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Semaphore

/** Si las carátulas del proveedor faltan o son la misma imagen repetida, las busca en línea (TVmaze / iTunes). */
object ImgFix {
    private val counts = ConcurrentHashMap<String, Int>()
    private val mem = ConcurrentHashMap<String, String>()
    private val gate = Semaphore(2)

    fun note(urls: List<String>) {
        urls.filter { it.isNotBlank() }.groupingBy { it }.eachCount().forEach { (u, c) -> if (c >= 3) counts[u] = c }
    }

    fun isPlaceholder(url: String): Boolean = (counts[url] ?: 0) >= 3

    fun clean(n: String): String = n
        .replace(Regex("[\\[(].*?[\\])]"), " ")
        .replace(Regex("(?i)\\b(4k|uhd|fhd|hd|latino|castellano|español|spanish|multi|dual|sub|subtitulado)\\b"), " ")
        .replace(Regex("\\b(19|20)\\d{2}\\b"), " ")
        .replace(Regex("\\s+"), " ").trim()

    private fun key(m: Item) = m.kind.name + "|" + clean(m.name).lowercase()
    private fun file(k: String) = File(Store.cacheDir, "img/" + md5(k) + ".txt")

    fun cached(m: Item): String? {
        val k = key(m)
        mem[k]?.let { return it }
        val f = file(k)
        if (f.exists()) {
            val t = f.readText().trim()
            mem[k] = t
            return t
        }
        return null
    }

    private fun save(k: String, v: String) {
        mem[k] = v
        try {
            val f = file(k)
            f.parentFile?.mkdirs()
            f.writeText(v)
        } catch (e: Exception) {
        }
    }

    private fun get(url: String): String? {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 10000
        c.readTimeout = 15000
        c.setRequestProperty("User-Agent", "Mozilla/5.0")
        if (c.responseCode == 404) return null
        return c.inputStream.bufferedReader().use { it.readText() }
    }

    private fun tvmaze(q: String): String {
        val t = get("https://api.tvmaze.com/singlesearch/shows?q=" + URLEncoder.encode(q, "UTF-8")) ?: return ""
        val img = JSONObject(t).optJSONObject("image") ?: return ""
        return img.optString("original", "").ifBlank { img.optString("medium", "") }
    }

    private fun itunes(q: String): String {
        val t = get("https://itunes.apple.com/search?media=movie&entity=movie&country=ES&limit=1&term=" + URLEncoder.encode(q, "UTF-8")) ?: return ""
        val arr = JSONObject(t).optJSONArray("results") ?: return ""
        if (arr.length() == 0) return ""
        return arr.getJSONObject(0).optString("artworkUrl100", "").replace("100x100bb", "600x600bb")
    }

    fun lookup(m: Item): String? {
        cached(m)?.let { return it.ifEmpty { null } }
        val q = clean(m.name)
        if (q.length < 2) return null
        gate.acquire()
        try {
            Thread.sleep(120)
            val u = if (m.kind == Kind.SERIES) tvmaze(q) else itunes(q)
            save(key(m), u)
            return u.ifEmpty { null }
        } catch (e: Exception) {
            return null
        } finally {
            gate.release()
        }
    }
}
