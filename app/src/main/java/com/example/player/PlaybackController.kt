package com.example.player

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.model.MediaTrack
import com.example.model.RepeatMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlaybackUiState(
    val currentTrack: MediaTrack? = null,
    val queue: List<MediaTrack> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val errorMessage: String? = null
)

class PlaybackController(
    context: Context,
    private val onTrackStarted: (MediaTrack) -> Unit
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private var mediaController: MediaController? = null
    private var progressJob: Job? = null
    private var pendingAction: ((MediaController) -> Unit)? = null
    private var isConnecting: Boolean = false

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) startProgressUpdates() else stopProgressUpdates()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val buffering = playbackState == Player.STATE_BUFFERING
            _state.update { current ->
                val resolvedDuration = resolveDuration(current.currentTrack)
                current.copy(
                    isBuffering = buffering,
                    durationMs = resolvedDuration
                )
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val controller = mediaController ?: return
            val index = controller.currentMediaItemIndex
            val currentQueue = _state.value.queue
            val matched = currentQueue.getOrNull(index)
            if (matched != null) {
                _state.update {
                    it.copy(
                        currentTrack = matched,
                        currentIndex = index,
                        positionMs = 0L,
                        durationMs = matched.durationSeconds * 1000L,
                        errorMessage = null
                    )
                }
                onTrackStarted(matched)
            }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _state.update { it.copy(shuffleEnabled = shuffleModeEnabled) }
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            val mapped = when (repeatMode) {
                Player.REPEAT_MODE_ALL -> RepeatMode.ALL
                Player.REPEAT_MODE_ONE -> RepeatMode.ONE
                else -> RepeatMode.OFF
            }
            _state.update { it.copy(repeatMode = mapped) }
        }

        override fun onPlayerError(error: PlaybackException) {
            val msg = when {
                error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
                    error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
                    "Unable to reach stream. Check your connection and try again."
                else -> "This stream is temporarily unavailable. Try another track or station."
            }
            _state.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = false,
                    errorMessage = msg
                )
            }
        }
    }

    private fun connectController() {
        if (mediaController != null || isConnecting) return
        isConnecting = true
        val token = SessionToken(appContext, ComponentName(appContext, CadenceMediaService::class.java))
        val future = MediaController.Builder(appContext, token).buildAsync()
        future.addListener(
            {
                isConnecting = false
                runCatching {
                    val controller = future.get()
                    mediaController = controller
                    controller.addListener(playerListener)
                    syncFromController(controller)
                    val action = pendingAction
                    pendingAction = null
                    action?.invoke(controller)
                }.onFailure {
                    pendingAction = null
                    _state.update { it.copy(errorMessage = "Audio engine unavailable. Please restart.") }
                }
            },
            ContextCompat.getMainExecutor(appContext)
        )
    }

    private fun syncFromController(controller: MediaController) {
        _state.update { current ->
            current.copy(
                isPlaying = controller.isPlaying,
                isBuffering = controller.playbackState == Player.STATE_BUFFERING,
                shuffleEnabled = controller.shuffleModeEnabled,
                repeatMode = when (controller.repeatMode) {
                    Player.REPEAT_MODE_ALL -> RepeatMode.ALL
                    Player.REPEAT_MODE_ONE -> RepeatMode.ONE
                    else -> RepeatMode.OFF
                },
                positionMs = controller.currentPosition.coerceAtLeast(0L)
            )
        }
        if (controller.isPlaying) startProgressUpdates()
    }

    private fun withController(action: (MediaController) -> Unit) {
        val controller = mediaController
        if (controller != null) {
            action(controller)
        } else {
            pendingAction = action
            connectController()
        }
    }

    fun playTrack(track: MediaTrack, newQueue: List<MediaTrack> = listOf(track)) {
        val effectiveQueue = if (newQueue.any { it.id == track.id }) newQueue else listOf(track) + newQueue
        val startIndex = effectiveQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)

        _state.update {
            it.copy(
                currentTrack = track,
                queue = effectiveQueue,
                currentIndex = startIndex,
                positionMs = 0L,
                durationMs = track.durationSeconds * 1000L,
                isBuffering = true,
                errorMessage = null
            )
        }
        onTrackStarted(track)

        withController { controller ->
            val items = effectiveQueue.map { it.toMediaItem() }
            controller.setMediaItems(items, startIndex, 0L)
            controller.prepare()
            controller.play()
        }
    }

    fun togglePlayPause() {
        withController { controller ->
            if (controller.isPlaying) {
                controller.pause()
            } else {
                if (controller.playbackState == Player.STATE_IDLE || controller.playbackState == Player.STATE_ENDED) {
                    val current = _state.value.currentTrack
                    if (current != null && controller.mediaItemCount == 0) {
                        playTrack(current, _state.value.queue.ifEmpty { listOf(current) })
                        return@withController
                    }
                    controller.prepare()
                }
                _state.update { it.copy(errorMessage = null) }
                controller.play()
            }
        }
    }

    fun skipNext() {
        withController { controller ->
            if (controller.hasNextMediaItem()) {
                controller.seekToNextMediaItem()
                controller.play()
            } else if (_state.value.queue.isNotEmpty()) {
                controller.seekTo(0, 0L)
                controller.play()
            }
        }
    }

    fun skipPrevious() {
        withController { controller ->
            val current = _state.value.currentTrack
            if (current != null && !current.isLive && controller.currentPosition > 4_000L) {
                controller.seekTo(0L)
            } else if (controller.hasPreviousMediaItem()) {
                controller.seekToPreviousMediaItem()
                controller.play()
            } else {
                controller.seekTo(0L)
            }
        }
    }

    fun seekTo(positionMs: Long) {
        if (_state.value.currentTrack?.isLive == true) return
        val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(0L))
        _state.update { it.copy(positionMs = clamped) }
        withController { controller ->
            controller.seekTo(clamped)
        }
    }

    fun jumpToQueueIndex(index: Int) {
        val queue = _state.value.queue
        if (index !in queue.indices) return
        withController { controller ->
            if (index < controller.mediaItemCount) {
                controller.seekTo(index, 0L)
                controller.play()
            } else {
                playTrack(queue[index], queue)
            }
        }
    }

    fun removeFromQueue(index: Int) {
        val currentQueue = _state.value.queue
        if (index !in currentQueue.indices || currentQueue.size <= 1) return
        val updatedQueue = currentQueue.toMutableList().apply { removeAt(index) }
        val newCurrentIndex = when {
            index < _state.value.currentIndex -> _state.value.currentIndex - 1
            index == _state.value.currentIndex -> index.coerceAtMost(updatedQueue.lastIndex)
            else -> _state.value.currentIndex
        }
        _state.update {
            it.copy(
                queue = updatedQueue,
                currentIndex = newCurrentIndex,
                currentTrack = updatedQueue.getOrNull(newCurrentIndex)
            )
        }
        withController { controller ->
            if (index < controller.mediaItemCount) {
                controller.removeMediaItem(index)
            }
        }
    }

    fun addToQueue(track: MediaTrack) {
        if (_state.value.currentTrack == null) {
            playTrack(track, listOf(track))
            return
        }
        val existing = _state.value.queue
        if (existing.any { it.id == track.id }) return
        _state.update { it.copy(queue = existing + track) }
        withController { controller ->
            controller.addMediaItem(track.toMediaItem())
        }
    }

    fun toggleShuffle() {
        withController { controller ->
            controller.shuffleModeEnabled = !controller.shuffleModeEnabled
        }
    }

    fun cycleRepeatMode() {
        withController { controller ->
            controller.repeatMode = when (controller.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
        }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    private fun startProgressUpdates() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val controller = mediaController
                if (controller != null) {
                    val pos = controller.currentPosition.coerceAtLeast(0L)
                    val dur = resolveDuration(_state.value.currentTrack)
                    _state.update { it.copy(positionMs = pos, durationMs = dur) }
                }
                delay(400L)
            }
        }
    }

    private fun stopProgressUpdates() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun resolveDuration(track: MediaTrack?): Long {
        if (track == null || track.isLive) return 0L
        val playerDur = mediaController?.duration ?: 0L
        return if (playerDur > 0L) playerDur else track.durationSeconds * 1000L
    }

    private fun MediaTrack.toMediaItem(): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setGenre(genre)
            .apply {
                artworkUrl?.takeIf { it.startsWith("https://") }?.let { url ->
                    setArtworkUri(url.toUri())
                }
            }
            .build()

        return MediaItem.Builder()
            .setMediaId(id)
            .setUri(streamUrl)
            .setMediaMetadata(metadata)
            .build()
    }

    fun release() {
        stopProgressUpdates()
        mediaController?.removeListener(playerListener)
        mediaController?.release()
        mediaController = null
    }
}
