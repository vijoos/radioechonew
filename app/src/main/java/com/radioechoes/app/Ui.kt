package com.radioechoes.app

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Forward30
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

// ---------------------------------------------------------------- theme

private val DarkScheme = darkColorScheme(
    primary = Color(0xFFE8B04A),
    onPrimary = Color(0xFF2A1604),
    secondary = Color(0xFFC77D4E),
    background = Color(0xFF1A110B),
    onBackground = Color(0xFFF3E6D0),
    surface = Color(0xFF261A12),
    onSurface = Color(0xFFF3E6D0),
    surfaceVariant = Color(0xFF3A2A1E),
    onSurfaceVariant = Color(0xFFD9C4A4),
    outline = Color(0xFF7A6248)
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF8A4B14),
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFFA85F2E),
    background = Color(0xFFFBF3E4),
    onBackground = Color(0xFF2A1A0E),
    surface = Color(0xFFF3E6CE),
    onSurface = Color(0xFF2A1A0E),
    surfaceVariant = Color(0xFFE8D6B6),
    onSurfaceVariant = Color(0xFF5B432B),
    outline = Color(0xFF8A7355)
)

@Composable
fun RadioTheme(content: @Composable () -> Unit) {
    val dark = when (Store.themeMode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
    val d = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(d.density, d.fontScale * Store.textScale)) {
        MaterialTheme(colorScheme = if (dark) DarkScheme else LightScheme, content = content)
    }
}

// ---------------------------------------------------------------- genre artwork

private val genrePalette = listOf(
    Color(0xFF8C4A2F), Color(0xFF2F5D62), Color(0xFF5B3A70), Color(0xFF3D6B3D),
    Color(0xFF8A6D1F), Color(0xFF7A2E3A), Color(0xFF2E4A7A), Color(0xFF5E5E5E)
)

fun genreStyle(name: String): Pair<String, Color> {
    val n = name.lowercase()
    return when {
        "western" in n -> "🤠" to Color(0xFF9A5B2E)
        "detective" in n || "crime" in n -> "🔍" to Color(0xFF3B4A6B)
        "mystery" in n || "suspense" in n -> "🕵️" to Color(0xFF4A3B6B)
        "comedy" in n -> "😂" to Color(0xFFB07A10)
        "drama" in n -> "🎭" to Color(0xFF7A2E3A)
        "histor" in n -> "📜" to Color(0xFF6B5B3A)
        "ww2" in n || "war" in n -> "🎖️" to Color(0xFF4A5A3A)
        "talk" in n || "news" in n -> "🎙️" to Color(0xFF2F5D62)
        "variety" in n -> "🎪" to Color(0xFF9A3B5A)
        "music" in n -> "🎵" to Color(0xFF3B5A9A)
        "religion" in n -> "⛪" to Color(0xFF5A4A7A)
        "sci" in n || "fantasy" in n -> "🚀" to Color(0xFF2E4A7A)
        "horror" in n -> "👻" to Color(0xFF3A3A3A)
        "adventure" in n -> "🗺️" to Color(0xFF3D6B3D)
        "child" in n || "kid" in n -> "🎈" to Color(0xFFB0502F)
        "romance" in n -> "❤️" to Color(0xFF9A2E4A)
        "sport" in n -> "⚾" to Color(0xFF2F6B4A)
        "misc" in n -> "📻" to Color(0xFF6B4A2F)
        else -> "📻" to genrePalette[(name.hashCode() and 0x7fffffff) % genrePalette.size]
    }
}

