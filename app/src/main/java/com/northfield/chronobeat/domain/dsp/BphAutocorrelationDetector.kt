package com.northfield.chronobeat.domain.dsp

import com.northfield.chronobeat.domain.model.CaliberCatalog
import kotlin.math.abs
import kotlin.math.exp

/** Result of BPH autocorrelation frequency detection. */
data class BphDetectionResult(
    val detectedBph: Int,
    val confidencePct: Int,
)

/**
 * Autocorrelation-style beat-per-hour detector evaluating inter-impulse intervals
 * against standard horological oscillation rates (18,000 - 36,000 BPH).
 */
class BphAutocorrelationDetector {

    fun detect(impulseTimestampsSec: List<Double>, fallbackBph: Int = 28800): BphDetectionResult {
        if (impulseTimestampsSec.size < 4) {
            return BphDetectionResult(fallbackBph, confidencePct = 0)
        }

        val intervals = ArrayList<Double>(impulseTimestampsSec.size - 1)
        for (i in 1 until impulseTimestampsSec.size) {
            val dt = impulseTimestampsSec[i] - impulseTimestampsSec[i - 1]
            if (dt in 0.06..0.60) {
                intervals.add(dt)
            }
        }
        if (intervals.isEmpty()) {
            return BphDetectionResult(fallbackBph, confidencePct = 0)
        }

        var bestBph = fallbackBph
        var bestScore = -1.0

        for (candidateBph in CaliberCatalog.supportedBphRates) {
            val nominalBeatSec = 3600.0 / candidateBph.toDouble()
            var candidateScore = 0.0
            for (dt in intervals) {
                val singleBeatErr = abs(dt - nominalBeatSec) / nominalBeatSec
                val doubleBeatErr = abs(dt - 2.0 * nominalBeatSec) / (2.0 * nominalBeatSec)
                val minErr = minOf(singleBeatErr, doubleBeatErr * 1.35)
                candidateScore += exp(-(minErr * minErr) / 0.008)
            }
            val normalizedScore = candidateScore / intervals.size.toDouble()
            if (normalizedScore > bestScore) {
                bestScore = normalizedScore
                bestBph = candidateBph
            }
        }

        val confidence = (bestScore * 100.0).toInt().coerceIn(0, 100)
        return BphDetectionResult(detectedBph = bestBph, confidencePct = confidence)
    }
}
