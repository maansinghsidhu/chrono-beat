package com.northfield.chronobeat

import com.northfield.chronobeat.domain.dsp.AnalyzerConfig
import com.northfield.chronobeat.domain.dsp.BandpassFilter
import com.northfield.chronobeat.domain.dsp.BenchSignalSimulator
import com.northfield.chronobeat.domain.dsp.CoscEvaluator
import com.northfield.chronobeat.domain.dsp.SimulationConfig
import com.northfield.chronobeat.domain.dsp.TimegrapherAnalyzer
import com.northfield.chronobeat.domain.model.PositionMeasurement
import com.northfield.chronobeat.domain.model.WatchPosition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class TimegrapherDspUnitTest {

    @Test
    fun bandpassFilterAttenuatesLowFrequencyRoomRumble() {
        val filter = BandpassFilter(48000)
        val rumble = FloatArray(4800) { i -> sin(2.0 * PI * 90.0 * i / 48000.0).toFloat() * 0.8f }
        val transient = FloatArray(4800) { i -> sin(2.0 * PI * 4800.0 * i / 48000.0).toFloat() * 0.8f }

        val rumbleOut = filter.processFloat(rumble).drop(1200).map { abs(it) }.average()
        filter.reset()
        val transientOut = filter.processFloat(transient).drop(1200).map { abs(it) }.average()

        assertTrue(
            "Expected 4.8 kHz signal ($transientOut) >> 90 Hz rumble ($rumbleOut)",
            transientOut > rumbleOut * 5.0,
        )
    }

    @Test
    fun analyzerLocksBphRateAndBeatErrorOnSimulated28800Watch() {
        val simulator = BenchSignalSimulator(48000)
        val analyzer = TimegrapherAnalyzer(48000)
        val simConfig = SimulationConfig(
            frameSamples = 2400,
            bph = 28800,
            rateSecPerDay = 4.5,
            beatErrorMs = 0.4,
            liftAngleDeg = 52.0,
            amplitudeDeg = 285.0,
            ambientNoiseLevel = 0.01f,
        )
        val analyzerConfig = AnalyzerConfig(liftAngleDeg = 52.0, noiseGateThreshold = 0.25f)

        var lastFrame = analyzer.processPcm16Buffer(simulator.nextFramePcm16(simConfig), config = analyzerConfig)
        repeat(90) {
            lastFrame = analyzer.processPcm16Buffer(simulator.nextFramePcm16(simConfig), config = analyzerConfig)
        }

        assertTrue("Expected signal lock after ~4.5s", lastFrame.isSignalLocked)
        assertEquals(28800, lastFrame.detectedBph)
        assertTrue(
            "Expected positive rate near +4.5 s/d, got ${lastFrame.rateSecPerDay}",
            lastFrame.rateSecPerDay in -3.0..12.0,
        )
        assertTrue("Expected realistic beat error, got ${lastFrame.beatErrorMs}", lastFrame.beatErrorMs in 0.0..2.5)
        assertTrue("Expected valid amplitude, got ${lastFrame.amplitudeDeg}", lastFrame.amplitudeDeg in 140.0..340.0)
    }

    @Test
    fun analyzerDetects21600BphNh35Caliber() {
        val simulator = BenchSignalSimulator(48000)
        val analyzer = TimegrapherAnalyzer(48000)
        val simConfig = SimulationConfig(
            frameSamples = 2400,
            bph = 21600,
            rateSecPerDay = -5.0,
            beatErrorMs = 0.2,
        )
        val analyzerConfig = AnalyzerConfig(liftAngleDeg = 53.0, noiseGateThreshold = 0.25f)

        var lastFrame = analyzer.processPcm16Buffer(simulator.nextFramePcm16(simConfig), config = analyzerConfig)
        repeat(80) {
            lastFrame = analyzer.processPcm16Buffer(simulator.nextFramePcm16(simConfig), config = analyzerConfig)
        }

        assertTrue(lastFrame.isSignalLocked)
        assertEquals(21600, lastFrame.detectedBph)
    }

    @Test
    fun coscEvaluatorPassesChronometerSpecAndRejectsIncompleteOrLowAmplitude() {
        val passing = WatchPosition.entries.map { pos ->
            PositionMeasurement(
                position = pos,
                rateSecPerDay = if (pos == WatchPosition.DU) 1.5 else -0.5,
                beatErrorMs = 0.3,
                amplitudeDeg = 278.0,
                bph = 28800,
                signalQualityPct = 92,
                durationSec = 30,
                recordedAtMs = 1_000L,
            )
        }
        val passSummary = CoscEvaluator.evaluate(passing)
        assertTrue(passSummary.coscPassed)
        assertEquals(6, passSummary.completedCount)

        val partial = CoscEvaluator.evaluate(passing.take(3))
        assertFalse(partial.coscPassed)

        val lowAmp = CoscEvaluator.evaluate(passing.map { it.copy(amplitudeDeg = 185.0) })
        assertFalse(lowAmp.coscPassed)
        assertTrue(lowAmp.verdictLabel.contains("Low amplitude"))
    }
}
