package com.example.audio

/**
 * Defines the 10-band Web Audio API-style frequency equalizer topology,
 * built-in sound profiles, and live spectrum frame data.
 */
data class EqBand(
    val index: Int,
    val frequencyHz: Float,
    val label: String,
    val filterType: BiquadFilterType,
    val q: Float
)

enum class BiquadFilterType {
    LOW_SHELF,
    PEAKING,
    HIGH_SHELF
}

data class EqPreset(
    val id: String,
    val name: String,
    val description: String,
    val gainsDb: List<Float>,
    val bassBoostPercent: Float = 0f,
    val reverbPercent: Float = 0f,
    val preampDb: Float = 0f,
    val isCustom: Boolean = false
)

data class EqualizerSettings(
    val enabled: Boolean = true,
    val gainsDb: List<Float> = List(EqCatalog.bands.size) { 0f },
    val preampDb: Float = 0f,
    val bassBoostPercent: Float = 20f,
    val reverbPercent: Float = 15f,
    val activePresetName: String = "Psychedelic"
)

enum class VisualizerMode(val displayName: String) {
    KALEIDOSCOPE("Kaleidoscope"),
    LIQUID_AURORA("Aurora"),
    RADIAL_SPECTRUM("Radial"),
    OSCILLOSCOPE("Wave")
}

enum class RepeatMode {
    OFF,
    ALL,
    ONE
}

data class AudioSpectrumFrame(
    val bands: FloatArray = FloatArray(32) { 0f },
    val waveform: FloatArray = FloatArray(96) { 0f },
    val bassEnergy: Float = 0f,
    val midEnergy: Float = 0f,
    val trebleEnergy: Float = 0f,
    val beatPulse: Float = 0f,
    val peakLevel: Float = 0f
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AudioSpectrumFrame) return false
        return bassEnergy == other.bassEnergy &&
            midEnergy == other.midEnergy &&
            trebleEnergy == other.trebleEnergy &&
            beatPulse == other.beatPulse &&
            peakLevel == other.peakLevel &&
            bands.contentEquals(other.bands) &&
            waveform.contentEquals(other.waveform)
    }

    override fun hashCode(): Int {
        var result = bands.contentHashCode()
        result = 31 * result + waveform.contentHashCode()
        result = 31 * result + bassEnergy.hashCode()
        result = 31 * result + midEnergy.hashCode()
        result = 31 * result + trebleEnergy.hashCode()
        result = 31 * result + beatPulse.hashCode()
        result = 31 * result + peakLevel.hashCode()
        return result
    }
}

object EqCatalog {
    const val MIN_GAIN_DB = -12f
    const val MAX_GAIN_DB = 12f
    const val MIN_PREAMP_DB = -6f
    const val MAX_PREAMP_DB = 6f

    val bands: List<EqBand> = listOf(
        EqBand(0, 31.25f, "31", BiquadFilterType.LOW_SHELF, 0.707f),
        EqBand(1, 62.5f, "62", BiquadFilterType.PEAKING, 1.4f),
        EqBand(2, 125f, "125", BiquadFilterType.PEAKING, 1.4f),
        EqBand(3, 250f, "250", BiquadFilterType.PEAKING, 1.4f),
        EqBand(4, 500f, "500", BiquadFilterType.PEAKING, 1.4f),
        EqBand(5, 1000f, "1K", BiquadFilterType.PEAKING, 1.4f),
        EqBand(6, 2000f, "2K", BiquadFilterType.PEAKING, 1.4f),
        EqBand(7, 4000f, "4K", BiquadFilterType.PEAKING, 1.4f),
        EqBand(8, 8000f, "8K", BiquadFilterType.PEAKING, 1.4f),
        EqBand(9, 16000f, "16K", BiquadFilterType.HIGH_SHELF, 0.707f)
    )

