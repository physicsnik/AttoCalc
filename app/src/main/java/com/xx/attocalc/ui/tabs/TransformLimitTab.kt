package com.xx.attocalc.ui.tabs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.xx.attocalc.data.AttoCalcSessionState
import com.xx.attocalc.physics.StrongFieldPhysics
import com.xx.attocalc.ui.components.FormulaCard
import com.xx.attocalc.ui.components.LaserPresetRow
import com.xx.attocalc.ui.components.NumberField
import com.xx.attocalc.ui.components.ResultsCard
import com.xx.attocalc.ui.components.format

@Composable
fun TransformLimitTab(sessionState: AttoCalcSessionState) {
    var bandwidthNm by rememberSaveable { mutableStateOf("31.4") }
    var measuredDurationFs by rememberSaveable { mutableStateOf("") }
    var shapeIndex by rememberSaveable { mutableIntStateOf(0) }
    var inputModeIndex by rememberSaveable { mutableIntStateOf(0) }

    val shape = if (shapeIndex == 0) StrongFieldPhysics.PulseShape.GAUSSIAN else StrongFieldPhysics.PulseShape.SECH2

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Pulse Bandwidth & Transform Limit", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Text("Calculate transform-limited spectral bandwidths and time-bandwidth products.")

        LaserPresetRow(
            currentWavelength = sessionState.tlWavelength,
            onSelectWavelength = { sessionState.tlWavelength = it }
        )

        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SegmentedButton(selected = shapeIndex == 0, onClick = { shapeIndex = 0 }, shape = SegmentedButtonDefaults.itemShape(0, 2)) {
                Text("Gaussian (0.441)")
            }
            SegmentedButton(selected = shapeIndex == 1, onClick = { shapeIndex = 1 }, shape = SegmentedButtonDefaults.itemShape(1, 2)) {
                Text("sech² (0.315)")
            }
        }

        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SegmentedButton(selected = inputModeIndex == 0, onClick = { inputModeIndex = 0 }, shape = SegmentedButtonDefaults.itemShape(0, 2)) {
                Text("Duration → Bandwidth")
            }
            SegmentedButton(selected = inputModeIndex == 1, onClick = { inputModeIndex = 1 }, shape = SegmentedButtonDefaults.itemShape(1, 2)) {
                Text("Bandwidth → Duration")
            }
        }

        NumberField("Central wavelength λ₀", sessionState.tlWavelength, { sessionState.tlWavelength = it }, "nm")

        val cWl = sessionState.tlWavelength.toDoubleOrNull()
        val transformLimitResult = if (inputModeIndex == 0) {
            NumberField("Pulse duration τ₀", sessionState.tlPulseDuration, { sessionState.tlPulseDuration = it }, "fs")
            val tau = sessionState.tlPulseDuration.toDoubleOrNull()
            if (cWl != null && cWl > 0 && tau != null && tau > 0) {
                StrongFieldPhysics.calculateTransformLimitFromDuration(cWl, tau, shape)
            } else null
        } else {
            NumberField("Wavelength bandwidth Δλ", bandwidthNm, { bandwidthNm = it }, "nm")
            val bw = bandwidthNm.toDoubleOrNull()
            if (cWl != null && cWl > 0 && bw != null && bw > 0) {
                StrongFieldPhysics.calculateTransformLimitFromWavelengthBandwidth(cWl, bw, shape)
            } else null
        }
        if (transformLimitResult != null) {
            ResultsCard(
                title = "Transform Limit Results",
                rows = listOf(
                    "Transform-limited duration τ₀" to "${format(transformLimitResult.pulseDurationFs, 2)} fs",
                    "Wavelength bandwidth Δλ" to "${format(transformLimitResult.wavelengthBandwidthNm, 2)} nm",
                    "Frequency bandwidth Δν" to "${format(transformLimitResult.frequencyBandwidthThz, 2)} THz",
                    "Energy bandwidth ΔE" to "${format(transformLimitResult.energyBandwidthEv, 4)} eV",
                    "Time-bandwidth product" to format(transformLimitResult.timeBandwidthProduct, 3)
                )
            )
            NumberField(
                "Measured pulse duration (optional)",
                measuredDurationFs,
                { measuredDurationFs = it },
                "fs"
            )
            if (measuredDurationFs.isNotBlank()) {
                val measured = measuredDurationFs.toDoubleOrNull()
                if (measured != null && measured.isFinite() && measured > 0) {
                    if (measured >= transformLimitResult.pulseDurationFs) {
                        val ratio = measured / transformLimitResult.pulseDurationFs
                        val magnitudeGdd = (transformLimitResult.pulseDurationFs * transformLimitResult.pulseDurationFs) /
                            (4.0 * kotlin.math.ln(2.0)) *
                            kotlin.math.sqrt((ratio * ratio - 1.0).coerceAtLeast(0.0))
                        ResultsCard(
                            title = "Measured Pulse Comparison",
                            rows = listOf(
                                "Measured / transform-limited duration" to "${format(measured, 2)} / ${format(transformLimitResult.pulseDurationFs, 2)} fs",
                                "Duration broadening ratio" to format(ratio, 3),
                                "Estimated |GDD| (Gaussian-equivalent)" to "${format(magnitudeGdd, 2)} fs²"
                            )
                        )
                        Text(
                            "The GDD estimate assumes a Gaussian pulse broadened by quadratic spectral phase; its sign cannot be determined from durations alone.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            "Measured duration is below the calculated transform limit; check the pulse-shape and bandwidth assumptions.",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                } else {
                    Text(
                        "Measured duration must be finite and positive.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
        HorizontalDivider()

        FormulaCard(
            formulas = listOf(
                "Time-bandwidth relation" to "Δν · τ₀ = TBP",
                "Gaussian TBP" to "0.441 (FWHM)",
                "sech² TBP" to "0.315 (FWHM)",
                "Wavelength relation" to "Δν = c Δλ / λ₀²",
                "Energy bandwidth" to "ΔE = h Δν"
            )
        )
    }
}
