package com.orlando.iptv

import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.GZIPInputStream

/** Guía de programación (XMLTV) para listas Xtream (xmltv.php) y M3U (url-tvg). Se guarda compacta en disco. */
object Xmltv {
    private val mem = ConcurrentHashMap<String, Map<String, List<Prog>>>()
    private val lock = Any()
    private val fmtZ = SimpleDateFormat("yyyyMMddHHmmss Z", Locale.US)
    private val fmt = SimpleDateFormat("yyyyMMddHHmmss", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }

    fun forChannel(url: String, ch: String): List<Prog> {
        if (ch.isBlank() || url.isBlank()) return emptyList()
        val all = load(url)
        val now = System.currentTimeMillis() / 1000
        val l = all[ch] ?: all[ch.lowercase()] ?: emptyList()
        return l.filter { it.stop > now }.take(8)
    }

    private fun load(url: String): Map<String, List<Prog>> {
        mem[url]?.let { return it }
        synchronized(lock) {
            mem[url]?.let { return it }
            val f = File(Store.cacheDir, "epg/" + md5(url) + ".tsv")
            val fresh = f.exists() && System.currentTimeMillis() - f.lastModified() < 6 * 3_600_000L
            if (!fresh) {
                try { download(url, f) } catch (e: Exception) { if (!f.exists()) return emptyMap() }
            }
            val map = HashMap<String, MutableList<Prog>>()
            f.forEachLine { l ->
                val p = l.split('\t')
                if (p.size >= 4) map.getOrPut(p[0]) { mutableListOf() }.add(Prog(p[3], p[1].toLongOrNull() ?: 0L, p[2].toLongOrNull() ?: 0L))
            }
            map.values.forEach { list -> list.sortBy { it.start } }
            mem[url] = map
            return map
        }
    }

    private fun parseTime(s: String?): Long {
        if (s == null) return 0L
        return try {
            val t = s.trim()
            val d = if (t.length > 14) fmtZ.parse(t) else fmt.parse(t)
            (d?.time ?: 0L) / 1000
        } catch (e: Exception) {
            0L
        }
    }

    private fun download(url: String, f: File) {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 15000
        c.readTimeout = 120000
        c.setRequestProperty("User-Agent", "Mozilla/5.0")
        var input: InputStream = c.inputStream.buffered()
        input.mark(2)
        val b1 = input.read()
        val b2 = input.read()
        input.reset()
        if (b1 == 0x1f && b2 == 0x8b) input = GZIPInputStream(input).buffered()
        val parser = android.util.Xml.newPullParser()
        parser.setInput(input, null)
        val now = System.currentTimeMillis() / 1000
        f.parentFile?.mkdirs()
        val tmp = File(f.path + ".tmp")
        tmp.bufferedWriter().use { w ->
            var ev = parser.eventType
            while (ev != XmlPullParser.END_DOCUMENT) {
                if (ev == XmlPullParser.START_TAG && parser.name == "programme") {
                    val ch = parser.getAttributeValue(null, "channel") ?: ""
                    val st = parseTime(parser.getAttributeValue(null, "start"))
                    val sp = parseTime(parser.getAttributeValue(null, "stop"))
                    var title = ""
                    var depth = 1
                    while (depth > 0) {
                        ev = parser.next()
                        if (ev == XmlPullParser.START_TAG) {
                            depth++
                            if (parser.name == "title" && title.isEmpty()) {
                                title = parser.nextText()
                                depth--
                            }
                        } else if (ev == XmlPullParser.END_TAG) {
                            depth--
                        } else if (ev == XmlPullParser.END_DOCUMENT) {
                            break
                        }
                    }
                    if (ch.isNotEmpty() && sp > now - 3600 && st < now + 36 * 3600) {
                        w.write(ch + "\t" + st + "\t" + sp + "\t" + title.replace('\t', ' ').replace('\n', ' ') + "\n")
                    }
                }
                ev = parser.next()
            }
        }
        tmp.renameTo(f)
    }
}
