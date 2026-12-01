package com.radioechoes.app

import android.app.Application
import android.app.DownloadManager
import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.os.Environment
import androidx.compose.runtime.mutableStateListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Everything the app remembers: favourites, history, resume positions, downloads. */
object Store {
    private lateinit var app: Application
    private lateinit var sp: SharedPreferences

    val favorites = mutableStateListOf<Episode>()
    val favSeries = mutableStateListOf<String>()
    val history = mutableStateListOf<Episode>()
    val downloads = mutableStateListOf<DownloadEntry>()

    fun init(a: Application) {
        app = a
        sp = a.getSharedPreferences("radioechoes", Context.MODE_PRIVATE)
        favorites.addAll(readEpisodes("fav"))
        history.addAll(readEpisodes("hist"))
        try {
            val arr = JSONArray(sp.getString("favSeries", "[]"))
            for (i in 0 until arr.length()) favSeries.add(arr.getString(i))
        } catch (e: Exception) { }
        try {
            val arr = JSONArray(sp.getString("downloads", "[]"))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                downloads.add(DownloadEntry(episodeFrom(o.getJSONObject("ep")), o.getLong("dm"), o.getString("path"), o.optBoolean("done")))
            }
        } catch (e: Exception) { }
        reconcileDownloads()
    }

    // ---------- json helpers ----------

    private fun episodeJson(e: Episode) = JSONObject()
        .put("id", e.id).put("t", e.title).put("s", e.series)
        .put("d", e.date).put("u", e.duration).put("z", e.size).put("g", e.genre)

    private fun episodeFrom(o: JSONObject) = Episode(
        o.getInt("id"), o.optString("t"), o.optString("s"),
        o.optString("d"), o.optString("u"), o.optString("z"), o.optString("g")
    )

    private fun readEpisodes(key: String): List<Episode> = try {
        val a = JSONArray(sp.getString(key, "[]"))
        (0 until a.length()).map { episodeFrom(a.getJSONObject(it)) }
    } catch (e: Exception) {
        emptyList()
    }

    private fun writeEpisodes(key: String, list: List<Episode>) {
        val a = JSONArray()
        list.forEach { a.put(episodeJson(it)) }
        sp.edit().putString(key, a.toString()).apply()
    }

    // ---------- favourites ----------

    fun isFavorite(id: Int) = favorites.any { it.id == id }

    fun toggleFavorite(ep: Episode) {
        val i = favorites.indexOfFirst { it.id == ep.id }
        if (i >= 0) favorites.removeAt(i) else favorites.add(0, ep)
        writeEpisodes("fav", favorites)
    }

    fun toggleFavSeries(name: String) {
        if (favSeries.contains(name)) favSeries.remove(name) else favSeries.add(0, name)
        val a = JSONArray()
        favSeries.forEach { a.put(it) }
        sp.edit().putString("favSeries", a.toString()).apply()
    }

    // ---------- history & resume ----------

    fun addHistory(ep: Episode) {
        history.removeAll { it.id == ep.id }
        history.add(0, ep)
        while (history.size > 100) history.removeAt(history.lastIndex)
        writeEpisodes("hist", history)
    }

    fun position(id: Int): Long = sp.getLong("p$id", 0L)

    fun savePosition(id: Int, pos: Long, dur: Long) {
        val finished = dur > 0 && pos > dur - 15_000
        sp.edit().putLong("p$id", if (finished || pos < 5_000) 0L else pos).apply()
    }

    fun markFinished(id: Int) {
        sp.edit().putLong("p$id", 0L).apply()
    }

    // ---------- downloads ----------

    private fun writeDownloads() {
        val a = JSONArray()
        downloads.forEach {
            a.put(JSONObject().put("ep", episodeJson(it.ep)).put("dm", it.dmId).put("path", it.path).put("done", it.done))
        }
        sp.edit().putString("downloads", a.toString()).apply()
    }

    fun localFile(id: Int): File? {
        val d = downloads.firstOrNull { it.ep.id == id && it.done } ?: return null
        val f = File(d.path)
        return if (f.exists() && f.length() > 0) f else null
    }

    suspend fun download(ep: Episode): String {
        if (downloads.any { it.ep.id == ep.id }) return "Already downloaded or downloading"
        val mp3 = withContext(Dispatchers.IO) { Site.resolveMp3(ep.id) } ?: return "Could not find the audio file"
        val safe = ep.title.replace(Regex("[^A-Za-z0-9 _-]"), "").trim().take(60).ifBlank { "episode" }
        val rel = "RadioEchoes/${ep.id}_$safe.mp3"
        val dm = app.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val req = DownloadManager.Request(Uri.parse(mp3))
            .setTitle(ep.title)
            .setDescription(ep.series)
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalFilesDir(app, Environment.DIRECTORY_MUSIC, rel)
            .addRequestHeader("User-Agent", Site.UA)
        val dmId = dm.enqueue(req)
        val dir = app.getExternalFilesDir(Environment.DIRECTORY_MUSIC)
        val path = File(dir, rel).absolutePath
        downloads.add(0, DownloadEntry(ep, dmId, path, false))
        writeDownloads()
        return "Downloading… (see the notification)"
    }

    fun removeDownload(entry: DownloadEntry) {
        try {
            (app.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).remove(entry.dmId)
        } catch (e: Exception) { }
        try { File(entry.path).delete() } catch (e: Exception) { }
        downloads.removeAll { it.dmId == entry.dmId }
        writeDownloads()
    }

    /** Checks Android's download manager and updates our list. */
    fun reconcileDownloads() {
        if (downloads.none { !it.done }) return
        val dm = app.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        for (entry in downloads.toList()) {
            if (entry.done) continue
            var status = -1
            try {
                val c = dm.query(DownloadManager.Query().setFilterById(entry.dmId))
                if (c.moveToFirst()) status = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                c.close()
            } catch (e: Exception) { }
            val i = downloads.indexOfFirst { it.dmId == entry.dmId }
            if (i < 0) continue
            when (status) {
                DownloadManager.STATUS_SUCCESSFUL -> downloads[i] = entry.copy(done = true)
                DownloadManager.STATUS_FAILED, -1 -> downloads.removeAt(i)
                else -> { }
            }
        }
        writeDownloads()
    }
}
