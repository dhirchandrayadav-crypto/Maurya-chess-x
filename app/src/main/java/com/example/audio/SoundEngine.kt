package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure Kotlin procedural audio synthesizer for crisp wooden/marble chess SFX
 * and an optional subtle royal ambient pad. Requires zero bundled MP3 assets.
 */
class SoundEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var musicJob: Job? = null

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var musicEnabled: Boolean = false
        set(value) {
            field = value
            if (value) startAmbience() else stopAmbience()
        }

    private val sampleRate = 22050

    fun playMove() {
        if (!soundEnabled) return
        scope.launch {
            playPcm(synthesizeWoodTap(baseFreq = 260.0, durationMs = 75, gain = 0.65f))
        }
    }

    fun playCapture() {
        if (!soundEnabled) return
        scope.launch {
            playPcm(synthesizeCaptureClack())
        }
    }

    fun playCastle() {
        if (!soundEnabled) return
        scope.launch {
            playPcm(synthesizeWoodTap(baseFreq = 240.0, durationMs = 65, gain = 0.6f))
            delay(85)
            playPcm(synthesizeWoodTap(baseFreq = 310.0, durationMs = 75, gain = 0.65f))
        }
    }

    fun playCheck() {
        if (!soundEnabled) return
        scope.launch {
            playPcm(synthesizeChime(doubleArrayOf(587.33, 880.0), durationMs = 260, gain = 0.35f))
        }
    }

    fun playCheckmate() {
        if (!soundEnabled) return
        scope.launch {
            playPcm(synthesizeChime(doubleArrayOf(293.66, 440.0, 587.33, 739.99), durationMs = 950, gain = 0.32f))
        }
    }

    fun playDraw() {
        if (!soundEnabled) return
        scope.launch {
            playPcm(synthesizeChime(doubleArrayOf(392.0, 493.88, 587.33), durationMs = 550, gain = 0.25f))
        }
    }

    fun playButtonTap() {
        if (!soundEnabled) return
        scope.launch {
            playPcm(synthesizeWoodTap(baseFreq = 520.0, durationMs = 35, gain = 0.22f))
        }
    }

    fun startAmbience() {
        if (musicJob?.isActive == true) return
        musicJob = scope.launch {
            // Soft royal tanpura/chamber chord loop (D minor / D golden modal)
            val chords = arrayOf(
                doubleArrayOf(146.83, 220.00, 293.66),
                doubleArrayOf(130.81, 196.00, 261.63),
                doubleArrayOf(110.00, 164.81, 220.00),
                doubleArrayOf(116.54, 174.61, 233.08)
            )
            var idx = 0
            while (isActive && musicEnabled) {
                val chord = chords[idx % chords.size]
                playPcm(synthesizeAmbientPad(chord, durationMs = 2400, gain = 0.08f))
                idx++
            }
        }
    }

    fun stopAmbience() {
        musicJob?.cancel()
        musicJob = null
    }

    fun release() {
        stopAmbience()
    }

    private fun synthesizeWoodTap(baseFreq: Double, durationMs: Int, gain: Float): ShortArray {
        val samples = (sampleRate * durationMs) / 1000
        val out = ShortArray(samples)
        val rng = Random(42)
        for (i in 0 until samples) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 55.0)
            val body = sin(2.0 * PI * baseFreq * t) + 0.45 * sin(2.0 * PI * (baseFreq * 1.92) * t)
            val knockNoise = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 140.0) * 0.55
            val v = ((body * env * 0.7 + knockNoise) * gain).coerceIn(-1.0, 1.0)
            out[i] = (v * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeCaptureClack(): ShortArray {
        val samples = (sampleRate * 120) / 1000
        val out = ShortArray(samples)
        val rng = Random(7)
        for (i in 0 until samples) {
            val t = i.toDouble() / sampleRate
            val env1 = exp(-t * 48.0)
            val env2 = if (t > 0.025) exp(-(t - 0.025) * 60.0) else 0.0
            val tone = sin(2.0 * PI * 195.0 * t) * env1 +
                0.7 * sin(2.0 * PI * 410.0 * (t - 0.025)) * env2
            val noise = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 110.0) * 0.65
            val v = ((tone * 0.65 + noise) * 0.78f).coerceIn(-1.0, 1.0)
            out[i] = (v * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeChime(freqs: DoubleArray, durationMs: Int, gain: Float): ShortArray {
        val samples = (sampleRate * durationMs) / 1000
        val out = ShortArray(samples)
        val invN = 1.0 / freqs.size.coerceAtLeast(1)
        for (i in 0 until samples) {
            val t = i.toDouble() / sampleRate
            val attack = (t / 0.015).coerceAtMost(1.0)
            val decay = exp(-t * (4.0 / (durationMs / 1000.0)))
            var sum = 0.0
            for (f in freqs) {
                sum += sin(2.0 * PI * f * t) + 0.2 * sin(2.0 * PI * f * 2.0 * t)
            }
            val v = (sum * invN * attack * decay * gain).coerceIn(-1.0, 1.0)
            out[i] = (v * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeAmbientPad(freqs: DoubleArray, durationMs: Int, gain: Float): ShortArray {
        val samples = (sampleRate * durationMs) / 1000
        val out = ShortArray(samples)
        val durSec = durationMs / 1000.0
        val invN = 1.0 / freqs.size.coerceAtLeast(1)
        for (i in 0 until samples) {
            val t = i.toDouble() / sampleRate
            val env = sin(PI * (t / durSec).coerceIn(0.0, 1.0))
            var sum = 0.0
            for (f in freqs) {
                sum += sin(2.0 * PI * f * t) + 0.25 * sin(2.0 * PI * (f * 1.003) * t)
            }
            val v = (sum * invN * env * gain).coerceIn(-1.0, 1.0)
            out[i] = (v * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun playPcm(data: ShortArray) {
        runCatching {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val byteSize = (data.size * 2).coerceAtLeast(minBuf)
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(byteSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(data, 0, data.size)
            track.play()
            Thread.sleep(((data.size * 1000L) / sampleRate) + 40L)
            track.stop()
            track.release()
        }
    }
}
