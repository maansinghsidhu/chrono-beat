package com.northfield.chronobeat.domain.dsp

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Cascaded 2nd-order Butterworth bandpass filter (2 kHz - 14 kHz at 48 kHz)
 * isolating mechanical escapement metallic transients from ambient room rumble.
 */
class BandpassFilter(
    sampleRateHz: Int = DEFAULT_SAMPLE_RATE_HZ,
    highPassCutoffHz: Double = 2000.0,
    lowPassCutoffHz: Double = 14000.0,
) {
    private val hpBiquad = Biquad.highPass(sampleRateHz.toDouble(), highPassCutoffHz)
    private val lpBiquad = Biquad.lowPass(sampleRateHz.toDouble(), lowPassCutoffHz)

    fun reset() {
        hpBiquad.reset()
        lpBiquad.reset()
    }

    fun processPcm16(samples: ShortArray, count: Int = samples.size): FloatArray {
        val output = FloatArray(count)
        for (i in 0 until count) {
            val normalized = samples[i] / 32768.0f
            output[i] = lpBiquad.process(hpBiquad.process(normalized))
        }
        return output
    }

    fun processFloat(samples: FloatArray, count: Int = samples.size): FloatArray {
        val output = FloatArray(count)
        for (i in 0 until count) {
            output[i] = lpBiquad.process(hpBiquad.process(samples[i]))
        }
        return output
    }

    private class Biquad(
        private val b0: Double,
        private val b1: Double,
        private val b2: Double,
        private val a1: Double,
        private val a2: Double,
    ) {
        private var z1 = 0.0
        private var z2 = 0.0

        fun reset() {
            z1 = 0.0
            z2 = 0.0
        }

        fun process(input: Float): Float {
            val x = input.toDouble()
            val y = b0 * x + z1
            z1 = b1 * x - a1 * y + z2
            z2 = b2 * x - a2 * y
            return y.toFloat()
        }

        companion object {
            private val BUTTERWORTH_Q = 1.0 / sqrt(2.0)

            fun highPass(sampleRate: Double, cutoffHz: Double): Biquad {
                val w0 = 2.0 * PI * cutoffHz / sampleRate
                val alpha = sin(w0) / (2.0 * BUTTERWORTH_Q)
                val cosW0 = cos(w0)
                val a0 = 1.0 + alpha
                return Biquad(
                    b0 = ((1.0 + cosW0) / 2.0) / a0,
                    b1 = (-(1.0 + cosW0)) / a0,
                    b2 = ((1.0 + cosW0) / 2.0) / a0,
                    a1 = (-2.0 * cosW0) / a0,
                    a2 = (1.0 - alpha) / a0,
                )
            }

            fun lowPass(sampleRate: Double, cutoffHz: Double): Biquad {
                val w0 = 2.0 * PI * cutoffHz / sampleRate
                val alpha = sin(w0) / (2.0 * BUTTERWORTH_Q)
                val cosW0 = cos(w0)
                val a0 = 1.0 + alpha
                return Biquad(
                    b0 = ((1.0 - cosW0) / 2.0) / a0,
                    b1 = (1.0 - cosW0) / a0,
                    b2 = ((1.0 - cosW0) / 2.0) / a0,
                    a1 = (-2.0 * cosW0) / a0,
                    a2 = (1.0 - alpha) / a0,
                )
            }
        }
    }

    companion object {
        const val DEFAULT_SAMPLE_RATE_HZ = 48000
    }
}
