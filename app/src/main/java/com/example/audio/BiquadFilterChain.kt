package com.example.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Stereo biquad filter implementing the exact Web Audio API BiquadFilterNode
 * transfer function (Robert Bristow-Johnson Audio EQ Cookbook).
 */
class BiquadFilter {
    @Volatile var b0 = 1.0
    @Volatile var b1 = 0.0
    @Volatile var b2 = 0.0
    @Volatile var a1 = 0.0
    @Volatile var a2 = 0.0

    // Direct Form II Transposed state per channel
    private var z1L = 0.0
    private var z2L = 0.0
    private var z1R = 0.0
    private var z2R = 0.0

    fun configure(
        type: BiquadFilterType,
        frequencyHz: Float,
        sampleRate: Float,
        q: Float,
        gainDb: Float
    ) {
        val c = computeCoefficients(type, frequencyHz, sampleRate, q, gainDb)
        b0 = c.b0
        b1 = c.b1
        b2 = c.b2
        a1 = c.a1
        a2 = c.a2
    }

    fun processLeft(sample: Float): Float {
        val x = sample.toDouble()
        val y = b0 * x + z1L
        z1L = b1 * x - a1 * y + z2L
        z2L = b2 * x - a2 * y
        return y.toFloat()
    }

    fun processRight(sample: Float): Float {
        val x = sample.toDouble()
        val y = b0 * x + z1R
        z1R = b1 * x - a1 * y + z2R
        z2R = b2 * x - a2 * y
        return y.toFloat()
    }

    fun reset() {
        z1L = 0.0
        z2L = 0.0
        z1R = 0.0
        z2R = 0.0
    }

    data class Coefficients(
        val b0: Double,
        val b1: Double,
        val b2: Double,
        val a1: Double,
        val a2: Double
    ) {
        fun magnitudeDb(cosW: Double, sinW: Double, cos2W: Double, sin2W: Double): Float {
            val numRe = b0 + b1 * cosW + b2 * cos2W
            val numIm = -(b1 * sinW + b2 * sin2W)
            val denRe = 1.0 + a1 * cosW + a2 * cos2W
            val denIm = -(a1 * sinW + a2 * sin2W)
            val numMag2 = numRe * numRe + numIm * numIm
            val denMag2 = (denRe * denRe + denIm * denIm).coerceAtLeast(1e-12)
            return (10.0 * log10((numMag2 / denMag2).coerceAtLeast(1e-12))).toFloat()
        }
    }

    companion object {
        fun computeCoefficients(
            type: BiquadFilterType,
            frequencyHz: Float,
            sampleRate: Float,
            q: Float,
            gainDb: Float
        ): Coefficients {
            val freq = frequencyHz.coerceIn(10f, sampleRate * 0.48f).toDouble()
            val sr = sampleRate.toDouble()
            val a = 10.0.pow(gainDb.toDouble() / 40.0)
            val w0 = 2.0 * PI * freq / sr
            val cosW0 = cos(w0)
            val sinW0 = sin(w0)
            val alpha = sinW0 / (2.0 * q.toDouble().coerceAtLeast(0.1))

            val nb0: Double
            val nb1: Double
            val nb2: Double
            val na0: Double
            val na1: Double
            val na2: Double

            when (type) {
                BiquadFilterType.PEAKING -> {
                    nb0 = 1.0 + alpha * a
                    nb1 = -2.0 * cosW0
                    nb2 = 1.0 - alpha * a
                    na0 = 1.0 + alpha / a
                    na1 = -2.0 * cosW0
                    na2 = 1.0 - alpha / a
                }
                BiquadFilterType.LOW_SHELF -> {
                    val sqrtA = sqrt(a)
                    val twoSqrtAAlpha = 2.0 * sqrtA * alpha
                    nb0 = a * ((a + 1.0) - (a - 1.0) * cosW0 + twoSqrtAAlpha)
                    nb1 = 2.0 * a * ((a - 1.0) - (a + 1.0) * cosW0)
                    nb2 = a * ((a + 1.0) - (a - 1.0) * cosW0 - twoSqrtAAlpha)
                    na0 = (a + 1.0) + (a - 1.0) * cosW0 + twoSqrtAAlpha
                    na1 = -2.0 * ((a - 1.0) + (a + 1.0) * cosW0)
                    na2 = (a + 1.0) + (a - 1.0) * cosW0 - twoSqrtAAlpha
                }
                BiquadFilterType.HIGH_SHELF -> {
                    val sqrtA = sqrt(a)
                    val twoSqrtAAlpha = 2.0 * sqrtA * alpha
                    nb0 = a * ((a + 1.0) + (a - 1.0) * cosW0 + twoSqrtAAlpha)
                    nb1 = -2.0 * a * ((a - 1.0) + (a + 1.0) * cosW0)
                    nb2 = a * ((a + 1.0) + (a - 1.0) * cosW0 - twoSqrtAAlpha)
                    na0 = (a + 1.0) - (a - 1.0) * cosW0 + twoSqrtAAlpha
                    na1 = 2.0 * ((a - 1.0) - (a + 1.0) * cosW0)
                    na2 = (a + 1.0) - (a - 1.0) * cosW0 - twoSqrtAAlpha
                }
            }

            return Coefficients(
                b0 = nb0 / na0,
                b1 = nb1 / na0,
                b2 = nb2 / na0,
                a1 = na1 / na0,
                a2 = na2 / na0
            )
        }
    }
}

