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
import com.xinhua.strongfieldconverter.ui.components.presets
import com.xinhua.strongfieldconverter.ui.components.sci

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StrongFieldTab() {
    var wavelength by rememberSaveable { mutableStateOf("800") }
    var intensity by rememberSaveable { mutableStateOf("1e14") }
    var pulseDuration by rememberSaveable { mutableStateOf("30") }
    var ionizationPotential by rememberSaveable { mutableStateOf("13.778") }
    var expanded by remember { mutableStateOf(false) }
    var selectedPreset by rememberSaveable { mutableStateOf("CO₂") }

    val lambda = wavelength.toDoubleOrNull()
    val laserIntensity = intensity.toDoubleOrNull()
    val tauFs = pulseDuration.toDoubleOrNull()
    val ip = ionizationPotential.toDoubleOrNull()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Strong-field and ionization parameters", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Text("Enter wavelength, peak intensity, pulse duration, and ionization potential. Results update immediately.")

        LaserPresetRow(currentWavelength = wavelength, onSelectWavelength = { wavelength = it })

        NumberField("Wavelength", wavelength, { wavelength = it }, "nm")
        NumberField("Peak intensity", intensity, { intensity = it }, "W/cm²")
        NumberField("Pulse duration (FWHM)", pulseDuration, { pulseDuration = it }, "fs")

        ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
            OutlinedTextField(
                value = selectedPreset,
                onValueChange = {},
                readOnly = true,
                label = { Text("Ionization-potential preset") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                modifier = Modifier
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth()
            )
            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                for ((name, ipEv) in presets) {
                    DropdownMenuItem(text = { Text(name) }, onClick = {
                        selectedPreset = name
                        if (ipEv.isFinite()) ionizationPotential = format(ipEv, 3)
                        expanded = false
                    })
                }
            }
        }
        NumberField("Ionization potential", ionizationPotential, {
            ionizationPotential = it
            selectedPreset = "Custom"
        }, "eV")

        if (lambda == null || laserIntensity == null || tauFs == null || ip == null || lambda <= 0 || laserIntensity <= 0 || tauFs <= 0 || ip <= 0) {
            Text("Enter positive numerical values. Scientific notation such as 1e14 is accepted.", color = MaterialTheme.colorScheme.error)
        } else {
            val photon = StrongFieldPhysics.photonEnergyEv(lambda)
            val up = StrongFieldPhysics.ponderomotiveEnergyEv(laserIntensity, lambda)
            val gamma = StrongFieldPhysics.keldysh(laserIntensity, lambda, ip)
            val fieldAu = StrongFieldPhysics.fieldAu(laserIntensity)
            val fieldVm = StrongFieldPhysics.fieldVm(laserIntensity)
            val cutoff = ip + 3.17 * up
            val photonOrder = StrongFieldPhysics.minimumPhotonOrder(ip, photon)
            val bsiIntensity = StrongFieldPhysics.bsiCriticalIntensityWcm2(ip)
            val bsiFieldAu = StrongFieldPhysics.bsiCriticalFieldAu(ip)
            val adkRate = StrongFieldPhysics.adkRatePerSecond(laserIntensity, ip)
            val integratedIonization = StrongFieldPhysics.calculateIntegratedIonizationYield(laserIntensity, tauFs, ip)

            ResultsCard(
                title = "Strong-Field & Ionization Results",
                rows = listOf(
                    "Photon energy" to "${format(photon, 4)} eV",
                    "Optical period" to "${format(StrongFieldPhysics.opticalPeriodFs(lambda), 4)} fs",
                    "Electric field" to "${sci(fieldVm)} V/m",
                    "Electric field" to "${format(fieldAu, 5)} a.u.",
                    "Ponderomotive energy Uₚ" to "${format(up, 4)} eV",
                    "Keldysh parameter γ" to format(gamma, 4),
                    "Direct-electron cutoff 2Uₚ" to "${format(2 * up, 3)} eV",
                    "Rescattering cutoff 10Uₚ" to "${format(10 * up, 3)} eV",
                    "HHG cutoff Iₚ + 3.17Uₚ" to "${format(cutoff, 3)} eV",
                    "Minimum photon order" to photonOrder.toString(),
                    "BSI threshold field E_crit" to "${format(bsiFieldAu, 5)} a.u.",
                    "BSI threshold intensity I_crit" to "${sci(bsiIntensity)} W/cm²",
                    "ADK tunneling rate w_ADK" to "${sci(adkRate)} s⁻¹",
                    "Pulse Ionization Yield η_pulse" to "${format(integratedIonization.ionizationFractionPercent, 3)}%" +
                            (if (integratedIonization.isSaturated) " (Saturated)" else "")
                )
            )
        }
        HorizontalDivider()

        FormulaCard(
            formulas = listOf(
                "Photon energy ℏω" to "hc / λ₀",
                "Peak electric field E₀" to "√(2 I₀ / (c ε₀))",
                "Ponderomotive energy Uₚ" to "9.337×10⁻¹⁴ I₀[W/cm²] λ₀²[µm²]",
                "Keldysh parameter γ" to "√(Iₚ / (2 Uₚ))",
                "HHG cutoff E_max" to "Iₚ + 3.17 Uₚ",
                "BSI critical field E_crit" to "Iₚ² / (4 Z) [a.u.]",
                "Pulse yield η_pulse" to "1 - exp(-∫ w_ADK(t) dt)"
            )
        )
    }
}
