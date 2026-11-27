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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttosecondScienceTab() {
    var laserWavelength by rememberSaveable { mutableStateOf("800") }
    var ionizationPotential by rememberSaveable { mutableStateOf("15.760") }
    var sidebandOrderInput by rememberSaveable { mutableStateOf("24") }
    var gasExpanded by remember { mutableStateOf(false) }
    var selectedPreset by rememberSaveable { mutableStateOf("Ar") }

    var streakingIntensity by rememberSaveable { mutableStateOf("1e12") }
    var photoelectronKe by rememberSaveable { mutableStateOf("30.0") }

    val wl = laserWavelength.toDoubleOrNull()
    val ip = ionizationPotential.toDoubleOrNull()
    val sbOrder = sidebandOrderInput.toIntOrNull()
    val strI0 = streakingIntensity.toDoubleOrNull()
    val keVal = photoelectronKe.toDoubleOrNull()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Attosecond Physics & RABBITT / Streaking", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)

        LaserPresetRow(currentWavelength = laserWavelength, onSelectWavelength = { laserWavelength = it })

        // --- RABBITT ---
        Text("RABBITT Sidebands & Photoelectron Spectrum", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

        NumberField("Laser wavelength λ₀", laserWavelength, { laserWavelength = it }, "nm")

        ExposedDropdownMenuBox(expanded = gasExpanded, onExpandedChange = { gasExpanded = !gasExpanded }) {
            OutlinedTextField(
                value = selectedPreset,
                onValueChange = {},
                readOnly = true,
                label = { Text("Target Gas (Ip Preset)") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(gasExpanded) },
                modifier = Modifier
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth()
            )
            ExposedDropdownMenu(expanded = gasExpanded, onDismissRequest = { gasExpanded = false }) {
                for ((name, ipEv) in presets) {
                    DropdownMenuItem(text = { Text(name) }, onClick = {
                        selectedPreset = name
                        if (ipEv.isFinite()) ionizationPotential = format(ipEv, 3)
                        gasExpanded = false
                    })
                }
            }
        }
        NumberField("Ionization potential Iₚ", ionizationPotential, {
            ionizationPotential = it
            selectedPreset = "Custom"
        }, "eV")
        NumberField("Sideband order (2q)", sidebandOrderInput, { sidebandOrderInput = it }, "order")

        if (wl != null && ip != null && sbOrder != null && wl > 0 && ip > 0 && sbOrder > 0) {
            val rab = StrongFieldPhysics.calculateRabbitt(wl, ip, sbOrder)
            ResultsCard(
                title = "RABBITT Sideband 2q = $sbOrder Results",
                rows = listOf(
                    "Fundamental photon ℏω₀" to "${format(rab.fundamentalPhotonEnergyEv, 4)} eV",
                    "Sideband photon E_2q" to "${format(rab.sidebandPhotonEnergyEv, 3)} eV",
                    "Sideband photoelectron E_k" to "${format(rab.sidebandPhotoelectronKineticEnergyEv, 3)} eV",
                    "Lower odd harmonic E_(2q-1)" to "${format(rab.lowerOddHarmonicEv, 3)} eV",
                    "Upper odd harmonic E_(2q+1)" to "${format(rab.upperOddHarmonicEv, 3)} eV",
                    "Sideband oscillation period T_osc" to "${format(rab.oscillationPeriodFs, 3)} fs",
                    "Phase sensitivity (dτ/dφ)" to "${format(rab.phaseToDelaySensitivityAsPerRad, 2)} as/rad"
                )
            )
        }

        HorizontalDivider()

        // --- Streaking ---
        Text("Attosecond Streaking Parameter Estimator", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

        NumberField("NIR streaking intensity I_IR", streakingIntensity, { streakingIntensity = it }, "W/cm²")
        NumberField("Photoelectron initial E_k", photoelectronKe, { photoelectronKe = it }, "eV")

        if (wl != null && strI0 != null && keVal != null && wl > 0 && strI0 > 0 && keVal > 0) {
            val str = StrongFieldPhysics.calculateAttosecondStreaking(strI0, wl, keVal)
            ResultsCard(
                title = "Streaking Interaction Results",
                rows = listOf(
                    "NIR vector potential A₀" to "${format(str.vectorPotentialA0Au, 4)} a.u.",
                    "Electron momentum p₀" to "${format(str.electronMomentumAu, 4)} a.u.",
                    "Max energy shift ΔE_streak" to "${format(str.maxEnergyShiftEv, 2)} eV",
                    "Max streaking speed (dE_k/dt)" to "${format(str.maxStreakingSlopeEvPerAs, 4)} eV/as"
                )
            )
        }

        HorizontalDivider()

        // --- Phase Matching & Filters ---
        Text("HHG Phase Matching & Metallic Filters", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

        if (wl != null && wl > 0) {
            val crit = StrongFieldPhysics.calculateCriticalIonization(wl)
            ResultsCard(
                title = "Critical Ionization Fraction η_crit",
                rows = listOf(
                    "Critical ionization η_crit" to "${format(crit.criticalIonizationPercent, 2)}%"
                )
            )
            Text(crit.plasmaDispersionNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        Spacer(Modifier.height(4.dp))
        Text("Attosecond Thin-Film Filter Cutoffs:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        StrongFieldPhysics.metallicFilters.forEach { filter ->
            Text("• ${filter.element}: Passband ${filter.passbandEv} — ${filter.edgeNote}", style = MaterialTheme.typography.bodySmall)
        }

        FormulaCard(
            formulas = listOf(
                "RABBITT sideband E_2q" to "2q ℏω₀ - Iₚ",
                "RABBITT oscillation period" to "T_osc = π / ω₀ = T₀ / 2",
                "Phase sensitivity dτ/dφ" to "1 / (2 ω₀)  [as/rad]",
                "Streaking energy shift ΔE" to "-p₀ A(t) = -√(2 E_k) A(t)",
                "Streaking slope dE_k/dt" to "p₀ E_IR(t)"
            )
        )
    }
}
