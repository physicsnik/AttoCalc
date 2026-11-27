package com.xinhua.strongfieldconverter.ui.tabs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.xinhua.strongfieldconverter.physics.StrongFieldPhysics
import com.xinhua.strongfieldconverter.ui.components.FormulaCard
import com.xinhua.strongfieldconverter.ui.components.LaserPresetRow
import com.xinhua.strongfieldconverter.ui.components.NumberField
import com.xinhua.strongfieldconverter.ui.components.ResultsCard
import com.xinhua.strongfieldconverter.ui.components.format
import com.xinhua.strongfieldconverter.ui.components.sci

@Composable
fun BeamFocusTab() {
    var wavelength by rememberSaveable { mutableStateOf("800") }
    var pulseEnergyUj by rememberSaveable { mutableStateOf("1000") }
    var pulseDurationFs by rememberSaveable { mutableStateOf("30") }
    var waistRadiusUm by rememberSaveable { mutableStateOf("50") }

    val wl = wavelength.toDoubleOrNull()
    val energy = pulseEnergyUj.toDoubleOrNull()
    val duration = pulseDurationFs.toDoubleOrNull()
    val waist = waistRadiusUm.toDoubleOrNull()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Gaussian beam and laser focus", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Text("Calculate peak intensity, Rayleigh range, quiver radius, and field strength at focus.")

        LaserPresetRow(currentWavelength = wavelength, onSelectWavelength = { wavelength = it })

        NumberField("Wavelength", wavelength, { wavelength = it }, "nm")
        NumberField("Pulse energy", pulseEnergyUj, { pulseEnergyUj = it }, "µJ")
        NumberField("Pulse duration (FWHM)", pulseDurationFs, { pulseDurationFs = it }, "fs")
        NumberField("Waist radius w₀ (1/e²)", waistRadiusUm, { waistRadiusUm = it }, "µm")

        if (wl == null || energy == null || duration == null || waist == null || wl <= 0 || energy <= 0 || duration <= 0 || waist <= 0) {
            Text("Enter positive numerical values for all laser pulse parameters.", color = MaterialTheme.colorScheme.error)
        } else {
            val res = StrongFieldPhysics.calculateGaussianBeam(wl, energy, duration, waist)
            val fwhmRadiusUm = waist * 1.17741
            val rayleighStr = if (res.rayleighLengthMm >= 1.0) "${format(res.rayleighLengthMm, 3)} mm" else "${format(res.rayleighLengthMm * 1000.0, 1)} µm"
            val confocalStr = if (res.confocalParameterMm >= 1.0) "${format(res.confocalParameterMm, 3)} mm" else "${format(res.confocalParameterMm * 1000.0, 1)} µm"

            ResultsCard(
                title = "Focusing Results",
                rows = listOf(
                    "Waist radius w₀ (1/e²)" to "${format(waist, 2)} µm",
                    "Spot FWHM (1.177 w₀)" to "${format(fwhmRadiusUm, 2)} µm",
                    "Peak intensity I₀" to "${sci(res.peakIntensityWcm2)} W/cm²",
                    "Peak electric field" to "${sci(res.peakElectricFieldVm)} V/m",
                    "Rayleigh length z_R" to rayleighStr,
                    "Depth of focus (2 z_R)" to confocalStr,
                    "Spot area π w₀² (1/e²)" to "${sci(res.spotAreaCm2)} cm²",
                    "Quiver amplitude x₀" to "${format(res.quiverAmplitudeAngstrom, 3)} Å (${format(res.quiverAmplitudeAngstrom / 10.0, 4)} nm)",
                    "Normalized vector potential a₀" to sci(res.normalizedVectorPotentialA0)
                )
            )
        }
        HorizontalDivider()

        FormulaCard(
            formulas = listOf(
                "Peak intensity I₀" to "2 P_peak / (π w₀²)",
                "Rayleigh length z_R" to "π w₀² / λ₀",
                "Depth of focus" to "2 z_R",
                "Quiver amplitude x₀" to "e E₀ / (m ω²)",
                "Vector potential a₀" to "e E₀ / (m c ω)"
            )
        )
    }
}
