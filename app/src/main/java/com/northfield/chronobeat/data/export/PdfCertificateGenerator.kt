package com.northfield.chronobeat.data.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.northfield.chronobeat.domain.model.TimingSessionRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates a branded watchmaker 6-position PDF timing certificate using Android's
 * native [PdfDocument] API without third-party PDF binary dependencies.
 */
object PdfCertificateGenerator {

    suspend fun generateCertificate(
        context: Context,
        session: TimingSessionRecord,
    ): File = withContext(Dispatchers.IO) {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeId = session.id.replace(Regex("[^A-Za-z0-9_-]"), "").take(24).ifBlank { "session" }
        val outFile = File(exportDir, "chronobeat-certificate-$safeId.pdf")

        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        drawBackdropAndHeader(canvas, session)
        drawSummaryAndPositions(canvas, session)

        document.finishPage(page)
        FileOutputStream(outFile).use { fos ->
            document.writeTo(fos)
        }
        document.close()
        outFile
    }

    private fun drawBackdropAndHeader(canvas: Canvas, session: TimingSessionRecord) {
        val bgPaint = Paint().apply { color = Color.parseColor("#F6F3EC") }
        canvas.drawRect(0f, 0f, 595f, 842f, bgPaint)

        val brassPaint = Paint().apply {
            color = Color.parseColor("#7F5914")
            strokeWidth = 3f
            style = Paint.Style.STROKE
        }
        canvas.drawRect(28f, 28f, 567f, 814f, brassPaint)

        val titlePaint = Paint().apply {
            color = Color.parseColor("#14181D")
            textSize = 20f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val accentPaint = Paint().apply {
            color = Color.parseColor("#7F5914")
            textSize = 12.5f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#14181D")
            textSize = 12f
            isAntiAlias = true
        }
        val mutedPaint = Paint().apply {
            color = Color.parseColor("#484D54")
            textSize = 10.5f
            isAntiAlias = true
        }
        val dividerPaint = Paint().apply {
            color = Color.parseColor("#C7B99B")
            strokeWidth = 1.5f
        }

        val dateText = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(session.createdAtMs))
        val liftStr = "%.1f".format(Locale.US, session.liftAngleDeg)

        canvas.drawText("CHRONOBEAT HOROLOGICAL BENCH CERTIFICATE", 48f, 72f, titlePaint)
        canvas.drawText("6-POSITION ACOUSTIC TIMING & COSC ISO 3159 REPORT", 48f, 94f, accentPaint)
        canvas.drawLine(48f, 110f, 547f, 110f, dividerPaint)
        canvas.drawText("Timepiece: ${session.watchName}", 48f, 140f, bodyPaint)
        canvas.drawText("Caliber: ${session.caliberName}", 48f, 160f, bodyPaint)
        canvas.drawText("Frequency: ${session.bph} BPH   |   Lift Angle: $liftStr deg", 48f, 180f, bodyPaint)
        canvas.drawText("Tested On: $dateText", 48f, 200f, mutedPaint)
        canvas.drawLine(48f, 218f, 547f, 218f, dividerPaint)
    }

    private fun drawSummaryAndPositions(canvas: Canvas, session: TimingSessionRecord) {
        val verdictPaint = Paint().apply {
            color = if (session.coscPassed) Color.parseColor("#3A6641") else Color.parseColor("#2C5E6B")
            textSize = 14.5f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#14181D")
            textSize = 12f
            isAntiAlias = true
        }
        val accentPaint = Paint().apply {
            color = Color.parseColor("#7F5914")
            textSize = 12f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val mutedPaint = Paint().apply {
            color = Color.parseColor("#484D54")
            textSize = 10.5f
            isAntiAlias = true
        }
        val dividerPaint = Paint().apply {
            color = Color.parseColor("#C7B99B")
            strokeWidth = 1.5f
        }

        val verdict = if (session.coscPassed) {
            "VERDICT: COSC ISO 3159 CHRONOMETER SPEC"
        } else {
            "VERDICT: BENCH REGULATION SUMMARY"
        }
        val sign = if (session.meanRateSecPerDay >= 0) "+" else ""
        val rateText = "$sign${"%.1f".format(Locale.US, session.meanRateSecPerDay)} s/day"
        val deltaText = "${"%.1f".format(Locale.US, session.positionalDeltaSecPerDay)} s/day"
        val beatText = "${"%.1f".format(Locale.US, session.maxBeatErrorMs)} ms"

        canvas.drawText(verdict, 48f, 246f, verdictPaint)
        val meanAmp = session.meanAmplitudeDeg.toInt()
        canvas.drawText("Mean Rate: $rateText   |   Positional Delta: $deltaText", 48f, 272f, bodyPaint)
        canvas.drawText("Max Beat Error: $beatText   |   Mean Amplitude: $meanAmp deg", 48f, 292f, bodyPaint)
        canvas.drawLine(48f, 314f, 547f, 314f, dividerPaint)

        canvas.drawText("POSITION", 48f, 340f, accentPaint)
        canvas.drawText("RATE (s/d)", 180f, 340f, accentPaint)
        canvas.drawText("BEAT ERR", 285f, 340f, accentPaint)
        canvas.drawText("AMPLITUDE", 390f, 340f, accentPaint)
        canvas.drawText("QUALITY", 485f, 340f, accentPaint)

        var y = 368f
        for (pos in session.positions) {
            val posSign = if (pos.rateSecPerDay >= 0) "+" else ""
            canvas.drawText("${pos.position.code} (${pos.position.title})", 48f, y, bodyPaint)
            canvas.drawText("$posSign${"%.1f".format(Locale.US, pos.rateSecPerDay)}", 180f, y, bodyPaint)
            canvas.drawText("${"%.1f".format(Locale.US, pos.beatErrorMs)} ms", 285f, y, bodyPaint)
            canvas.drawText("${pos.amplitudeDeg.toInt()} deg", 390f, y, bodyPaint)
            canvas.drawText("${pos.signalQualityPct}%", 485f, y, bodyPaint)
            y += 28f
        }

        canvas.drawText(
            "Generated by ChronoBeat Acoustic Timegrapher • Northfield Software LTD",
            48f,
            785f,
            mutedPaint,
        )
    }
}
