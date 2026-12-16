package com.example.musicplayer

import android.content.ComponentName
import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.musicplayer.model.Song
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class PlayerManager(context: Context) {
    private val appContext = context.applicationContext
    private var controllerFuture: ListenableFuture<MediaController>? = null
    var controller: MediaController? = null
        private set
    private var sleepTimerJob: Job? = null
    var songs: List<Song> = emptyList()
        private set

    fun init(songs: List<Song>, onReady: () -> Unit) {
        this.songs = songs
        val token = SessionToken(appContext, ComponentName(appContext, PlaybackService::class.java))
        controllerFuture = MediaController.Builder(appContext, token).buildAsync()
        controllerFuture?.addListener({
            controller = controllerFuture?.get()
            loadSongs()
            onReady()
        }, MoreExecutors.directExecutor())
    }

    private fun loadSongs() {
        val items = songs.map { song ->
            MediaItem.Builder()
                .setMediaId(song.id)
                .setUri(song.audioUrl)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(song.title)
                        .setArtist(song.artist)
                        .setAlbumTitle(song.album)
                        .setArtworkUri(android.net.Uri.parse(song.coverUrl))
                        .build()
                )
                .build()
        }
        controller?.setMediaItems(items)
        controller?.prepare()
    }

    fun playPause() {
        val c = controller ?: return
        if (c.isPlaying) c.pause() else c.play()
    }

    fun next() = controller?.seekToNextMediaItem()
    fun prev() = controller?.seekToPreviousMediaItem()

    fun playAt(index: Int) {
        controller?.seekTo(index, 0)
        controller?.play()
    }

    fun currentSong(): Song? {
        val c = controller ?: return null
        val id = c.currentMediaItem?.mediaId ?: return null
        return songs.find { it.id == id }
    }

    fun addListener(listener: Player.Listener) {
        controller?.addListener(listener)
    }

    fun setSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) return
        sleepTimerJob = CoroutineScope(Dispatchers.Main).launch {
            delay(minutes * 60_000L)
            controller?.pause()
        }
    }

    fun release() {
        sleepTimerJob?.cancel()
        controllerFuture?.let { MediaController.releaseFuture(it) }
    }
}
