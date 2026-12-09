package com.xx.attocalc.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.xx.attocalc.physics.StrongFieldPhysics
import kotlin.math.ln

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
    var selectedFilterIdx by remember { mutableIntStateOf(0) }
    val selectedFilter = filters.getOrElse(selectedFilterIdx) { filters[0] }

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
                        selected = selectedFilterIdx == idx,
                        onClick = { selectedFilterIdx = idx },
                        label = { Text(f.element.substringBefore(" "), style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            Text(
                "${selectedFilter.element}: ${selectedFilter.passbandEv} — ${selectedFilter.edgeNote}",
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
                            val t = StrongFieldPhysics.metallicFilterTransmission(selectedFilter.element, eHarm)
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

                // Draw filter transmission curve (200 nm nominal)
                val path = Path()
                val steps = 110
                for (i in 0..steps) {
                    val e = minE + (maxE - minE) * (i.toDouble() / steps)
                    val t = StrongFieldPhysics.metallicFilterTransmission(selectedFilter.element, e)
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