@Composable
fun GenreTile(name: String, label: String, modifier: Modifier, onClick: () -> Unit) {
    val style = genreStyle(name)
    Box(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(style.second)
            .clickable(onClick = onClick)
    ) {
        Column(
            Modifier.padding(14.dp).heightIn(min = 100.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(style.first, fontSize = 34.sp)
            Column {
                Text(name, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (label.isNotBlank()) {
                    Text(label, color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

// ---------------------------------------------------------------- navigation

sealed class Screen {
    object Home : Screen()
    object Browse : Screen()
    object Search : Screen()
    object Library : Screen()
    object AllSeries : Screen()
    object Recent : Screen()
    object Collections : Screen()
    object OnThisDay : Screen()
    object Settings : Screen()
    data class Genre(val name: String) : Screen()
    data class SeriesEps(val name: String) : Screen()
    data class Collection(val slug: String, val title: String) : Screen()
    data class Playlist(val name: String) : Screen()
}

object Nav {
    val stack = mutableStateListOf<Screen>(Screen.Home)
    var showPlayer by mutableStateOf(false)
    var showQueue by mutableStateOf(false)
    var reloadTick by mutableStateOf(0)

    fun push(s: Screen) { stack.add(s) }
    fun pop() { if (stack.size > 1) stack.removeAt(stack.lastIndex) }
    fun tab(s: Screen) { stack.clear(); stack.add(s) }
}

private class NavTab(val screen: Screen, val label: String, val icon: ImageVector)

private val tabs = listOf(
    NavTab(Screen.Home, "Home", Icons.Filled.Radio),
    NavTab(Screen.Browse, "Browse", Icons.Filled.GridView),
    NavTab(Screen.Search, "Search", Icons.Filled.Search),
    NavTab(Screen.Library, "Library", Icons.Filled.LibraryMusic)
)

// ---------------------------------------------------------------- helpers

fun fmt(ms: Long): String {
    val s = ms / 1000
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%d:%02d".format(m, sec)
}

fun fmtBytes(b: Long): String = "%.1f MB".format(b / 1048576.0)

sealed interface Load<out T> {
    object Loading : Load<Nothing>
    data class Ok<T>(val v: T) : Load<T>
    data class Err(val msg: String) : Load<Nothing>
}

@Composable
fun <T> rememberLoad(key: Any?, block: suspend () -> T): State<Load<T>> {
    val tick = Nav.reloadTick
    return produceState<Load<T>>(Load.Loading, key, tick) {
        value = Load.Loading
        value = try {
            Load.Ok(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Load.Err(e.message ?: e.javaClass.simpleName)
        }
    }
}

@Composable
fun Center(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { content() }
}

@Composable
fun Spinner() = Center { CircularProgressIndicator() }

@Composable
fun ErrorBox(msg: String) {
    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Couldn't load this page.", fontWeight = FontWeight.SemiBold)
        Text(msg, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
        Spacer(Modifier.padding(6.dp))
        Button(onClick = { Nav.reloadTick++ }) { Text("Try again") }
    }
}

@Composable
fun <T> LoadView(state: Load<T>, content: @Composable (T) -> Unit) {
    when (state) {
        is Load.Loading -> Spinner()
        is Load.Err -> ErrorBox(state.msg)
        is Load.Ok -> content(state.v)
    }
}

@Composable
fun Header(title: String, onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
        } else {
            Spacer(Modifier.width(14.dp))
        }
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        actions()
    }
}

@Composable
fun SectionTitle(text: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f)
        )
        if (action != null) TextButton(onClick = onAction) { Text(action) }
    }
}

@Composable
fun BrowserButton(url: String) {
    val ctx = LocalContext.current
    IconButton(onClick = { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }) {
        Icon(Icons.Filled.OpenInBrowser, "Open on the website")
    }
}

// ---------------------------------------------------------------- dialogs

@Composable
fun NewPlaylistDialog(onDone: () -> Unit) {
    val ctx = LocalContext.current
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDone,
        title = { Text("New playlist") },
        text = {
            OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, label = { Text("Playlist name") })
        },
        confirmButton = {
            TextButton(onClick = {
                if (Store.createPlaylist(name)) {
                    onDone()
                } else {
                    Toast.makeText(ctx, "Type a new name (that one may already exist)", Toast.LENGTH_SHORT).show()
                }
            }) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDone) { Text("Cancel") } }
    )
}

@Composable
fun PlaylistPicker(ep: Episode, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    var newName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to playlist") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Store.playlists.forEach { p ->
                    TextButton(onClick = {
                        Store.addToPlaylist(p.name, ep)
                        Toast.makeText(ctx, "Added to ${p.name}", Toast.LENGTH_SHORT).show()
                        onDismiss()
                    }) { Text(p.name) }
                }
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    label = { Text("Or make a new playlist") }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val n = newName.trim()
                if (n.isEmpty()) {
                    Toast.makeText(ctx, "Pick a playlist or type a new name", Toast.LENGTH_SHORT).show()
                } else {
                    Store.createPlaylist(n)
                    Store.addToPlaylist(n, ep)
                    Toast.makeText(ctx, "Added to $n", Toast.LENGTH_SHORT).show()
                    onDismiss()
                }
            }) { Text("Create & add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// ---------------------------------------------------------------- rows

@Composable
fun EpisodeRow(ep: Episode, queue: List<Episode>, index: Int, showSeries: Boolean = true, playlist: String? = null) {
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    val playing = Playback.current?.id == ep.id
    val fav = Store.favorites.any { it.id == ep.id }
    val dl = Store.downloads.firstOrNull { it.ep.id == ep.id }
    val played = Store.played.containsKey(ep.id)
    val resumeMs = remember(ep.id) { Store.position(ep.id) }
    var menu by remember { mutableStateOf(false) }
    var picker by remember { mutableStateOf(false) }
    val accent = when {
        playing -> MaterialTheme.colorScheme.primary
        played -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.onSurface
    }

    Row(
        Modifier
            .fillMaxWidth()
            .clickable { Playback.play(queue, index) }
            .padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            if (playing && Playback.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            null,
            tint = accent
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(ep.title, color = accent, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val sub = listOfNotNull(
                if (played) "✓ Played" else null,
                ep.subtitle(showSeries).ifBlank { null }
            ).joinToString(" · ")
            if (sub.isNotBlank()) {
                Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (resumeMs > 30_000) {
                Text("Resume at ${fmt(resumeMs)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
            }
        }
        IconButton(modifier = Modifier.size(38.dp), onClick = { Store.toggleFavorite(ep) }) {
            Icon(
                if (fav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                "Favorite",
                modifier = Modifier.size(22.dp),
                tint = if (fav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(modifier = Modifier.size(38.dp), onClick = {
            if (dl == null) {
                scope.launch {
                    val msg = try { Store.download(ep) } catch (e: Exception) { "Download failed: ${e.message}" }
                    Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
                }
            } else {
                Store.removeDownload(dl)
                Toast.makeText(ctx, "Download removed", Toast.LENGTH_SHORT).show()
            }
        }) {
            Icon(
                when {
                    dl == null -> Icons.Filled.Download
                    dl.done -> Icons.Filled.DownloadDone
                    else -> Icons.Filled.CloudDownload
                },
                "Download",
                modifier = Modifier.size(22.dp),
                tint = if (dl?.done == true) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Box {
            IconButton(modifier = Modifier.size(38.dp), onClick = { menu = true }) {
                Icon(Icons.Filled.MoreVert, "More options", modifier = Modifier.size(22.dp))
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = { Text("Play next") }, onClick = { menu = false; Playback.addToQueue(ep, true) })
                DropdownMenuItem(text = { Text("Add to queue") }, onClick = { menu = false; Playback.addToQueue(ep, false) })
                DropdownMenuItem(text = { Text("Add to playlist…") }, onClick = { menu = false; picker = true })
                DropdownMenuItem(
                    text = { Text(if (played) "Mark as unplayed" else "Mark as played") },
                    onClick = { menu = false; Store.setPlayed(ep.id, !played) }
                )
                if (playlist != null) {
                    DropdownMenuItem(
                        text = { Text("Remove from this playlist") },
                        onClick = { menu = false; Store.removeFromPlaylist(playlist, ep.id) }
                    )
                }
            }
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
    if (picker) PlaylistPicker(ep) { picker = false }
}

@Composable
fun SeriesRow(item: SeriesItem) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { Nav.push(Screen.SeriesEps(item.name)) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(item.name, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
        if (item.count.isNotBlank()) {
            Text("${item.count} eps", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
}

@Composable
fun LinkRow(title: String, subtitle: String = "", onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(title, fontWeight = FontWeight.SemiBold)
        if (subtitle.isNotBlank()) {
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
}

// ---------------------------------------------------------------- root

@Composable
fun AppRoot() {
    val ctx = LocalContext.current
    LaunchedEffect(Playback.message) {
        Playback.message?.let {
            Toast.makeText(ctx, it, Toast.LENGTH_LONG).show()
            Playback.message = null
        }
    }
    BackHandler(enabled = Nav.showQueue || Nav.showPlayer || Nav.stack.size > 1) {
        if (Nav.showQueue) {
            Nav.showQueue = false
        } else if (Nav.showPlayer) {
            Nav.showPlayer = false
        } else {
            Nav.pop()
        }
    }
    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                Column {
                    if (Playback.hasMedia) MiniPlayer()
                    NavigationBar {
                        tabs.forEach { t ->
                            NavigationBarItem(
                                selected = Nav.stack.first() == t.screen,
                                onClick = { Nav.tab(t.screen) },
                                icon = { Icon(t.icon, null) },
                                label = { Text(t.label) }
                            )
                        }
                    }
                }
            }
        ) { pad ->
            Box(Modifier.padding(pad).fillMaxSize()) {
                val s = Nav.stack.last()
                key(s) { ScreenHost(s) }
            }
        }
        if (Nav.showPlayer) PlayerScreen()
        if (Nav.showPlayer && Nav.showQueue) QueueScreen()
    }
}

@Composable
fun ScreenHost(s: Screen) {
    when (s) {
        is Screen.Home -> HomeScreen()
        is Screen.Browse -> BrowseScreen()
        is Screen.Search -> SearchScreen()
        is Screen.Library -> LibraryScreen()
        is Screen.Settings -> SettingsScreen()
        is Screen.AllSeries -> PageScreen("All series A–Z", Site.ALL_SERIES, seriesAreItems = true)
        is Screen.Recent -> PageScreen("Recent additions", Site.RECENT)
        is Screen.Collections -> CollectionsScreen()
        is Screen.OnThisDay -> PageScreen("On this day in radio", Site.onThisDayUrl())
        is Screen.Genre -> PageScreen(genreStyle(s.name).first + " " + s.name, Site.genreUrl(s.name), seriesAreItems = true)
        is Screen.Playlist -> PlaylistScreen(s.name)
        is Screen.SeriesEps -> PageScreen(
            s.name, Site.seriesUrl(s.name), defaultSeries = s.name,
            extra = {
                val fav = Store.favSeries.contains(s.name)
                IconButton(onClick = { Store.toggleFavSeries(s.name) }) {
                    Icon(
                        if (fav) Icons.Filled.Star else Icons.Filled.StarBorder,
                        "Favorite series",
                        tint = if (fav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        )
        is Screen.Collection -> PageScreen(s.title, Site.collectionUrl(s.slug))
    }
}

// ---------------------------------------------------------------- generic list page

@Composable
fun PageScreen(
    title: String,
    url: String,
    defaultSeries: String? = null,
    seriesAreItems: Boolean = false,
    extra: @Composable RowScope.() -> Unit = {}
) {
    val st by rememberLoad(url) { Site.loadPage(url, defaultSeries, seriesAreItems) }
    Column(Modifier.fillMaxSize()) {
        Header(title, onBack = { Nav.pop() }) {
            extra()
            BrowserButton(url)
        }
        LoadView(st) { page -> PageBody(page, showFilter = true) }
    }
}

@Composable
fun PageBody(page: Page, showFilter: Boolean) {
    var q by rememberSaveable { mutableStateOf("") }
    val eps = remember(page, q) {
        if (q.isBlank()) page.episodes
        else page.episodes.filter { it.title.contains(q, true) || it.series.contains(q, true) }
    }
    val ser = remember(page, q) {
        if (q.isBlank()) page.series else page.series.filter { it.name.contains(q, true) }
    }
    if (page.episodes.isEmpty() && page.series.isEmpty()) {
        Center {
            Text(
                "Nothing found on this page. Tap the browser icon to open it on the website.",
                textAlign = TextAlign.Center
            )
        }
        return
    }
    LazyColumn(Modifier.fillMaxSize()) {
        if (showFilter && (page.episodes.size + page.series.size) > 8) {
            item(key = "filter") {
                OutlinedTextField(
                    value = q,
                    onValueChange = { q = it },
                    singleLine = true,
                    label = { Text("Filter this list") },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }
        if (eps.isNotEmpty()) {
            item(key = "playall") {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { Playback.play(eps, 0) }) {
                        Icon(Icons.Filled.PlayArrow, null)
                        Spacer(Modifier.width(4.dp))
                        Text("Play all")
                    }
                    OutlinedButton(onClick = { Playback.play(eps.shuffled(), 0) }) {
                        Icon(Icons.Filled.Shuffle, null)
                        Spacer(Modifier.width(4.dp))
                        Text("Shuffle")
                    }
                }
            }
        }
        itemsIndexed(ser, key = { _, s -> "s:" + s.name }) { _, s -> SeriesRow(s) }
        itemsIndexed(eps, key = { _, e -> e.id }) { i, e -> EpisodeRow(e, eps, i, showSeries = e.series.isNotBlank()) }
    }
}

// ---------------------------------------------------------------- home

@Composable
fun HomeScreen() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val recent by rememberLoad("home-recent") { Site.loadPage(Site.RECENT, null, false) }
    val today by rememberLoad("home-today") { Site.loadPage(Site.onThisDayUrl(), null, false) }

    LazyColumn(Modifier.fillMaxSize()) {
        item(key = "title") {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, top = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("RadioEchoes", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                    Text("Old time radio, any time.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { Nav.push(Screen.Settings) }) { Icon(Icons.Filled.Settings, "Settings") }
            }
        }
        item(key = "actions") {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        scope.launch {
                            Toast.makeText(ctx, "Tuning the dial…", Toast.LENGTH_SHORT).show()
                            val ep = try { Site.randomEpisode() } catch (e: Exception) { null }
                            if (ep != null) Playback.play(listOf(ep), 0)
                            else Toast.makeText(ctx, "Couldn't tune anything in. Try again!", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Icon(Icons.Filled.Casino, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Spin the Dial – play something random")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { Nav.push(Screen.OnThisDay) }) { Text("On this day") }
                    OutlinedButton(onClick = { Nav.push(Screen.Collections) }) { Text("Collections") }
                    OutlinedButton(onClick = { Nav.push(Screen.Recent) }) { Text("Recent") }
                }
            }
        }

        val cont = Store.history.filter { Store.position(it.id) > 30_000 }.take(5)
        if (cont.isNotEmpty()) {
            item(key = "h-title") { SectionTitle("Continue listening") }
            itemsIndexed(cont, key = { _, e -> "h" + e.id }) { i, e -> EpisodeRow(e, cont, i) }
        }

        item(key = "today-title") { SectionTitle("On this day in radio", "See all") { Nav.push(Screen.OnThisDay) } }
        previewSection("t", today, 6)

        item(key = "recent-title") { SectionTitle("Recent additions", "See all") { Nav.push(Screen.Recent) } }
        previewSection("r", recent, 8)
    }
}

private fun LazyListScope.previewSection(prefix: String, state: Load<Page>, count: Int) {
    when (state) {
        is Load.Loading -> item(key = "$prefix-load") { Spinner() }
        is Load.Err -> item(key = "$prefix-err") { ErrorBox(state.msg) }
        is Load.Ok -> {
            val list = state.v.episodes.take(count)
            itemsIndexed(list, key = { _, e -> prefix + e.id }) { i, e -> EpisodeRow(e, list, i) }
        }
    }
}

// ---------------------------------------------------------------- browse

@Composable
fun BrowseScreen() {
    val genres by rememberLoad("genres") { Site.loadGenres() }
    LazyColumn(Modifier.fillMaxSize()) {
        item(key = "hdr") { Header("Browse") }
        item(key = "a") { LinkRow("All series, A to Z", "Every show on the site") { Nav.push(Screen.AllSeries) } }
        item(key = "b") { LinkRow("Collections", "Holidays, history and favorite themes") { Nav.push(Screen.Collections) } }
        item(key = "c") { LinkRow("On this day in radio", "Shows first broadcast on today's date") { Nav.push(Screen.OnThisDay) } }
        item(key = "d") { LinkRow("Recent additions", "The newest episodes") { Nav.push(Screen.Recent) } }
        item(key = "gt") { SectionTitle("Genres") }
        when (val g = genres) {
            is Load.Loading -> item(key = "gl") { Spinner() }
            is Load.Err -> item(key = "ge") { ErrorBox(g.msg) }
            is Load.Ok -> itemsIndexed(g.v.chunked(2), key = { _, pair -> "gr:" + pair.first().key }) { _, pair ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { l ->
                        GenreTile(l.key, l.label, Modifier.weight(1f)) { Nav.push(Screen.Genre(l.key)) }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun CollectionsScreen() {
    val cols by rememberLoad("collections") { Site.loadCollections() }
    Column(Modifier.fillMaxSize()) {
        Header("Collections", onBack = { Nav.pop() }) { BrowserButton(Site.COLLECTIONS) }
        LoadView(cols) { list ->
            if (list.isEmpty()) {
                Center { Text("No collections found. Tap the browser icon to open them on the website.", textAlign = TextAlign.Center) }
            } else {
                LazyColumn(Modifier.fillMaxSize()) {
                    itemsIndexed(list, key = { _, l -> l.key }) { _, l ->
                        LinkRow(l.label, "") { Nav.push(Screen.Collection(l.key, l.label.take(40))) }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- search

@Composable
fun SearchScreen() {
    var text by rememberSaveable { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf("") }
    Column(Modifier.fillMaxSize()) {
        Header("Search")
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            singleLine = true,
            label = { Text("Show or episode name") },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { submitted = text.trim() }),
            trailingIcon = {
                IconButton(onClick = { submitted = text.trim() }) { Icon(Icons.Filled.Search, "Search") }
            },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        )
        if (submitted.isNotBlank()) {
            val st by rememberLoad(submitted) { Site.loadPage(Site.searchUrl(submitted), null, false) }
            LoadView(st) { page -> PageBody(page, showFilter = false) }
        } else {
            Center { Text("Type a name above, for example “Lone Ranger”.", textAlign = TextAlign.Center) }
        }
    }
}

// ---------------------------------------------------------------- library

@Composable
fun LibraryScreen() {
    var tab by rememberSaveable { mutableStateOf(0) }
    LaunchedEffect(Unit) { Store.reconcileDownloads() }
    Column(Modifier.fillMaxSize()) {
        Header("Library") {
            IconButton(onClick = { Nav.push(Screen.Settings) }) { Icon(Icons.Filled.Settings, "Settings") }
        }
        TabRow(selectedTabIndex = tab) {
            listOf("Favorites", "Downloads", "Playlists", "History").forEachIndexed { i, name ->
                Tab(selected = tab == i, onClick = { tab = i }, text = { Text(name, maxLines = 1) })
            }
        }
        when (tab) {
            0 -> LazyColumn(Modifier.fillMaxSize()) {
                if (Store.favSeries.isNotEmpty()) {
                    item(key = "fs") { SectionTitle("Favorite series") }
                    itemsIndexed(Store.favSeries.toList(), key = { _, n -> "fs:" + n }) { _, n -> SeriesRow(SeriesItem(n)) }
                }
                if (Store.favorites.isNotEmpty()) {
                    item(key = "fe") { SectionTitle("Favorite episodes") }
                    val list = Store.favorites.toList()
                    itemsIndexed(list, key = { _, e -> "fe:" + e.id }) { i, e -> EpisodeRow(e, list, i) }
                }
                if (Store.favSeries.isEmpty() && Store.favorites.isEmpty()) {
                    item(key = "none") { Center { Text("Tap the heart on an episode, or the star on a series, to keep it here.", textAlign = TextAlign.Center) } }
                }
            }
            1 -> DownloadsTab()
            2 -> PlaylistsTab()
            else -> {
                val list = Store.history.toList()
                LazyColumn(Modifier.fillMaxSize()) {
                    if (list.isEmpty()) item(key = "none") { Center { Text("Nothing played yet.") } }
                    itemsIndexed(list, key = { _, e -> "hi:" + e.id }) { i, e -> EpisodeRow(e, list, i) }
                }
            }
        }
    }
}

@Composable
fun DownloadsTab() {
    val list = Store.downloads.filter { it.done }.map { it.ep }
    val busy = Store.downloads.count { !it.done }
    val bytes = remember(list.size, busy) { Store.downloadBytes() }
    var confirm by remember { mutableStateOf("") }

    if (confirm.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { confirm = "" },
            title = { Text(if (confirm == "all") "Delete all downloads?" else "Delete played downloads?") },
            text = { Text("This frees up space on your phone. You can download episodes again any time.") },
            confirmButton = {
                TextButton(onClick = {
                    if (confirm == "all") Store.removeDownloads { true }
                    else Store.removeDownloads { Store.played.containsKey(it.ep.id) }
                    confirm = ""
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirm = "" }) { Text("Cancel") } }
        )
    }

    LazyColumn(Modifier.fillMaxSize()) {
        item(key = "info") {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Text("${list.size} episode(s) · ${fmtBytes(bytes)} used", color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (list.isNotEmpty()) {
                    Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { confirm = "played" }) { Text("Delete played") }
                        OutlinedButton(onClick = { confirm = "all" }) {
                            Icon(Icons.Filled.Delete, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Delete all")
                        }
                    }
                }
            }
        }
        if (busy > 0) item(key = "busy") { Center { Text("$busy download(s) in progress…") } }
        if (list.isEmpty() && busy == 0) {
            item(key = "none") { Center { Text("Downloaded episodes play without internet. Tap the download arrow on any episode.", textAlign = TextAlign.Center) } }
        }
        itemsIndexed(list, key = { _, e -> "d:" + e.id }) { i, e -> EpisodeRow(e, list, i) }
    }
}

@Composable
fun PlaylistsTab() {
    var creating by remember { mutableStateOf(false) }
    if (creating) NewPlaylistDialog { creating = false }
    val lists = Store.playlists.toList()
    LazyColumn(Modifier.fillMaxSize()) {
        item(key = "new") {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Button(onClick = { creating = true }) {
                    Icon(Icons.Filled.PlaylistAdd, null)
                    Spacer(Modifier.width(6.dp))
                    Text("New playlist")
                }
            }
        }
        if (lists.isEmpty()) {
            item(key = "none") {
                Center { Text("Make a playlist, then use the ⋮ menu on any episode and choose “Add to playlist”.", textAlign = TextAlign.Center) }
            }
        }
        itemsIndexed(lists, key = { _, p -> "pl:" + p.name }) { _, p ->
            LinkRow(p.name, "${p.eps.size} episode(s)") { Nav.push(Screen.Playlist(p.name)) }
        }
    }
}

@Composable
fun PlaylistScreen(name: String) {
    val p = Store.playlists.firstOrNull { it.name == name }
    var confirmDelete by remember { mutableStateOf(false) }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete “$name”?") },
            text = { Text("The episodes stay on the website; only this list is removed.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    Store.deletePlaylist(name)
                    Nav.pop()
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
        )
    }
    Column(Modifier.fillMaxSize()) {
        Header(name, onBack = { Nav.pop() }) {
            IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Filled.Delete, "Delete playlist") }
        }
        if (p == null || p.eps.isEmpty()) {
            Center { Text("This playlist is empty. Use the ⋮ menu on any episode and choose “Add to playlist”.", textAlign = TextAlign.Center) }
        } else {
            val eps = p.eps
            LazyColumn(Modifier.fillMaxSize()) {
                item(key = "pl-buttons") {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { Playback.play(eps, 0) }) {
                            Icon(Icons.Filled.PlayArrow, null)
                            Spacer(Modifier.width(4.dp))
                            Text("Play all")
                        }
                        OutlinedButton(onClick = { Playback.play(eps.shuffled(), 0) }) {
                            Icon(Icons.Filled.Shuffle, null)
                            Spacer(Modifier.width(4.dp))
                            Text("Shuffle")
                        }
                    }
                }
                itemsIndexed(eps, key = { _, e -> "pe:" + e.id }) { i, e -> EpisodeRow(e, eps, i, playlist = name) }
            }
        }
    }
}

// ---------------------------------------------------------------- settings

@Composable
fun ChoiceRow(options: List<String>, selected: Int, onPick: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEachIndexed { i, label ->
            if (i == selected) {
                Button(onClick = { onPick(i) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 4.dp)) {
                    Text(label, maxLines = 2, textAlign = TextAlign.Center)
                }
            } else {
                OutlinedButton(onClick = { onPick(i) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 4.dp)) {
                    Text(label, maxLines = 2, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
fun SettingsScreen() {
    val bytes = remember { Store.downloadBytes() }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Header("Settings", onBack = { Nav.pop() })
        SectionTitle("Appearance")
        ChoiceRow(
            listOf("Dark", "Light", "Match phone"),
            when (Store.themeMode) { 2 -> 0; 1 -> 1; else -> 2 }
        ) { i -> Store.setTheme(when (i) { 0 -> 2; 1 -> 1; else -> 0 }) }
        SectionTitle("Text size")
        ChoiceRow(
            listOf("Normal", "Large", "Extra large"),
            when { Store.textScale >= 1.25f -> 2; Store.textScale >= 1.1f -> 1; else -> 0 }
        ) { i -> Store.changeTextScale(listOf(1f, 1.15f, 1.3f)[i]) }
        SectionTitle("Storage")
        Text(
            "Downloads use ${fmtBytes(bytes)} on this phone. Manage them in Library > Downloads.",
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SectionTitle("About")
        Text(
            "A personal, unofficial app for listening to RadioEchoes.com. All shows and audio come from the website, so please support the site if you can.",
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ---------------------------------------------------------------- players

@Composable
fun MiniPlayer() {
    val ep = Playback.current ?: return
    Surface(color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth().clickable { Nav.showPlayer = true }) {
        Row(Modifier.padding(start = 16.dp, top = 4.dp, bottom = 4.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(ep.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                Text(ep.series, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = { Playback.toggle() }) {
                Icon(if (Playback.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, "Play or pause", tint = MaterialTheme.colorScheme.primary)
            }
            IconButton(onClick = { Playback.stop() }) { Icon(Icons.Filled.Close, "Close player") }
        }
    }
}

@Composable
fun QueueScreen() {
    Surface(Modifier.fillMaxSize().pointerInput(Unit) {}, color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize()) {
            Header("Up next", onBack = { Nav.showQueue = false }) {
                TextButton(onClick = { Playback.clearUpcoming() }) { Text("Clear upcoming") }
            }
            if (Playback.queue.isEmpty()) {
                Center { Text("The queue is empty.") }
            } else {
                LazyColumn(Modifier.fillMaxSize()) {
                    itemsIndexed(Playback.queue, key = { i, e -> "$i:${e.id}" }) { i, e ->
                        val now = i == Playback.queueIndex
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { Playback.jumpTo(i) }
                                .padding(start = 16.dp, top = 6.dp, bottom = 6.dp, end = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                if (now && Playback.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                null,
                                tint = if (now) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    e.title,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (now) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                if (e.series.isNotBlank()) {
                                    Text(e.series, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            IconButton(modifier = Modifier.size(38.dp), onClick = { Playback.moveInQueue(i, i - 1) }) {
                                Icon(Icons.Filled.KeyboardArrowUp, "Move up", modifier = Modifier.size(22.dp))
                            }
                            IconButton(modifier = Modifier.size(38.dp), onClick = { Playback.moveInQueue(i, i + 1) }) {
                                Icon(Icons.Filled.KeyboardArrowDown, "Move down", modifier = Modifier.size(22.dp))
                            }
                            IconButton(modifier = Modifier.size(38.dp), onClick = { Playback.removeFromQueue(i) }) {
                                Icon(Icons.Filled.Close, "Remove", modifier = Modifier.size(22.dp))
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun PlayerScreen() {
    val ep = Playback.current
    if (ep == null) {
        LaunchedEffect(Unit) {
            Nav.showQueue = false
            Nav.showPlayer = false
        }
        return
    }
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var drag by remember { mutableStateOf<Float?>(null) }
    var speedMenu by remember { mutableStateOf(false) }
    var sleepMenu by remember { mutableStateOf(false) }
    var picker by remember { mutableStateOf(false) }
    val dur = Playback.durationMs.coerceAtLeast(1L)
    val fav = Store.favorites.any { it.id == ep.id }
    val dl = Store.downloads.firstOrNull { it.ep.id == ep.id }
    val sleepLeft = if (Playback.sleepEndAt > 0) ((Playback.sleepEndAt - System.currentTimeMillis()) / 60_000).coerceAtLeast(0) + 1 else 0L

    if (picker) PlaylistPicker(ep) { picker = false }

    Surface(Modifier.fillMaxSize().pointerInput(Unit) {}, color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { Nav.showPlayer = false }) { Icon(Icons.Filled.KeyboardArrowDown, "Minimize") }
                Text("Now playing", modifier = Modifier.weight(1f), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                BrowserButton(Site.playUrl(ep.id))
            }
            Spacer(Modifier.weight(1f))
            Text(ep.title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.padding(4.dp))
            if (ep.series.isNotBlank()) {
                TextButton(onClick = { Nav.showPlayer = false; Nav.push(Screen.SeriesEps(ep.series)) }) { Text(ep.series, color = MaterialTheme.colorScheme.primary) }
            }
            if (ep.date.isNotBlank()) Text("Broadcast ${ep.date}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.weight(1f))

            Slider(
                value = (drag ?: (Playback.positionMs.toFloat() / dur)).coerceIn(0f, 1f),
                onValueChange = { drag = it },
                onValueChangeFinished = {
                    drag?.let { Playback.seekTo((it * dur).toLong()) }
                    drag = null
                }
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(fmt(((drag ?: (Playback.positionMs.toFloat() / dur)) * dur).toLong()), style = MaterialTheme.typography.bodySmall)
                Text(if (Playback.durationMs > 0) fmt(Playback.durationMs) else "--:--", style = MaterialTheme.typography.bodySmall)
            }

            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { Playback.previous() }) { Icon(Icons.Filled.SkipPrevious, "Previous") }
                IconButton(onClick = { Playback.skip(-10_000) }) { Icon(Icons.Filled.Replay10, "Back 10 seconds") }
                Button(onClick = { Playback.toggle() }) {
                    Icon(if (Playback.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, "Play or pause")
                }
                IconButton(onClick = { Playback.skip(30_000) }) { Icon(Icons.Filled.Forward30, "Forward 30 seconds") }
                IconButton(onClick = { Playback.next() }) { Icon(Icons.Filled.SkipNext, "Next") }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                Box {
                    TextButton(onClick = { speedMenu = true }) {
                        Icon(Icons.Filled.Speed, null)
                        Spacer(Modifier.width(4.dp))
                        Text("${Playback.speed}x")
                    }
                    DropdownMenu(expanded = speedMenu, onDismissRequest = { speedMenu = false }) {
                        listOf(0.75f, 1f, 1.25f, 1.5f, 2f).forEach { s ->
                            DropdownMenuItem(text = { Text("${s}x") }, onClick = { Playback.changeSpeed(s); speedMenu = false })
                        }
                    }
                }
                Box {
                    TextButton(onClick = { sleepMenu = true }) {
                        Icon(Icons.Filled.Bedtime, null)
                        Spacer(Modifier.width(4.dp))
                        Text(
                            when {
                                Playback.sleepAtEnd -> "End of ep."
                                sleepLeft > 0 -> "$sleepLeft min"
                                else -> "Sleep"
                            }
                        )
                    }
                    DropdownMenu(expanded = sleepMenu, onDismissRequest = { sleepMenu = false }) {
                        listOf(15, 30, 45, 60, 90).forEach { m ->
                            DropdownMenuItem(text = { Text("$m minutes") }, onClick = { Playback.setSleep(m); sleepMenu = false })
                        }
                        DropdownMenuItem(text = { Text("End of this episode") }, onClick = { Playback.setSleepAtEnd(); sleepMenu = false })
                        DropdownMenuItem(text = { Text("Off") }, onClick = { Playback.setSleep(0); sleepMenu = false })
                    }
                }
                TextButton(onClick = { Nav.showQueue = true }) {
                    Icon(Icons.Filled.QueueMusic, null)
                    Spacer(Modifier.width(4.dp))
                    Text("Queue")
                }
            }

            Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { Store.toggleFavorite(ep) }) {
                    Icon(if (fav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, "Favorite", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = { picker = true }) {
                    Icon(Icons.Filled.PlaylistAdd, "Add to playlist", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = {
                    if (dl == null) {
                        scope.launch {
                            val msg = try { Store.download(ep) } catch (e: Exception) { "Download failed: ${e.message}" }
                            Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        Store.removeDownload(dl)
                        Toast.makeText(ctx, "Download removed", Toast.LENGTH_SHORT).show()
                    }
                }) {
                    Icon(
                        when {
                            dl == null -> Icons.Filled.Download
                            dl.done -> Icons.Filled.DownloadDone
                            else -> Icons.Filled.CloudDownload
                        },
                        "Download",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
