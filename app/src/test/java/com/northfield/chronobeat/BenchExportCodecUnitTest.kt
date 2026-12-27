package com.northfield.chronobeat

import com.northfield.chronobeat.domain.export.BenchExportCodec
import com.northfield.chronobeat.domain.model.PositionMeasurement
import com.northfield.chronobeat.domain.model.TimingSessionRecord
import com.northfield.chronobeat.domain.model.WatchPosition
import com.northfield.chronobeat.domain.model.WatchRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BenchExportCodecUnitTest {

    @Test
    fun sanitizeCsvCellNeutralizesFormulaPrefixesWithoutOverQuoting() {
        assertEquals("'=CMD()", BenchExportCodec.sanitizeCsvCell("=CMD()"))
        assertEquals("'+4.2", BenchExportCodec.sanitizeCsvCell("+4.2"))
        assertEquals("'-2.5", BenchExportCodec.sanitizeCsvCell("-2.5"))
        assertEquals("'@SUM(A1)", BenchExportCodec.sanitizeCsvCell("@SUM(A1)"))
        assertEquals("'\tCELL", BenchExportCodec.sanitizeCsvCell("\tCELL"))
        assertEquals("\"Seiko, Inc\"", BenchExportCodec.sanitizeCsvCell("Seiko, Inc"))
        assertEquals("\"'=1+1,2\"", BenchExportCodec.sanitizeCsvCell("=1+1,2"))
    }

    @Test
    fun csvAndJsonBackupRoundTripAndEnforceSizeBounds() {
        val watch = WatchRecord(
            id = "w1",
            name = "=FormulaWatch",
            brand = "Seiko",
            referenceNumber = "SKX007",
            caliberName = "NH35A",
            bph = 21600,
            liftAngleDeg = 53.0,
            lastServiceDateText = "2025-11",
            notes = "Regulated",
            updatedAtMs = 1_700_000_000_000L,
        )
        val session = TimingSessionRecord(
            id = "s1",
            watchId = "w1",
            watchName = "=FormulaWatch",
            caliberName = "NH35A",
            bph = 21600,
            liftAngleDeg = 53.0,
            meanRateSecPerDay = -1.8,
            positionalDeltaSecPerDay = 3.2,
            maxBeatErrorMs = 0.3,
            meanAmplitudeDeg = 276.0,
            coscPassed = false,
            positions = listOf(
                PositionMeasurement(
                    position = WatchPosition.DU,
                    rateSecPerDay = -1.8,
                    beatErrorMs = 0.3,
                    amplitudeDeg = 276.0,
                    bph = 21600,
                    signalQualityPct = 88,
                    durationSec = 24,
                    recordedAtMs = 1_700_000_000_000L,
                ),
            ),
            createdAtMs = 1_700_000_000_000L,
        )

        val csv = BenchExportCodec.exportSessionsToCsv(listOf(session))
        assertTrue(csv.contains("'=FormulaWatch"))
        assertTrue(csv.contains("'-1.8"))

        val jsonStr = BenchExportCodec.encodeBackupJson(listOf(watch), listOf(session), exportedAtMs = 1000L)
        val decoded = BenchExportCodec.decodeBackupJson(jsonStr).getOrThrow()
        assertEquals(1, decoded.watches.size)
        assertEquals(1, decoded.sessions.size)

        val oversized = "x".repeat(BenchExportCodec.MAX_IMPORT_BYTES + 10)
        assertFalse(BenchExportCodec.decodeBackupJson(oversized).isSuccess)
    }
}
