package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.audio.EqCatalog
import com.example.audio.EqPreset
import com.example.audio.EqualizerSettings
import com.example.audio.PlayableTrack
import com.example.audio.TrackSourceType
import com.example.audio.VisualizerMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit

private val Context.chromaPrefs by preferencesDataStore(name = "chromapulse_prefs")

class MusicRepository(
    private val context: Context,
    private val dao: MusicDao
) {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val offlineDir: File
        get() = File(context.filesDir, "offline_audio").apply { mkdirs() }

    val tracks: Flow<List<PlayableTrack>> = dao.observeAllTracks().map { list ->
        list.map { it.toPlayable() }
    }

    val playlists: Flow<List<PlaylistWithTracks>> = dao.observePlaylistsWithTracks()

    val customEqPresets: Flow<List<EqPreset>> = dao.observeCustomEqPresets().map { list ->
        list.map { entity ->
            EqPreset(
                id = entity.id,
                name = entity.name,
                description = "Custom profile",
                gainsDb = entity.gainsCsv.split(",").mapNotNull { it.toFloatOrNull() }
                    .let { parsed ->
                        if (parsed.size == EqCatalog.bands.size) parsed
                        else List(EqCatalog.bands.size) { 0f }
                    },
                bassBoostPercent = entity.bassBoostPercent,
                reverbPercent = entity.reverbPercent,
                preampDb = entity.preampDb,
                isCustom = true
            )
        }
    }

    val equalizerSettings: Flow<EqualizerSettings> = context.chromaPrefs.data.map { prefs ->
        val default = EqCatalog.defaultSettings()
        val csv = prefs[KEY_EQ_GAINS]
        val gains = csv?.split(",")?.mapNotNull { it.toFloatOrNull() }
            ?.takeIf { it.size == EqCatalog.bands.size }
            ?: default.gainsDb
        EqualizerSettings(
            enabled = prefs[KEY_EQ_ENABLED] ?: default.enabled,
            gainsDb = gains,
            preampDb = prefs[KEY_EQ_PREAMP] ?: default.preampDb,
            bassBoostPercent = prefs[KEY_EQ_BASS] ?: default.bassBoostPercent,
            reverbPercent = prefs[KEY_EQ_REVERB] ?: default.reverbPercent,
            activePresetName = prefs[KEY_EQ_PRESET] ?: default.activePresetName
        )
    }

    val visualizerMode: Flow<VisualizerMode> = context.chromaPrefs.data.map { prefs ->
        val raw = prefs[KEY_VISUALIZER_MODE]
        VisualizerMode.entries.firstOrNull { it.name == raw } ?: VisualizerMode.KALEIDOSCOPE
    }

    suspend fun saveEqualizerSettings(settings: EqualizerSettings) {
        context.chromaPrefs.edit { prefs ->
            prefs[KEY_EQ_ENABLED] = settings.enabled
            prefs[KEY_EQ_GAINS] = settings.gainsDb.joinToString(",")
            prefs[KEY_EQ_PREAMP] = settings.preampDb
            prefs[KEY_EQ_BASS] = settings.bassBoostPercent
            prefs[KEY_EQ_REVERB] = settings.reverbPercent
            prefs[KEY_EQ_PRESET] = settings.activePresetName
        }
    }

    suspend fun saveVisualizerMode(mode: VisualizerMode) {
        context.chromaPrefs.edit { prefs ->
            prefs[KEY_VISUALIZER_MODE] = mode.name
        }
    }

    suspend fun seedStarterLibraryIfNeeded() {
        if (dao.countTracks() > 0) return
        val now = System.currentTimeMillis()
        val starterTracks = listOf(
            TrackEntity(
                id = "track_cosmic_drift",
                title = "Cosmic Drift",
                artist = "Astral Echo",
                album = "Prism Odyssey",
                durationMs = 214_000L,
                artworkResName = "img_cover_cosmic",
                sourceType = TrackSourceType.STUDIO_SYNTH.name,
                sourceUri = "synth://cosmic_drift",
                synthKey = "cosmic_drift",
                isOfflineAvailable = true,
                createdAt = now
            ),
            TrackEntity(
                id = "track_liquid_prism",
                title = "Liquid Prism",
                artist = "Neon Mirage",
                album = "Chromatic Waves",
                durationMs = 198_000L,
                artworkResName = "img_cover_acid",
                sourceType = TrackSourceType.STUDIO_SYNTH.name,
                sourceUri = "synth://liquid_prism",
                synthKey = "liquid_prism",
                isOfflineAvailable = true,
                createdAt = now + 1
            ),
            TrackEntity(
                id = "track_lotus_horizon",
                title = "Lotus Horizon",
                artist = "Kora Bloom",
                album = "Bioluminescent",
                durationMs = 242_000L,
                artworkResName = "img_cover_zen",
                sourceType = TrackSourceType.STUDIO_SYNTH.name,
                sourceUri = "synth://lotus_horizon",
                synthKey = "lotus_horizon",
                isOfflineAvailable = true,
                createdAt = now + 2
            ),
            TrackEntity(
                id = "track_electric_mirage",
                title = "Electric Mirage",
                artist = "Solar Fuzz",
                album = "Velvet Voltage",
                durationMs = 205_000L,
                artworkResName = "img_cover_acid",
                sourceType = TrackSourceType.STUDIO_SYNTH.name,
                sourceUri = "synth://electric_mirage",
                synthKey = "electric_mirage",
                isOfflineAvailable = false,
                createdAt = now + 3
            ),
            TrackEntity(
                id = "track_velvet_supernova",
                title = "Velvet Supernova",
                artist = "Lucid Pulse",
                album = "Midnight Aurora",
                durationMs = 228_000L,
                artworkResName = "img_cover_cosmic",
                sourceType = TrackSourceType.STUDIO_SYNTH.name,
                sourceUri = "synth://velvet_supernova",
                synthKey = "velvet_supernova",
                isOfflineAvailable = true,
                createdAt = now + 4
            ),
            TrackEntity(
                id = "track_subterranean_echo",
                title = "Subterranean Echo",
                artist = "Bass Alchemist",
                album = "Deep Resonance",
                durationMs = 192_000L,
                artworkResName = "img_cover_zen",
                sourceType = TrackSourceType.STUDIO_SYNTH.name,
                sourceUri = "synth://subterranean_echo",
                synthKey = "subterranean_echo",
                isOfflineAvailable = false,
                createdAt = now + 5
            )
        )
        dao.upsertTracks(starterTracks)

        val p1 = PlaylistEntity(
            id = "pl_night_trip",
            name = "Midnight Aurora",
            description = "Hypnotic electronic & cosmic trance cuts",
            artworkResName = "img_cover_cosmic",
            createdAt = now
        )
        val p2 = PlaylistEntity(
            id = "pl_deep_focus",
            name = "Prism Drift",
            description = "Ambient textures and warm sub-bass grooves",
            artworkResName = "img_cover_zen",
            createdAt = now + 10
        )
        dao.upsertPlaylist(p1)
        dao.upsertPlaylist(p2)
        listOf("track_cosmic_drift", "track_liquid_prism", "track_velvet_supernova").forEach { id ->
            dao.addTrackToPlaylist(PlaylistTrackCrossRef(p1.id, id))
        }
        listOf("track_lotus_horizon", "track_subterranean_echo", "track_electric_mirage").forEach { id ->
            dao.addTrackToPlaylist(PlaylistTrackCrossRef(p2.id, id))
        }
    }

    suspend fun addImportedTrack(
        title: String,
        artist: String,
        uriString: String,
        durationMs: Long
    ): PlayableTrack {
        val covers = listOf("img_cover_cosmic", "img_cover_acid", "img_cover_zen")
        val entity = TrackEntity(
            id = "import_${UUID.randomUUID().toString().take(8)}",
            title = title.ifBlank { "Imported Audio" },
            artist = artist.ifBlank { "Local Library" },
            album = "On Device",
            durationMs = durationMs.coerceAtLeast(1000L),
            artworkResName = covers.random(),
            sourceType = TrackSourceType.LOCAL_IMPORT.name,
            sourceUri = uriString,
            isOfflineAvailable = true,
            createdAt = System.currentTimeMillis()
        )
        dao.upsertTrack(entity)
        return entity.toPlayable()
    }

    suspend fun addStreamTrack(
        title: String,
        artist: String,
        streamUrl: String,
        artworkUrl: String? = null,
        durationMs: Long = 0L,
        customId: String? = null,
        album: String = "Streaming"
    ): PlayableTrack {
        val covers = listOf("img_cover_acid", "img_cover_cosmic", "img_cover_zen")
        val entity = TrackEntity(
            id = customId ?: "stream_${UUID.randomUUID().toString().take(8)}",
            title = title.trim().ifBlank { "Custom Stream" },
            artist = artist.trim().ifBlank { "Live Audio Stream" },
            album = album.ifBlank { "Streaming" },
            durationMs = durationMs.coerceAtLeast(0L),
            artworkResName = artworkUrl?.takeIf { it.startsWith("https://") } ?: covers.random(),
            sourceType = TrackSourceType.STREAM_URL.name,
            sourceUri = streamUrl.trim(),
            isOfflineAvailable = false,
            createdAt = System.currentTimeMillis()
        )
        dao.upsertTrack(entity)
        return entity.toPlayable()
    }

    suspend fun toggleOfflineForStudioTrack(track: PlayableTrack): Boolean {
        val newState = !track.isOfflineAvailable
        dao.updateOfflineState(track.id, newState, track.localCachePath)
        return newState
    }

    suspend fun downloadStreamForOffline(
        track: PlayableTrack,
        onProgress: (Float) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder().url(track.sourceUri).build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("HTTP ${response.code}"))
                }
                val body = response.body ?: return@withContext Result.failure(IllegalStateException("Empty body"))
                val totalBytes = body.contentLength()
                val ext = when {
                    track.sourceUri.endsWith(".ogg", ignoreCase = true) -> "ogg"
                    track.sourceUri.endsWith(".wav", ignoreCase = true) -> "wav"
                    track.sourceUri.endsWith(".m4a", ignoreCase = true) -> "m4a"
                    else -> "mp3"
                }
                val target = File(offlineDir, "${track.id}.$ext")
                body.byteStream().use { input ->
                    target.outputStream().use { output ->
                        val buffer = ByteArray(8192)
                        var bytesRead: Int
                        var copied = 0L
                        while (input.read(buffer).also { bytesRead = it } != -1) {
                            output.write(buffer, 0, bytesRead)
                            copied += bytesRead
                            if (totalBytes > 0) {
                                onProgress((copied.toFloat() / totalBytes).coerceIn(0f, 1f))
                            }
                        }
                    }
                }
                onProgress(1f)
                dao.updateOfflineState(track.id, true, target.absolutePath)
                Result.success(target.absolutePath)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun removeOfflineCache(track: PlayableTrack) = withContext(Dispatchers.IO) {
        track.localCachePath?.let { path ->
            runCatching { File(path).delete() }
        }
        dao.updateOfflineState(track.id, false, null)
    }

    suspend fun createPlaylist(name: String, description: String): PlaylistEntity {
        val covers = listOf("img_cover_cosmic", "img_cover_acid", "img_cover_zen")
        val entity = PlaylistEntity(
            id = "pl_${UUID.randomUUID().toString().take(8)}",
            name = name.trim(),
            description = description.trim().ifBlank { "Curated ChromaPulse mix" },
            artworkResName = covers.random(),
            createdAt = System.currentTimeMillis()
        )
        dao.upsertPlaylist(entity)
        return entity
    }

    suspend fun deletePlaylist(playlistId: String) {
        dao.clearPlaylistTracks(playlistId)
        dao.deletePlaylistById(playlistId)
    }

    suspend fun addTrackToPlaylist(playlistId: String, trackId: String) {
        dao.addTrackToPlaylist(PlaylistTrackCrossRef(playlistId, trackId))
    }

    suspend fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        dao.removeTrackFromPlaylist(playlistId, trackId)
    }

    suspend fun deleteTrack(track: PlayableTrack) {
        track.localCachePath?.let { path -> runCatching { File(path).delete() } }
        dao.removeTrackFromAllPlaylists(track.id)
        dao.deleteTrackById(track.id)
    }

    suspend fun saveCustomEqPreset(name: String, settings: EqualizerSettings): EqPreset {
        val id = "eq_${UUID.randomUUID().toString().take(8)}"
        val entity = CustomEqPresetEntity(
            id = id,
            name = name.trim(),
            gainsCsv = settings.gainsDb.joinToString(","),
            bassBoostPercent = settings.bassBoostPercent,
            reverbPercent = settings.reverbPercent,
            preampDb = settings.preampDb
        )
        dao.upsertCustomEqPreset(entity)
        return EqPreset(
            id = id,
            name = entity.name,
            description = "Custom profile",
            gainsDb = settings.gainsDb,
            bassBoostPercent = settings.bassBoostPercent,
            reverbPercent = settings.reverbPercent,
            preampDb = settings.preampDb,
            isCustom = true
        )
    }

    suspend fun deleteCustomEqPreset(presetId: String) {
        dao.deleteCustomEqPreset(presetId)
    }

    private fun TrackEntity.toPlayable(): PlayableTrack {
        val type = TrackSourceType.entries.firstOrNull { it.name == sourceType }
            ?: TrackSourceType.STUDIO_SYNTH
        return PlayableTrack(
            id = id,
            title = title,
            artist = artist,
            album = album,
            durationMs = durationMs,
            artworkResName = artworkResName,
            sourceType = type,
            sourceUri = sourceUri,
            synthKey = synthKey,
            isOfflineAvailable = isOfflineAvailable,
            localCachePath = localCachePath
        )
    }

    companion object {
        private val KEY_EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        private val KEY_EQ_GAINS = stringPreferencesKey("eq_gains_csv")
        private val KEY_EQ_PREAMP = floatPreferencesKey("eq_preamp_db")
        private val KEY_EQ_BASS = floatPreferencesKey("eq_bass_boost")
        private val KEY_EQ_REVERB = floatPreferencesKey("eq_reverb")
        private val KEY_EQ_PRESET = stringPreferencesKey("eq_active_preset")
        private val KEY_VISUALIZER_MODE = stringPreferencesKey("visualizer_mode")
    }
}
