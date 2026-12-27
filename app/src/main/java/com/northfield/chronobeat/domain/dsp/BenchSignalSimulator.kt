package com.northfield.chronobeat.domain.dsp

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/** Configuration parameters for synthetic mechanical watch escapement generation. */
data class SimulationConfig(
    val frameSamples: Int = 2400,
    val bph: Int = 28800,
    val rateSecPerDay: Double = 2.4,
    val beatErrorMs: Double = 0.2,
    val liftAngleDeg: Double = 52.0,
    val amplitudeDeg: Double = 285.0,
    val ambientNoiseLevel: Float = 0.015f,
)

/**
 * Deterministic 48 kHz synthetic mechanical escapement audio generator for offline bench testing,
 * user demonstrations, and automated E2E verification without requiring physical watch hardware.
 */
class BenchSignalSimulator(
    private val sampleRateHz: Int = BandpassFilter.DEFAULT_SAMPLE_RATE_HZ,
) {
    private var sampleCursor = 0L
    private var beatIndex = 0L
    private val rng = Random(42)

    fun reset() {
        sampleCursor = 0L
        beatIndex = 0L
    }

    /**
     * Generates a 48 kHz PCM-16 frame containing realistic 3-part escapement impulses
     * (unlocking, pallet impulse, drop) with configurable rate drift, beat error, and amplitude.
     */
    fun nextFramePcm16(config: SimulationConfig = SimulationConfig()): ShortArray {
        val out = ShortArray(config.frameSamples)
        val nominalBeatSec = 3600.0 / config.bph.toDouble()
        val rateFactor = 1.0 - (config.rateSecPerDay / 86400.0)
        val actualBeatSec = nominalBeatSec * rateFactor
        val beatErrorSec = config.beatErrorMs / 1000.0

        val fBalanceHz = config.bph.toDouble() / 7200.0
        val ratio = ((config.liftAngleDeg / 2.0) / config.amplitudeDeg.coerceIn(120.0, 340.0))
            .coerceIn(0.05, 0.9)
        val targetPacketSec = kotlin.math.asin(ratio) / (PI * fBalanceHz)
        val packetSamples = (targetPacketSec * sampleRateHz).toInt().coerceIn(80, 650)

        val frameStartSample = sampleCursor
        val frameEndSample = sampleCursor + config.frameSamples

        for (i in 0 until config.frameSamples) {
            val noise = ((rng.nextFloat() * 2f - 1f) * config.ambientNoiseLevel)
            out[i] = (noise * 32767f).toInt().coerceIn(-32767, 32767).toShort()
        }

        var generating = true
        while (generating) {
            val isTick = (beatIndex and 1L) == 0L
            val offsetSec = if (isTick) 0.0 else beatErrorSec
            val eventSec = beatIndex * actualBeatSec + offsetSec
            val eventSample = (eventSec * sampleRateHz).toLong()

            if (eventSample >= frameEndSample) {
                generating = false
            } else {
                if (eventSample + packetSamples >= frameStartSample) {
                    injectEscapementPacket(
                        buffer = out,
                        frameStartSample = frameStartSample,
                        packetStartSample = eventSample,
                        packetSamples = packetSamples,
                    )
                }
                if (eventSample + packetSamples > frameEndSample) {
                    generating = false
                } else {
                    beatIndex++
                }
            }
        }

        sampleCursor = frameEndSample
        return out
    }

    private fun injectEscapementPacket(
        buffer: ShortArray,
        frameStartSample: Long,
        packetStartSample: Long,
        packetSamples: Int,
    ) {
        val unlockOffset = 0
        val impulseOffset = (packetSamples * 0.42).toInt()
        val dropOffset = (packetSamples * 0.88).toInt()

        for (local in 0 until packetSamples) {
            val globalSample = packetStartSample + local
            val bufIdx = (globalSample - frameStartSample).toInt()
            if (bufIdx !in buffer.indices) continue

            val tSec = local.toDouble() / sampleRateHz.toDouble()
            val unlockEnv = exp(-abs(local - unlockOffset).toDouble() / 16.0) * 0.55
            val impulseEnv = exp(-abs(local - impulseOffset).toDouble() / 22.0) * 0.90
            val dropEnv = exp(-abs(local - dropOffset).toDouble() / 14.0) * 0.45

            val carrier = sin(2.0 * PI * 4600.0 * tSec) * 0.65 + sin(2.0 * PI * 7800.0 * tSec) * 0.35
            val signal = (unlockEnv + impulseEnv + dropEnv) * carrier * 0.72
            val combined = (buffer[bufIdx] / 32767.0) + signal
            buffer[bufIdx] = (combined * 32767.0).toInt().coerceIn(-32767, 32767).toShort()
        }
    }
}
