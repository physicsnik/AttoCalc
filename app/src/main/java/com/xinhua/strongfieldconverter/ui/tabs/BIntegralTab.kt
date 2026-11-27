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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BIntegralTab() {
    var wavelengthInput by rememberSaveable { mutableStateOf("800") }
    var intensityInput by rememberSaveable { mutableStateOf("1e11") }
    var thicknessInput by rememberSaveable { mutableStateOf("5.0") }
    var pulseEnergyInput by rememberSaveable { mutableStateOf("1000") }
    var pulseDurationInput by rememberSaveable { mutableStateOf("30") }

    var materialExpanded by remember { mutableStateOf(false) }
    var selectedMaterialIndex by rememberSaveable { mutableIntStateOf(0) }

    var customN0Input by rememberSaveable { mutableStateOf("1.500") }
    var customN2Input by rememberSaveable { mutableStateOf("2.5") }

    val materials = StrongFieldPhysics.nonlinearMaterials
    val currentMaterial = materials.getOrElse(selectedMaterialIndex) { materials[0] }

    val isCustom = currentMaterial.name == "Custom"
    val n0Val = if (isCustom) customN0Input.toDoubleOrNull() else currentMaterial.n0
    val n2Cm2WVal = if (isCustom) {
        val n2Scaled = customN2Input.toDoubleOrNull()
        if (n2Scaled != null) n2Scaled * 1e-16 else null
    } else currentMaterial.n2Cm2W

    val wl = wavelengthInput.toDoubleOrNull()
    val i0 = intensityInput.toDoubleOrNull()
    val thick = thicknessInput.toDoubleOrNull()
    val energy = pulseEnergyInput.toDoubleOrNull()
    val duration = pulseDurationInput.toDoubleOrNull()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("B-Integral & Self-Focusing (P_crit)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Text("Calculate accumulated nonlinear phase shift (B-integral) and critical power for self-focusing.")

        LaserPresetRow(currentWavelength = wavelengthInput, onSelectWavelength = { wavelengthInput = it })

        NumberField("Wavelength λ₀", wavelengthInput, { wavelengthInput = it }, "nm")

        ExposedDropdownMenuBox(expanded = materialExpanded, onExpandedChange = { materialExpanded = !materialExpanded }) {
            OutlinedTextField(
                value = currentMaterial.name,
                onValueChange = {},
                readOnly = true,
                label = { Text("Optical Medium") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(materialExpanded) },
                modifier = Modifier
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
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
        NumberField("Peak intensity I₀", intensityInput, { intensityInput = it }, "W/cm²")

        Text("Optional Self-Focusing Peak Power Inputs:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        NumberField("Pulse energy (optional)", pulseEnergyInput, { pulseEnergyInput = it }, "µJ")
        NumberField("Pulse duration (optional)", pulseDurationInput, { pulseDurationInput = it }, "fs")

        if (wl == null || i0 == null || thick == null || n0Val == null || n2Cm2WVal == null || wl <= 0 || i0 <= 0 || thick <= 0 || n0Val <= 0 || n2Cm2WVal == 0.0) {
            Text("Enter valid positive values for laser & medium parameters (n₂ ≠ 0).", color = MaterialTheme.colorScheme.error)
        } else {
            val res = StrongFieldPhysics.calculateBIntegral(wl, i0, thick, n0Val, n2Cm2WVal, energy, duration)

            val rows = mutableListOf(
                "B-Integral (nonlinear phase)" to "${format(res.bIntegralRad, 3)} rad (${format(res.bIntegralRad / (2.0 * Math.PI), 3)} 2π)",
                "Critical power P_crit" to if (res.criticalPowerMw >= 1000) "${format(res.criticalPowerGw, 3)} GW" else "${format(res.criticalPowerMw, 2)} MW"
            )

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
                "B-Integral B" to "(2π / λ₀) n₂ I₀ L",
                "Critical power P_crit" to "3.77 λ₀² / (8π n₀ n₂)",
                "Self-focusing limit" to "Keep P_peak < P_crit",
                "Phase distortion limit" to "Keep B < 3–5 rad"
            )
        )
    }
}
