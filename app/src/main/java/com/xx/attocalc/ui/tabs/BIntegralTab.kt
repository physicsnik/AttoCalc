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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BIntegralTab(sessionState: AttoCalcSessionState) {
    var thicknessInput by rememberSaveable { mutableStateOf("5.0") }

    var materialExpanded by remember { mutableStateOf(false) }
    var selectedMaterialIndex by rememberSaveable { mutableIntStateOf(0) }

    var customN0Input by rememberSaveable { mutableStateOf("1.500") }
    var customN2Input by rememberSaveable { mutableStateOf("2.5") }
    var waistRadiusUmInput by rememberSaveable { mutableStateOf("") }

    val materials = StrongFieldPhysics.nonlinearMaterials
    val currentMaterial = materials.getOrElse(selectedMaterialIndex) { materials[0] }

    val isCustom = currentMaterial.name == "Custom"
    val n0Val = if (isCustom) customN0Input.toDoubleOrNull() else currentMaterial.n0
    val n2Cm2WVal = if (isCustom) {
        val n2Scaled = customN2Input.toDoubleOrNull()
        if (n2Scaled != null) n2Scaled * 1e-16 else null
    } else currentMaterial.n2Cm2W

    val wl = sessionState.bIntWavelength.toDoubleOrNull()
    val i0 = sessionState.bIntIntensity.toDoubleOrNull()
    val thick = thicknessInput.toDoubleOrNull()
    val energy = sessionState.bIntPulseEnergy.toDoubleOrNull()
    val duration = sessionState.bIntPulseDuration.toDoubleOrNull()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("B-Integral & Self-Focusing (P_crit)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Text("Calculate accumulated nonlinear phase shift (B-integral) and critical power for self-focusing.")

        LaserPresetRow(
            currentWavelength = sessionState.bIntWavelength,
            onSelectWavelength = { sessionState.bIntWavelength = it }
        )

        NumberField("Wavelength λ₀", sessionState.bIntWavelength, { sessionState.bIntWavelength = it }, "nm")

        ExposedDropdownMenuBox(expanded = materialExpanded, onExpandedChange = { materialExpanded = !materialExpanded }) {
            OutlinedTextField(
                value = currentMaterial.name,
                onValueChange = {},
                readOnly = true,
                label = { Text("Optical Medium") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(materialExpanded) },
                modifier = Modifier
                    .menuAnchor()
                    .fillMaxWidth()
            )
            ExposedDropdownMenu(expanded = materialExpanded, onDismissRequest = { materialExpanded = false }) {
                materials.forEachIndexed { idx, mat ->
                    DropdownMenuItem(text = { Text(mat.name) }, onClick = {
                        selectedMaterialIndex = idx
                        materialExpanded = false
                    })
                }
            }
        }

        if (isCustom) {
            NumberField("Linear refractive index n₀", customN0Input, { customN0Input = it }, "")
            NumberField("Nonlinear index n₂", customN2Input, { customN2Input = it }, "10⁻¹⁶ cm²/W")
        }

        NumberField("Medium thickness L", thicknessInput, { thicknessInput = it }, "mm")
        NumberField(
            label = "Peak intensity I₀",
            value = sessionState.bIntIntensity,
            onChange = { sessionState.bIntIntensity = it },
            suffix = "W/cm²",
            showDecadeStepper = true
        )

        Text("Optional Self-Focusing Peak Power Inputs:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        NumberField("Pulse energy (optional)", sessionState.bIntPulseEnergy, { sessionState.bIntPulseEnergy = it }, "µJ")
        NumberField("Pulse duration (optional)", sessionState.bIntPulseDuration, { sessionState.bIntPulseDuration = it }, "fs")
        NumberField(
            "Gaussian beam waist radius (optional)",
            waistRadiusUmInput,
            { waistRadiusUmInput = it },
            "µm"
        )
        Text(
            "When supplied, reports an energy-weighted Gaussian estimate (transverse and temporal weighting, with the waist at the medium center) alongside the peak on-axis B-integral.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (wl == null || i0 == null || thick == null || n0Val == null || n2Cm2WVal == null || wl <= 0 || i0 <= 0 || thick <= 0 || n0Val <= 0 || n2Cm2WVal == 0.0) {
            Text("Enter valid positive values for laser & medium parameters (n₂ ≠ 0).", color = MaterialTheme.colorScheme.error)
        } else {
            val res = StrongFieldPhysics.calculateBIntegral(wl, i0, thick, n0Val, n2Cm2WVal, energy, duration)

            val rows = mutableListOf(
                "B-Integral (nonlinear phase)" to "${format(res.bIntegralRad, 3)} rad (${format(res.bIntegralRad / (2.0 * Math.PI), 3)} 2π)",
                "Critical power P_crit" to if (res.criticalPowerMw >= 1000) "${format(res.criticalPowerGw, 3)} GW" else "${format(res.criticalPowerMw, 2)} MW"
            )
            val waistRadiusUm = waistRadiusUmInput.toDoubleOrNull()
            if (waistRadiusUm != null && waistRadiusUm.isFinite() && waistRadiusUm > 0) {
                val gaussianResult = StrongFieldPhysics.calculateGaussianWeightedBIntegral(
                    peakBIntegralRad = res.bIntegralRad,
                    wavelengthNm = wl,
                    mediumThicknessMm = thick,
                    linearRefractiveIndex = n0Val,
                    waistRadiusUm = waistRadiusUm
                )
                rows.add("Gaussian beam/pulse weighted B" to "${format(gaussianResult.weightedBIntegralRad, 3)} rad")
                rows.add("Rayleigh length z_R" to "${format(gaussianResult.rayleighLengthMm, 3)} mm")
            } else if (waistRadiusUmInput.isNotBlank()) {
                Text(
                    "Gaussian waist radius must be finite and positive.",
                    color = MaterialTheme.colorScheme.error
                )
            }

            if (res.laserPeakPowerMw > 0) {
                rows.add(
                    "Laser peak power P_peak" to if (res.laserPeakPowerMw >= 1000) "${format(res.laserPeakPowerMw / 1000.0, 3)} GW" else "${
                        format(
                            res.laserPeakPowerMw,
                            2
                        )
                    } MW"
                )
                rows.add("Power ratio P_peak / P_crit" to format(res.peakPowerRatio, 3))
            }

            ResultsCard(
                title = "B-Integral & Self-Focusing Results",
                rows = rows
            )

            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text("Safety Assessment:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        res.safetyAssessment,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (res.bIntegralRad > 3.0 || res.peakPowerRatio >= 1.0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        HorizontalDivider()

        FormulaCard(
            formulas = listOf(
                "Peak on-axis B" to "(2π / λ₀) n₂ I₀ L",
                "Gaussian spatial/temporal weighting" to "B_peak / (2√2), plus on-axis focus variation",
                "Critical power P_crit" to "3.77 λ₀² / (8π n₀ n₂)",
                "Self-focusing limit" to "Keep P_peak < P_crit",
                "Phase distortion limit" to "Keep B < 3–5 rad"
            )
        )
    }
}
