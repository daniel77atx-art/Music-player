package com.example.ui.state

import android.app.Application
import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioPlaybackEngine
import com.example.audio.AudioSpectrumFrame
import com.example.audio.EqCatalog
import com.example.audio.EqPreset
import com.example.audio.EqualizerSettings
import com.example.audio.PlayableTrack
import com.example.audio.PlaybackSnapshot
import com.example.audio.RepeatMode
import com.example.audio.TrackSourceType
import com.example.audio.VisualizerMode
import com.example.data.AppDatabase
import com.example.data.MusicRepository
import com.example.data.OnlineMusicService
import com.example.data.OnlineTrack
import com.example.data.PlaylistWithTracks
import com.example.data.ShareHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface OnlineSearchState {
    data object Idle : OnlineSearchState
    data object Loading : OnlineSearchState
    data class Success(val tracks: List<OnlineTrack>, val query: String) : OnlineSearchState
    data class Error(val message: String) : OnlineSearchState
}

class MusicPlayerViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getInstance(application)
    private val repository = MusicRepository(application, db.musicDao())
    private val onlineService = OnlineMusicService()

    private val audioEngine = AudioPlaybackEngine(
        context = application,
        onTrackCompleted = { advanceToNext(autoTriggered = true) }
    )

    val tracks: StateFlow<List<PlayableTrack>> = repository.tracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlists: StateFlow<List<PlaylistWithTracks>> = repository.playlists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customEqPresets: StateFlow<List<EqPreset>> = repository.customEqPresets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val equalizerSettings: StateFlow<EqualizerSettings> = repository.equalizerSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), EqCatalog.defaultSettings())

    val visualizerMode: StateFlow<VisualizerMode> = repository.visualizerMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), VisualizerMode.KALEIDOSCOPE)

    val playbackState: StateFlow<PlaybackSnapshot> = audioEngine.playbackState
    val spectrum: StateFlow<AudioSpectrumFrame> = audioEngine.spectrum

    private val _queue = MutableStateFlow<List<PlayableTrack>>(emptyList())
    val queue: StateFlow<List<PlayableTrack>> = _queue.asStateFlow()

    private val _downloadProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val downloadProgress: StateFlow<Map<String, Float>> = _downloadProgress.asStateFlow()

    private val _onlineQuery = MutableStateFlow("Psychedelic")
    val onlineQuery: StateFlow<String> = _onlineQuery.asStateFlow()

    private val _onlineState = MutableStateFlow<OnlineSearchState>(OnlineSearchState.Idle)
    val onlineState: StateFlow<OnlineSearchState> = _onlineState.asStateFlow()

    val curatedGenres: List<String> = onlineService.curatedGenres
    val liveRadioStations: List<OnlineTrack> = onlineService.liveRadioStations

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.seedStarterLibraryIfNeeded()
            val eq = repository.equalizerSettings.first()
            audioEngine.applyEqualizerSettings(eq)

            val initialTracks = repository.tracks.first()
            _queue.value = initialTracks
            if (initialTracks.isNotEmpty() && audioEngine.playbackState.value.currentTrack == null) {
                val first = initialTracks.first()
                audioEngine.playTrack(first, 0L)
                audioEngine.pause()
            }
            // Preload real online music catalog
            searchOnlineMusic(_onlineQuery.value)
        }

        // Keep DSP chain synced with persisted EQ changes
        viewModelScope.launch {
            repository.equalizerSettings.collect { settings ->
                audioEngine.applyEqualizerSettings(settings)
            }
        }
    }

    fun playTrack(track: PlayableTrack, customQueue: List<PlayableTrack>? = null) {
        if (customQueue != null && customQueue.isNotEmpty()) {
            _queue.value = customQueue
        } else if (_queue.value.none { it.id == track.id }) {
            _queue.value = listOf(track) + tracks.value.filterNot { it.id == track.id }
        }
        audioEngine.playTrack(track, 0L)
    }

    fun playOnlineTrack(online: OnlineTrack) {
        val playable = PlayableTrack(
            id = online.id,
            title = online.title,
            artist = online.artist,
            album = online.album,
            durationMs = online.durationMs,
            artworkResName = online.artworkUrl ?: if (online.isLiveRadio) "img_cover_acid" else "img_cover_cosmic",
            sourceType = TrackSourceType.STREAM_URL,
            sourceUri = online.streamUrl,
            isOfflineAvailable = false
        )
        playTrack(playable)
    }

    fun playPlaylist(item: PlaylistWithTracks, startIndex: Int = 0) {
        val playableList = item.tracks.map { entity ->
            PlayableTrack(
                id = entity.id,
                title = entity.title,
                artist = entity.artist,
                album = entity.album,
                durationMs = entity.durationMs,
                artworkResName = entity.artworkResName,
                sourceType = TrackSourceType.entries.firstOrNull { it.name == entity.sourceType }
                    ?: TrackSourceType.STUDIO_SYNTH,
                sourceUri = entity.sourceUri,
                synthKey = entity.synthKey,
                isOfflineAvailable = entity.isOfflineAvailable,
                localCachePath = entity.localCachePath
            )
        }
        if (playableList.isEmpty()) {
            _messages.tryEmit("This playlist is empty. Add tracks from Library or Online.")
            return
        }
        val target = playableList.getOrElse(startIndex) { playableList.first() }
        playTrack(target, playableList)
    }

    fun togglePlayPause() = audioEngine.togglePlayPause()

    fun seekTo(positionMs: Long) = audioEngine.seekTo(positionMs)

    fun toggleShuffle() {
        val current = playbackState.value.shuffleEnabled
        audioEngine.setShuffleEnabled(!current)
    }

    fun cycleRepeatMode() = audioEngine.cycleRepeatMode()

    fun skipNext() = advanceToNext(autoTriggered = false)

    fun skipPrevious() {
        val snap = playbackState.value
        if (snap.positionMs > 4000L) {
            audioEngine.seekTo(0L)
            return
        }
        val list = activeQueue()
        if (list.isEmpty()) return
        val curIdx = list.indexOfFirst { it.id == snap.currentTrack?.id }
        val prevIdx = if (curIdx <= 0) list.lastIndex else curIdx - 1
        audioEngine.playTrack(list[prevIdx], 0L)
    }

    private fun advanceToNext(autoTriggered: Boolean) {
        val snap = playbackState.value
        val list = activeQueue()
        if (list.isEmpty()) return
        if (autoTriggered && snap.repeatMode == RepeatMode.ONE && snap.currentTrack != null) {
            audioEngine.playTrack(snap.currentTrack, 0L)
            return
        }
        val curIdx = list.indexOfFirst { it.id == snap.currentTrack?.id }
        val nextTrack = when {
            snap.shuffleEnabled && list.size > 1 -> {
                list.filterNot { it.id == snap.currentTrack?.id }.random()
            }
            curIdx < list.lastIndex -> list[curIdx + 1]
            snap.repeatMode == RepeatMode.ALL || !autoTriggered -> list.first()
            else -> return
        }
        audioEngine.playTrack(nextTrack, 0L)
    }

    private fun activeQueue(): List<PlayableTrack> =
        _queue.value.ifEmpty { tracks.value }

    // --- Equalizer Controls ---

    fun setEqEnabled(enabled: Boolean) {
        updateEq { it.copy(enabled = enabled) }
    }

    fun setBandGain(bandIndex: Int, gainDb: Float) {
        updateEq { current ->
            val updated = current.gainsDb.toMutableList()
            if (bandIndex in updated.indices) {
                updated[bandIndex] = gainDb.coerceIn(EqCatalog.MIN_GAIN_DB, EqCatalog.MAX_GAIN_DB)
            }
            current.copy(
                gainsDb = updated,
                activePresetName = "Custom",
                enabled = true
            )
        }
    }

    fun setPreampDb(preampDb: Float) {
        updateEq {
            it.copy(
                preampDb = preampDb.coerceIn(EqCatalog.MIN_PREAMP_DB, EqCatalog.MAX_PREAMP_DB),
                activePresetName = "Custom"
            )
        }
    }

    fun setBassBoost(percent: Float) {
        updateEq {
            it.copy(
                bassBoostPercent = percent.coerceIn(0f, 100f),
                activePresetName = "Custom",
                enabled = true
            )
        }
    }

    fun setReverb(percent: Float) {
        updateEq {
            it.copy(
                reverbPercent = percent.coerceIn(0f, 100f),
                activePresetName = "Custom",
                enabled = true
            )
        }
    }

    fun applyPreset(preset: EqPreset) {
        val next = EqualizerSettings(
            enabled = true,
            gainsDb = preset.gainsDb,
            preampDb = preset.preampDb,
            bassBoostPercent = preset.bassBoostPercent,
            reverbPercent = preset.reverbPercent,
            activePresetName = preset.name
        )
        audioEngine.applyEqualizerSettings(next)
        viewModelScope.launch { repository.saveEqualizerSettings(next) }
        _messages.tryEmit("EQ profile: ${preset.name}")
    }

    fun resetEqualizer() {
        applyPreset(EqCatalog.builtInPresets.first { it.id == "flat" })
    }

    fun saveCustomPreset(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val current = equalizerSettings.value
            val saved = repository.saveCustomEqPreset(clean, current)
            repository.saveEqualizerSettings(current.copy(activePresetName = saved.name))
            _messages.tryEmit("Saved preset \"${saved.name}\"")
        }
    }

    fun deleteCustomPreset(preset: EqPreset) {
        viewModelScope.launch {
            repository.deleteCustomEqPreset(preset.id)
            _messages.tryEmit("Deleted preset \"${preset.name}\"")
        }
    }

    private fun updateEq(transform: (EqualizerSettings) -> EqualizerSettings) {
        val next = transform(equalizerSettings.value)
        audioEngine.applyEqualizerSettings(next)
        viewModelScope.launch { repository.saveEqualizerSettings(next) }
    }

    fun setVisualizerMode(mode: VisualizerMode) {
        viewModelScope.launch { repository.saveVisualizerMode(mode) }
    }

    // --- Online Music Search & Streaming ---

    fun updateOnlineQuery(query: String) {
        _onlineQuery.value = query
    }

    fun searchOnlineMusic(query: String = _onlineQuery.value) {
        _onlineQuery.value = query
        viewModelScope.launch {
            _onlineState.value = OnlineSearchState.Loading
            onlineService.searchTracks(query).fold(
                onSuccess = { list ->
                    _onlineState.value = OnlineSearchState.Success(list, query)
                },
                onFailure = { err ->
                    _onlineState.value = OnlineSearchState.Error(
                        err.localizedMessage ?: "Unable to reach online music catalog"
                    )
                }
            )
        }
    }

    fun saveOnlineTrackToLibrary(online: OnlineTrack, playNow: Boolean = false) {
        viewModelScope.launch {
            val saved = repository.addStreamTrack(
                title = online.title,
                artist = online.artist,
                streamUrl = online.streamUrl,
                artworkUrl = online.artworkUrl,
                durationMs = online.durationMs,
                customId = online.id,
                album = online.album
            )
            _messages.tryEmit("Saved \"${saved.title}\" to Library")
            if (playNow) playTrack(saved)
        }
    }

    fun addCustomStream(title: String, artist: String, url: String) {
        val cleanUrl = url.trim()
        if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
            _messages.tryEmit("Enter a valid http:// or https:// audio URL")
            return
        }
        viewModelScope.launch {
            val added = repository.addStreamTrack(title, artist, cleanUrl)
            _messages.tryEmit("Added stream \"${added.title}\"")
            playTrack(added)
        }
    }

    // --- Offline Support ---

    fun toggleOfflineAvailability(track: PlayableTrack) {
        viewModelScope.launch {
            when (track.sourceType) {
                TrackSourceType.STUDIO_SYNTH -> {
                    val nowOffline = repository.toggleOfflineForStudioTrack(track)
                    _messages.tryEmit(
                        if (nowOffline) "\"${track.title}\" saved for offline playback"
                        else "Removed \"${track.title}\" from offline storage"
                    )
                }
                TrackSourceType.LOCAL_IMPORT -> {
                    _messages.tryEmit("Imported audio is already stored offline")
                }
                TrackSourceType.STREAM_URL -> {
                    if (track.isOfflineAvailable && !track.localCachePath.isNullOrBlank()) {
                        repository.removeOfflineCache(track)
                        _messages.tryEmit("Removed offline cache for \"${track.title}\"")
                    } else {
                        downloadStreamOffline(track)
                    }
                }
            }
        }
    }

    private fun downloadStreamOffline(track: PlayableTrack) {
        viewModelScope.launch {
            _downloadProgress.value = _downloadProgress.value + (track.id to 0.05f)
            val result = repository.downloadStreamForOffline(track) { progress ->
                _downloadProgress.value = _downloadProgress.value + (track.id to progress)
            }
            _downloadProgress.value = _downloadProgress.value - track.id
            result.fold(
                onSuccess = {
                    _messages.tryEmit("Downloaded \"${track.title}\" for offline playback")
                },
                onFailure = { err ->
                    _messages.tryEmit("Offline download failed: ${err.localizedMessage ?: "Live streams cannot be cached"}")
                }
            )
        }
    }

    fun downloadOnlineTrackOffline(online: OnlineTrack) {
        viewModelScope.launch {
            val saved = repository.addStreamTrack(
                title = online.title,
                artist = online.artist,
                streamUrl = online.streamUrl,
                artworkUrl = online.artworkUrl,
                durationMs = online.durationMs,
                customId = online.id,
                album = online.album
            )
            downloadStreamOffline(saved)
        }
    }

    // --- Local File Import (Zero-Permission SAF) ---

    fun importLocalAudio(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            try {
                app.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {}

            var displayName = "Imported Track"
            try {
                app.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val raw = cursor.getString(0) ?: displayName
                            displayName = raw.substringBeforeLast('.')
                        }
                    }
            } catch (_: Exception) {}

            var artist = "Local File"
            var durationMs = 180_000L
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(app, uri)
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }
                    ?.let { displayName = it }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }
                    ?.let { artist = it }
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                    ?.let { durationMs = it }
            } catch (_: Exception) {
            } finally {
                runCatching { retriever.release() }
            }

            val saved = repository.addImportedTrack(displayName, artist, uri.toString(), durationMs)
            withContext(Dispatchers.Main) {
                _messages.tryEmit("Imported \"${saved.title}\"")
                playTrack(saved)
            }
        }
    }

    // --- Playlist Management ---

    fun createPlaylist(name: String, description: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createPlaylist(name, description)
            _messages.tryEmit("Created playlist \"${name.trim()}\"")
        }
    }

    fun deletePlaylist(playlistId: String, name: String) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
            _messages.tryEmit("Deleted playlist \"$name\"")
        }
    }

    fun addTrackToPlaylist(playlistId: String, playlistName: String, trackId: String, trackTitle: String) {
        viewModelScope.launch {
            repository.addTrackToPlaylist(playlistId, trackId)
            _messages.tryEmit("Added \"$trackTitle\" to $playlistName")
        }
    }

    fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        viewModelScope.launch {
            repository.removeTrackFromPlaylist(playlistId, trackId)
        }
    }

    fun deleteTrack(track: PlayableTrack) {
        viewModelScope.launch {
            repository.deleteTrack(track)
            _messages.tryEmit("Removed \"${track.title}\" from library")
        }
    }

    // --- Social Sharing ---

    fun shareTrack(context: Context, track: PlayableTrack) {
        ShareHelper.shareTrack(context, track, equalizerSettings.value.activePresetName)
    }

    fun sharePlaylist(context: Context, playlist: PlaylistWithTracks) {
        ShareHelper.sharePlaylist(context, playlist)
    }

    fun shareCurrentEqPreset(context: Context) {
        ShareHelper.shareEqPreset(context, equalizerSettings.value)
    }

    fun clearPlaybackError() = audioEngine.clearError()

    override fun onCleared() {
        super.onCleared()
        audioEngine.release()
    }
}
