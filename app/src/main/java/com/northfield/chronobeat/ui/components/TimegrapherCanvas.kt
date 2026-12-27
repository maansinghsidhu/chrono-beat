package com.northfield.chronobeat.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.northfield.chronobeat.R
import com.northfield.chronobeat.domain.model.TimegrapherFrame
import com.northfield.chronobeat.ui.theme.BrassAccent
import com.northfield.chronobeat.ui.theme.SapphireAccent
import com.northfield.chronobeat.ui.theme.ThermalPaperDark
import com.northfield.chronobeat.ui.theme.ThermalPaperLight
import java.util.Locale
import kotlin.math.abs

private data class TimegrapherColors(
    val grid: Color,
    val zeroLine: Color,
    val tick: Color,
    val tock: Color,
    val gate: Color,
    val wave: Color,
)

/**
 * Signature Horological Instrument Canvas:
 * Upper zone renders the slanted dot-matrix thermal-paper timegrapher roll (tick in Brass, tock in Sapphire).
 * Lower zone renders the live bandpass acoustic impulse oscilloscope with a draggable noise-gate threshold line.
 */
@Composable
fun TimegrapherCanvas(
    frame: TimegrapherFrame,
    noiseGateThreshold: Float,
    onNoiseGateChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = isSystemInDarkTheme()
    val paperBg = if (isDark) ThermalPaperDark else ThermalPaperLight
    val palette = TimegrapherColors(
        grid = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
        zeroLine = MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f),
        tick = if (isDark) Color(0xFFE0AF4A) else BrassAccent,
        tock = if (isDark) Color(0xFF70C0D4) else SapphireAccent,
        gate = MaterialTheme.colorScheme.error,
        wave = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
    )
    val haptics = LocalHapticFeedback.current

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(paperBg)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .padding(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.canvas_roll_label),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
            )
            Text(
                text = stringResource(
                    R.string.canvas_snr_bph_fmt,
                    frame.signalQualityPct,
                    frame.activeBph,
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        val canvasCd = stringResource(R.string.canvas_cd_live_trace)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(172.dp)
                .testTag("timegrapher_canvas")
                .semantics {
                    contentDescription = canvasCd
                }
                .pointerInput(noiseGateThreshold) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val deltaNorm = (-dragAmount.y / size.height.coerceAtLeast(1)) * 1.4f
                        val next = (noiseGateThreshold + deltaNorm).coerceIn(0.05f, 0.95f)
                        if (abs(next - noiseGateThreshold) >= 0.03f) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onNoiseGateChange(next)
                    }
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val paperHeight = size.height * 0.62f
                val scopeTop = paperHeight + 8.dp.toPx()
                val scopeHeight = size.height - scopeTop

                drawThermalPaperRoll(paperHeight, frame, palette)
                drawImpulseOscilloscope(scopeTop, scopeHeight, frame, noiseGateThreshold, palette)
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.noise_gate_label),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Slider(
                value = noiseGateThreshold,
                onValueChange = { next ->
                    onNoiseGateChange(next.coerceIn(0.05f, 0.95f))
                },
                valueRange = 0.05f..0.95f,
                modifier = Modifier
                    .weight(1f)
                    .testTag("noise_gate_slider"),
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                ),
            )
            Text(
                text = "${(noiseGateThreshold * 100).toInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.canvas_legend_tick_tock),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = String.format(Locale.US, "%.1fs", frame.elapsedSec),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun DrawScope.drawThermalPaperRoll(
    paperHeight: Float,
    frame: TimegrapherFrame,
    colors: TimegrapherColors,
) {
    val rows = 4
    for (r in 0..rows) {
        val y = (paperHeight / rows) * r
        drawLine(
            color = if (r == rows / 2) colors.zeroLine else colors.grid,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = if (r == rows / 2) 1.4f else 0.8f,
        )
    }

    val cols = 8
    for (c in 1 until cols) {
        val x = (size.width / cols) * c
        drawLine(
            color = colors.grid.copy(alpha = 0.4f),
            start = Offset(x, 0f),
            end = Offset(x, paperHeight),
            strokeWidth = 0.7f,
        )
    }

    val dots = frame.traceDots
    if (dots.isEmpty()) return

    val maxTime = dots.last().elapsedSec.coerceAtLeast(1.0)
    val windowSec = 14.0
    val minTime = (maxTime - windowSec).coerceAtLeast(0.0)
    val centerY = paperHeight / 2f

    for (dot in dots) {
        if (dot.elapsedSec < minTime) continue
        val xNorm = ((dot.elapsedSec - minTime) / windowSec).toFloat().coerceIn(0f, 1f)
        val x = xNorm * (size.width - 8.dp.toPx()) + 4.dp.toPx()
        val wrappedPhaseMs = ((dot.phaseOffsetMs + 25.0) % 50.0) - 25.0
        val y = (centerY - (wrappedPhaseMs / 25.0).toFloat() * (paperHeight * 0.44f))
            .coerceIn(4.dp.toPx(), paperHeight - 4.dp.toPx())

        drawCircle(
            color = (if (dot.isTick) colors.tick else colors.tock).copy(alpha = dot.confidence),
            radius = 2.6.dp.toPx(),
            center = Offset(x, y),
        )
    }
}

private fun DrawScope.drawImpulseOscilloscope(
    topY: Float,
    scopeHeight: Float,
    frame: TimegrapherFrame,
    noiseGateThreshold: Float,
    colors: TimegrapherColors,
) {
    val midY = topY + scopeHeight / 2f
    drawLine(
        color = colors.grid,
        start = Offset(0f, topY),
        end = Offset(size.width, topY),
        strokeWidth = 1.2f,
    )
    drawLine(
        color = colors.grid.copy(alpha = 0.6f),
        start = Offset(0f, midY),
        end = Offset(size.width, midY),
        strokeWidth = 0.8f,
    )

    val gateOffset = (noiseGateThreshold.coerceIn(0.05f, 0.95f) * (scopeHeight * 0.45f))
    val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
    drawLine(
        color = colors.gate.copy(alpha = 0.85f),
        start = Offset(0f, midY - gateOffset),
        end = Offset(size.width, midY - gateOffset),
        strokeWidth = 1.5f,
        pathEffect = dash,
    )
    drawLine(
        color = colors.gate.copy(alpha = 0.55f),
        start = Offset(0f, midY + gateOffset),
        end = Offset(size.width, midY + gateOffset),
        strokeWidth = 1.2f,
        pathEffect = dash,
    )

    val samples = frame.waveformSamples
    if (samples.size < 2) return

    val path = Path()
    val stepX = size.width / (samples.size - 1).coerceAtLeast(1)
    samples.forEachIndexed { idx, value ->
        val x = idx * stepX
        val y = midY - value.coerceIn(-1f, 1f) * (scopeHeight * 0.45f)
        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    drawPath(
        path = path,
        color = colors.wave,
        style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round),
    )
}