/**
 * Full real-time Web Audio API-equivalent DSP chain:
 * Source -> Preamp Gain -> 10-Band Biquad EQ -> BassBoost LowShelf -> Stereo Space Reverb -> Soft Limiter.
 */
class DspEqualizerChain(private val sampleRate: Float = 44100f) {
    private val filters = Array(EqCatalog.bands.size) { BiquadFilter() }
    private val bassBoostFilter = BiquadFilter()

    // Simple stereo feedback delay line for psychedelic space reverb
    private val delaySizeL = (sampleRate * 0.143f).toInt()
    private val delaySizeR = (sampleRate * 0.179f).toInt()
    private val delayBufL = FloatArray(delaySizeL)
    private val delayBufR = FloatArray(delaySizeR)
    private var delayIdxL = 0
    private var delayIdxR = 0
    private var lpL = 0f
    private var lpR = 0f

    @Volatile private var enabled = true
    @Volatile private var preampLinear = 1f
    @Volatile private var reverbMix = 0.15f

    init {
        updateSettings(EqCatalog.defaultSettings())
    }

    fun updateSettings(settings: EqualizerSettings) {
        enabled = settings.enabled
        preampLinear = 10.0.pow(settings.preampDb.toDouble() / 20.0).toFloat()
        reverbMix = (settings.reverbPercent / 100f).coerceIn(0f, 0.7f) * 0.42f

        EqCatalog.bands.forEachIndexed { index, band ->
            val gain = settings.gainsDb.getOrElse(index) { 0f }
                .coerceIn(EqCatalog.MIN_GAIN_DB, EqCatalog.MAX_GAIN_DB)
            filters[index].configure(
                type = band.filterType,
                frequencyHz = band.frequencyHz,
                sampleRate = sampleRate,
                q = band.q,
                gainDb = gain
            )
        }

        val bassDb = (settings.bassBoostPercent / 100f).coerceIn(0f, 1f) * 6.0f
        bassBoostFilter.configure(
            type = BiquadFilterType.LOW_SHELF,
            frequencyHz = 85f,
            sampleRate = sampleRate,
            q = 0.707f,
            gainDb = bassDb
        )
    }

    fun processFrame(inL: Float, inR: Float, out: FloatArray) {
        var l = inL
        var r = inR

        if (enabled) {
            l *= preampLinear
            r *= preampLinear

            for (i in filters.indices) {
                val f = filters[i]
                l = f.processLeft(l)
                r = f.processRight(r)
            }

            l = bassBoostFilter.processLeft(l)
            r = bassBoostFilter.processRight(r)

            if (reverbMix > 0.005f) {
                val dL = delayBufL[delayIdxL]
                val dR = delayBufR[delayIdxR]
                // Gentle low-pass damping inside feedback loop for warm cosmic tail
                lpL = lpL * 0.52f + dL * 0.48f
                lpR = lpR * 0.52f + dR * 0.48f
                delayBufL[delayIdxL] = (l + lpR * 0.52f).coerceIn(-2f, 2f)
                delayBufR[delayIdxR] = (r + lpL * 0.52f).coerceIn(-2f, 2f)
                delayIdxL = (delayIdxL + 1) % delaySizeL
                delayIdxR = (delayIdxR + 1) % delaySizeR

                l += dL * reverbMix
                r += dR * reverbMix
            }
        }

        // Musical soft-clip limiter so heavy bass boosts never distort harshly
        out[0] = softLimit(l)
        out[1] = softLimit(r)
    }

    fun reset() {
        filters.forEach { it.reset() }
        bassBoostFilter.reset()
        delayBufL.fill(0f)
        delayBufR.fill(0f)
        lpL = 0f
        lpR = 0f
    }

    private fun softLimit(x: Float): Float {
        val ax = abs(x)
        if (ax <= 0.85f) return x
        return kotlin.math.tanh(x.toDouble() * 1.08).toFloat() * 0.96f
    }
}

