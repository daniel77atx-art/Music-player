package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class OnlineTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val durationMs: Long,
    val streamUrl: String,
    val artworkUrl: String?,
    val isLiveRadio: Boolean = false
)

/**
 * Fetches real online playable music previews using the public iTunes Search API
 * (no API key required) plus curated HTTPS live internet radio stations.
 */
class OnlineMusicService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    val curatedGenres: List<String> = listOf(
        "Psychedelic",
        "Electronic",
        "Synthwave",
        "Ambient",
        "Lo-Fi",
        "Indie Rock",
        "Deep House"
    )

    val liveRadioStations: List<OnlineTrack> = listOf(
        OnlineTrack(
            id = "radio_groove_salad",
            title = "Groove Salad",
            artist = "SomaFM • Downtempo & Ambient",
            album = "Live Internet Radio",
            genre = "Ambient",
            durationMs = 0L,
            streamUrl = "https://ice1.somafm.com/groovesalad-128-mp3",
            artworkUrl = null,
            isLiveRadio = true
        ),
        OnlineTrack(
            id = "radio_deep_space",
            title = "Deep Space One",
            artist = "SomaFM • Cosmic Space Music",
            album = "Live Internet Radio",
            genre = "Psychedelic",
            durationMs = 0L,
            streamUrl = "https://ice1.somafm.com/deepspaceone-128-mp3",
            artworkUrl = null,
            isLiveRadio = true
        ),
        OnlineTrack(
            id = "radio_drone_zone",
            title = "Drone Zone",
            artist = "SomaFM • Atmospheric Chill",
            album = "Live Internet Radio",
            genre = "Ambient",
            durationMs = 0L,
            streamUrl = "https://ice1.somafm.com/dronezone-128-mp3",
            artworkUrl = null,
            isLiveRadio = true
        ),
        OnlineTrack(
            id = "radio_synphaera",
            title = "Synphaera Radio",
            artist = "SomaFM • Space Electronic",
            album = "Live Internet Radio",
            genre = "Electronic",
            durationMs = 0L,
            streamUrl = "https://ice1.somafm.com/synphaera-128-mp3",
            artworkUrl = null,
            isLiveRadio = true
        ),
        OnlineTrack(
            id = "radio_defcon",
            title = "DEF CON Radio",
            artist = "SomaFM • Cyber Electronic",
            album = "Live Internet Radio",
            genre = "Electronic",
            durationMs = 0L,
            streamUrl = "https://ice1.somafm.com/defcon-128-mp3",
            artworkUrl = null,
            isLiveRadio = true
        )
    )

    suspend fun searchTracks(query: String, limit: Int = 24): Result<List<OnlineTrack>> =
        withContext(Dispatchers.IO) {
            try {
                val clean = query.trim().ifBlank { "psychedelic electronic" }
                val encoded = URLEncoder.encode(clean, "UTF-8")
                val url = "https://itunes.apple.com/search?term=$encoded&media=music&entity=song&limit=$limit"
                val request = Request.Builder()
                    .url(url)
                    .header("Accept", "application/json")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(
                            IllegalStateException("Online catalog returned HTTP ${response.code}")
                        )
                    }
                    val body = response.body?.string().orEmpty()
                    val json = JSONObject(body)
                    val results = json.optJSONArray("results")
                    val tracks = mutableListOf<OnlineTrack>()
                    if (results != null) {
                        for (i in 0 until results.length()) {
                            val obj = results.optJSONObject(i) ?: continue
                            val previewUrl = obj.optString("previewUrl", "")
                            if (previewUrl.isBlank()) continue
                            val trackId = obj.optLong("trackId", 0L)
                            val title = obj.optString("trackName", "Unknown Track")
                            val artist = obj.optString("artistName", "Unknown Artist")
                            val album = obj.optString("collectionName", "Single")
                            val genre = obj.optString("primaryGenreName", "Music")
                            val rawDur = obj.optLong("trackTimeMillis", 30_000L)
                            // Previews are ~30 seconds
                            val art100 = obj.optString("artworkUrl100", "")
                            val art600 = art100.replace("100x100bb", "600x600bb")
                                .takeIf { it.startsWith("https://") }
                            tracks.add(
                                OnlineTrack(
                                    id = "online_$trackId",
                                    title = title,
                                    artist = artist,
                                    album = album,
                                    genre = genre,
                                    durationMs = if (rawDur > 0) 30_000L else 30_000L,
                                    streamUrl = previewUrl,
                                    artworkUrl = art600,
                                    isLiveRadio = false
                                )
                            )
                        }
                    }
                    Result.success(tracks)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}
