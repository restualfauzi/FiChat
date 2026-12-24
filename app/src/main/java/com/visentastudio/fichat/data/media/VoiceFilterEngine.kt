package com.visentastudio.fichat.data.media

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Real-time on-device audio voice filter presets shared across
 * Chat Voice Notes and Walkie-Talkie PTT streams.
 */
enum class VoiceFilterType(
    val id: String,
    val displayName: String,
    val shortLabel: String,
    val accentHex: Long
) {
    NORMAL("normal", "Original", "Normal", 0xFF007AFF),
    RADIO("radio", "Tactical Radio", "Radio", 0xFFFF9500),
    ROBOT("robot", "Cyber Robot", "Robot", 0xFF00C7BE),
    DEEP("deep", "Deep Bass", "Deep", 0xFF5856D6),
    CHIPMUNK("helium", "Helium", "Helium", 0xFFFF2D55),
    ECHO("echo", "Canyon Echo", "Echo", 0xFF34C759),
    MEGAPHONE("megaphone", "Megaphone", "Mega", 0xFFFF3B30)
}

/**
 * Stateful, allocation-free-per-sample real-time 16-bit PCM mono DSP processor.
 * Designed to run frame-by-frame inside [android.media.AudioRecord] capture loops
 * for both Walkie-Talkie PTT and Chat Voice Notes with smooth cross-frame continuity.
 */
