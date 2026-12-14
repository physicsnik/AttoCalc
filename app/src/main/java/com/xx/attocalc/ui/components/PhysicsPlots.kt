package com.xx.attocalc.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.xx.attocalc.physics.StrongFieldPhysics
import kotlin.math.ln

private fun DrawScope.drawPlotCrosshair(
    touch: Offset,
    padL: Float,
    padR: Float,
    padT: Float,
    padB: Float,
    lineColor: Color = Color(0xFF00E5FF)
) {
    val plotW = size.width - padL - padR
    val plotH = size.height - padT - padB
    val clampedX = touch.x.coerceIn(padL, padL + plotW)
    val clampedY = touch.y.coerceIn(padT, padT + plotH)

    drawLine(
        color = lineColor.copy(alpha = 0.8f),
        start = Offset(clampedX, padT),
        end = Offset(clampedX, padT + plotH),
        strokeWidth = 1.5f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))
    )
    drawLine(
        color = lineColor.copy(alpha = 0.8f),
        start = Offset(padL, clampedY),
        end = Offset(padL + plotW, clampedY),
        strokeWidth = 1.5f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))
    )
    drawCircle(color = Color.White, radius = 5f, center = Offset(clampedX, clampedY))
    drawCircle(color = lineColor, radius = 3.5f, center = Offset(clampedX, clampedY))
}

@Composable
private fun rememberPlotTouchDetector(onTouch: (Offset?) -> Unit): Modifier {
    val haptics = LocalHapticFeedback.current
    return Modifier
        .pointerInput(Unit) {
            detectTapGestures(
                onTap = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onTouch(it)
                },
                onPress = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onTouch(it)
                    awaitRelease()
                    onTouch(null)
                }
            )
        }
        .pointerInput(Unit) {
            detectDragGestures(
                onDragStart = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onTouch(it)
                },
                onDrag = { change, _ ->
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onTouch(change.position)
                    change.consume()
                },
                onDragEnd = { onTouch(null) },
                onDragCancel = { onTouch(null) }
            )
        }
}

private val streakingTraceColorStops = listOf(
    0.015f to Color(0xFF101A3A),
    0.12f to Color(0xFF272BFF),
    0.27f to Color(0xFF126CFF),
    0.42f to Color(0xFF00C8FF),
    0.56f to Color(0xFF16E8BA),
    0.69f to Color(0xFFB4F334),
    0.81f to Color(0xFFFFE51F),
    0.91f to Color(0xFFFF8B16),
    1f to Color(0xFFF51D19)
)

data class GasJetScanPlotSeries(
    val label: String,
    val color: Color,
    val values: List<Double>,
)

