package com.radioechoes.app

import android.content.ComponentName
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The app's remote control for the background player. */
object Playback {
    private var controller: MediaController? = null
    private var connecting = false
    private var pending: (() -> Unit)? = null
    private val queueMap = HashMap<Int, Episode>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    var isPlaying by mutableStateOf(false)
        private set
    var hasMedia by mutableStateOf(false)
        private set
    var current by mutableStateOf<Episode?>(null)
        private set
    var positionMs by mutableLongStateOf(0L)
        private set
    var durationMs by mutableLongStateOf(0L)
        private set
    var speed by mutableFloatStateOf(1f)
        private set
    var queueIndex by mutableIntStateOf(0)
        private set
    val queue = mutableStateListOf<Episode>()

    var sleepEndAt by mutableLongStateOf(0L)
    var sleepAtEnd by mutableStateOf(false)
    var message by mutableStateOf<String?>(null)

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(playing: Boolean) {
            isPlaying = playing
            if (!playing) controller?.let { saveProgress(it) }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            applyItem(mediaItem)
            controller?.let { refreshQueue(it) }
            if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO && sleepAtEnd) {
                sleepAtEnd = false
                controller?.pause()
                message = "Sleep timer: paused at the end of the episode. Good night!"
            }
        }

        override fun onTimelineChanged(timeline: Timeline, reason: Int) {
            controller?.let { refreshQueue(it) }
        }

        override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
            speed = playbackParameters.speed
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED) {
                current?.let { Store.markFinished(it.id) }
                sleepAtEnd = false
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            message = "Can't play this one right now (" + (error.cause?.message ?: error.errorCodeName) + ")"
        }
    }

    fun connect(ctx: Context) {
        if (controller != null || connecting) return
        connecting = true
        val token = SessionToken(ctx, ComponentName(ctx, PlaybackService::class.java))
        val future = MediaController.Builder(ctx, token).buildAsync()
        future.addListener({
            try {
                val c = future.get()
                controller = c
                c.addListener(listener)
                applyItem(c.currentMediaItem)
                refreshQueue(c)
                isPlaying = c.isPlaying
                speed = c.playbackParameters.speed
                val hadPending = pending != null
                pending?.invoke()
                pending = null
                if (!hadPending && c.mediaItemCount == 0) restoreLast(c)
            } catch (e: Exception) {
                message = "Could not start the player: ${e.message}"
            }
            connecting = false
        }, ContextCompat.getMainExecutor(ctx))
        startLoop()
    }

    /** Puts the last episode back in the player (paused) so you can carry on where you left off. */
    private fun restoreLast(c: MediaController) {
        val ep = Store.history.firstOrNull() ?: return
        val pos = Store.position(ep.id)
        if (pos < 30_000) return
        queueMap[ep.id] = ep
        c.setMediaItems(listOf(ep.toMediaItem()), 0, pos)
        applyItem(c.currentMediaItem)
    }

    private fun episodeOf(item: MediaItem): Episode {
        val id = item.mediaId.toIntOrNull() ?: 0
        return queueMap[id] ?: Episode(
            id,
            item.mediaMetadata.title?.toString().orEmpty(),
            item.mediaMetadata.artist?.toString().orEmpty()
        )
    }

    private fun applyItem(item: MediaItem?) {
        if (item == null) {
            hasMedia = false
            current = null
            return
        }
        if (item.mediaId.toIntOrNull() == null) return
        val ep = episodeOf(item)
        current = ep
        hasMedia = true
        Store.addHistory(ep)
    }

    private fun refreshQueue(c: MediaController) {
        val list = ArrayList<Episode>()
        for (i in 0 until c.mediaItemCount) list.add(episodeOf(c.getMediaItemAt(i)))
        queue.clear()
        queue.addAll(list)
        queueIndex = c.currentMediaItemIndex
    }

    private fun Episode.toMediaItem(): MediaItem = MediaItem.Builder()
        .setMediaId(id.toString())
        .setUri("re://episode/$id")
        .setMimeType(MimeTypes.AUDIO_MPEG)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(series.ifBlank { "RadioEchoes" })
                .setAlbumTitle(date)
                .build()
        )
        .build()

    /** Plays [list] starting at [startIndex]; tapping the episode that is already playing pauses/resumes it. */
    fun play(list: List<Episode>, startIndex: Int) {
        val c = controller
        if (c == null) {
            pending = { play(list, startIndex) }
            return
        }
        val first = list.getOrNull(startIndex) ?: return
        if (current?.id == first.id && hasMedia) {
            toggle()
            return
        }
        val window = list.drop(startIndex).take(100)
        window.forEach { queueMap[it.id] = it }
        c.setMediaItems(window.map { it.toMediaItem() }, 0, Store.position(first.id))
        c.prepare()
        c.play()
    }

    fun toggle() {
        val c = controller ?: return
        if (c.isPlaying) {
            c.pause()
        } else {
            if (c.playbackState == Player.STATE_IDLE) c.prepare()
            c.play()
        }
    }

    fun seekTo(ms: Long) { controller?.seekTo(ms.coerceAtLeast(0)) }

    fun skip(deltaMs: Long) {
        val c = controller ?: return
        c.seekTo((c.currentPosition + deltaMs).coerceAtLeast(0))
    }

    fun next() { controller?.seekToNextMediaItem() }

    fun previous() {
        val c = controller ?: return
        if (c.currentPosition > 5_000 || !c.hasPreviousMediaItem()) c.seekTo(0) else c.seekToPreviousMediaItem()
    }

    fun changeSpeed(s: Float) { controller?.setPlaybackParameters(PlaybackParameters(s)) }

    // ---------- queue ----------

    fun addToQueue(ep: Episode, playNext: Boolean) {
        val c = controller
        if (c == null || c.mediaItemCount == 0) {
            play(listOf(ep), 0)
            return
        }
        queueMap[ep.id] = ep
        val item = ep.toMediaItem()
        if (playNext) c.addMediaItem(c.currentMediaItemIndex + 1, item) else c.addMediaItem(item)
        message = if (playNext) "Will play next" else "Added to the queue"
    }

    fun jumpTo(index: Int) {
        val c = controller ?: return
        c.seekTo(index, 0L)
        if (c.playbackState == Player.STATE_IDLE) c.prepare()
        c.play()
    }

    fun removeFromQueue(index: Int) {
        val c = controller ?: return
        if (index in 0 until c.mediaItemCount) c.removeMediaItem(index)
    }

    fun moveInQueue(from: Int, to: Int) {
        val c = controller ?: return
        if (from in 0 until c.mediaItemCount && to in 0 until c.mediaItemCount) c.moveMediaItem(from, to)
    }

    fun clearUpcoming() {
        val c = controller ?: return
        val from = c.currentMediaItemIndex + 1
        if (from < c.mediaItemCount) c.removeMediaItems(from, c.mediaItemCount)
    }

    // ---------- sleep timer ----------

    fun setSleep(minutes: Int) {
        sleepAtEnd = false
        sleepEndAt = if (minutes <= 0) 0L else System.currentTimeMillis() + minutes * 60_000L
    }

    fun setSleepAtEnd() {
        sleepEndAt = 0L
        sleepAtEnd = true
    }

    fun stop() {
        controller?.let {
            saveProgress(it)
            it.stop()
            it.clearMediaItems()
        }
        hasMedia = false
        current = null
        isPlaying = false
        sleepAtEnd = false
    }

    private fun saveProgress(c: MediaController) {
        val ep = current ?: return
        Store.savePosition(ep.id, c.currentPosition, c.duration.let { if (it == C.TIME_UNSET) 0L else it })
    }

    private fun startLoop() {
        scope.launch {
            var tick = 0
            while (true) {
                delay(500)
                val c = controller
                if (c != null) {
                    positionMs = c.currentPosition.coerceAtLeast(0)
                    val d = c.duration
                    durationMs = if (d == C.TIME_UNSET || d < 0) 0L else d
                    tick++
                    if (isPlaying && tick % 10 == 0) saveProgress(c)
                }
                if (sleepEndAt > 0 && System.currentTimeMillis() >= sleepEndAt) {
                    sleepEndAt = 0L
                    c?.pause()
                    message = "Sleep timer: playback paused. Good night!"
                }
            }
        }
    }
}
