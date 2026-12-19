package com.music.laya.desktop

import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Transpose by whole semitones, duration unchanged: resample by the semitone
 * ratio (pitch and tempo move together, like a record), then stretch back
 * with [DesktopAudioSpeed] at the inverse ratio. Both primitives already
 * ship in-house; 0 semitones is a passthrough. (Local patch for Ryan.)
 */
internal class DesktopPitchShift(
    private val channels: Int,
    private val sampleRate: Int,
) {
    @Volatile
    var semitones: Int = 0
        set(value) {
            val clamped = value.coerceIn(-6, 6)
            if (clamped != field) {
                field = clamped
                rebuild()
            }
        }

    private var converter: DesktopRateConverter? = null
    private var stretcher: DesktopAudioSpeed? = null

    var outputCount: Int = 0
        private set

    private fun rebuild() {
        val n = semitones
        if (n == 0) {
            converter = null
            stretcher = null
            return
        }
        val ratio = 2.0.pow(n / 12.0)
        // Converter step is fromRate/toRate input frames per output frame:
        // step = ratio reads the source faster/slower, shifting pitch by ratio.
        converter = DesktopRateConverter(
            fromRate = (sampleRate * ratio).roundToInt().coerceAtLeast(1),
            toRate = sampleRate,
            channels = channels,
        )
        stretcher = DesktopAudioSpeed(channels, sampleRate).apply {
            speed = (1.0 / ratio).toFloat()
        }
    }

    fun process(input: FloatArray, count: Int): FloatArray {
        val conv = converter ?: run {
            outputCount = count
            return input
        }
        val stretch = stretcher ?: run {
            outputCount = count
            return input
        }
        val resampled = conv.process(input, count)
        val out = stretch.process(resampled, conv.outputCount)
        outputCount = stretch.outputCount
        return out
    }

    /** Forgets held audio, for a seek or a change of track. */
    fun reset() {
        if (semitones != 0) rebuild()
        outputCount = 0
    }
}