@Composable
fun GasJetScanPlotCard(
    title: String,
    subtitle: String,
    xAxisLabel: String,
    xTickLabels: List<String>,
    series: List<GasJetScanPlotSeries>,
    markerFraction: Double? = null,
    markerLabel: String? = null,
    modifier: Modifier = Modifier,
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val markerColor = MaterialTheme.colorScheme.tertiary
    ElevatedCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(
                    Modifier.width(34.dp).height(160.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End
                ) {
                    listOf("1.0", "0.5", "0.0").forEach {
                        Text(it, style = MaterialTheme.typography.labelSmall)
                    }
                }
                Spacer(Modifier.width(6.dp))
                Canvas(Modifier.weight(1f).height(160.dp)) {
                    val padX = 4f
                    val padY = 8f
                    val plotWidth = size.width - 2f * padX
                    val plotHeight = size.height - 2f * padY
                    for (tick in 0..2) {
                        val fraction = tick / 2f
                        val y = padY + (1f - fraction) * plotHeight
                        val x = padX + fraction * plotWidth
                        drawLine(gridColor, Offset(padX, y), Offset(padX + plotWidth, y), 1f)
                        drawLine(gridColor.copy(alpha = 0.55f), Offset(x, padY), Offset(x, padY + plotHeight), 1f)
                    }
                    markerFraction?.takeIf { it.isFinite() && it in 0.0..1.0 }?.let {
                        val x = padX + it.toFloat() * plotWidth
                        drawLine(
                            markerColor,
                            Offset(x, padY),
                            Offset(x, padY + plotHeight),
                            2f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 5f))
                        )
                    }
                    series.forEach { line ->
                        if (line.values.size > 1) {
                            val path = Path()
                            line.values.forEachIndexed { index, value ->
                                val x = padX + index.toFloat() / (line.values.size - 1) * plotWidth
                                val y = padY + (1.0 - value.coerceIn(0.0, 1.0)).toFloat() * plotHeight
                                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                            }
                            drawPath(path, line.color, style = Stroke(width = 3.5f, cap = StrokeCap.Round))
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                xTickLabels.forEachIndexed { index, label ->
                    Text(
                        label,
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = when (index) {
                            0 -> TextAlign.Start
                            xTickLabels.lastIndex -> TextAlign.End
                            else -> TextAlign.Center
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Text(
                xAxisLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                series.forEach { LegendChip(color = it.color, label = it.label) }
            }
            if (markerLabel != null && markerFraction?.let { it in 0.0..1.0 } == true) {
                Text(
                    "Dashed line: $markerLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = markerColor
                )
            }
        }
    }
}

@Composable
fun RabbittDelayEnergyTracePlotCard(
    trace: StrongFieldPhysics.RabbittTrace,
    relativePhaseDeg: Double,
    phaseToDelaySensitivityAsPerRad: Double,
    sidebandEnergyEv: Double,
    onSavePlot: () -> Unit,
    onSaveData: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val plotBackground = Color(0xFF07152E)
    ElevatedCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Simulated RABBITT Delay–Energy Trace",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    "Sideband energy: ${format(sidebandEnergyEv, 2)} eV",
                    style = MaterialTheme.typography.labelSmall
                )
                Text(
                    "Period: ${format(trace.oscillationPeriodFs, 3)} fs",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                "Nearby sidebands: " + trace.nearbySidebandOrders.indices.joinToString(" · ") { index ->
                    "${trace.nearbySidebandOrders[index]} (${format(trace.nearbySidebandEnergiesEv[index], 2)} eV)"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "Odd harmonics: " + trace.oddHarmonicOrders.indices.joinToString(" · ") { index ->
                    "${trace.oddHarmonicOrders[index]} (${format(trace.oddHarmonicEnergiesEv[index], 2)} eV)"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text("Photoelectron energy (eV)", style = MaterialTheme.typography.labelSmall)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(
                    modifier = Modifier
                        .width(48.dp)
                        .height(210.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End
                ) {
                    for (tick in 0..4) {
                        val energy = trace.maxEnergyEv -
                            (trace.maxEnergyEv - trace.minEnergyEv) * tick / 4.0
                        Text(
                            format(energy, 1),
                            style = MaterialTheme.typography.labelSmall,
                            textAlign = TextAlign.End,
                            maxLines = 1
                        )
                    }
                }
                Spacer(Modifier.width(6.dp))
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(210.dp)
                ) {
                    val pad = 2f
                    val plotWidth = size.width - 2f * pad
                    val plotHeight = size.height - 2f * pad
                    val cellWidth = plotWidth / trace.delayCount
                    val cellHeight = plotHeight / trace.energyCount
                    drawRect(
                        plotBackground,
                        topLeft = Offset(pad, pad),
                        size = Size(plotWidth, plotHeight)
                    )
                    for (delayIndex in 0 until trace.delayCount) {
                        val x = pad + delayIndex * cellWidth
                        for (energyIndex in 0 until trace.energyCount) {
                            val signal = trace.signalAt(delayIndex, energyIndex)
                            if (signal > 0.015f) {
                                val y = pad + plotHeight - (energyIndex + 1) * cellHeight
                                drawRect(
                                    color = streakingTraceColor(signal),
                                    topLeft = Offset(x, y),
                                    size = Size(cellWidth + 0.5f, cellHeight + 0.5f)
                                )
                            }
                        }
                    }

                    for (tick in 0..4) {
                        val fraction = tick / 4f
                        val x = pad + fraction * plotWidth
                        val y = pad + fraction * plotHeight
                        drawLine(Color.White.copy(alpha = 0.26f), Offset(x, pad), Offset(x, pad + plotHeight), 1f)
                        drawLine(Color.White.copy(alpha = 0.26f), Offset(pad, y), Offset(pad + plotWidth, y), 1f)
                    }
                    trace.nearbySidebandEnergiesEv.forEachIndexed { index, energyEv ->
                        if (kotlin.math.abs(energyEv - sidebandEnergyEv) > 1e-9) {
                            val y = pad + plotHeight -
                                ((energyEv - trace.minEnergyEv) / (trace.maxEnergyEv - trace.minEnergyEv)).toFloat() *
                                plotHeight
                            drawLine(
                                color = if (index % 2 == 0) Color(0xFF72E5FF) else Color(0xFFFFC45C),
                                start = Offset(pad, y),
                                end = Offset(pad + plotWidth, y),
                                strokeWidth = 1.5f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f))
                            )
                        }
                    }
                    trace.oddHarmonicEnergiesEv.forEachIndexed { index, energyEv ->
                        if (energyEv in trace.minEnergyEv..trace.maxEnergyEv) {
                            val y = pad + plotHeight -
                                ((energyEv - trace.minEnergyEv) / (trace.maxEnergyEv - trace.minEnergyEv)).toFloat() *
                                plotHeight
                            drawLine(
                                color = if (index % 2 == 0) Color(0xFFFFD166) else Color(0xFFFF79C6),
                                start = Offset(pad, y),
                                end = Offset(pad + plotWidth, y),
                                strokeWidth = 2f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 4f))
                            )
                        }
                    }
                    val meanEnergyPath = Path()
                    trace.meanEnergyEvByDelay.forEachIndexed { index, energyEv ->
                        val x = pad + index.toFloat() / (trace.delayCount - 1) * plotWidth
                        val y = pad + plotHeight -
                            ((energyEv - trace.minEnergyEv) / (trace.maxEnergyEv - trace.minEnergyEv)).toFloat() *
                            plotHeight
                        if (index == 0) meanEnergyPath.moveTo(x, y) else meanEnergyPath.lineTo(x, y)
                    }
                    drawPath(
                        meanEnergyPath,
                        color = Color.White,
                        style = Stroke(width = 2f, cap = StrokeCap.Round)
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    "${format(trace.minDelayFs, 2)} fs",
                    style = MaterialTheme.typography.labelSmall
                )
                Text("XUV–IR delay (fs)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium)
                Text(
                    "+${format(trace.maxDelayFs, 2)} fs",
                    style = MaterialTheme.typography.labelSmall
                )
            }
            Text(
                "Heatmap shows the oscillating even-sideband signal and saturated odd-harmonic peaks. " +
                    "Dashed pink/yellow lines mark odd-harmonic energies; the white curve marks the mean energy. " +
                    "Phase ${format(relativePhaseDeg, 1)}° · " +
                    "phase-equivalent delay ${format(relativePhaseDeg * Math.PI / 180.0 * phaseToDelaySensitivityAsPerRad, 1)} as",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(onClick = onSavePlot, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.SaveAlt, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Save plot as PNG")
            }
            OutlinedButton(onClick = onSaveData, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.SaveAlt, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Save data as CSV")
            }
        }
    }
}

fun createRabbittTraceBitmap(
    trace: StrongFieldPhysics.RabbittTrace,
    relativePhaseDeg: Double,
    sidebandEnergyEv: Double,
): Bitmap {
    val bitmap = Bitmap.createBitmap(1600, 1100, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    val plotBackground = android.graphics.Color.rgb(7, 21, 46)
    canvas.drawColor(android.graphics.Color.WHITE)

    val titlePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(24, 34, 54)
        textSize = 34f
    }
    canvas.drawText("Simulated RABBITT Delay-Energy Trace", 100f, 64f, titlePaint)
    titlePaint.textSize = 24f
    canvas.drawText(
        "Phase: ${format(relativePhaseDeg, 1)} deg | Signal normalized to maximum",
        100f,
        104f,
        titlePaint
    )

    val left = 150f
    val top = 150f
    val right = 1540f
    val bottom = 930f
    val width = right - left
    val height = bottom - top
    val cellWidth = width / trace.delayCount
    val cellHeight = height / trace.energyCount
    val plotPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG)
    plotPaint.color = plotBackground
    canvas.drawRect(left, top, right, bottom, plotPaint)

    for (delayIndex in 0 until trace.delayCount) {
        val x = left + delayIndex * cellWidth
        for (energyIndex in 0 until trace.energyCount) {
            val signal = trace.signalAt(delayIndex, energyIndex)
            if (signal > 0.015f) {
                plotPaint.color = streakingTraceColor(signal).toArgb()
                val y = bottom - (energyIndex + 1) * cellHeight
                canvas.drawRect(x, y, x + cellWidth + 1f, y + cellHeight + 1f, plotPaint)
            }
        }
    }

    val gridPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(75, 255, 255, 255)
        strokeWidth = 2f
    }
    val labelPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(24, 34, 54)
        textSize = 24f
    }
    for (tick in 0..4) {
        val fraction = tick / 4f
        val x = left + fraction * width
        val y = top + fraction * height
        canvas.drawLine(x, top, x, bottom, gridPaint)
        canvas.drawLine(left, y, right, y, gridPaint)
        val energy = trace.maxEnergyEv - (trace.maxEnergyEv - trace.minEnergyEv) * tick / 4.0
        labelPaint.textAlign = AndroidPaint.Align.RIGHT
        canvas.drawText(format(energy, 1), left - 18f, y + 8f, labelPaint)
    }

    trace.nearbySidebandEnergiesEv.forEachIndexed { index, energyEv ->
        if (kotlin.math.abs(energyEv - sidebandEnergyEv) > 1e-9 &&
            energyEv in trace.minEnergyEv..trace.maxEnergyEv
        ) {
            val sidebandPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                color = if (index % 2 == 0) {
                    android.graphics.Color.rgb(114, 229, 255)
                } else {
                    android.graphics.Color.rgb(255, 196, 92)
                }
                strokeWidth = 3f
                pathEffect = android.graphics.DashPathEffect(floatArrayOf(12f, 10f), 0f)
            }
            val y = bottom - ((energyEv - trace.minEnergyEv) /
                (trace.maxEnergyEv - trace.minEnergyEv)).toFloat() * height
            canvas.drawLine(left, y, right, y, sidebandPaint)
        }
    }
    trace.oddHarmonicEnergiesEv.forEachIndexed { index, energyEv ->
        if (energyEv in trace.minEnergyEv..trace.maxEnergyEv) {
            val oddPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                color = if (index % 2 == 0) {
                    android.graphics.Color.rgb(255, 209, 102)
                } else {
                    android.graphics.Color.rgb(255, 121, 198)
                }
                strokeWidth = 3f
                pathEffect = android.graphics.DashPathEffect(floatArrayOf(6f, 8f), 0f)
            }
            val y = bottom - ((energyEv - trace.minEnergyEv) /
                (trace.maxEnergyEv - trace.minEnergyEv)).toFloat() * height
            canvas.drawLine(left, y, right, y, oddPaint)
        }
    }

    val meanPath = android.graphics.Path()
    trace.meanEnergyEvByDelay.forEachIndexed { index, energyEv ->
        val x = left + index.toFloat() / (trace.delayCount - 1) * width
        val y = bottom - ((energyEv - trace.minEnergyEv) /
            (trace.maxEnergyEv - trace.minEnergyEv)).toFloat() * height
        if (index == 0) meanPath.moveTo(x, y) else meanPath.lineTo(x, y)
    }
    val meanPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        strokeWidth = 5f
        style = AndroidPaint.Style.STROKE
        strokeCap = AndroidPaint.Cap.ROUND
        strokeJoin = AndroidPaint.Join.ROUND
    }
    canvas.drawPath(meanPath, meanPaint)

    labelPaint.textAlign = AndroidPaint.Align.LEFT
    canvas.drawText("${format(trace.minDelayFs, 2)} fs", left, bottom + 42f, labelPaint)
    labelPaint.textAlign = AndroidPaint.Align.CENTER
    canvas.drawText("XUV-IR delay (fs)", (left + right) / 2f, bottom + 42f, labelPaint)
    labelPaint.textAlign = AndroidPaint.Align.RIGHT
    canvas.drawText("+${format(trace.maxDelayFs, 2)} fs", right, bottom + 42f, labelPaint)
    labelPaint.textAlign = AndroidPaint.Align.LEFT
    canvas.drawText("Cyan: sidebands | Pink: odd harmonics | White: mean energy", left, bottom + 88f, labelPaint)
    return bitmap
}

