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
import com.xx.attocalc.physics.StrongFieldPhysics
import com.xx.attocalc.ui.components.FormulaCard
import com.xx.attocalc.ui.components.LaserPresetRow
import com.xx.attocalc.ui.components.NumberField
import com.xx.attocalc.ui.components.ResultsCard
import com.xx.attocalc.ui.components.format

@Composable
fun TransformLimitTab() {
    var centralWavelength by rememberSaveable { mutableStateOf("800") }
    var pulseDuration by rememberSaveable { mutableStateOf("30") }
    var bandwidthNm by rememberSaveable { mutableStateOf("31.4") }
    var shapeIndex by rememberSaveable { mutableIntStateOf(0) }
    var inputModeIndex by rememberSaveable { mutableIntStateOf(0) }

    val shape = if (shapeIndex == 0) StrongFieldPhysics.PulseShape.GAUSSIAN else StrongFieldPhysics.PulseShape.SECH2

    val neutralSegmentColors = SegmentedButtonDefaults.colors(
        activeContainerColor = MaterialTheme.colorScheme.secondaryContainer,
        activeContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        inactiveContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant
    )

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Pulse Bandwidth & Transform Limit", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Text("Calculate transform-limited spectral bandwidths and time-bandwidth products.")

        LaserPresetRow(currentWavelength = centralWavelength, onSelectWavelength = { centralWavelength = it })

        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SegmentedButton(selected = shapeIndex == 0, onClick = { shapeIndex = 0 }, shape = SegmentedButtonDefaults.itemShape(0, 2), colors = neutralSegmentColors) {
                Text("Gaussian (0.441)", fontWeight = FontWeight.Medium)
            }
            SegmentedButton(selected = shapeIndex == 1, onClick = { shapeIndex = 1 }, shape = SegmentedButtonDefaults.itemShape(1, 2), colors = neutralSegmentColors) {
                Text("sech² (0.315)", fontWeight = FontWeight.Medium)
            }
        }

        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SegmentedButton(selected = inputModeIndex == 0, onClick = { inputModeIndex = 0 }, shape = SegmentedButtonDefaults.itemShape(0, 2), colors = neutralSegmentColors) {
                Text("Duration → Bandwidth", fontWeight = FontWeight.Medium)
            }
            SegmentedButton(selected = inputModeIndex == 1, onClick = { inputModeIndex = 1 }, shape = SegmentedButtonDefaults.itemShape(1, 2), colors = neutralSegmentColors) {
                Text("Bandwidth → Duration", fontWeight = FontWeight.Medium)
            }
        }

        NumberField("Central wavelength λ₀", centralWavelength, { centralWavelength = it }, "nm")

        val cWl = centralWavelength.toDoubleOrNull()
        if (inputModeIndex == 0) {
            NumberField("Pulse duration τ₀", pulseDuration, { pulseDuration = it }, "fs")
            val tau = pulseDuration.toDoubleOrNull()
            if (cWl != null && cWl > 0 && tau != null && tau > 0) {
                val res = StrongFieldPhysics.calculateTransformLimitFromDuration(cWl, tau, shape)
                ResultsCard(
                    title = "Transform Limit Results",
                    rows = listOf(
                        "Pulse duration τ₀" to "${format(res.pulseDurationFs, 2)} fs",
                        "Wavelength bandwidth Δλ" to "${format(res.wavelengthBandwidthNm, 2)} nm",
                        "Frequency bandwidth Δν" to "${format(res.frequencyBandwidthThz, 2)} THz",
                        "Energy bandwidth ΔE" to "${format(res.energyBandwidthEv, 4)} eV",
                        "Time-bandwidth product" to format(res.timeBandwidthProduct, 3)
                    )
                )
            }
        } else {
            NumberField("Wavelength bandwidth Δλ", bandwidthNm, { bandwidthNm = it }, "nm")
            val bw = bandwidthNm.toDoubleOrNull()
            if (cWl != null && cWl > 0 && bw != null && bw > 0) {
                val res = StrongFieldPhysics.calculateTransformLimitFromWavelengthBandwidth(cWl, bw, shape)
                ResultsCard(
                    title = "Transform Limit Results",
                    rows = listOf(
                        "Transform-limited duration τ₀" to "${format(res.pulseDurationFs, 2)} fs",
                        "Wavelength bandwidth Δλ" to "${format(res.wavelengthBandwidthNm, 2)} nm",
                        "Frequency bandwidth Δν" to "${format(res.frequencyBandwidthThz, 2)} THz",
                        "Energy bandwidth ΔE" to "${format(res.energyBandwidthEv, 4)} eV",
                        "Time-bandwidth product" to format(res.timeBandwidthProduct, 3)
                    )
                )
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
