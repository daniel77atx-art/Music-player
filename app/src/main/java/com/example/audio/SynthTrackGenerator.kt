package com.example.audio

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Real-time procedural stereo music synthesizer powering ChromaPulse's built-in
 * offline studio tracks so playback, EQ filtering, and psychedelic FFT visualizers
 * work instantaneously with rich musical textures.
 */
data class SynthRecipe(
    val id: String,
    val bpm: Float,
    val baseMidi: Int,
    val scaleIntervals: List<Int>,
    val chordOffsets: List<List<Int>>,
    val style: SynthStyle,
    val seed: Int
)

enum class SynthStyle {
    COSMIC_TRANCE,
    ACID_HOUSE,
    NEON_LOTUS_AMBIENT,
    PSYCH_ROCK,
    VAPOR_SYNTH,
    DUB_PULSE
}

object SynthCatalog {
    val recipes: Map<String, SynthRecipe> = mapOf(
        "cosmic_drift" to SynthRecipe(
            id = "cosmic_drift",
            bpm = 122f,
            baseMidi = 45, // A2
            scaleIntervals = listOf(0, 3, 5, 7, 10, 12, 15, 19),
            chordOffsets = listOf(
                listOf(0, 7, 12, 15),
                listOf(-4, 3, 8, 12),
                listOf(-2, 5, 10, 14),
                listOf(-5, 2, 7, 10)
            ),
            style = SynthStyle.COSMIC_TRANCE,
            seed = 11
        ),
        "liquid_prism" to SynthRecipe(
            id = "liquid_prism",
            bpm = 128f,
            baseMidi = 41, // F2
            scaleIntervals = listOf(0, 2, 3, 7, 10, 12, 14, 15),
            chordOffsets = listOf(
                listOf(0, 7, 10, 15),
                listOf(3, 10, 14, 17),
                listOf(-2, 5, 8, 12),
                listOf(5, 12, 15, 19)
            ),
            style = SynthStyle.ACID_HOUSE,
            seed = 23
        ),
        "lotus_horizon" to SynthRecipe(
            id = "lotus_horizon",
            bpm = 84f,
            baseMidi = 48, // C3
            scaleIntervals = listOf(0, 2, 4, 7, 9, 12, 14, 16),
            chordOffsets = listOf(
                listOf(0, 7, 12, 16),
                listOf(5, 9, 12, 16),
                listOf(9, 12, 16, 19),
                listOf(7, 11, 14, 19)
            ),
            style = SynthStyle.NEON_LOTUS_AMBIENT,
            seed = 37
        ),
        "electric_mirage" to SynthRecipe(
            id = "electric_mirage",
            bpm = 112f,
            baseMidi = 40, // E2
            scaleIntervals = listOf(0, 3, 5, 6, 7, 10, 12, 15),
            chordOffsets = listOf(
                listOf(0, 7, 12, 15),
                listOf(3, 10, 15, 19),
                listOf(5, 12, 17, 20),
                listOf(7, 14, 19, 22)
            ),
            style = SynthStyle.PSYCH_ROCK,
            seed = 49
        ),
        "velvet_supernova" to SynthRecipe(
            id = "velvet_supernova",
            bpm = 100f,
            baseMidi = 43, // G2
            scaleIntervals = listOf(0, 3, 5, 7, 10, 12, 14, 17),
            chordOffsets = listOf(
                listOf(0, 7, 10, 15),
                listOf(-4, 3, 7, 12),
                listOf(5, 8, 12, 15),
                listOf(2, 7, 10, 14)
            ),
            style = SynthStyle.VAPOR_SYNTH,
            seed = 61
        ),
        "subterranean_echo" to SynthRecipe(
            id = "subterranean_echo",
            bpm = 96f,
            baseMidi = 38, // D2
            scaleIntervals = listOf(0, 3, 5, 7, 10, 12, 15, 17),
            chordOffsets = listOf(
                listOf(0, 7, 10, 15),
                listOf(-2, 5, 8, 12),
                listOf(3, 7, 10, 14),
                listOf(-5, 2, 7, 10)
            ),
            style = SynthStyle.DUB_PULSE,
            seed = 73
        )
    )

    fun recipeFor(key: String): SynthRecipe =
        recipes[key] ?: recipes.values.first()
}