@Composable
fun AttosecondStreakingTracePlotCard(
    trace: StrongFieldPhysics.StreakingTrace,
    initialEnergyEv: Double,
    maxEnergyShiftEv: Double,
    onSavePlot: () -> Unit,
    onSaveData: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val plotBackground = Color(0xFF07152E)

    ElevatedCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Simulated Attosecond Streaking Trace",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    "Energy range: ${format(trace.minEnergyEv, 1)} to ${format(trace.maxEnergyEv, 1)} eV",
                    style = MaterialTheme.typography.labelSmall
                )
                Text(
                    "Maximum shift: ${format(maxEnergyShiftEv, 2)} eV",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                "Energy (eV)",
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(
                    modifier = Modifier
                        .width(48.dp)
                        .height(210.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End
                ) {
                    for (fraction in 0..4) {
                        val energy = trace.maxEnergyEv -
                            (trace.maxEnergyEv - trace.minEnergyEv) * fraction / 4.0
                        Text(
                            format(energy, 1),
                            style = MaterialTheme.typography.labelSmall,
                            textAlign = TextAlign.End,
                            maxLines = 1
                        )
                    }
                }
                Spacer(Modifier.width(6.dp))
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(210.dp)
                ) {
                    drawStreakingTrace(
                        trace = trace,
                        initialEnergyEv = initialEnergyEv,
                        background = plotBackground
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${format(trace.minDelayFs, 1)} fs", style = MaterialTheme.typography.labelSmall)
                Text("XUV delay (fs)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium)
                Text("+${format(trace.maxDelayFs, 1)} fs", style = MaterialTheme.typography.labelSmall)
            }
            Text(
                "Color shows relative signal; white curve marks the mean electron energy.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = onSavePlot,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.SaveAlt, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Save plot as PNG")
            }
            OutlinedButton(
                onClick = onSaveData,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.SaveAlt, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Save data as CSV")
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawStreakingTrace(
    trace: StrongFieldPhysics.StreakingTrace,
    initialEnergyEv: Double,
    background: Color,
) {
    val padL = 2f
    val padR = 2f
    val padT = 2f
    val padB = 2f
    val plotW = size.width - padL - padR
    val plotH = size.height - padT - padB
    val cellW = plotW / trace.delayCount
    val cellH = plotH / trace.energyCount

    drawRect(background, topLeft = Offset(padL, padT), size = Size(plotW, plotH))
    for (delayIndex in 0 until trace.delayCount) {
        val x = padL + delayIndex * cellW
        for (energyIndex in 0 until trace.energyCount) {
            val intensity = trace.signalAt(delayIndex, energyIndex)
            if (intensity > 0.015f) {
                val y = padT + plotH - (energyIndex + 1) * cellH
                drawRect(
                    color = streakingTraceColor(intensity),
                    topLeft = Offset(x, y),
                    size = Size(cellW + 0.5f, cellH + 0.5f)
                )
            }
        }
    }

    val gridColor = Color.White.copy(alpha = 0.26f)
    for (fraction in listOf(0f, 0.25f, 0.5f, 0.75f, 1f)) {
        val x = padL + fraction * plotW
        drawLine(gridColor, Offset(x, padT), Offset(x, padT + plotH), strokeWidth = 1f)
        val y = padT + fraction * plotH
        drawLine(gridColor, Offset(padL, y), Offset(padL + plotW, y), strokeWidth = 1f)
    }

    val centerEnergyY = padT + plotH *
        (1f - ((initialEnergyEv - trace.minEnergyEv) / (trace.maxEnergyEv - trace.minEnergyEv)).toFloat())
    drawLine(
        Color.White.copy(alpha = 0.55f),
        Offset(padL, centerEnergyY),
        Offset(padL + plotW, centerEnergyY),
        strokeWidth = 1.5f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 6f))
    )

    val meanEnergyPath = Path()
    trace.meanEnergyEvByDelay.forEachIndexed { index, energyEv ->
        val x = padL + (index.toFloat() / (trace.delayCount - 1)) * plotW
        val y = padT + plotH -
            ((energyEv - trace.minEnergyEv) / (trace.maxEnergyEv - trace.minEnergyEv)).toFloat() * plotH
        if (index == 0) meanEnergyPath.moveTo(x, y) else meanEnergyPath.lineTo(x, y)
    }
    drawPath(
        meanEnergyPath,
        color = Color.White,
        style = Stroke(width = 2f, cap = StrokeCap.Round)
    )
}

fun createAttosecondStreakingTraceBitmap(
    trace: StrongFieldPhysics.StreakingTrace,
    initialEnergyEv: Double,
): Bitmap {
    val bitmap = Bitmap.createBitmap(1600, 1100, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    val backgroundColor = android.graphics.Color.rgb(7, 21, 46)
    canvas.drawColor(android.graphics.Color.WHITE)

    val textPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(24, 34, 54)
        textSize = 34f
    }
    canvas.drawText("Simulated Attosecond Streaking Trace", 100f, 72f, textPaint)
    textPaint.textSize = 26f
    canvas.drawText(
        "Energy (eV): ${format(trace.minEnergyEv, 1)} to ${format(trace.maxEnergyEv, 1)}",
        100f,
        116f,
        textPaint
    )

    val left = 150f
    val top = 160f
    val right = 1540f
    val bottom = 930f
    val width = right - left
    val height = bottom - top
    val plotPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG)
    plotPaint.color = backgroundColor
    canvas.drawRect(left, top, right, bottom, plotPaint)

    val cellW = width / trace.delayCount
    val cellH = height / trace.energyCount
    for (delayIndex in 0 until trace.delayCount) {
        val x = left + delayIndex * cellW
        for (energyIndex in 0 until trace.energyCount) {
            val signal = trace.signalAt(delayIndex, energyIndex)
            if (signal > 0.015f) {
                plotPaint.color = streakingTraceColor(signal).toArgb()
                val y = bottom - (energyIndex + 1) * cellH
                canvas.drawRect(x, y, x + cellW + 1f, y + cellH + 1f, plotPaint)
            }
        }
    }

    val gridPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(75, 255, 255, 255)
        strokeWidth = 2f
    }
    val labelPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(24, 34, 54)
        textSize = 24f
    }
    for (tick in 0..4) {
        val fraction = tick / 4f
        val x = left + fraction * width
        val y = top + fraction * height
        canvas.drawLine(x, top, x, bottom, gridPaint)
        canvas.drawLine(left, y, right, y, gridPaint)
        val energy = trace.maxEnergyEv -
            (trace.maxEnergyEv - trace.minEnergyEv) * tick / 4.0
        labelPaint.textAlign = AndroidPaint.Align.RIGHT
        canvas.drawText(format(energy, 1), left - 18f, y + 8f, labelPaint)
    }

    val initialY = bottom -
        ((initialEnergyEv - trace.minEnergyEv) / (trace.maxEnergyEv - trace.minEnergyEv)).toFloat() * height
    val referencePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        strokeWidth = 3f
        pathEffect = android.graphics.DashPathEffect(floatArrayOf(12f, 10f), 0f)
    }
    canvas.drawLine(left, initialY, right, initialY, referencePaint)

    val meanPath = android.graphics.Path()
    trace.meanEnergyEvByDelay.forEachIndexed { index, energy ->
        val x = left + index.toFloat() / (trace.delayCount - 1) * width
        val y = bottom - ((energy - trace.minEnergyEv) / (trace.maxEnergyEv - trace.minEnergyEv)).toFloat() * height
        if (index == 0) meanPath.moveTo(x, y) else meanPath.lineTo(x, y)
    }
    val meanPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        strokeWidth = 5f
        style = AndroidPaint.Style.STROKE
        strokeCap = AndroidPaint.Cap.ROUND
        strokeJoin = AndroidPaint.Join.ROUND
    }
    canvas.drawPath(meanPath, meanPaint)

    labelPaint.textAlign = AndroidPaint.Align.LEFT
    canvas.drawText("${format(trace.minDelayFs, 1)} fs", left, bottom + 42f, labelPaint)
    labelPaint.textAlign = AndroidPaint.Align.CENTER
    canvas.drawText("XUV delay (fs)", (left + right) / 2f, bottom + 42f, labelPaint)
    labelPaint.textAlign = AndroidPaint.Align.RIGHT
    canvas.drawText("+${format(trace.maxDelayFs, 1)} fs", right, bottom + 42f, labelPaint)
    labelPaint.textAlign = AndroidPaint.Align.LEFT
    canvas.drawText("Color: relative signal; white curve: mean electron energy", left, bottom + 88f, labelPaint)
    return bitmap
}

