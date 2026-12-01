package com.radioechoes.app

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode
import org.jsoup.select.NodeTraversor
import org.jsoup.select.NodeVisitor
import java.io.IOException
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.random.Random

/** Reads radioechoes.com pages and turns them into app data. */
object Site {
    const val BASE = "https://radioechoes.com"
    const val UA = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36"

    val RECENT = "$BASE/?page=recent"
    val ALL_SERIES = "$BASE/?page=series_all"
    val GENRES = "$BASE/?page=genre"
    val COLLECTIONS = "$BASE/?page=collections"

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val cache = object : LinkedHashMap<String, Pair<Long, String>>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Pair<Long, String>>?): Boolean = size > 12
    }

    private val playCache = HashMap<Int, PlayInfo>()

    fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")
    fun seriesUrl(name: String) = "$BASE/?page=series&series=${enc(name)}"
    fun genreUrl(name: String) = "$BASE/?page=genre&genre=${enc(name)}"
    fun collectionUrl(slug: String) = "$BASE/?page=collection&c=${enc(slug)}"
    fun playUrl(id: Int) = "$BASE/?page=play_download&mode=play&id=$id"
    fun onThisDayUrl(): String =
        "$BASE/?page=onthisday&date=" + SimpleDateFormat("MM-dd", Locale.US).format(Date())

    // ---------- network ----------

    fun getHtml(url: String, useCache: Boolean = true): String {
        if (useCache) {
            synchronized(cache) {
                val hit = cache[url]
                if (hit != null && System.currentTimeMillis() - hit.first < 5 * 60_000) return hit.second
            }
        }
        val req = Request.Builder().url(url).header("User-Agent", UA).build()
        client.newCall(req).execute().use { r ->
            if (!r.isSuccessful) throw IOException("The website answered with error ${r.code}")
            val body = r.body?.string() ?: throw IOException("The website sent an empty page")
            if (useCache) synchronized(cache) { cache[url] = System.currentTimeMillis() to body }
            return body
        }
    }

    suspend fun loadPage(url: String, defaultSeries: String?, seriesAreItems: Boolean): Page =
        withContext(Dispatchers.IO) {
            val doc = Jsoup.parse(getHtml(url), url)
            parsePage(doc, defaultSeries, seriesAreItems)
        }

    suspend fun loadGenres(): List<LinkItem> = withContext(Dispatchers.IO) {
        val out = LinkedHashMap<String, LinkItem>()
        try {
            val doc = Jsoup.parse(getHtml(GENRES), GENRES)
            for (a in doc.select("a[href]")) {
                val href = a.attr("href")
                if (param(href, "page") == "genre") {
                    val g = param(href, "genre")
                    if (!g.isNullOrBlank() && g != "all") {
                        out.putIfAbsent(g, LinkItem(g, a.text().trim().removePrefix(g).trim()))
                    }
                }
            }
        } catch (e: Exception) {
            // fall through to the built-in list
        }
        if (out.isEmpty()) {
            listOf("Comedy", "Detective", "Drama", "Historical", "Miscellaneous", "Religion", "Talk", "Variety", "Western", "WW2")
                .forEach { out[it] = LinkItem(it, "") }
        }
        out.values.toList()
    }

    suspend fun loadCollections(): List<LinkItem> = withContext(Dispatchers.IO) {
        val doc = Jsoup.parse(getHtml(COLLECTIONS), COLLECTIONS)
        val out = LinkedHashMap<String, LinkItem>()
        for (a in doc.select("a[href]")) {
            val href = a.attr("href")
            if (param(href, "page") == "collection") {
                val slug = param(href, "c")
                if (!slug.isNullOrBlank()) {
                    out.putIfAbsent(slug, LinkItem(slug, a.text().trim().ifBlank { slug }))
                }
            }
        }
        out.values.toList()
    }

    // ---------- search ----------

    private data class SearchForm(val action: String, val nameKey: String, val hidden: List<Pair<String, String>>)

    private var searchForm: SearchForm? = null

    suspend fun searchUrl(q: String): String = withContext(Dispatchers.IO) {
        val f = searchForm ?: discoverSearch().also { searchForm = it }
        val b = Uri.parse(f.action).buildUpon().clearQuery()
        f.hidden.forEach { b.appendQueryParameter(it.first, it.second) }
        b.appendQueryParameter(f.nameKey, q)
        b.build().toString()
    }

    private fun discoverSearch(): SearchForm {
        try {
            val doc = Jsoup.parse(getHtml("$BASE/"), "$BASE/")
            for (form in doc.select("form")) {
                if (form.attr("method").lowercase() == "post") continue
                val input = form.select("input").firstOrNull {
                    val t = it.attr("type").lowercase()
                    (t == "search" || t == "text" || t == "") && it.hasAttr("name")
                } ?: continue
                val hidden = form.select("input[type=hidden][name]").map { it.attr("name") to it.attr("value") }
                val action = form.absUrl("action").ifBlank { "$BASE/" }
                return SearchForm(action, input.attr("name"), hidden)
            }
        } catch (e: Exception) {
            // use the fallback below
        }
        return SearchForm("$BASE/", "q", listOf("page" to "search"))
    }

    // ---------- single episode / audio file ----------

    private val MP3 = Regex("""https?://[^\s"'<>]+\.(?:mp3|m4a|ogg)""", RegexOption.IGNORE_CASE)

    fun fetchPlayInfo(id: Int): PlayInfo? {
        synchronized(playCache) { playCache[id]?.let { return it } }
        val html = getHtml(playUrl(id), useCache = false)
        val mp3 = MP3.find(html)?.value?.replace("&amp;", "&") ?: return null
        val doc = Jsoup.parse(html, BASE)
        val text = doc.body().text()
        val m = Regex("""Now Playing:\s*(.+?)\s*Original Broadcast Date:\s*(\S+)""").find(text)
        val seriesName = doc.select("a[href]").firstNotNullOfOrNull { a ->
            val h = a.attr("href")
            if (param(h, "page") == "series") param(h, "series") else null
        }.orEmpty()
        var title = m?.groupValues?.get(1)?.trim().orEmpty()
        if (title.isBlank()) {
            title = doc.title().removePrefix("Play:").trim().removePrefix(seriesName).trimStart(' ', '-').trim()
        }
        if (title.isBlank()) title = "Episode $id"
        val date = m?.groupValues?.get(2).orEmpty()
        val info = PlayInfo(Episode(id, title, seriesName, date), mp3)
        synchronized(playCache) { playCache[id] = info }
        return info
    }

    fun resolveMp3(id: Int): String? = fetchPlayInfo(id)?.mp3

    suspend fun randomEpisode(): Episode? = withContext(Dispatchers.IO) {
        repeat(8) {
            val id = Random.nextInt(1, 130200)
            try {
                val info = fetchPlayInfo(id)
                if (info != null) return@withContext info.ep
            } catch (e: Exception) {
                // try another number
            }
        }
        null
    }

    // ---------- parsing ----------

    fun param(href: String, key: String): String? =
        try { Uri.parse(href).getQueryParameter(key) } catch (e: Exception) { null }

    private val BLOCK = setOf(
        "div", "p", "li", "tr", "td", "th", "ul", "ol", "table", "section", "article", "header", "footer",
        "main", "nav", "h1", "h2", "h3", "h4", "h5", "h6", "br", "form", "dd", "dt", "dl"
    )

    private val META = Regex("""([\dx]{4}\.[\dx]{2}\.[\dx]{2})\s*[·•|]\s*(\d{1,3}:\d{2}:\d{2})\s*[·•|]\s*([\d.,]+\s*[KMGkmg]?B)""")
    private val COUNT_TAIL = Regex("""\d[\d,]*\s+episodes?\s*$""", RegexOption.IGNORE_CASE)

    private fun countOf(text: String, name: String): String {
        val rest = text.removePrefix(name).trim()
        Regex("""^([\d,]+)\s+episodes?""", RegexOption.IGNORE_CASE).find(rest)?.let { return it.groupValues[1] }
        return Regex("""(\d[\d,]*)\s+episodes?\s*$""", RegexOption.IGNORE_CASE).find(text)?.groupValues?.get(1).orEmpty()
    }

    /**
     * Walks the page in reading order. Every time it meets a "Play" link, the text collected since the
     * previous episode is that episode's title / date / length / size.
     */
    private fun parsePage(doc: Document, defaultSeries: String?, seriesAreItems: Boolean): Page {
        val episodes = ArrayList<Episode>()
        val series = LinkedHashMap<String, SeriesItem>()
        val buf = StringBuilder()
        val flags = ArrayDeque<Boolean>()
        var curSeries: String? = null
        var skip = 0

        NodeTraversor.traverse(object : NodeVisitor {
            override fun head(node: Node, depth: Int) {
                if (node is TextNode) {
                    if (skip == 0) buf.append(node.text())
                    return
                }
                if (node !is Element) return
                var inc = false
                val tag = node.normalName()
                if (tag == "script" || tag == "style" || tag == "noscript" || tag == "select") {
                    inc = true
                } else if (tag == "a") {
                    val href = node.attr("href")
                    val page = param(href, "page")
                    if (page == "play_download") {
                        inc = true
                        if (param(href, "mode") != "download") {
                            val id = param(href, "id")?.toIntOrNull()
                            if (id != null) {
                                buildEpisode(id, buf.toString(), curSeries ?: defaultSeries)?.let { episodes.add(it) }
                            }
                            buf.setLength(0)
                            curSeries = null
                        }
                    } else if (page == "series") {
                        val name = param(href, "series")
                        if (name != null) {
                            val text = node.text().trim()
                            if (seriesAreItems || COUNT_TAIL.containsMatchIn(text)) {
                                series.putIfAbsent(name, SeriesItem(name, countOf(text, name)))
                                inc = true
                            } else {
                                curSeries = name
                            }
                        }
                    }
                }
                if (inc) skip++
                flags.addLast(inc)
                if (tag in BLOCK) buf.append('\n')
            }

            override fun tail(node: Node, depth: Int) {
                if (node !is Element) return
                if (flags.removeLast()) skip--
                if (node.normalName() in BLOCK) buf.append('\n')
            }
        }, doc.body())

        return Page(episodes, series.values.toList())
    }

    private fun buildEpisode(id: Int, raw: String, series: String?): Episode? {
        val lines = raw.split('\n')
            .map { it.replace('\u00a0', ' ').replace(Regex("\\s+"), " ").trim() }
            .filter { it.isNotEmpty() }
        var title: String
        var date = ""
        var dur = ""
        var size = ""
        var genre = ""
        val idx = lines.indexOfLast { META.containsMatchIn(it) }
        if (idx >= 0) {
            val line = lines[idx]
            val m = META.find(line)!!
            date = m.groupValues[1]
            dur = m.groupValues[2]
            size = m.groupValues[3].trim()
            val before = line.substring(0, m.range.first).trim()
            title = if (before.isNotEmpty()) before else lines.getOrNull(idx - 1).orEmpty()
            genre = line.substring(m.range.last + 1).split('·', '•', '|')
                .map { it.trim() }
                .firstOrNull { it.isNotEmpty() && !it.startsWith("Added") }
                .orEmpty()
        } else {
            title = lines.lastOrNull().orEmpty()
        }
        title = cleanTitle(title, series)
        if (title.isBlank()) title = "Episode $id"
        return Episode(id, title, series.orEmpty(), date, dur, size, genre)
    }

    private fun cleanTitle(t0: String, series: String?): String {
        var t = t0
        for (marker in listOf("find an episode:", "filter the list:")) {
            val k = t.lastIndexOf(marker)
            if (k >= 0) t = t.substring(k + marker.length)
        }
        t = t.trim().trimStart('×', ' ').trim()
        if (!series.isNullOrBlank()) {
            val i = t.indexOf(series)
            if (i in 0..8 && t.substring(0, i).all { it.isDigit() || it == ' ' }) {
                val rest = t.substring(i + series.length).trimStart()
                if (rest.isNotEmpty() && rest[0] in "—–-:·") {
                    val stripped = rest.trimStart('—', '–', '-', ':', '·', ' ').trim()
                    if (stripped.isNotBlank()) t = stripped
                }
            }
        }
        return t.trim()
    }
}