class SynthVoiceRenderer(private val sampleRate: Float = 44100f) {
    private var noiseState = 0x1234567L

    private fun midiToFreq(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

    private fun fastNoise(): Float {
        noiseState = noiseState * 1103515245L + 12345L
        val bits = ((noiseState ushr 16) and 0x7FFFL).toInt()
        return (bits / 16384f) - 1f
    }

    fun renderSample(
        recipe: SynthRecipe,
        sampleIndex: Long,
        out: FloatArray
    ) {
        val t = sampleIndex / sampleRate.toDouble()
        val beatsPerSec = recipe.bpm / 60.0
        val beatPos = t * beatsPerSec
        val beatFrac = beatPos - kotlin.math.floor(beatPos)
        val step16Pos = beatPos * 4.0
        val step16 = step16Pos.toInt()
        val step16Frac = step16Pos - step16
        val barIndex = (beatPos / 4.0).toInt()
        val chordIdx = (barIndex / 2) % recipe.chordOffsets.size
        val chord = recipe.chordOffsets[chordIdx]

        // 1. Lush detuned stereo pad chord with slow psychedelic LFO sweep
        var padL = 0.0
        var padR = 0.0
        val lfo = 0.5 + 0.5 * sin(2.0 * PI * 0.14 * t + recipe.seed)
        val padGain = when (recipe.style) {
            SynthStyle.NEON_LOTUS_AMBIENT -> 0.13
            SynthStyle.VAPOR_SYNTH -> 0.11
            else -> 0.08
        }
        for (i in chord.indices) {
            val f = midiToFreq(recipe.baseMidi + 12 + chord[i])
            val detune = 1.0 + (if (i % 2 == 0) 0.004 else -0.004)
            val w1 = sin(2.0 * PI * f * t + i * 0.9)
            val w2 = sin(2.0 * PI * f * detune * t + i * 1.3 + lfo * 0.6)
            val harm = sin(4.0 * PI * f * t) * 0.25 * lfo
            padL += (w1 * 0.65 + w2 * 0.35 + harm)
            padR += (w2 * 0.65 + w1 * 0.35 + harm * 0.9)
        }
        padL *= padGain
        padR *= padGain

        // Sidechain pumping feel on rhythmic styles
        val sidechain = if (recipe.style == SynthStyle.NEON_LOTUS_AMBIENT) {
            0.85 + 0.15 * sin(2.0 * PI * 0.18 * t)
        } else {
            0.42 + 0.58 * (1.0 - exp(-beatFrac * 6.5))
        }
        padL *= sidechain
        padR *= sidechain

        // 2. Deep driving bassline
        val bassInterval = when (recipe.style) {
            SynthStyle.ACID_HOUSE -> if (step16 % 4 == 2) 12 else 0
            SynthStyle.DUB_PULSE -> if (step16 % 8 == 3) 7 else 0
            else -> 0
        }
        val bassNote = recipe.baseMidi + chord.first() + bassInterval - if (recipe.style == SynthStyle.DUB_PULSE) 0 else 12
        val bassFreq = midiToFreq(bassNote.coerceAtLeast(28))
        val bassEnv = when (recipe.style) {
            SynthStyle.NEON_LOTUS_AMBIENT -> 0.65 + 0.35 * sin(2.0 * PI * 0.25 * t)
            SynthStyle.ACID_HOUSE -> exp(-step16Frac * 4.2) * (0.65 + 0.35 * ((step16 + 1) % 2))
            else -> exp(-step16Frac * 3.1) * (if (step16 % 2 == 0) 1.0 else 0.55)
        }
        val bassPhase = (t * bassFreq) % 1.0
        val sawBass = (2.0 * bassPhase - 1.0)
        val subSine = sin(2.0 * PI * bassFreq * t)
        val bass = (subSine * 0.72 + sawBass * (0.28 + 0.22 * lfo)) * bassEnv * 0.34

        // 3. Psychedelic Arpeggiator / Lead Synth
        val arpPattern = (step16 * 3 + barIndex + recipe.seed) % recipe.scaleIntervals.size
        val arpOctave = if (step16 % 5 == 0) 24 else 12
        val arpNote = recipe.baseMidi + arpOctave + recipe.scaleIntervals[arpPattern]
        val arpFreq = midiToFreq(arpNote)
        val arpDecay = when (recipe.style) {
            SynthStyle.COSMIC_TRANCE -> 5.0
            SynthStyle.NEON_LOTUS_AMBIENT -> 2.4
            SynthStyle.PSYCH_ROCK -> 3.6
            else -> 4.2
        }
        val arpGate = when (recipe.style) {
            SynthStyle.NEON_LOTUS_AMBIENT -> if (step16 % 3 == 0) 1.0 else 0.0
            SynthStyle.DUB_PULSE -> if (step16 % 4 == 1 || step16 % 8 == 6) 1.0 else 0.0
            else -> if ((step16 + recipe.seed) % 3 != 2 || step16 % 4 == 0) 1.0 else 0.35
        }
        val arpEnv = exp(-step16Frac * arpDecay) * arpGate
        val arpMod = sin(2.0 * PI * arpFreq * 2.0 * t) * (1.1 + 1.4 * lfo)
        val arpTone = sin(2.0 * PI * arpFreq * t + arpMod * 0.38)
        val arpDrive = if (recipe.style == SynthStyle.PSYCH_ROCK) {
            tanh(arpTone * 2.4) * 0.16
        } else {
            arpTone * 0.15
        }
        val pan = 0.5 + 0.42 * sin(2.0 * PI * 0.37 * t + step16 * 0.5)
        val arpL = arpDrive * arpEnv * pan * 1.35
        val arpR = arpDrive * arpEnv * (1.0 - pan) * 1.35

        // 4. Kick drum (4-on-the-floor or breakbeat depending on style)
        val kickHit = when (recipe.style) {
            SynthStyle.NEON_LOTUS_AMBIENT -> false
            SynthStyle.PSYCH_ROCK -> (step16 % 8 == 0 || step16 % 8 == 3 || step16 % 16 == 10)
            SynthStyle.DUB_PULSE -> (step16 % 8 == 0 || step16 % 16 == 6)
            else -> (step16 % 4 == 0)
        }
        var kick = 0.0
        if (kickHit) {
            val kt = if (recipe.style == SynthStyle.PSYCH_ROCK || recipe.style == SynthStyle.DUB_PULSE) {
                step16Frac / (beatsPerSec * 4.0)
            } else {
                beatFrac / beatsPerSec
            }
            if (kt < 0.32) {
                val kFreq = 46.0 + 130.0 * exp(-kt * 28.0)
                val kEnv = exp(-kt * 9.5)
                kick = sin(2.0 * PI * kFreq * kt) * kEnv * 0.48
            }
        }

        // 5. Crisp Hats / Percussive shimmer
        val noise = fastNoise().toDouble()
        val hatHit = when (recipe.style) {
            SynthStyle.NEON_LOTUS_AMBIENT -> (step16 % 8 == 4)
            SynthStyle.COSMIC_TRANCE -> (step16 % 2 == 1)
            else -> (step16 % 2 == 1 || step16 % 16 == 14)
        }
        val hatEnv = if (hatHit) exp(-step16Frac * 18.0) else 0.0
        val hatGain = if (recipe.style == SynthStyle.NEON_LOTUS_AMBIENT) 0.025 else 0.085
        val hat = noise * hatEnv * hatGain

        val snareHit = when (recipe.style) {
            SynthStyle.NEON_LOTUS_AMBIENT -> false
            SynthStyle.PSYCH_ROCK -> (step16 % 8 == 4)
            SynthStyle.DUB_PULSE -> (step16 % 8 == 4)
            else -> (step16 % 8 == 4 && barIndex % 2 == 1)
        }
        val snareEnv = if (snareHit) exp(-step16Frac * 11.0) else 0.0
        val snare = (noise * 0.72 + sin(2.0 * PI * 185.0 * t) * 0.28) * snareEnv * 0.14

        // Gentle fade-in over first 0.5 seconds
        val masterFade = (t / 0.5).coerceIn(0.0, 1.0)
        val mixL = (padL + bass + arpL + kick + hat * 0.9 + snare) * masterFade
        val mixR = (padR + bass + arpR + kick + hat * 1.1 + snare * 0.95) * masterFade

        out[0] = mixL.toFloat()
        out[1] = mixR.toFloat()
    }
}
