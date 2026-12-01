package com.radioechoes.app

data class Episode(
    val id: Int,
    val title: String,
    val series: String = "",
    val date: String = "",
    val duration: String = "",
    val size: String = "",
    val genre: String = ""
) {
    fun subtitle(withSeries: Boolean = true): String =
        listOf(if (withSeries) series else "", date, duration, size)
            .filter { it.isNotBlank() }
            .joinToString(" · ")
}

data class SeriesItem(val name: String, val count: String = "")

data class LinkItem(val key: String, val label: String)

data class Page(val episodes: List<Episode>, val series: List<SeriesItem>)

data class DownloadEntry(val ep: Episode, val dmId: Long, val path: String, val done: Boolean = false)

data class PlayInfo(val ep: Episode, val mp3: String)

data class Playlist(val name: String, val eps: List<Episode>)