class RealTimeVoiceFilterProcessor(
    private val sampleRate: Int = 16000
) {
    // --- Radio Bandpass Biquads (HPF ~380Hz + LPF ~2600Hz) ---
    private val radioHpf = BiquadFilter.highPass(sampleRate, 380.0, 0.707)
    private val radioLpf = BiquadFilter.lowPass(sampleRate, 2600.0, 0.95)
    private val radioNoiseLpf = BiquadFilter.lowPass(sampleRate, 2400.0, 0.707)
    private var rngState: Int = 0x5F3759DF

    // --- Megaphone Resonant Bandpass (~1250Hz, Q=1.55) ---
    private val megaBandpass = BiquadFilter.bandPass(sampleRate, 1250.0, 1.55)
    private val megaPresence = BiquadFilter.highPass(sampleRate, 550.0, 0.85)

    // --- Deep Warmth Low-Pass ---
    private val deepWarmthLpf = BiquadFilter.lowPass(sampleRate, 2100.0, 0.75)

    // --- Robot Ring Modulator + Metallic Comb ---
    private var ringPhase: Double = 0.0
    private val ringPhaseInc: Double = 2.0 * PI * 68.0 / sampleRate.toDouble()
    private val combSize: Int = (sampleRate * 0.0115f).toInt().coerceAtLeast(32)
    private val combBuffer: FloatArray = FloatArray(combSize)
    private var combIndex: Int = 0

    // --- Canyon Echo Delay Line (~190ms) ---
    private val echoSize: Int = (sampleRate * 0.19f).toInt().coerceAtLeast(512)
    private val echoBuffer: FloatArray = FloatArray(echoSize)
    private var echoIndex: Int = 0
    private var echoDampState: Float = 0f

    // --- Real-Time Dual-Tap Granular Pitch Shifter (Deep / Helium) ---
    private val pitchRingMask: Int = 4095 // 4096 samples (~256ms at 16kHz)
    private val pitchRing: FloatArray = FloatArray(pitchRingMask + 1)
    private var pitchWritePos: Int = 0
    private var pitchPhase: Double = 0.0
    private val pitchGrainSize: Double = (sampleRate * 0.055).coerceIn(256.0, 1024.0)

    private var lastFilter: VoiceFilterType = VoiceFilterType.NORMAL

    fun reset() {
        radioHpf.reset()
        radioLpf.reset()
        radioNoiseLpf.reset()
        megaBandpass.reset()
        megaPresence.reset()
        deepWarmthLpf.reset()
        ringPhase = 0.0
        combBuffer.fill(0f)
        combIndex = 0
        echoBuffer.fill(0f)
        echoIndex = 0
        echoDampState = 0f
        pitchRing.fill(0f)
        pitchWritePos = 0
        pitchPhase = 0.0
        lastFilter = VoiceFilterType.NORMAL
    }

    /**
     * Processes 16-bit little-endian mono PCM in-place for [length] bytes (even byte count).
     */
    fun processPcm16InPlace(pcmBytes: ByteArray, length: Int, filter: VoiceFilterType) {
        if (filter == VoiceFilterType.NORMAL || length < 2) {
            lastFilter = filter
            return
        }

        if (filter != lastFilter) {
            // Clear stale delay tails when switching effects live mid-stream
            when (filter) {
                VoiceFilterType.ECHO -> {
                    echoBuffer.fill(0f)
                    echoDampState = 0f
                }
                VoiceFilterType.ROBOT -> {
                    combBuffer.fill(0f)
                }
                VoiceFilterType.DEEP, VoiceFilterType.CHIPMUNK -> {
                    pitchRing.fill(0f)
                    pitchPhase = 0.0
                }
                else -> Unit
            }
            lastFilter = filter
        }

        val sampleCount = length / 2
        var i = 0
        while (i < sampleCount) {
            val byteIdx = i * 2
            val lo = pcmBytes[byteIdx].toInt() and 0xFF
            val hi = pcmBytes[byteIdx + 1].toInt()
            val sampleShort = (hi shl 8) or lo
            val x = sampleShort / 32768f

            val y = when (filter) {
                VoiceFilterType.NORMAL -> x
                VoiceFilterType.RADIO -> processRadioSample(x)
                VoiceFilterType.ROBOT -> processRobotSample(x)
                VoiceFilterType.DEEP -> processPitchSample(x, ratio = 0.76, warmLowPass = true)
                VoiceFilterType.CHIPMUNK -> processPitchSample(x, ratio = 1.38, warmLowPass = false)
                VoiceFilterType.ECHO -> processEchoSample(x)
                VoiceFilterType.MEGAPHONE -> processMegaphoneSample(x)
            }

            val clipped = softLimit(y)
            val outInt = (clipped * 32767f).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            pcmBytes[byteIdx] = (outInt and 0xFF).toByte()
            pcmBytes[byteIdx + 1] = ((outInt shr 8) and 0xFF).toByte()
            i++
        }
    }

    private fun processRadioSample(x: Float): Float {
        val band = radioLpf.process(radioHpf.process(x))
        // Soft tube/radio saturation + slight compression
        val driven = tanh((band * 2.5f).toDouble()).toFloat() * 0.78f
        // Subtle band-limited radio static floor that ducks gently with speech
        val white = nextNoiseFloat()
        val hiss = radioNoiseLpf.process(white) * 0.011f
        return driven + hiss
    }

    private fun processRobotSample(x: Float): Float {
        val carrier = sin(ringPhase).toFloat()
        ringPhase += ringPhaseInc
        if (ringPhase >= 2.0 * PI) ringPhase -= 2.0 * PI

        val ringMod = x * (0.28f + 0.72f * carrier)
        val delayed = combBuffer[combIndex]
        val combOut = ringMod * 0.72f + delayed * 0.52f
        combBuffer[combIndex] = softLimit(ringMod + delayed * 0.46f)
        combIndex = (combIndex + 1) % combSize
        return combOut * 1.15f
    }

    private fun processPitchSample(x: Float, ratio: Double, warmLowPass: Boolean): Float {
        pitchRing[pitchWritePos] = x

        val phaseInc = (1.0 - ratio) / pitchGrainSize
        pitchPhase += phaseInc
        if (pitchPhase >= 1.0) pitchPhase -= 1.0
        if (pitchPhase < 0.0) pitchPhase += 1.0

        val phase1 = pitchPhase
        val phase2 = (pitchPhase + 0.5).let { if (it >= 1.0) it - 1.0 else it }

        val delay1 = 8.0 + phase1 * pitchGrainSize
        val delay2 = 8.0 + phase2 * pitchGrainSize

        val s1 = readPitchRingInterpolated(delay1)
        val s2 = readPitchRingInterpolated(delay2)

        // Smooth squared-sine Hann crossfade: w1 + w2 == 1.0 at every phase
        val sin1 = sin(PI * phase1)
        val w1 = (sin1 * sin1).toFloat()
        val w2 = 1f - w1

        pitchWritePos = (pitchWritePos + 1) and pitchRingMask

        val shifted = s1 * w1 + s2 * w2
        return if (warmLowPass) {
            deepWarmthLpf.process(shifted) * 1.18f
        } else {
            shifted * 1.12f
        }
    }

    private fun readPitchRingInterpolated(delaySamples: Double): Float {
        val readPos = pitchWritePos - delaySamples
        val idx0 = kotlin.math.floor(readPos).toInt()
        val frac = (readPos - idx0).toFloat()
        val a = pitchRing[idx0 and pitchRingMask]
        val b = pitchRing[(idx0 + 1) and pitchRingMask]
        return a + (b - a) * frac
    }

    private fun processEchoSample(x: Float): Float {
        val delayed = echoBuffer[echoIndex]
        // Natural acoustic high-frequency damping in the feedback loop
        echoDampState = echoDampState * 0.35f + delayed * 0.65f
        echoBuffer[echoIndex] = softLimit(x + echoDampState * 0.46f)
        echoIndex = (echoIndex + 1) % echoSize
        return x * 0.78f + delayed * 0.52f
    }

    private fun processMegaphoneSample(x: Float): Float {
        val horn = megaBandpass.process(megaPresence.process(x))
        // Asymmetric horn overdrive for crisp PA speaker bite
        val boosted = horn * 3.6f
        val distorted = if (boosted >= 0f) {
            tanh(boosted.toDouble()).toFloat()
        } else {
            tanh((boosted * 0.85f).toDouble()).toFloat()
        }
        return distorted * 0.86f
    }

    private fun nextNoiseFloat(): Float {
        var x = rngState
        x = x xor (x shl 13)
        x = x xor (x ushr 17)
        x = x xor (x shl 5)
        rngState = x
        return (x.toFloat() / Int.MAX_VALUE.toFloat())
    }

    private fun softLimit(v: Float): Float {
        return when {
            v > 0.92f -> 0.92f + 0.08f * tanh(((v - 0.92f) * 6f).toDouble()).toFloat()
            v < -0.92f -> -0.92f + 0.08f * tanh(((v + 0.92f) * 6f).toDouble()).toFloat()
            else -> v
        }
    }

    private class BiquadFilter(
        private val b0: Float,
        private val b1: Float,
        private val b2: Float,
        private val a1: Float,
        private val a2: Float
    ) {
        private var z1: Float = 0f
        private var z2: Float = 0f

        fun reset() {
            z1 = 0f
            z2 = 0f
        }

        fun process(x: Float): Float {
            val y = b0 * x + z1
            z1 = b1 * x - a1 * y + z2
            z2 = b2 * x - a2 * y
            return y
        }

        companion object {
            fun lowPass(sampleRate: Int, cutoffHz: Double, q: Double): BiquadFilter {
                val omega = 2.0 * PI * cutoffHz / sampleRate.toDouble()
                val cosW = cos(omega)
                val alpha = sin(omega) / (2.0 * q)
                val a0 = 1.0 + alpha
                val b0 = ((1.0 - cosW) / 2.0) / a0
                val b1 = (1.0 - cosW) / a0
                val b2 = ((1.0 - cosW) / 2.0) / a0
                val a1 = (-2.0 * cosW) / a0
                val a2 = (1.0 - alpha) / a0
                return BiquadFilter(b0.toFloat(), b1.toFloat(), b2.toFloat(), a1.toFloat(), a2.toFloat())
            }

            fun highPass(sampleRate: Int, cutoffHz: Double, q: Double): BiquadFilter {
                val omega = 2.0 * PI * cutoffHz / sampleRate.toDouble()
                val cosW = cos(omega)
                val alpha = sin(omega) / (2.0 * q)
                val a0 = 1.0 + alpha
                val b0 = ((1.0 + cosW) / 2.0) / a0
                val b1 = (-(1.0 + cosW)) / a0
                val b2 = ((1.0 + cosW) / 2.0) / a0
                val a1 = (-2.0 * cosW) / a0
                val a2 = (1.0 - alpha) / a0
                return BiquadFilter(b0.toFloat(), b1.toFloat(), b2.toFloat(), a1.toFloat(), a2.toFloat())
            }

            fun bandPass(sampleRate: Int, centerHz: Double, q: Double): BiquadFilter {
                val omega = 2.0 * PI * centerHz / sampleRate.toDouble()
                val cosW = cos(omega)
                val alpha = sin(omega) / (2.0 * q)
                val a0 = 1.0 + alpha
                val b0 = (q * alpha) / a0
                val b1 = 0.0
                val b2 = (-q * alpha) / a0
                val a1 = (-2.0 * cosW) / a0
                val a2 = (1.0 - alpha) / a0
                return BiquadFilter(b0.toFloat(), b1.toFloat(), b2.toFloat(), a1.toFloat(), a2.toFloat())
            }
        }
    }

    companion object {
        /**
         * Computes a normalized [0.14f..1.0f] visual meter level from 16-bit PCM bytes.
         */
        fun computeNormalizedAmplitude(pcmBytes: ByteArray, length: Int): Float {
            if (length < 2) return 0.14f
            val samples = length / 2
            var sumSq = 0.0
            var i = 0
            while (i < samples) {
                val idx = i * 2
                val lo = pcmBytes[idx].toInt() and 0xFF
                val hi = pcmBytes[idx + 1].toInt()
                val sample = ((hi shl 8) or lo).toDouble() / 32768.0
                sumSq += sample * sample
                i++
            }
            val rms = kotlin.math.sqrt(sumSq / samples.coerceAtLeast(1))
            return (kotlin.math.sqrt(rms).toFloat() * 1.35f).coerceIn(0.14f, 1.0f)
        }

        /**
         * Generates a crisp ~130ms tactical radio dual-tone Roger Beep as 16-bit PCM
         * for Walkie-Talkie PTT release when [VoiceFilterType.RADIO] is active.
         */
        fun generateRogerBeepPcm16(sampleRate: Int = 16000): ByteArray {
            val tone1Samples = (sampleRate * 0.055).toInt()
            val gapSamples = (sampleRate * 0.015).toInt()
            val tone2Samples = (sampleRate * 0.065).toInt()
            val totalSamples = tone1Samples + gapSamples + tone2Samples
            val out = ByteArray(totalSamples * 2)

            fun writeTone(startOffset: Int, count: Int, freqHz: Double, amplitude: Double) {
                val fadeSamples = (sampleRate * 0.006).toInt().coerceAtLeast(1)
                for (i in 0 until count) {
                    val env = when {
                        i < fadeSamples -> i.toDouble() / fadeSamples
                        i > count - fadeSamples -> (count - i).toDouble() / fadeSamples
                        else -> 1.0
                    }.coerceIn(0.0, 1.0)
                    val s = sin(2.0 * PI * freqHz * i / sampleRate.toDouble()) * amplitude * env
                    val v = (s * 32767.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    val byteIdx = (startOffset + i) * 2
                    out[byteIdx] = (v and 0xFF).toByte()
                    out[byteIdx + 1] = ((v shr 8) and 0xFF).toByte()
                }
            }

            writeTone(0, tone1Samples, 1480.0, 0.34)
            writeTone(tone1Samples + gapSamples, tone2Samples, 1975.0, 0.38)
            return out
        }
    }
}