private fun streakingTraceColor(value: Float): Color {
    val normalized = value.coerceIn(0f, 1f)
    val upperIndex = streakingTraceColorStops.indexOfFirst { normalized <= it.first }.coerceAtLeast(1)
    val (lowerStop, lowerColor) = streakingTraceColorStops[upperIndex - 1]
    val (upperStop, upperColor) = streakingTraceColorStops[upperIndex]
    val fraction = ((normalized - lowerStop) / (upperStop - lowerStop)).coerceIn(0f, 1f)
    return Color(
        red = lowerColor.red + (upperColor.red - lowerColor.red) * fraction,
        green = lowerColor.green + (upperColor.green - lowerColor.green) * fraction,
        blue = lowerColor.blue + (upperColor.blue - lowerColor.blue) * fraction,
        alpha = 1f
    )
}

@Composable
fun AdkIonizationPlotCard(
    peakIntensityWcm2: Double,
    pulseDurationFs: Double,
    ionizationPotentialEv: Double,
    keldyshGamma: Double,
    modifier: Modifier = Modifier,
) {
    val curve = remember(peakIntensityWcm2, pulseDurationFs, ionizationPotentialEv) {
        StrongFieldPhysics.sampleAdkPulseCurve(
            peakIntensityWcm2 = peakIntensityWcm2,
            pulseDurationFs = pulseDurationFs,
            ionizationPotentialEv = ionizationPotentialEv,
        )
    }
    val finalYieldPercent = (curve.lastOrNull()?.ionizationFraction ?: 0.0) * 100.0

    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    // Keldysh regime position on log10 scale from gamma=0.1 (-1) to gamma=10 (+1)
    val logGamma = (ln(keldyshGamma.coerceIn(0.1, 10.0)) / ln(10.0)).toFloat()
    val gaugeFraction = ((logGamma + 1f) / 2f).coerceIn(0f, 1f)
    val regimeLabel = when {
        keldyshGamma < 0.5 -> "Tunneling regime (γ < 0.5)"
        keldyshGamma <= 2.0 -> "Non-adiabatic / Intermediate (0.5 ≤ γ ≤ 2)"
        else -> "Multiphoton regime (γ > 2)"
    }

    ElevatedCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Ionization Dynamics & Keldysh Regime",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "η = ${format(finalYieldPercent, 2)}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = tertiaryColor,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Keldysh Gauge Bar
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(regimeLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(18.dp)
                        .clip(RoundedCornerShape(9.dp))
                ) {
                    val w = size.width
                    val h = size.height
                    // Tunneling (0..0.35), Intermediate (0.35..0.65), Multiphoton (0.65..1.0)
                    drawRect(color = primaryColor.copy(alpha = 0.25f), size = size)
                    drawRect(
                        color = tertiaryColor.copy(alpha = 0.30f),
                        topLeft = Offset(0f, 0f),
                        size = androidx.compose.ui.geometry.Size(w * 0.35f, h)
                    )
                    drawRect(
                        color = primaryColor.copy(alpha = 0.40f),
                        topLeft = Offset(w * 0.65f, 0f),
                        size = androidx.compose.ui.geometry.Size(w * 0.35f, h)
                    )
                    val markerX = gaugeFraction * w
                    drawLine(
                        color = Color.White,
                        start = Offset(markerX, 0f),
                        end = Offset(markerX, h),
                        strokeWidth = 6f
                    )
                    drawCircle(
                        color = tertiaryColor,
                        radius = h * 0.42f,
                        center = Offset(markerX, h / 2f)
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("γ=0.1 (Tunneling)", style = MaterialTheme.typography.labelSmall)
                    Text("γ=1", style = MaterialTheme.typography.labelSmall)
                    Text("γ=10 (Multiphoton)", style = MaterialTheme.typography.labelSmall)
                }
            }

            HorizontalDivider()

            // ADK Curve vs Pulse Envelope
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
            ) {
                val padL = 8f
                val padR = 8f
                val padT = 10f
                val padB = 14f
                val plotW = size.width - padL - padR
                val plotH = size.height - padT - padB

                // Horizontal grid lines at 0%, 50%, 100%
                for (frac in listOf(0f, 0.5f, 1f)) {
                    val y = padT + (1f - frac) * plotH
                    drawLine(
                        color = gridColor,
                        start = Offset(padL, y),
                        end = Offset(padL + plotW, y),
                        strokeWidth = 1.5f
                    )
                }
                // Center time axis t=0
                val centerX = padL + plotW * 0.5f
                drawLine(
                    color = gridColor,
                    start = Offset(centerX, padT),
                    end = Offset(centerX, padT + plotH),
                    strokeWidth = 1.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                )

                if (curve.size > 1) {
                    val envPath = Path()
                    val envFill = Path()
                    val yieldPath = Path()
                    val n = curve.size - 1

                    curve.forEachIndexed { i, pt ->
                        val x = padL + (i.toFloat() / n) * plotW
                        val yEnv = padT + (1f - pt.normalizedEnvelope.toFloat()) * plotH
                        val yYield = padT + (1f - pt.ionizationFraction.toFloat()) * plotH
                        if (i == 0) {
                            envPath.moveTo(x, yEnv)
                            envFill.moveTo(x, padT + plotH)
                            envFill.lineTo(x, yEnv)
                            yieldPath.moveTo(x, yYield)
                        } else {
                            envPath.lineTo(x, yEnv)
                            envFill.lineTo(x, yEnv)
                            yieldPath.lineTo(x, yYield)
                        }
                        if (i == n) {
                            envFill.lineTo(x, padT + plotH)
                            envFill.close()
                        }
                    }

                    drawPath(envFill, color = primaryColor.copy(alpha = 0.16f))
                    drawPath(envPath, color = primaryColor, style = Stroke(width = 4f, cap = StrokeCap.Round))
                    drawPath(yieldPath, color = tertiaryColor, style = Stroke(width = 5f, cap = StrokeCap.Round))
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendChip(color = primaryColor, label = "Pulse I(t)/I₀")
                Text(
                    "t ∈ [-2.2τ, +2.2τ] (±${format(2.2 * pulseDurationFs, 0)} fs)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LegendChip(color = tertiaryColor, label = "ADK Yield η(t)")
            }
        }
    }
}

