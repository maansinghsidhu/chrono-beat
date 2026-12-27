package com.northfield.chronobeat.domain.export

import com.northfield.chronobeat.domain.model.TimingSessionRecord
import com.northfield.chronobeat.domain.model.WatchRecord
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Locale

@Serializable
data class ChronoBeatBackupPayload(
    val schemaVersion: Int = 1,
    val exportedAtMs: Long,
    val watches: List<WatchRecord>,
    val sessions: List<TimingSessionRecord>,
)

/**
 * Safe CSV/JSON serialization with formula-injection escaping and bounded import sizes.
 */
object BenchExportCodec {
    const val MAX_IMPORT_BYTES = 2 * 1024 * 1024
    const val MAX_WATCHES = 500
    const val MAX_SESSIONS = 2000
    private val FORMULA_PREFIXES = charArrayOf('=', '+', '-', '@', '\t', '\r')

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    /**
     * Escapes formula-triggering leading characters (`=`, `+`, `-`, `@`, `\t`, `\r`)
     * and applies RFC 4180 CSV quoting only when needed.
     */
    fun sanitizeCsvCell(raw: String): String {
        val cleaned = raw.replace("\u0000", "")
        val neutralized = if (cleaned.isNotEmpty() && cleaned[0] in FORMULA_PREFIXES) {
            "'$cleaned"
        } else {
            cleaned
        }
        val needsQuotes = neutralized.contains(',') ||
            neutralized.contains('"') ||
            neutralized.contains('\n') ||
            neutralized.contains('\r')
        return if (needsQuotes) {
            "\"${neutralized.replace("\"", "\"\"")}\""
        } else {
            neutralized
        }
    }

    fun exportSessionsToCsv(sessions: List<TimingSessionRecord>): String {
        val sb = StringBuilder()
        sb.appendLine(
            "session_id,watch_name,caliber,bph,lift_angle_deg," +
                "mean_rate_s_day,positional_delta_s_day,max_beat_error_ms," +
                "mean_amplitude_deg,cosc_passed,position,pos_rate_s_day," +
                "pos_beat_error_ms,pos_amplitude_deg,duration_sec,recorded_at_ms",
        )
        for (session in sessions) {
            if (session.positions.isEmpty()) {
                sb.appendLine(
                    listOf(
                        session.id,
                        session.watchName,
                        session.caliberName,
                        session.bph.toString(),
                        formatOne(session.liftAngleDeg),
                        formatOne(session.meanRateSecPerDay),
                        formatOne(session.positionalDeltaSecPerDay),
                        formatOne(session.maxBeatErrorMs),
                        formatZero(session.meanAmplitudeDeg),
                        session.coscPassed.toString(),
                        "",
                        "",
                        "",
                        "",
                        "0",
                        session.createdAtMs.toString(),
                    ).joinToString(",") { sanitizeCsvCell(it) },
                )
            } else {
                for (pos in session.positions) {
                    sb.appendLine(
                        listOf(
                            session.id,
                            session.watchName,
                            session.caliberName,
                            session.bph.toString(),
                            formatOne(session.liftAngleDeg),
                            formatOne(session.meanRateSecPerDay),
                            formatOne(session.positionalDeltaSecPerDay),
                            formatOne(session.maxBeatErrorMs),
                            formatZero(session.meanAmplitudeDeg),
                            session.coscPassed.toString(),
                            pos.position.code,
                            formatOne(pos.rateSecPerDay),
                            formatOne(pos.beatErrorMs),
                            formatZero(pos.amplitudeDeg),
                            pos.durationSec.toString(),
                            pos.recordedAtMs.toString(),
                        ).joinToString(",") { sanitizeCsvCell(it) },
                    )
                }
            }
        }
        return sb.toString()
    }

    fun exportPlainTextSummary(session: TimingSessionRecord): String {
        val sb = StringBuilder()
        sb.appendLine("ChronoBeat Bench Report — ${session.watchName}")
        sb.appendLine("Caliber: ${session.caliberName} (${session.bph} BPH, Lift ${formatOne(session.liftAngleDeg)}°)")
        sb.appendLine(
            "Mean Rate: ${formatSigned(session.meanRateSecPerDay)} s/d | " +
                "Delta: ${formatOne(session.positionalDeltaSecPerDay)} s/d | " +
                "Max Beat Error: ${formatOne(session.maxBeatErrorMs)} ms | " +
                "Mean Amplitude: ${formatZero(session.meanAmplitudeDeg)}°",
        )
        sb.appendLine("COSC Verdict: ${if (session.coscPassed) "PASSED" else "REVIEW"}")
        for (pos in session.positions) {
            sb.appendLine(
                "  ${pos.position.code} (${pos.position.title}): " +
                    "${formatSigned(pos.rateSecPerDay)} s/d, " +
                    "${formatOne(pos.beatErrorMs)} ms, " +
                    "${formatZero(pos.amplitudeDeg)}° (${pos.durationSec}s)",
            )
        }
        return sb.toString()
    }

    fun encodeBackupJson(
        watches: List<WatchRecord>,
        sessions: List<TimingSessionRecord>,
        exportedAtMs: Long = System.currentTimeMillis(),
    ): String = json.encodeToString(
        ChronoBeatBackupPayload(
            exportedAtMs = exportedAtMs,
            watches = watches.take(MAX_WATCHES),
            sessions = sessions.take(MAX_SESSIONS),
        ),
    )

    fun decodeBackupJson(rawJson: String): Result<ChronoBeatBackupPayload> = runCatching {
        val byteLen = rawJson.toByteArray(Charsets.UTF_8).size
        require(byteLen <= MAX_IMPORT_BYTES) {
            "Backup file exceeds 2 MB safety limit ($byteLen bytes)."
        }
        val payload = json.decodeFromString<ChronoBeatBackupPayload>(rawJson)
        require(payload.watches.size <= MAX_WATCHES) {
            "Watch count exceeds $MAX_WATCHES limit."
        }
        require(payload.sessions.size <= MAX_SESSIONS) {
            "Session count exceeds $MAX_SESSIONS limit."
        }
        payload
    }

    private fun formatOne(value: Double): String = String.format(Locale.US, "%.1f", value)

    private fun formatZero(value: Double): String = String.format(Locale.US, "%.0f", value)

    private fun formatSigned(value: Double): String {
        val prefix = if (value >= 0.0) "+" else ""
        return "$prefix${String.format(Locale.US, "%.1f", value)}"
    }
}
