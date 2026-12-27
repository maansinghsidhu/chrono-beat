package com.northfield.chronobeat.domain.dsp

import com.northfield.chronobeat.domain.model.TimegrapherDot
import com.northfield.chronobeat.domain.model.TimegrapherFrame
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.round
import kotlin.math.sin

/** Configuration parameters supplied to [TimegrapherAnalyzer] per audio buffer. */
data class AnalyzerConfig(
    val liftAngleDeg: Double = 52.0,
    val noiseGateThreshold: Float = 0.30f,
    val gainMultiplier: Float = 1.0f,
    val manualBphOverride: Int? = null,
)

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
        config: AnalyzerConfig = AnalyzerConfig(),
    ): TimegrapherFrame {
        val filtered = bandpassFilter.processPcm16(samples, sampleCount)
        return analyzeFiltered(filtered, config)
    }

    fun processFloatBuffer(
        samples: FloatArray,
        sampleCount: Int = samples.size,
        config: AnalyzerConfig = AnalyzerConfig(),
    ): TimegrapherFrame {
        val filtered = bandpassFilter.processFloat(samples, sampleCount)
        return analyzeFiltered(filtered, config)
    }

    private fun analyzeFiltered(
        filtered: FloatArray,
        config: AnalyzerConfig,
    ): TimegrapherFrame {
        totalElapsedSec += filtered.size.toDouble() / sampleRateHz.toDouble()
        val batch = noiseGate.processBuffer(filtered, config.noiseGateThreshold, config.gainMultiplier)

        for (imp in batch.impulses) {
            if (impulses.size >= MAX_HISTORY_IMPULSES) impulses.removeFirst()
            impulses.addLast(imp)
        }

        val detection = bphDetector.detect(
            impulseTimestampsSec = impulses.map { it.timestampSec },
            fallbackBph = config.manualBphOverride ?: lastDetectedBph,
        )
        if (detection.confidencePct >= 45) {
            lastDetectedBph = detection.detectedBph
        }
        val activeBph = config.manualBphOverride ?: lastDetectedBph
        appendTraceDots(batch.impulses, activeBph)

        val computed = computeMetrics(activeBph, config.liftAngleDeg)
        val locked = impulses.size >= 6 && detection.confidencePct >= 40
        val qualityPct = computeSignalQuality(locked, detection.confidencePct)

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

    private fun appendTraceDots(newImpulses: List<EscapementImpulse>, activeBph: Int) {
        if (newImpulses.isEmpty() || impulses.size < 2) return
        val nominalBeatSec = 3600.0 / activeBph.toDouble()
        val anchor = anchorTimestampSec ?: impulses.first().timestampSec.also { anchorTimestampSec = it }
        for (imp in newImpulses) {
            val beatIndex = round((imp.timestampSec - anchor) / nominalBeatSec).toLong()
            // Positive phaseOffsetMs when watch beat arrives ahead of nominal reference (fast watch = + s/day)
            val phaseOffsetMs = (beatIndex * nominalBeatSec - (imp.timestampSec - anchor)) * 1000.0
            if (abs(phaseOffsetMs) > nominalBeatSec * 450.0) continue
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

    private fun computeSignalQuality(locked: Boolean, bphConfidence: Int): Int {
        if (!locked) return (impulses.size * 10).coerceAtMost(45)
        val avgSnr = impulses.takeLast(12).map { it.snrRatio.toDouble() }.average()
        val snrContribution = (avgSnr.coerceAtMost(12.0) / 12.0) * 35.0
        return ((bphConfidence * 0.65) + snrContribution).toInt().coerceIn(0, 100)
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
        smoothedBeatError = if (smoothedBeatError == 0.0) {
            rawBeatError
        } else {
            smoothedBeatError * 0.75 + rawBeatError * 0.25
        }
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
         * into horological rate (seconds per day), regressing tick and tock trains
         * independently so beat-error separation never biases short-window rates.
         */
        fun linearRegressionRateSecPerDay(dots: List<TimegrapherDot>): Double {
            val tickSlope = regressGroupRateSecPerDay(dots.filter { it.isTick })
            val tockSlope = regressGroupRateSecPerDay(dots.filter { !it.isTick })
            return when {
                tickSlope != null && tockSlope != null -> (tickSlope + tockSlope) / 2.0
                tickSlope != null -> tickSlope
                tockSlope != null -> tockSlope
                else -> regressGroupRateSecPerDay(dots) ?: 0.0
            }
        }

        private fun regressGroupRateSecPerDay(group: List<TimegrapherDot>): Double? {
            if (group.size < 2) return null
            val meanX = group.map { it.elapsedSec }.average()
            val meanY = group.map { it.phaseOffsetMs }.average()
            var num = 0.0
            var den = 0.0
            for (d in group) {
                val dx = d.elapsedSec - meanX
                val dy = d.phaseOffsetMs - meanY
                num += dx * dy
                den += dx * dx
            }
            return if (den < 1e-6) null else ((num / den) / 1000.0) * 86400.0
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