    val builtInPresets: List<EqPreset> = listOf(
        EqPreset(
            id = "flat",
            name = "Flat",
            description = "Transparent reference response",
            gainsDb = listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f),
            bassBoostPercent = 0f,
            reverbPercent = 0f
        ),
        EqPreset(
            id = "psychedelic",
            name = "Psychedelic",
            description = "Lush sub-bass, airy highs & space",
            gainsDb = listOf(4.5f, 5f, 2f, -1f, -2f, 0.5f, 2.5f, 4f, 5.5f, 6f),
            bassBoostPercent = 30f,
            reverbPercent = 40f
        ),
        EqPreset(
            id = "bass_boost",
            name = "Bass Boost",
            description = "Deep punchy sub & low-end thump",
            gainsDb = listOf(8f, 7.5f, 5.5f, 2.5f, 0f, -1f, -0.5f, 0.5f, 1f, 1f),
            bassBoostPercent = 70f,
            reverbPercent = 8f,
            preampDb = -1.5f
        ),
        EqPreset(
            id = "rock",
            name = "Rock",
            description = "Driven guitars & crisp drum snap",
            gainsDb = listOf(5f, 4f, 2.5f, 0.5f, -1.5f, -1f, 2f, 4f, 5f, 4.5f),
            bassBoostPercent = 25f,
            reverbPercent = 12f
        ),
        EqPreset(
            id = "electronic",
            name = "Electronic",
            description = "Club sub energy & shimmering synths",
            gainsDb = listOf(6.5f, 6f, 3f, 0f, -2f, 1.5f, 3f, 4.5f, 6f, 5.5f),
            bassBoostPercent = 55f,
            reverbPercent = 25f,
            preampDb = -1f
        ),
        EqPreset(
            id = "vocal",
            name = "Vocal",
            description = "Forward warmth & vocal presence",
            gainsDb = listOf(-2f, -1f, 0f, 2f, 4f, 5f, 4f, 2f, 0f, -1f),
            bassBoostPercent = 0f,
            reverbPercent = 10f
        ),
        EqPreset(
            id = "acoustic",
            name = "Acoustic",
            description = "Natural body & plucked sparkle",
            gainsDb = listOf(2f, 2f, 1f, 0.5f, 1f, 1.5f, 2.5f, 3.5f, 3f, 2f),
            bassBoostPercent = 10f,
            reverbPercent = 18f
        ),
        EqPreset(
            id = "treble_boost",
            name = "Treble Boost",
            description = "Crystal brilliance & airiness",
            gainsDb = listOf(-1f, -1f, 0f, 0f, 0.5f, 1.5f, 3.5f, 5.5f, 7f, 8f),
            bassBoostPercent = 0f,
            reverbPercent = 15f
        ),
        EqPreset(
            id = "deep_club",
            name = "Deep Club",
            description = "Dark festival warehouse resonance",
            gainsDb = listOf(7.5f, 6.5f, 4f, 1f, -2.5f, -2f, 0.5f, 2.5f, 4f, 3f),
            bassBoostPercent = 65f,
            reverbPercent = 35f,
            preampDb = -1.5f
        ),
        EqPreset(
            id = "late_night",
            name = "Late Night",
            description = "Warm low-volume dynamic balance",
            gainsDb = listOf(3.5f, 3f, 1.5f, 0f, -0.5f, 0f, 1f, 2f, 2.5f, 2f),
            bassBoostPercent = 20f,
            reverbPercent = 22f
        )
    )

    fun defaultSettings(): EqualizerSettings {
        val preset = builtInPresets.first { it.id == "psychedelic" }
        return EqualizerSettings(
            enabled = true,
            gainsDb = preset.gainsDb,
            preampDb = preset.preampDb,
            bassBoostPercent = preset.bassBoostPercent,
            reverbPercent = preset.reverbPercent,
            activePresetName = preset.name
        )
    }

    /**
     * Exact Web Audio API / Audio EQ Cookbook magnitude response (in dB)
     * for rendering the real-time combined frequency curve.
     */
    fun computeCombinedResponseDb(
        frequencyHz: Float,
        settings: EqualizerSettings,
        sampleRate: Float = 44100f
    ): Float {
        if (!settings.enabled) return 0f
        var totalDb = settings.preampDb
        val omega = 2.0 * Math.PI * frequencyHz / sampleRate
        val cosW = Math.cos(omega)
        val sinW = Math.sin(omega)
        val cos2W = Math.cos(2.0 * omega)
        val sin2W = Math.sin(2.0 * omega)

        bands.forEachIndexed { i, band ->
            val gainDb = settings.gainsDb.getOrElse(i) { 0f }
            if (kotlin.math.abs(gainDb) > 0.01f) {
                val c = BiquadFilter.computeCoefficients(
                    type = band.filterType,
                    frequencyHz = band.frequencyHz,
                    sampleRate = sampleRate,
                    q = band.q,
                    gainDb = gainDb
                )
                totalDb += c.magnitudeDb(cosW, sinW, cos2W, sin2W)
            }
        }

        // Include Bass Boost low-shelf contribution around 85 Hz
        val bassDb = (settings.bassBoostPercent / 100f) * 6.0f
        if (bassDb > 0.05f) {
            val bassC = BiquadFilter.computeCoefficients(
                type = BiquadFilterType.LOW_SHELF,
                frequencyHz = 85f,
                sampleRate = sampleRate,
                q = 0.707f,
                gainDb = bassDb
            )
            totalDb += bassC.magnitudeDb(cosW, sinW, cos2W, sin2W)
        }
        return totalDb.coerceIn(-18f, 18f)
    }
}
