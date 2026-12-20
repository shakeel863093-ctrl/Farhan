package com.example.player

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.util.Log
import android.view.Surface
import com.example.model.RepeatMode
import com.example.model.Track
import com.example.model.TrackSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PlayerState(
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val sleepTimerRemainingSec: Int? = null,
    val isVideoMode: Boolean = false,
    val hasVideoTrack: Boolean = false,
    val videoWidth: Int = 0,
    val videoHeight: Int = 0,
    val errorMessage: String? = null
)

fun Track.isLocalVideo(): Boolean {
    return sourceType == TrackSource.LOCAL_FULL && (
        genre.equals("Music Video", ignoreCase = true) ||
            album.equals("Local Video", ignoreCase = true) ||
            mediaUri.lowercase().let {
                it.endsWith(".mp4") || it.endsWith(".mkv") || it.endsWith(".webm") || it.endsWith(".mov")
            }
        )
}

class SevenMusePlayer(
    private val context: Context,
    private val onTrackStarted: (Track) -> Unit,
    private val isAutoPlayNextEnabled: () -> Boolean
) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null
    private var fadeJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var activeVideoSurface: Surface? = null
    private var currentVolume: Float = 1f

    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> pause()
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                fadeVolumeTo(0.22f, durationMs = 180L)
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                fadeVolumeTo(1f, durationMs = 240L)
            }
        }
    }

    fun attachVideoSurface(surface: Surface?) {
        activeVideoSurface = surface
        try {
            if (_state.value.hasVideoTrack || _state.value.isVideoMode) {
                mediaPlayer?.setSurface(surface)
            }
        } catch (e: Exception) {
            Log.w("SevenMusePlayer", "Could not attach video surface", e)
        }
    }

    fun setVideoMode(enabled: Boolean) {
        _state.update { it.copy(isVideoMode = enabled) }
        try {
            mediaPlayer?.setSurface(if (enabled && _state.value.hasVideoTrack) activeVideoSurface else null)
        } catch (_: Exception) {}
    }

    fun playTrack(track: Track, newQueue: List<Track>? = null) {
        val queue = when {
            newQueue != null && newQueue.isNotEmpty() -> newQueue
            _state.value.queue.any { it.id == track.id } -> _state.value.queue
            else -> listOf(track) + _state.value.queue.filterNot { it.id == track.id }.take(49)
        }
        val idx = queue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        val looksLikeVideo = track.isLocalVideo()
        _state.update {
            it.copy(
                currentTrack = track,
                queue = queue,
                currentIndex = idx,
                positionMs = 0L,
                durationMs = track.durationMs.coerceAtLeast(0L),
                isVideoMode = looksLikeVideo,
                hasVideoTrack = looksLikeVideo,
                videoWidth = 0,
                videoHeight = 0,
                errorMessage = null
            )
        }
        if (!track.canPlayInline) {
            releasePlayer()
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = "No inline stream available. Open full song in Spotify, Apple Music, or YouTube Music."
                )
            }
            onTrackStarted(track)
            return
        }
        startMediaPlayer(track)
    }

    fun playQueue(tracks: List<Track>, startIndex: Int = 0) {
        if (tracks.isEmpty()) return
        val safeIdx = startIndex.coerceIn(tracks.indices)
        playTrack(tracks[safeIdx], tracks)
    }

    fun addToQueue(track: Track) {
        _state.update { current ->
            if (current.queue.any { it.id == track.id }) {
                current
            } else {
                current.copy(queue = current.queue + track)
            }
        }
    }

    fun removeFromQueue(index: Int) {
        _state.update { current ->
            if (index !in current.queue.indices) return@update current
            val mutable = current.queue.toMutableList()
            mutable.removeAt(index)
            val newIndex = when {
                mutable.isEmpty() -> -1
                index < current.currentIndex -> current.currentIndex - 1
                index == current.currentIndex -> current.currentIndex.coerceAtMost(mutable.lastIndex)
                else -> current.currentIndex
            }
            current.copy(
                queue = mutable,
                currentIndex = newIndex,
                currentTrack = if (index == current.currentIndex) mutable.getOrNull(newIndex) else current.currentTrack
            )
        }
    }

    fun clearQueue() {
        releasePlayer()
        _state.value = PlayerState()
    }

    private fun startMediaPlayer(track: Track) {
        releasePlayer()
        requestAudioFocus()
        _state.update { it.copy(isBuffering = true, isPlaying = false, errorMessage = null) }

        val mp = MediaPlayer()
        mediaPlayer = mp
        try {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(
                        if (track.isLocalVideo()) AudioAttributes.CONTENT_TYPE_MOVIE
                        else AudioAttributes.CONTENT_TYPE_MUSIC
                    )
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            mp.setWakeMode(appContext, PowerManager.PARTIAL_WAKE_LOCK)

            if (track.isLocalVideo() && activeVideoSurface != null) {
                mp.setSurface(activeVideoSurface)
            }

            if (track.sourceType == TrackSource.LOCAL_FULL) {
                mp.setDataSource(appContext, Uri.parse(track.mediaUri))
            } else {
                mp.setDataSource(track.previewUrl)
            }

            mp.setOnVideoSizeChangedListener { _, width, height ->
                if (width > 0 && height > 0) {
                    _state.update {
                        it.copy(
                            hasVideoTrack = true,
                            isVideoMode = it.isVideoMode || track.isLocalVideo(),
                            videoWidth = width,
                            videoHeight = height
                        )
                    }
                    if (activeVideoSurface != null) {
                        try {
                            mp.setSurface(activeVideoSurface)
                        } catch (_: Exception) {}
                    }
                }
            }

            mp.setOnPreparedListener { prepared ->
                val realDuration = prepared.duration.toLong().takeIf { it > 0L } ?: track.durationMs
                val detectedVideo = prepared.videoWidth > 0 && prepared.videoHeight > 0
                // Smooth volume fade-in prevents abrupt playback starts/pops
                currentVolume = 0.0f
                try {
                    prepared.setVolume(0f, 0f)
                } catch (_: Exception) {}
                prepared.start()
                fadeVolumeTo(1f, durationMs = 260L)
                _state.update {
                    it.copy(
                        isPlaying = true,
                        isBuffering = false,
                        durationMs = realDuration,
                        positionMs = 0L,
                        hasVideoTrack = it.hasVideoTrack || detectedVideo,
                        videoWidth = if (detectedVideo) prepared.videoWidth else it.videoWidth,
                        videoHeight = if (detectedVideo) prepared.videoHeight else it.videoHeight,
                        errorMessage = null
                    )
                }
                startProgressTicker()
                onTrackStarted(track)
            }

            mp.setOnBufferingUpdateListener { _, _ -> }

            mp.setOnInfoListener { _, what, _ ->
                when (what) {
                    MediaPlayer.MEDIA_INFO_BUFFERING_START -> {
                        _state.update { it.copy(isBuffering = true) }
                        true
                    }
                    MediaPlayer.MEDIA_INFO_BUFFERING_END -> {
                        _state.update { it.copy(isBuffering = false) }
                        true
                    }
                    else -> false
                }
            }

            mp.setOnCompletionListener {
                handleTrackCompleted()
            }

            mp.setOnErrorListener { _, what, extra ->
                Log.e("SevenMusePlayer", "MediaPlayer error what=$what extra=$extra")
                stopProgressTicker()
                _state.update {
                    it.copy(
                        isPlaying = false,
                        isBuffering = false,
                        errorMessage = when {
                            track.isLocalVideo() -> "Could not play this local video. Ensure it uses MP4/H.264 or WebM format."
                            track.sourceType == TrackSource.LOCAL_FULL -> "Could not play this local audio file. It may have been moved or uses an unsupported codec."
                            else -> "Stream could not load. Check internet connection or open in an official music app."
                        }
                    )
                }
                true
            }

            mp.prepareAsync()
        } catch (e: Exception) {
            Log.e("SevenMusePlayer", "Failed to start track ${track.title}", e)
            releasePlayer()
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = e.localizedMessage ?: "Unable to play this media."
                )
            }
        }
    }

    private fun handleTrackCompleted() {
        stopProgressTicker()
        val s = _state.value
        if (s.repeatMode == RepeatMode.ONE && s.currentTrack != null) {
            startMediaPlayer(s.currentTrack)
            return
        }
        if (isAutoPlayNextEnabled() && s.queue.size > 1) {
            skipNext(fromCompletion = true)
        } else {
            _state.update { it.copy(isPlaying = false, positionMs = it.durationMs) }
        }
    }

    fun togglePlayPause() {
        val mp = mediaPlayer
        val current = _state.value.currentTrack
        if (mp == null) {
            if (current != null && current.canPlayInline) startMediaPlayer(current)
            return
        }
        if (_state.value.isPlaying) {
            pauseSmooth()
        } else {
            try {
                fadeJob?.cancel()
                requestAudioFocus()
                currentVolume = 0.15f
                mp.setVolume(0.15f, 0.15f)
                mp.start()
                fadeVolumeTo(1f, durationMs = 190L)
                _state.update { it.copy(isPlaying = true, errorMessage = null) }
                startProgressTicker()
            } catch (e: Exception) {
                Log.e("SevenMusePlayer", "Resume failed", e)
                if (current != null) startMediaPlayer(current)
            }
        }
    }

    private fun pauseSmooth() {
        val mp = mediaPlayer ?: return
        _state.update { it.copy(isPlaying = false) }
        stopProgressTicker()
        fadeVolumeTo(0f, durationMs = 140L) {
            try {
                if (mp === mediaPlayer && !_state.value.isPlaying && mp.isPlaying) {
                    mp.pause()
                    mp.setVolume(1f, 1f)
                    currentVolume = 1f
                }
            } catch (_: Exception) {}
        }
    }

    fun pause() {
        fadeJob?.cancel()
        try {
            mediaPlayer?.let { if (it.isPlaying) it.pause() }
        } catch (_: Exception) {}
        stopProgressTicker()
        _state.update { it.copy(isPlaying = false) }
    }

    fun seekTo(positionMs: Long) {
        val mp = mediaPlayer ?: return
        val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(1L))
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                mp.seekTo(clamped, MediaPlayer.SEEK_CLOSEST)
            } else {
                mp.seekTo(clamped.toInt())
            }
            _state.update { it.copy(positionMs = clamped) }
        } catch (_: Exception) {}
    }

    fun skipNext(fromCompletion: Boolean = false) {
        val s = _state.value
        if (s.queue.isEmpty()) return
        val nextIndex = if (s.shuffleEnabled && s.queue.size > 1) {
            val candidates = s.queue.indices.filter { it != s.currentIndex }
            candidates.random()
        } else {
            val candidate = s.currentIndex + 1
            if (candidate >= s.queue.size) {
                if (s.repeatMode == RepeatMode.ALL || !fromCompletion) 0 else {
                    _state.update { it.copy(isPlaying = false, positionMs = it.durationMs) }
                    return
                }
            } else candidate
        }
        playTrack(s.queue[nextIndex], s.queue)
    }

    fun skipPrevious() {
        val s = _state.value
        if (s.positionMs > 3_000L) {
            seekTo(0L)
            return
        }
        if (s.queue.isEmpty()) return
        val prevIndex = if (s.currentIndex <= 0) s.queue.lastIndex else s.currentIndex - 1
        playTrack(s.queue[prevIndex], s.queue)
    }

    fun toggleShuffle() {
        _state.update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
    }

    fun cycleRepeatMode() {
        _state.update {
            val next = when (it.repeatMode) {
                RepeatMode.OFF -> RepeatMode.ALL
                RepeatMode.ALL -> RepeatMode.ONE
                RepeatMode.ONE -> RepeatMode.OFF
            }
            it.copy(repeatMode = next)
        }
    }

    fun setSleepTimerMinutes(minutes: Int?) {
        sleepTimerJob?.cancel()
        if (minutes == null || minutes <= 0) {
            _state.update { it.copy(sleepTimerRemainingSec = null) }
            return
        }
        val totalSeconds = minutes * 60
        _state.update { it.copy(sleepTimerRemainingSec = totalSeconds) }
        sleepTimerJob = scope.launch {
            var remaining = totalSeconds
            while (remaining > 0) {
                delay(1_000L)
                remaining--
                _state.update { it.copy(sleepTimerRemainingSec = remaining) }
            }
            pauseSmooth()
            _state.update { it.copy(sleepTimerRemainingSec = null) }
        }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    private fun fadeVolumeTo(target: Float, durationMs: Long, onComplete: (() -> Unit)? = null) {
        fadeJob?.cancel()
        val mp = mediaPlayer ?: run {
            onComplete?.invoke()
            return
        }
        fadeJob = scope.launch {
            val start = currentVolume
            val steps = 8
            val stepDelay = (durationMs / steps).coerceAtLeast(12L)
            for (i in 1..steps) {
                val frac = i.toFloat() / steps.toFloat()
                val vol = (start + (target - start) * frac).coerceIn(0f, 1f)
                currentVolume = vol
                try {
                    if (mp === mediaPlayer) mp.setVolume(vol, vol)
                } catch (_: Exception) {
                    break
                }
                delay(stepDelay)
            }
            onComplete?.invoke()
        }
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (true) {
                val mp = mediaPlayer
                if (mp != null && _state.value.isPlaying) {
                    try {
                        _state.update {
                            it.copy(
                                positionMs = mp.currentPosition.toLong().coerceAtLeast(0L),
                                durationMs = mp.duration.toLong().takeIf { d -> d > 0L } ?: it.durationMs
                            )
                        }
                    } catch (_: Exception) {}
                }
                delay(100L)
            }
        }
    }

    private fun stopProgressTicker() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun requestAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = audioFocusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setOnAudioFocusChangeListener(focusChangeListener)
                .build()
                .also { audioFocusRequest = it }
            audioManager.requestAudioFocus(req)
        }
    }

    private fun releasePlayer() {
        fadeJob?.cancel()
        stopProgressTicker()
        try {
            mediaPlayer?.setSurface(null)
        } catch (_: Exception) {}
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {}
        try {
            mediaPlayer?.reset()
            mediaPlayer?.release()
        } catch (_: Exception) {}
        mediaPlayer = null
        currentVolume = 1f
    }

    fun release() {
        sleepTimerJob?.cancel()
        releasePlayer()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        }
    }
}
