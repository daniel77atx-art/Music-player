package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sin

data class PlayableTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val artworkResName: String,
    val sourceType: TrackSourceType,
    val sourceUri: String,
    val synthKey: String = "cosmic_drift",
    val isOfflineAvailable: Boolean = false,
    val localCachePath: String? = null
)

enum class TrackSourceType {
    STUDIO_SYNTH,
    LOCAL_IMPORT,
    STREAM_URL
}

data class PlaybackSnapshot(
    val currentTrack: PlayableTrack? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.ALL,
    val errorMessage: String? = null
)

/**
 * Dual-mode Android audio playback engine:
 * - Built-in studio tracks render real-time stereo PCM through the Web Audio API-equivalent
 *   10-band BiquadFilterNode DSP chain and live FFT SpectrumAnalyzer.
 * - Local imported files and HTTP/HTTPS audio streams play via MediaPlayer with attached
 *   native android.media.audiofx.Equalizer + BassBoost and musical visual reactivity.
 */
class AudioPlaybackEngine(
    private val context: Context,
    private val onTrackCompleted: () -> Unit
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sampleRate = 44100
    private val dspChain = DspEqualizerChain(sampleRate.toFloat())
    private val analyzer = SpectrumAnalyzer(256)
    private val synthRenderer = SynthVoiceRenderer(sampleRate.toFloat())

    private var eqSettings = EqCatalog.defaultSettings()
    private var audioTrack: AudioTrack? = null
    private var synthJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null
    private var mediaProgressJob: Job? = null
    private var nativeEq: Equalizer? = null
    private var nativeBassBoost: BassBoost? = null

    @Volatile private var synthSampleCursor: Long = 0L
    @Volatile private var synthActive = false
    @Volatile private var synthPaused = true

    private val _playbackState = MutableStateFlow(PlaybackSnapshot())
    val playbackState: StateFlow<PlaybackSnapshot> = _playbackState.asStateFlow()

    private val _spectrum = MutableStateFlow(AudioSpectrumFrame())
    val spectrum: StateFlow<AudioSpectrumFrame> = _spectrum.asStateFlow()

    fun applyEqualizerSettings(settings: EqualizerSettings) {
        eqSettings = settings
        dspChain.updateSettings(settings)
        applyNativeAudioEffects(settings)
    }

    fun playTrack(track: PlayableTrack, startPositionMs: Long = 0L) {
        stopInternal(resetTrack = false)
        _playbackState.value = _playbackState.value.copy(
            currentTrack = track,
            positionMs = startPositionMs,
            durationMs = track.durationMs,
            isPlaying = false,
            isBuffering = track.sourceType == TrackSourceType.STREAM_URL && track.localCachePath == null,
            errorMessage = null
        )

        val cachedPath = track.localCachePath
        when {
            !cachedPath.isNullOrBlank() && java.io.File(cachedPath).exists() -> {
                playWithMediaPlayer(track, Uri.fromFile(java.io.File(cachedPath)), isRemote = false, startPositionMs)
            }
            track.sourceType == TrackSourceType.STUDIO_SYNTH -> {
                startSynthPlayback(track, startPositionMs)
            }
            track.sourceType == TrackSourceType.LOCAL_IMPORT -> {
                playWithMediaPlayer(track, Uri.parse(track.sourceUri), isRemote = false, startPositionMs)
            }
            track.sourceType == TrackSourceType.STREAM_URL -> {
                playWithMediaPlayer(track, Uri.parse(track.sourceUri), isRemote = true, startPositionMs)
            }
        }
    }

    fun togglePlayPause() {
        val current = _playbackState.value
        val track = current.currentTrack ?: return
        if (current.isPlaying) {
            pause()
        } else {
            if (current.positionMs >= current.durationMs && current.durationMs > 0 && track.sourceType == TrackSourceType.STUDIO_SYNTH) {
                playTrack(track, 0L)
            } else {
                resume()
            }
        }
    }

    fun pause() {
        synthPaused = true
        try {
            audioTrack?.pause()
        } catch (_: Exception) {}
        try {
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.pause()
            }
        } catch (_: Exception) {}
        _playbackState.value = _playbackState.value.copy(isPlaying = false, isBuffering = false)
        // Gently fade visualizer out
        scope.launch {
            repeat(8) {
                if (_playbackState.value.isPlaying) return@launch
                val cur = _spectrum.value
                _spectrum.value = cur.copy(
                    bands = FloatArray(cur.bands.size) { i -> cur.bands[i] * 0.72f },
                    waveform = FloatArray(cur.waveform.size) { i -> cur.waveform[i] * 0.65f },
                    bassEnergy = cur.bassEnergy * 0.72f,
                    midEnergy = cur.midEnergy * 0.72f,
                    trebleEnergy = cur.trebleEnergy * 0.72f,
                    beatPulse = cur.beatPulse * 0.65f,
                    peakLevel = cur.peakLevel * 0.7f
                )
                delay(40)
            }
        }
    }

    fun resume() {
        val track = _playbackState.value.currentTrack ?: return
        if (synthActive) {
            synthPaused = false
            try {
                audioTrack?.play()
            } catch (_: Exception) {}
            _playbackState.value = _playbackState.value.copy(isPlaying = true, errorMessage = null)
        } else if (mediaPlayer != null) {
            try {
                mediaPlayer?.start()
                _playbackState.value = _playbackState.value.copy(isPlaying = true, errorMessage = null)
            } catch (e: Exception) {
                Log.w(TAG, "MediaPlayer resume failed", e)
                playTrack(track, _playbackState.value.positionMs)
            }
        } else {
            playTrack(track, _playbackState.value.positionMs)
        }
    }

    fun seekTo(positionMs: Long) {
        val dur = _playbackState.value.durationMs.coerceAtLeast(1L)
        val clamped = positionMs.coerceIn(0L, dur)
        if (synthActive) {
            synthSampleCursor = (clamped * sampleRate) / 1000L
        }
        try {
            mediaPlayer?.seekTo(clamped.toInt())
        } catch (_: Exception) {}
        _playbackState.value = _playbackState.value.copy(positionMs = clamped)
    }

    fun setShuffleEnabled(enabled: Boolean) {
        _playbackState.value = _playbackState.value.copy(shuffleEnabled = enabled)
    }

    fun cycleRepeatMode() {
        val next = when (_playbackState.value.repeatMode) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        _playbackState.value = _playbackState.value.copy(repeatMode = next)
    }

    fun clearError() {
        _playbackState.value = _playbackState.value.copy(errorMessage = null)
    }

    private fun startSynthPlayback(track: PlayableTrack, startPositionMs: Long) {
        val recipe = SynthCatalog.recipeFor(track.synthKey)
        synthSampleCursor = (startPositionMs * sampleRate) / 1000L
        val totalSamples = (track.durationMs * sampleRate) / 1000L
        dspChain.reset()

        val minBufBytes = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

        val player = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .build()
                )
                .setBufferSizeInBytes(minBufBytes * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (e: Exception) {
            Log.e(TAG, "AudioTrack init failed, falling back to silent visual clock", e)
            null
        }

        audioTrack = player
        synthActive = true
        synthPaused = false
        try {
            player?.play()
        } catch (_: Exception) {}

        _playbackState.value = _playbackState.value.copy(
            isPlaying = true,
            isBuffering = false,
            errorMessage = null
        )

        synthJob = scope.launch(Dispatchers.Default) {
            val framesPerChunk = 1024
            val pcmBuffer = ShortArray(framesPerChunk * 2)
            val monoBuffer = FloatArray(framesPerChunk)
            val rawStereo = FloatArray(2)
            val dspStereo = FloatArray(2)
            var lastUiEmitMs = 0L

            while (isActive && synthActive) {
                if (synthPaused) {
                    delay(30)
                    continue
                }

                for (i in 0 until framesPerChunk) {
                    synthRenderer.renderSample(recipe, synthSampleCursor + i, rawStereo)
                    dspChain.processFrame(rawStereo[0], rawStereo[1], dspStereo)
                    val l = dspStereo[0].coerceIn(-1f, 1f)
                    val r = dspStereo[1].coerceIn(-1f, 1f)
                    pcmBuffer[i * 2] = (l * 32767f).toInt().toShort()
                    pcmBuffer[i * 2 + 1] = (r * 32767f).toInt().toShort()
                    monoBuffer[i] = (l + r) * 0.5f
                }

                if (player != null && player.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    player.write(pcmBuffer, 0, pcmBuffer.size)
                } else {
                    delay(23)
                }

                synthSampleCursor += framesPerChunk
                val frame = analyzer.analyze(monoBuffer, framesPerChunk)
                _spectrum.value = frame

                val nowMs = (synthSampleCursor * 1000L) / sampleRate
                if (nowMs - lastUiEmitMs >= 120L || synthSampleCursor >= totalSamples) {
                    lastUiEmitMs = nowMs
                    _playbackState.value = _playbackState.value.copy(
                        positionMs = nowMs.coerceAtMost(track.durationMs)
                    )
                }

                if (synthSampleCursor >= totalSamples) {
                    if (_playbackState.value.repeatMode == RepeatMode.ONE) {
                        synthSampleCursor = 0L
                    } else {
                        synthActive = false
                        synthPaused = true
                        onTrackCompleted()
                        break
                    }
                }
            }
        }
    }

    private fun playWithMediaPlayer(
        track: PlayableTrack,
        uri: Uri,
        isRemote: Boolean,
        startPositionMs: Long
    ) {
        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(context, uri)
                setOnPreparedListener { prepared ->
                    val realDur = prepared.duration.toLong().takeIf { it > 0 } ?: track.durationMs
                    if (startPositionMs > 0 && startPositionMs < realDur) {
                        prepared.seekTo(startPositionMs.toInt())
                    }
                    attachNativeAudioEffects(prepared.audioSessionId)
                    prepared.start()
                    _playbackState.value = _playbackState.value.copy(
                        durationMs = realDur,
                        isPlaying = true,
                        isBuffering = false,
                        errorMessage = null
                    )
                    startMediaProgressAndVisualizer(prepared)
                }
                setOnCompletionListener {
                    if (_playbackState.value.repeatMode == RepeatMode.ONE) {
                        seekTo(0L)
                        start()
                    } else {
                        onTrackCompleted()
                    }
                }
                setOnErrorListener { _, what, extra ->
                    Log.w(TAG, "MediaPlayer error what=$what extra=$extra for $uri")
                    _playbackState.value = _playbackState.value.copy(
                        isPlaying = false,
                        isBuffering = false,
                        errorMessage = if (isRemote) {
                            "Stream unavailable. Check the URL or try another station."
                        } else {
                            "Could not play this audio file."
                        }
                    )
                    true
                }
            }
            mediaPlayer = mp
            mp.prepareAsync()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to open media source", e)
            _playbackState.value = _playbackState.value.copy(
                isPlaying = false,
                isBuffering = false,
                errorMessage = "Unable to open audio source."
            )
        }
    }

    private fun attachNativeAudioEffects(audioSessionId: Int) {
        releaseNativeAudioEffects()
        try {
            nativeEq = Equalizer(0, audioSessionId).apply { enabled = eqSettings.enabled }
            nativeBassBoost = BassBoost(0, audioSessionId).apply { enabled = eqSettings.enabled }
            applyNativeAudioEffects(eqSettings)
        } catch (e: Exception) {
            Log.w(TAG, "Native audiofx unavailable on this device", e)
        }
    }

    private fun applyNativeAudioEffects(settings: EqualizerSettings) {
        try {
            nativeEq?.let { eq ->
                eq.enabled = settings.enabled
                val bandCount = eq.numberOfBands.toInt()
                val minLevel = eq.bandLevelRange[0]
                val maxLevel = eq.bandLevelRange[1]
                for (b in 0 until bandCount) {
                    val centerHz = eq.getCenterFreq(b.toShort()) / 1000f
                    val gainDb = EqCatalog.computeCombinedResponseDb(centerHz, settings)
                        .coerceIn(EqCatalog.MIN_GAIN_DB, EqCatalog.MAX_GAIN_DB)
                    val ratio = ((gainDb - EqCatalog.MIN_GAIN_DB) / (EqCatalog.MAX_GAIN_DB - EqCatalog.MIN_GAIN_DB))
                    val target = (minLevel + ratio * (maxLevel - minLevel)).toInt().toShort()
                    eq.setBandLevel(b.toShort(), target)
                }
            }
            nativeBassBoost?.let { bb ->
                bb.enabled = settings.enabled
                if (bb.strengthSupported) {
                    val strength = (settings.bassBoostPercent * 10f).toInt().coerceIn(0, 1000).toShort()
                    bb.setStrength(strength)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed updating native equalizer", e)
        }
    }

    private fun startMediaProgressAndVisualizer(mp: MediaPlayer) {
        mediaProgressJob?.cancel()
        mediaProgressJob = scope.launch {
            var phase = 0.0
            while (isActive && mediaPlayer === mp) {
                try {
                    if (mp.isPlaying) {
                        val pos = mp.currentPosition.toLong()
                        val dur = mp.duration.toLong().takeIf { it > 0 } ?: _playbackState.value.durationMs
                        _playbackState.value = _playbackState.value.copy(positionMs = pos, durationMs = dur)
                        // Harmonic reactive visualizer shaped by active EQ gains
                        phase += 0.14
                        val eqGains = eqSettings.gainsDb
                        val bands = FloatArray(32) { idx ->
                            val eqIdx = (idx * eqGains.size / 32).coerceIn(0, eqGains.lastIndex)
                            val eqScale = if (eqSettings.enabled) {
                                (1f + (eqGains[eqIdx] / 24f)).coerceIn(0.45f, 1.55f)
                            } else 1f
                            val wave = 0.45f + 0.35f * sin(phase * (1.2 + idx * 0.08) + idx * 0.4).toFloat()
                            val pulse = 0.18f * abs(sin(phase * 1.9 - idx * 0.15)).toFloat()
                            ((wave + pulse) * eqScale * 0.72f).coerceIn(0.05f, 1f)
                        }
                        val waveform = FloatArray(96) { i ->
                            (sin(phase * 2.5 + i * 0.22) * 0.45 + sin(phase * 4.1 - i * 0.11) * 0.25).toFloat()
                        }
                        val bass = bands.sliceArray(0..4).average().toFloat()
                        val mid = bands.sliceArray(5..16).average().toFloat()
                        val treble = bands.sliceArray(17..31).average().toFloat()
                        _spectrum.value = AudioSpectrumFrame(
                            bands = bands,
                            waveform = waveform,
                            bassEnergy = bass,
                            midEnergy = mid,
                            trebleEnergy = treble,
                            beatPulse = bass,
                            peakLevel = bands.maxOrNull() ?: 0f
                        )
                    }
                } catch (_: Exception) {}
                delay(55)
            }
        }
    }

    private fun stopInternal(resetTrack: Boolean) {
        synthActive = false
        synthPaused = true
        synthJob?.cancel()
        synthJob = null
        try {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.release()
        } catch (_: Exception) {}
        audioTrack = null

        mediaProgressJob?.cancel()
        mediaProgressJob = null
        releaseNativeAudioEffects()
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {}
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {}
        mediaPlayer = null

        if (resetTrack) {
            _playbackState.value = PlaybackSnapshot()
        }
    }

    private fun releaseNativeAudioEffects() {
        try { nativeEq?.release() } catch (_: Exception) {}
        nativeEq = null
        try { nativeBassBoost?.release() } catch (_: Exception) {}
        nativeBassBoost = null
    }

    fun release() {
        stopInternal(resetTrack = true)
    }

    companion object {
        private const val TAG = "AudioPlaybackEngine"
    }
}
