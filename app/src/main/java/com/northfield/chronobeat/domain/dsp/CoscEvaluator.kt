package com.northfield.chronobeat.domain.dsp

import com.northfield.chronobeat.domain.model.CoscSummary
import com.northfield.chronobeat.domain.model.PositionMeasurement

/**
 * Evaluates recorded watch positions against ISO 3159 / COSC chronometer bench standards.
 */
object CoscEvaluator {
    const val COSC_MIN_RATE_SEC_DAY = -4.0
    const val COSC_MAX_RATE_SEC_DAY = 6.0
    const val COSC_MAX_POSITIONAL_DELTA = 10.0
    const val COSC_MAX_BEAT_ERROR_MS = 0.8
    const val COSC_MIN_AMPLITUDE_DEG = 220.0

    fun evaluate(measurements: List<PositionMeasurement>): CoscSummary {
        if (measurements.isEmpty()) {
            return CoscSummary(
                meanRateSecPerDay = 0.0,
                positionalDeltaSecPerDay = 0.0,
                maxBeatErrorMs = 0.0,
                meanAmplitudeDeg = 0.0,
                completedCount = 0,
                coscPassed = false,
                verdictLabel = "No positions recorded",
            )
        }

        val rates = measurements.map { it.rateSecPerDay }
        val meanRate = rates.average()
        val delta = (rates.max() - rates.min()).coerceAtLeast(0.0)
        val maxBeatError = measurements.maxOf { it.beatErrorMs }
        val meanAmp = measurements.map { it.amplitudeDeg }.average()

        val meetsRate = meanRate in COSC_MIN_RATE_SEC_DAY..COSC_MAX_RATE_SEC_DAY
        val meetsDelta = delta <= COSC_MAX_POSITIONAL_DELTA
        val meetsBeat = maxBeatError <= COSC_MAX_BEAT_ERROR_MS
        val meetsAmp = meanAmp >= COSC_MIN_AMPLITUDE_DEG
        val fullSweep = measurements.size >= 5
        val coscPassed = fullSweep && meetsRate && meetsDelta && meetsBeat && meetsAmp

        val verdict = when {
            !fullSweep -> "Record ${5 - measurements.size} more positions for COSC verdict"
            coscPassed -> "COSC ISO 3159 Chronometer Spec"
            !meetsAmp -> "Low amplitude (${meanAmp.toInt()}°) — service recommended"
            !meetsBeat -> "Beat error > 0.8 ms — stud adjustment needed"
            !meetsDelta -> "High positional delta — poise/lubrication check"
            else -> "Outside -4/+6 s/d — regulation recommended"
        }

        return CoscSummary(
            meanRateSecPerDay = meanRate,
            positionalDeltaSecPerDay = delta,
            maxBeatErrorMs = maxBeatError,
            meanAmplitudeDeg = meanAmp,
            completedCount = measurements.size,
            coscPassed = coscPassed,
            verdictLabel = verdict,
        )
    }
}
