package com.northfield.chronobeat.data.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import com.northfield.chronobeat.domain.dsp.BandpassFilter
import com.northfield.chronobeat.domain.dsp.BenchSignalSimulator
import com.northfield.chronobeat.domain.dsp.TimegrapherAnalyzer
import com.northfield.chronobeat.domain.model.MicGainProfile
import com.northfield.chronobeat.domain.model.TimegrapherFrame
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive

enum class CaptureSourceMode {
    BENCH_SIMULATOR,
    LIVE_MICROPHONE,
}

data class CaptureParams(
    val sourceMode: CaptureSourceMode = CaptureSourceMode.BENCH_SIMULATOR,
    val liftAngleDeg: Double = 53.0,
    val noiseGateThreshold: Float = 0.28f,
    val micGainProfile: MicGainProfile = MicGainProfile.INTERNAL_MIC,
    val manualBphOverride: Int? = null,
    val simTargetBph: Int = 21600,
    val simRateSecPerDay: Double = 2.8,
    val simBeatErrorMs: Double = 0.2,
    val simAmplitudeDeg: Double = 282.0,
)

/**
 * Streams 48 kHz acoustic frames from either Android [AudioRecord] or the deterministic
 * horological [BenchSignalSimulator] through [TimegrapherAnalyzer].
 */
class AudioCaptureEngine {

    @SuppressLint("MissingPermission")
    fun streamFrames(paramsProvider: () -> CaptureParams): Flow<TimegrapherFrame> = flow {
        val analyzer = TimegrapherAnalyzer(SAMPLE_RATE_HZ)
        val simulator = BenchSignalSimulator(SAMPLE_RATE_HZ)
        val initialParams = paramsProvider()

        if (initialParams.sourceMode == CaptureSourceMode.LIVE_MICROPHONE) {
            val minBuf = AudioRecord.getMinBufferSize(
                SAMPLE_RATE_HZ,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(FRAME_SAMPLES * 2)

            val recorder = runCatching {
                AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    SAMPLE_RATE_HZ,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuf * 2,
                )
            }.getOrNull()

            if (recorder != null && recorder.state == AudioRecord.STATE_INITIALIZED) {
                try {
                    recorder.startRecording()
                    val buffer = ShortArray(FRAME_SAMPLES)
                    while (currentCoroutineContext().isActive) {
                        val read = recorder.read(buffer, 0, buffer.size)
                        if (read > 0) {
                            val p = paramsProvider()
                            val frame = analyzer.processPcm16Buffer(
                                samples = buffer,
                                sampleCount = read,
                                liftAngleDeg = p.liftAngleDeg,
                                noiseGateThreshold = p.noiseGateThreshold,
                                gainMultiplier = p.micGainProfile.gainMultiplier,
                                manualBphOverride = p.manualBphOverride,
                            )
                            emit(frame)
                        } else {
                            delay(20L)
                        }
                    }
                    return@flow
                } finally {
                    runCatching { recorder.stop() }
                    runCatching { recorder.release() }
                }
            }
        }

        while (currentCoroutineContext().isActive) {
            val p = paramsProvider()
            val simPcm = simulator.nextFramePcm16(
                frameSamples = FRAME_SAMPLES,
                bph = p.manualBphOverride ?: p.simTargetBph,
                rateSecPerDay = p.simRateSecPerDay,
                beatErrorMs = p.simBeatErrorMs,
                liftAngleDeg = p.liftAngleDeg,
                amplitudeDeg = p.simAmplitudeDeg,
                ambientNoiseLevel = 0.014f,
            )
            val frame = analyzer.processPcm16Buffer(
                samples = simPcm,
                sampleCount = simPcm.size,
                liftAngleDeg = p.liftAngleDeg,
                noiseGateThreshold = p.noiseGateThreshold,
                gainMultiplier = p.micGainProfile.gainMultiplier,
                manualBphOverride = p.manualBphOverride,
            )
            emit(frame)
            delay(FRAME_CADENCE_MS)
        }
    }.flowOn(Dispatchers.Default)

    companion object {
        const val SAMPLE_RATE_HZ = BandpassFilter.DEFAULT_SAMPLE_RATE_HZ
        const val FRAME_SAMPLES = 2400
        const val FRAME_CADENCE_MS = 45L
    }
}