@Composable
fun BeamCausticPlotCard(
    waistUm: Double,
    rayleighLengthMm: Double,
    modifier: Modifier = Modifier,
) {
    val points = remember(waistUm, rayleighLengthMm) {
        StrongFieldPhysics.sampleBeamCaustic(waistUm, rayleighLengthMm)
    }
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val maxR = (points.maxOfOrNull { it.radiusUm } ?: waistUm).coerceAtLeast(waistUm * 1.1)

    ElevatedCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Gaussian Beam Caustic w(z)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("w₀ = ${format(waistUm, 1)} µm", style = MaterialTheme.typography.labelLarge, color = primaryColor)
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            ) {
                val pad = 12f
                val w = size.width - 2 * pad
                val h = size.height - 2 * pad
                val midY = pad + h * 0.5f
                val halfH = h * 0.46f

                // Optical axis
                drawLine(
                    color = gridColor,
                    start = Offset(pad, midY),
                    end = Offset(pad + w, midY),
                    strokeWidth = 1.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                )

                // Rayleigh range vertical markers at z = ±z_R (out of ±2.2 z_R -> x = 0.5 ± 1/(2*2.2))
                val zROffset = w * (1.0f / 4.4f)
                val centerX = pad + w * 0.5f
                for (rx in listOf(centerX - zROffset, centerX + zROffset)) {
                    drawLine(
                        color = secondaryColor.copy(alpha = 0.65f),
                        start = Offset(rx, pad),
                        end = Offset(rx, pad + h),
                        strokeWidth = 2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                    )
                }

                if (points.size > 1) {
                    val topPath = Path()
                    val botPath = Path()
                    val fillPath = Path()
                    val n = points.size - 1
                    points.forEachIndexed { idx, pt ->
                        val x = pad + (idx.toFloat() / n) * w
                        val dy = ((pt.radiusUm / maxR).toFloat()) * halfH
                        val yTop = midY - dy
                        val yBot = midY + dy
                        if (idx == 0) {
                            topPath.moveTo(x, yTop)
                            botPath.moveTo(x, yBot)
                            fillPath.moveTo(x, yTop)
                        } else {
                            topPath.lineTo(x, yTop)
                            botPath.lineTo(x, yBot)
                            fillPath.lineTo(x, yTop)
                        }
                    }
                    for (idx in n downTo 0) {
                        val x = pad + (idx.toFloat() / n) * w
                        val dy = ((points[idx].radiusUm / maxR).toFloat()) * halfH
                        fillPath.lineTo(x, midY + dy)
                    }
                    fillPath.close()

                    drawPath(fillPath, color = primaryColor.copy(alpha = 0.16f))
                    drawPath(topPath, color = primaryColor, style = Stroke(width = 4f, cap = StrokeCap.Round))
                    drawPath(botPath, color = primaryColor, style = Stroke(width = 4f, cap = StrokeCap.Round))

                    // Focal waist line
                    val w0Dy = ((waistUm / maxR).toFloat()) * halfH
                    drawLine(
                        color = secondaryColor,
                        start = Offset(centerX, midY - w0Dy),
                        end = Offset(centerX, midY + w0Dy),
                        strokeWidth = 4f
                    )
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("-2.2 z_R", style = MaterialTheme.typography.labelSmall)
                Text("z = 0 (2w₀)", style = MaterialTheme.typography.labelSmall, color = secondaryColor, fontWeight = FontWeight.Medium)
                Text("+2.2 z_R", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
fun FilterTransmissionPlotCard(
    fundamentalPhotonEv: Double,
    cutoffEv: Double? = null,
    modifier: Modifier = Modifier,
) {
    val filters = StrongFieldPhysics.metallicFilters
    val selectedFilterIndices = remember { mutableStateListOf(0) }
    val selectedFilters = selectedFilterIndices.mapNotNull(filters::getOrNull)
    fun stackTransmission(energyEv: Double): Double =
        selectedFilters.fold(1.0) { transmission, filter ->
            transmission * StrongFieldPhysics.metallicFilterTransmission(filter.element, energyEv)
        }

    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    ElevatedCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "Filter Transmission & HHG Comb (10–120 eV)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                filters.forEachIndexed { idx, f ->
                    FilterChip(
                        selected = idx in selectedFilterIndices,
                        onClick = {
                            if (idx in selectedFilterIndices) {
                                if (selectedFilterIndices.size > 1) selectedFilterIndices.remove(idx)
                            } else {
                                selectedFilterIndices.add(idx)
                            }
                        },
                        label = { Text(f.element.substringBefore(" "), style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            Text(
                selectedFilters.joinToString(" × ") { "${it.element} (${it.passbandEv})" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "Stack transmission multiplies the built-in nominal curves; use measured or manufacturer transmission data for quantitative thickness-dependent predictions.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(145.dp)
            ) {
                val padL = 8f
                val padR = 8f
                val padT = 10f
                val padB = 12f
                val plotW = size.width - padL - padR
                val plotH = size.height - padT - padB
                val minE = 10.0
                val maxE = 120.0

                for (frac in listOf(0f, 0.5f, 1f)) {
                    val y = padT + (1f - frac) * plotH
                    drawLine(gridColor, Offset(padL, y), Offset(padL + plotW, y), strokeWidth = 1.5f)
                }

                // Draw odd harmonic comb lines (2k+1)*hw0
                if (fundamentalPhotonEv > 0.2) {
                    var order = 7
                    while (order <= 151) {
                        val eHarm = order * fundamentalPhotonEv
                        if (eHarm > maxE) break
                        if (eHarm >= minE && (cutoffEv == null || eHarm <= cutoffEv)) {
                            val x = padL + (((eHarm - minE) / (maxE - minE)).toFloat()) * plotW
                            val t = stackTransmission(eHarm)
                            val yTop = padT + (1f - t.toFloat()) * plotH
                            drawLine(
                                color = tertiaryColor.copy(alpha = 0.55f),
                                start = Offset(x, padT + plotH),
                                end = Offset(x, yTop),
                                strokeWidth = 2.5f
                            )
                        }
                        order += 2
                    }
                }

                // Draw combined nominal transmission curve.
                val path = Path()
                val steps = 110
                for (i in 0..steps) {
                    val e = minE + (maxE - minE) * (i.toDouble() / steps)
                    val t = stackTransmission(e)
                    val x = padL + (i.toFloat() / steps) * plotW
                    val y = padT + (1f - t.toFloat()) * plotH
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, color = primaryColor, style = Stroke(width = 4.5f, cap = StrokeCap.Round))
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("10 eV", style = MaterialTheme.typography.labelSmall)
                LegendChip(color = primaryColor, label = "Filter T(E)")
                LegendChip(color = tertiaryColor, label = "Odd Harmonics")
                Text("120 eV", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun LegendChip(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
        )
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}
