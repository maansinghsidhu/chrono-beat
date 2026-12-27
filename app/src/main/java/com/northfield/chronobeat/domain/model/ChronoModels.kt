package com.northfield.chronobeat.domain.model

import kotlinx.serialization.Serializable

/** Commercial entitlement tier for ChronoBeat. */
enum class AppTier {
    FREE,
    PRO,
}

/** Standard 6-position COSC watch testing orientations. */
enum class WatchPosition(
    val code: String,
    val title: String,
    val subtitle: String,
) {
    DU("DU", "Dial Up", "Horizontal face up"),
    DD("DD", "Dial Down", "Horizontal crystal down"),
    CU("CU", "Crown Up", "Vertical crown at 12"),
    CD("CD", "Crown Down", "Vertical crown at 6"),
    CL("CL", "Crown Left", "Vertical crown at 9"),
    CR("CR", "Crown Right", "Vertical crown at 3"),
}

/** Acoustic pickup input profile with calibrated front-end gain multiplier. */
enum class MicGainProfile(
    val id: String,
    val label: String,
    val gainMultiplier: Float,
    val description: String,
) {
    INTERNAL_MIC("internal", "Internal Mic", 1.0f, "Phone bottom microphone (caseback contact)"),
    CLIP_ON_PIEZO("piezo", "Clip-On Piezo", 2.6f, "Passive piezo watch clamp (+8.3 dB)"),
    USB_C_PREAMP("usbc", "USB-C Preamp", 1.5f, "External USB-C DAC / condenser pickup (+3.5 dB)"),
}

/** Built-in horological caliber preset with factory lift angle and beat frequency. */
@Serializable
data class CaliberPreset(
    val id: String,
    val name: String,
    val manufacturer: String,
    val bph: Int,
    val liftAngleDeg: Double,
    val minExpectedRateSecPerDay: Double,
    val maxExpectedRateSecPerDay: Double,
    val notes: String,
)

/** Curated reference catalog of common mechanical watch calibers. */
object CaliberCatalog {
    val supportedBphRates = listOf(18000, 19800, 21600, 25200, 28800, 36000)

    val presets: List<CaliberPreset> = listOf(
        CaliberPreset(
            id = "nh35a",
            name = "NH35A / 4R35",
            manufacturer = "Seiko / TMI",
            bph = 21600,
            liftAngleDeg = 53.0,
            minExpectedRateSecPerDay = -20.0,
            maxExpectedRateSecPerDay = 40.0,
            notes = "Workhorse 3 Hz hacking automatic; factory spec -20/+40 s/d.",
        ),
        CaliberPreset(
            id = "eta_2824",
            name = "ETA 2824-2 / SW200",
            manufacturer = "ETA / Sellita",
            bph = 28800,
            liftAngleDeg = 50.0,
            minExpectedRateSecPerDay = -12.0,
            maxExpectedRateSecPerDay = 12.0,
            notes = "High-beat 4 Hz Swiss standard; Elaboré/Top -7/+7 to -4/+6 s/d.",
        ),
        CaliberPreset(
            id = "miyota_9015",
            name = "Miyota 9015",
            manufacturer = "Citizen Miyota",
            bph = 28800,
            liftAngleDeg = 51.0,
            minExpectedRateSecPerDay = -10.0,
            maxExpectedRateSecPerDay = 30.0,
            notes = "Slim 4 Hz Japanese caliber; 51° lift angle.",
        ),
        CaliberPreset(
            id = "seiko_7s26",
            name = "Seiko 7S26",
            manufacturer = "Seiko",
            bph = 21600,
            liftAngleDeg = 53.0,
            minExpectedRateSecPerDay = -20.0,
            maxExpectedRateSecPerDay = 40.0,
            notes = "Classic non-hacking 3 Hz caliber; 53° lift angle.",
        ),
        CaliberPreset(
            id = "eta_2892",
            name = "ETA 2892-A2",
            manufacturer = "ETA",
            bph = 28800,
            liftAngleDeg = 51.0,
            minExpectedRateSecPerDay = -7.0,
            maxExpectedRateSecPerDay = 7.0,
            notes = "Slim chronometer-grade 4 Hz automatic.",
        ),
        CaliberPreset(
            id = "rolex_3235",
            name = "Caliber 3235",
            manufacturer = "Rolex",
            bph = 28800,
            liftAngleDeg = 53.0,
            minExpectedRateSecPerDay = -2.0,
            maxExpectedRateSecPerDay = 2.0,
            notes = "Chronergy escapement Superlative Chronometer (-2/+2 s/d; 53°).",
        ),
        CaliberPreset(
            id = "omega_8800",
            name = "Caliber 8800 Co-Axial",
            manufacturer = "Omega",
            bph = 25200,
            liftAngleDeg = 38.0,
            minExpectedRateSecPerDay = 0.0,
            maxExpectedRateSecPerDay = 5.0,
            notes = "3.5 Hz Co-Axial Master Chronometer; requires 38° lift angle.",
        ),
        CaliberPreset(
            id = "el_primero",
            name = "El Primero 400",
            manufacturer = "Zenith",
            bph = 36000,
            liftAngleDeg = 52.0,
            minExpectedRateSecPerDay = -4.0,
            maxExpectedRateSecPerDay = 6.0,
            notes = "5 Hz high-frequency chronograph caliber.",
        ),
        CaliberPreset(
            id = "unitas_6497",
            name = "ETA / Unitas 6497",
            manufacturer = "ETA",
            bph = 18000,
            liftAngleDeg = 44.0,
            minExpectedRateSecPerDay = -15.0,
            maxExpectedRateSecPerDay = 15.0,
            notes = "Traditional 2.5 Hz hand-wound pocket/pilot caliber.",
        ),
    )

