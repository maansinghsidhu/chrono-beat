package com.northfield.chronobeat.domain.dsp

import kotlin.math.abs
import kotlin.math.max

/** Detected escapement impulse packet extracted above the adaptive noise gate. */
data class EscapementImpulse(
    val timestampSec: Double,
    val peakAmplitude: Float,
    val packetDurationMs: Double,
    val snrRatio: Float,
)

/** Result of gating one filtered audio buffer. */
data class NoiseGateBatch(
    val impulses: List<EscapementImpulse>,
    val noiseFloorNorm: Float,
    val peakEnvelopeNorm: Float,
    val downsampledWaveform: List<Float>,
)

/**
 * Adaptive SNR impulse separator that isolates sharp tick/tock mechanical bursts
 * while rejecting steady background noise and double-triggers within the 45 ms refractory window.
 * Uses overlap-save tail buffering so escapement packets straddling buffer boundaries are never clipped.
 */
class AdaptiveNoiseGate(
    private val sampleRateHz: Int = BandpassFilter.DEFAULT_SAMPLE_RATE_HZ,
) {
    private var runningNoiseFloor = 0.015f
    private var lastImpulseSampleIndex = -10_000L
    private var totalSamplesProcessed = 0L
    private var carryEnvelope = FloatArray(0)

    fun reset() {
        runningNoiseFloor = 0.015f
        lastImpulseSampleIndex = -10_000L
        totalSamplesProcessed = 0L
        carryEnvelope = FloatArray(0)
    }

    /**
     * Extracts escapement impulses from a bandpass-filtered buffer.
     *
     * @param filteredSamples Bandpass-filtered audio samples in [-1, 1] scale.
     * @param thresholdNorm User noise-gate floor (0.05..0.95) controlling minimum detection trigger.
     * @param gainMultiplier Front-end hardware gain multiplier (e.g. piezo vs internal mic).
     */
    fun processBuffer(
        filteredSamples: FloatArray,
        thresholdNorm: Float,
        gainMultiplier: Float = 1.0f,
    ): NoiseGateBatch {
        if (filteredSamples.isEmpty()) {
            return NoiseGateBatch(emptyList(), runningNoiseFloor, 0f, emptyList())
        }

        val clampedSensitivity = thresholdNorm.coerceIn(0.05f, 0.95f)
        val combined = FloatArray(carryEnvelope.size + filteredSamples.size)
        carryEnvelope.copyInto(combined, destinationOffset = 0)
        var peakVal = 0f
        for (i in filteredSamples.indices) {
            val amplified = (abs(filteredSamples[i]) * gainMultiplier).coerceAtMost(1.0f)
            combined[carryEnvelope.size + i] = amplified
            if (amplified > peakVal) peakVal = amplified
        }

        val estimatedFloor = estimateTrimmedFloor(combined)
        runningNoiseFloor = (runningNoiseFloor * 0.85f + estimatedFloor * 0.15f).coerceIn(0.002f, 0.5f)
        val effectiveGate = max(
            clampedSensitivity * 0.45f,
            runningNoiseFloor * (2.2f + clampedSensitivity * 3.0f),
        )

        val packetLookahead = (sampleRateHz * PACKET_WINDOW_MS / 1000.0).toInt()
        val scanLimit = (combined.size - packetLookahead).coerceAtLeast(0)
        val impulses = scanImpulses(combined, scanLimit, packetLookahead, effectiveGate)
        carryEnvelope = combined.copyOfRange(scanLimit, combined.size)
        totalSamplesProcessed += scanLimit

        val waveform = downsampleWaveform(filteredSamples, gainMultiplier, WAVEFORM_POINTS)
        return NoiseGateBatch(
            impulses = impulses,
            noiseFloorNorm = runningNoiseFloor,
            peakEnvelopeNorm = peakVal,
            downsampledWaveform = waveform,
        )
    }

    private fun scanImpulses(
        absEnvelope: FloatArray,
        scanLimit: Int,
        packetLookahead: Int,
        effectiveGate: Float,
    ): List<EscapementImpulse> {
        val refractorySamples = (sampleRateHz * REFRACTORY_MS / 1000.0).toLong()
        val impulses = mutableListOf<EscapementImpulse>()

        var idx = 0
        while (idx < scanLimit) {
            val sampleVal = absEnvelope[idx]
            val globalIdx = totalSamplesProcessed + idx
            val pastRefractory = globalIdx - lastImpulseSampleIndex >= refractorySamples
            if (sampleVal < effectiveGate || !pastRefractory) {
                idx++
                continue
            }
            val windowEnd = (idx + packetLookahead).coerceAtMost(absEnvelope.size)
            val (localPeakIdx, localPeak) = findLocalPeak(absEnvelope, idx, windowEnd)
            val packetMs = measurePacketDurationMs(absEnvelope, idx, windowEnd, localPeak)
            val peakGlobalIdx = totalSamplesProcessed + localPeakIdx
            lastImpulseSampleIndex = peakGlobalIdx
            impulses.add(
                EscapementImpulse(
                    timestampSec = peakGlobalIdx.toDouble() / sampleRateHz.toDouble(),
                    peakAmplitude = localPeak,
                    packetDurationMs = packetMs,
                    snrRatio = (localPeak / max(runningNoiseFloor, 0.002f)).coerceIn(1f, 50f),
                ),
            )
            idx = windowEnd
        }
        return impulses
    }

    private fun findLocalPeak(
        envelope: FloatArray,
        startIdx: Int,
        endIdx: Int,
    ): Pair<Int, Float> {
        var bestVal = envelope[startIdx]
        var bestIdx = startIdx
        for (j in startIdx until endIdx) {
            if (envelope[j] > bestVal) {
                bestVal = envelope[j]
                bestIdx = j
            }
        }
        return bestIdx to bestVal
    }

    private fun estimateTrimmedFloor(absEnvelope: FloatArray): Float {
        if (absEnvelope.size < 16) return absEnvelope.average().toFloat()
        val step = max(1, absEnvelope.size / 128)
        val sampled = mutableListOf<Float>()
        var i = 0
        while (i < absEnvelope.size) {
            sampled.add(absEnvelope[i])
            i += step
        }
        sampled.sort()
        val medianIdx = (sampled.size * 0.40).toInt().coerceIn(0, sampled.lastIndex)
        return sampled[medianIdx]
    }

    private fun measurePacketDurationMs(
        envelope: FloatArray,
        startIdx: Int,
        endIdx: Int,
        peak: Float,
    ): Double {
        val quarterPeak = peak * 0.25f
        var firstIdx = startIdx
        var lastIdx = startIdx
        for (i in startIdx until endIdx) {
            if (envelope[i] >= quarterPeak) {
                if (firstIdx == startIdx && envelope[firstIdx] < quarterPeak) firstIdx = i
                lastIdx = i
            }
        }
        val spanSamples = (lastIdx - firstIdx).coerceAtLeast(1)
        return (spanSamples.toDouble() / sampleRateHz.toDouble()) * 1000.0
    }

    private fun downsampleWaveform(
        samples: FloatArray,
        gainMultiplier: Float,
        targetPoints: Int,
    ): List<Float> {
        if (samples.isEmpty()) return emptyList()
        val bucketSize = max(1, samples.size / targetPoints)
        val result = ArrayList<Float>(targetPoints)
        var i = 0
        while (i < samples.size && result.size < targetPoints) {
            val end = (i + bucketSize).coerceAtMost(samples.size)
            var signedPeak = 0f
            for (j in i until end) {
                val v = (samples[j] * gainMultiplier).coerceIn(-1f, 1f)
                if (abs(v) > abs(signedPeak)) signedPeak = v
            }
            result.add(signedPeak)
            i += bucketSize
        }
        return result
    }

    companion object {
        private const val REFRACTORY_MS = 45.0
        private const val PACKET_WINDOW_MS = 18.0
        private const val WAVEFORM_POINTS = 96
    }
}