/**
 * Lightweight 256-point Radix-2 FFT mirroring Web Audio API's AnalyserNode.
 */
class SpectrumAnalyzer(private val fftSize: Int = 256) {
    private val real = DoubleArray(fftSize)
    private val imag = DoubleArray(fftSize)
    private val window = DoubleArray(fftSize) { i ->
        0.5 * (1.0 - cos(2.0 * PI * i / (fftSize - 1)))
    }
    private val smoothBands = FloatArray(32)
    private var prevBass = 0f
    private var beatDecay = 0f

    fun analyze(monoSamples: FloatArray, sampleCount: Int): AudioSpectrumFrame {
        val n = fftSize
        for (i in 0 until n) {
            val s = if (i < sampleCount) monoSamples[i].toDouble() else 0.0
            real[i] = s * window[i]
            imag[i] = 0.0
        }

        fftInPlace(real, imag)

        val half = n / 2
        val bands = FloatArray(32)
        // Logarithmic-ish grouping across the 128 FFT bins
        var peak = 0f
        for (b in 0 until 32) {
            val startFrac = (b / 32.0).pow(1.65)
            val endFrac = ((b + 1) / 32.0).pow(1.65)
            val startBin = (startFrac * (half - 1)).toInt().coerceIn(1, half - 1)
            val endBin = (endFrac * (half - 1)).toInt().coerceIn(startBin + 1, half)
            var sum = 0.0
            var count = 0
            for (k in startBin until endBin) {
                val mag = sqrt(real[k] * real[k] + imag[k] * imag[k]) / (n * 0.32)
                sum += mag
                count++
            }
            val raw = (if (count > 0) sum / count else 0.0).toFloat()
            // Apply mild treble lift so high spectrum bars stay visually balanced
            val boosted = (raw * (1f + b * 0.14f)).coerceIn(0f, 1f)
            // Fast attack, smooth release
            val prev = smoothBands[b]
            val smoothed = if (boosted > prev) prev * 0.25f + boosted * 0.75f else prev * 0.78f + boosted * 0.22f
            smoothBands[b] = smoothed
            bands[b] = smoothed
            if (smoothed > peak) peak = smoothed
        }

        val bass = (bands.sliceArray(0..4).average().toFloat()).coerceIn(0f, 1f)
        val mid = (bands.sliceArray(5..16).average().toFloat()).coerceIn(0f, 1f)
        val treble = (bands.sliceArray(17..31).average().toFloat()).coerceIn(0f, 1f)

        val bassRise = bass - prevBass
        prevBass = bass
        beatDecay = if (bassRise > 0.08f && bass > 0.28f) {
            1f
        } else {
            (beatDecay * 0.86f).coerceAtLeast(bass * 0.55f)
        }

        val waveOut = FloatArray(96)
        val stride = (sampleCount.coerceAtLeast(1)).toFloat() / waveOut.size
        for (i in waveOut.indices) {
            val idx = (i * stride).toInt().coerceIn(0, (sampleCount - 1).coerceAtLeast(0))
            waveOut[i] = if (sampleCount > 0) monoSamples[idx].coerceIn(-1f, 1f) else 0f
        }

        return AudioSpectrumFrame(
            bands = bands,
            waveform = waveOut,
            bassEnergy = bass,
            midEnergy = mid,
            trebleEnergy = treble,
            beatPulse = beatDecay,
            peakLevel = peak
        )
    }

    private fun fftInPlace(re: DoubleArray, im: DoubleArray) {
        val n = re.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val tr = re[i]; re[i] = re[j]; re[j] = tr
                val ti = im[i]; im[i] = im[j]; im[j] = ti
            }
        }
        var len = 2
        while (len <= n) {
            val ang = -2.0 * PI / len
            val wLenRe = cos(ang)
            val wLenIm = sin(ang)
            var i = 0
            while (i < n) {
                var wRe = 1.0
                var wIm = 0.0
                for (k in 0 until len / 2) {
                    val uRe = re[i + k]
                    val uIm = im[i + k]
                    val vRe = re[i + k + len / 2] * wRe - im[i + k + len / 2] * wIm
                    val vIm = re[i + k + len / 2] * wIm + im[i + k + len / 2] * wRe
                    re[i + k] = uRe + vRe
                    im[i + k] = uIm + vIm
                    re[i + k + len / 2] = uRe - vRe
                    im[i + k + len / 2] = uIm - vIm
                    val nextWRe = wRe * wLenRe - wIm * wLenIm
                    wIm = wRe * wLenIm + wIm * wLenRe
                    wRe = nextWRe
                }
                i += len
            }
            len = len shl 1
        }
    }
}