    fun findById(id: String): CaliberPreset =
        presets.firstOrNull { it.id == id } ?: presets.first()
}

/** Single plotted dot on the thermal-paper timegrapher roll. */
data class TimegrapherDot(
    val elapsedSec: Double,
    val phaseOffsetMs: Double,
    val isTick: Boolean,
    val confidence: Float,
)

/** Live frame emitted by the pure-Kotlin DSP timegrapher analyzer. */
data class TimegrapherFrame(
    val rateSecPerDay: Double = 0.0,
    val beatErrorMs: Double = 0.0,
    val amplitudeDeg: Double = 0.0,
    val detectedBph: Int = 28800,
    val activeBph: Int = 28800,
    val signalQualityPct: Int = 0,
    val noiseFloorNorm: Float = 0.04f,
    val peakEnvelopeNorm: Float = 0f,
    val waveformSamples: List<Float> = emptyList(),
    val traceDots: List<TimegrapherDot> = emptyList(),
    val impulseCount: Int = 0,
    val elapsedSec: Double = 0.0,
    val isSignalLocked: Boolean = false,
)

/** Recorded timing snapshot for one watch orientation. */
@Serializable
data class PositionMeasurement(
    val position: WatchPosition,
    val rateSecPerDay: Double,
    val beatErrorMs: Double,
    val amplitudeDeg: Double,
    val bph: Int,
    val signalQualityPct: Int,
    val durationSec: Int,
    val recordedAtMs: Long,
)

/** Aggregated multi-position COSC bench report. */
@Serializable
data class CoscSummary(
    val meanRateSecPerDay: Double,
    val positionalDeltaSecPerDay: Double,
    val maxBeatErrorMs: Double,
    val meanAmplitudeDeg: Double,
    val completedCount: Int,
    val coscPassed: Boolean,
    val verdictLabel: String,
)

/** Structured diagnosis from Firebase AI Logic (or offline reference fallback). */
@Serializable
data class AiCaliberDiagnosis(
    val caliberGuess: String,
    val probableBph: Int,
    val recommendedLiftAngleDeg: Double,
    val coscToleranceText: String,
    val regulationAdvice: String,
    val confidenceLabel: String,
    val isLiveGemini: Boolean,
    val analyzedAtMs: Long,
)

/** Saved timepiece in the Watch Vault. */
@Serializable
data class WatchRecord(
    val id: String,
    val name: String,
    val brand: String,
    val referenceNumber: String,
    val caliberName: String,
    val bph: Int,
    val liftAngleDeg: Double,
    val lastServiceDateText: String,
    val notes: String,
    val updatedAtMs: Long,
)

/** Completed timing session saved to history. */
@Serializable
data class TimingSessionRecord(
    val id: String,
    val watchId: String,
    val watchName: String,
    val caliberName: String,
    val bph: Int,
    val liftAngleDeg: Double,
    val meanRateSecPerDay: Double,
    val positionalDeltaSecPerDay: Double,
    val maxBeatErrorMs: Double,
    val meanAmplitudeDeg: Double,
    val coscPassed: Boolean,
    val positions: List<PositionMeasurement>,
    val createdAtMs: Long,
)
