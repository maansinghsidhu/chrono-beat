package com.northfield.chronobeat.domain.dsp

import com.northfield.chronobeat.domain.model.TimegrapherDot
import com.northfield.chronobeat.domain.model.TimegrapherFrame
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.round
import kotlin.math.sin

/**
 * Real-time mechanical watch timegrapher DSP engine.
 * Combines 2-14 kHz bandpass filtering, adaptive SNR impulse extraction,
 * BPH autocorrelation detection, OLS linear-regression rate drift (s/day),
 * tick/tock beat-error calculation (ms), and lift-angle-compensated amplitude estimation.
 */
class TimegrapherAnalyzer(
    private val sampleRateHz: Int = BandpassFilter.DEFAULT_SAMPLE_RATE_HZ,
) {
    private val bandpassFilter = BandpassFilter(sampleRateHz)
    private val noiseGate = AdaptiveNoiseGate(sampleRateHz)
    private val bphDetector = BphAutocorrelationDetector()

    private val impulses = ArrayDeque<EscapementImpulse>(MAX_HISTORY_IMPULSES)
    private val dots = ArrayDeque<TimegrapherDot>(MAX_TRACE_DOTS)
    private var smoothedRate = 0.0
    private var smoothedBeatError = 0.0
    private var smoothedAmplitude = 0.0
    private var anchorTimestampSec: Double? = null
    private var lastDetectedBph = 28800
    private var totalElapsedSec = 0.0

    fun reset() {
        bandpassFilter.reset()
        noiseGate.reset()
        impulses.clear()
        dots.clear()
        smoothedRate = 0.0
        smoothedBeatError = 0.0
        smoothedAmplitude = 0.0
        anchorTimestampSec = null
        totalElapsedSec = 0.0
    }

    fun processPcm16Buffer(
        samples: ShortArray,
        sampleCount: Int = samples.size,
        liftAngleDeg: Double = 52.0,
        noiseGateThreshold: Float = 0.30f,
        gainMultiplier: Float = 1.0f,
        manualBphOverride: Int? = null,
    ): TimegrapherFrame {
        val filtered = bandpassFilter.processPcm16(samples, sampleCount)
        return analyzeFiltered(
            filtered = filtered,
            liftAngleDeg = liftAngleDeg,
            noiseGateThreshold = noiseGateThreshold,
            gainMultiplier = gainMultiplier,
            manualBphOverride = manualBphOverride,
        )
    }

    fun processFloatBuffer(
        samples: FloatArray,
        sampleCount: Int = samples.size,
        liftAngleDeg: Double = 52.0,
        noiseGateThreshold: Float = 0.30f,
        gainMultiplier: Float = 1.0f,
        manualBphOverride: Int? = null,
    ): TimegrapherFrame {
        val filtered = bandpassFilter.processFloat(samples, sampleCount)
        return analyzeFiltered(
            filtered = filtered,
            liftAngleDeg = liftAngleDeg,
            noiseGateThreshold = noiseGateThreshold,
            gainMultiplier = gainMultiplier,
            manualBphOverride = manualBphOverride,
        )
    }

    private fun analyzeFiltered(
        filtered: FloatArray,
        liftAngleDeg: Double,
        noiseGateThreshold: Float,
        gainMultiplier: Float,
        manualBphOverride: Int?,
    ): TimegrapherFrame {
        totalElapsedSec += filtered.size.toDouble() / sampleRateHz.toDouble()
        val batch = noiseGate.processBuffer(filtered, noiseGateThreshold, gainMultiplier)

        for (imp in batch.impulses) {
            if (impulses.size >= MAX_HISTORY_IMPULSES) impulses.removeFirst()
            impulses.addLast(imp)
        }

        val timestamps = impulses.map { it.timestampSec }
        val detection = bphDetector.detect(timestamps, fallbackBph = manualBphOverride ?: lastDetectedBph)
        if (detection.confidencePct >= 45) {
            lastDetectedBph = detection.detectedBph
        }
        val activeBph = manualBphOverride ?: lastDetectedBph
        val nominalBeatSec = 3600.0 / activeBph.toDouble()

        if (batch.impulses.isNotEmpty() && impulses.size >= 2) {
            val anchor = anchorTimestampSec ?: impulses.first().timestampSec.also { anchorTimestampSec = it }
            for (imp in batch.impulses) {
                val beatIndex = round((imp.timestampSec - anchor) / nominalBeatSec).toLong()
                val phaseOffsetMs = ((imp.timestampSec - anchor) - beatIndex * nominalBeatSec) * 1000.0
                if (abs(phaseOffsetMs) <= nominalBeatSec * 450.0) {
                    val isTick = (beatIndex and 1L) == 0L
                    if (dots.size >= MAX_TRACE_DOTS) dots.removeFirst()
                    dots.addLast(
                        TimegrapherDot(
                            elapsedSec = imp.timestampSec - anchor,
                            phaseOffsetMs = phaseOffsetMs,
                            isTick = isTick,
                            confidence = (imp.snrRatio / 10f).coerceIn(0.2f, 1.0f),
                        ),
                    )
                }
            }
        }

        val computed = computeMetrics(activeBph, liftAngleDeg)
        val locked = impulses.size >= 6 && detection.confidencePct >= 40
        val avgSnr = if (impulses.isEmpty()) 0.0 else impulses.takeLast(12).map { it.snrRatio.toDouble() }.average()
        val qualityPct = if (!locked) {
            (impulses.size * 10).coerceAtMost(45)
        } else {
            ((detection.confidencePct * 0.65) + (avgSnr.coerceAtMost(12.0) / 12.0 * 35.0)).toInt().coerceIn(0, 100)
        }

        return TimegrapherFrame(
            rateSecPerDay = computed.rateSecPerDay,
            beatErrorMs = computed.beatErrorMs,
            amplitudeDeg = computed.amplitudeDeg,
            detectedBph = detection.detectedBph,
            activeBph = activeBph,
            signalQualityPct = qualityPct,
            noiseFloorNorm = batch.noiseFloorNorm,
            peakEnvelopeNorm = batch.peakEnvelopeNorm,
            waveformSamples = batch.downsampledWaveform,
            traceDots = dots.toList(),
            impulseCount = impulses.size,
            elapsedSec = totalElapsedSec,
            isSignalLocked = locked,
        )
    }

    private fun computeMetrics(activeBph: Int, liftAngleDeg: Double): ComputedMetrics {
        if (dots.size < 4) {
            return ComputedMetrics(smoothedRate, smoothedBeatError, smoothedAmplitude)
        }

        val recentDots = dots.takeLast(60)
        val rawRate = linearRegressionRateSecPerDay(recentDots)
        val tickDots = recentDots.filter { it.isTick }
        val tockDots = recentDots.filter { !it.isTick }
        val rawBeatError = if (tickDots.isNotEmpty() && tockDots.isNotEmpty()) {
            abs(tockDots.map { it.phaseOffsetMs }.average() - tickDots.map { it.phaseOffsetMs }.average())
                .coerceIn(0.0, 9.9)
        } else {
            0.0
        }

        val recentPackets = impulses.takeLast(16).map { it.packetDurationMs }
        val rawAmp = if (recentPackets.isNotEmpty()) {
            estimateAmplitudeDeg(
                bph = activeBph,
                liftAngleDeg = liftAngleDeg,
                medianPacketDurationMs = median(recentPackets),
            )
        } else {
            0.0
        }

        smoothedRate = if (smoothedRate == 0.0) rawRate else smoothedRate * 0.72 + rawRate * 0.28
        smoothedBeatError = if (smoothedBeatError == 0.0) rawBeatError else smoothedBeatError * 0.75 + rawBeatError * 0.25
        smoothedAmplitude = if (smoothedAmplitude == 0.0) rawAmp else smoothedAmplitude * 0.78 + rawAmp * 0.22

        return ComputedMetrics(
            rateSecPerDay = smoothedRate.coerceIn(-999.0, 999.0),
            beatErrorMs = smoothedBeatError.coerceIn(0.0, 9.9),
            amplitudeDeg = smoothedAmplitude,
        )
    }

    private data class ComputedMetrics(
        val rateSecPerDay: Double,
        val beatErrorMs: Double,
        val amplitudeDeg: Double,
    )

    companion object {
        private const val MAX_HISTORY_IMPULSES = 120
        private const val MAX_TRACE_DOTS = 160

        /**
         * Ordinary least-squares regression converting phase drift slope (ms/s)
         * into horological rate (seconds per day).
         */
        fun linearRegressionRateSecPerDay(dots: List<TimegrapherDot>): Double {
            if (dots.size < 2) return 0.0
            val meanX = dots.map { it.elapsedSec }.average()
            val meanY = dots.map { it.phaseOffsetMs }.average()
            var num = 0.0
            var den = 0.0
            for (d in dots) {
                val dx = d.elapsedSec - meanX
                val dy = d.phaseOffsetMs - meanY
                num += dx * dy
                den += dx * dx
            }
            if (den < 1e-6) return 0.0
            val slopeMsPerSec = num / den
            return (slopeMsPerSec / 1000.0) * 86400.0
        }

        /**
         * Computes balance wheel amplitude from escapement packet duration (ms),
         * balance frequency (BPH / 7200), and caliber lift angle (degrees).
         */
        fun estimateAmplitudeDeg(
            bph: Int,
            liftAngleDeg: Double,
            medianPacketDurationMs: Double,
        ): Double {
            val fBalanceHz = bph.toDouble() / 7200.0
            val dtSec = (medianPacketDurationMs / 1000.0).coerceIn(0.0025, 0.020)
            val sinArg = (PI * fBalanceHz * dtSec).coerceIn(0.04, 1.25)
            val sinVal = sin(sinArg).coerceAtLeast(0.05)
            val amplitude = (liftAngleDeg.coerceIn(30.0, 68.0) / 2.0) / sinVal
            return amplitude.coerceIn(120.0, 340.0)
        }

        private fun median(values: List<Double>): Double {
            val sorted = values.sorted()
            val mid = sorted.size / 2
            return if (sorted.size % 2 == 0) (sorted[mid - 1] + sorted[mid]) / 2.0 else sorted[mid]
        }
    }
}
