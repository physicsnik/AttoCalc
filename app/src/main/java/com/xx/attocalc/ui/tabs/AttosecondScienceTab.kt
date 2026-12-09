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
import com.xx.attocalc.ui.components.FilterTransmissionPlotCard
import com.xx.attocalc.ui.components.FormulaCard
import com.xx.attocalc.ui.components.LaserPresetRow
import com.xx.attocalc.ui.components.NumberField
import com.xx.attocalc.ui.components.ResultsCard
import com.xx.attocalc.ui.components.format
import com.xx.attocalc.ui.components.presets
import com.xx.attocalc.ui.components.sci

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttosecondScienceTab(sessionState: AttoCalcSessionState) {
    var sidebandOrderInput by rememberSaveable { mutableStateOf("24") }
    var gasExpanded by remember { mutableStateOf(false) }

    var streakingIntensity by rememberSaveable { mutableStateOf("1e12") }
    var photoelectronKe by rememberSaveable { mutableStateOf("30.0") }

    // Gas Jet & Phase-Matching inputs
    var hhgTargetExpanded by remember { mutableStateOf(false) }
    var selectedHhgTargetIdx by rememberSaveable { mutableIntStateOf(2) } // Argon default
    var hhgHarmonicOrder by rememberSaveable { mutableStateOf("25") }
    var hhgPressureMbar by rememberSaveable { mutableStateOf("50") }
    var hhgTempK by rememberSaveable { mutableStateOf("300") }
    var hhgIonizationPct by rememberSaveable { mutableStateOf("2.0") }

    // XUV Flux converter inputs
    var xuvFluxMode by rememberSaveable { mutableIntStateOf(0) } // 0 = Energy -> Photons, 1 = Photons -> Energy
    var xuvPhotonEnergyEv by rememberSaveable { mutableStateOf("38.75") }
    var xuvPulseEnergyNj by rememberSaveable { mutableStateOf("1.0") }
    var xuvPhotonsPerPulse by rememberSaveable { mutableStateOf("1.6e8") }
    var xuvRepRateKhz by rememberSaveable { mutableStateOf("1.0") }

    val wl = sessionState.attoWavelength.toDoubleOrNull()
    val ip = sessionState.attoIonizationPotential.toDoubleOrNull()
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
        Text("Attosecond Physics, HHG & XUV", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)

        LaserPresetRow(
            currentWavelength = sessionState.attoWavelength,
            onSelectWavelength = { sessionState.attoWavelength = it }
        )

        // --- RABBITT ---
        Text("RABBITT Sidebands & Photoelectron Spectrum", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

        NumberField("Laser wavelength λ₀", sessionState.attoWavelength, { sessionState.attoWavelength = it }, "nm")

        ExposedDropdownMenuBox(expanded = gasExpanded, onExpandedChange = { gasExpanded = !gasExpanded }) {
            OutlinedTextField(
                value = sessionState.attoSelectedPreset,
                onValueChange = {},
                readOnly = true,
                label = { Text("Target Gas (Ip Preset)") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(gasExpanded) },
                modifier = Modifier
                    .menuAnchor()
                    .fillMaxWidth()
            )
            ExposedDropdownMenu(expanded = gasExpanded, onDismissRequest = { gasExpanded = false }) {
                for ((name, ipEv) in presets) {
                    DropdownMenuItem(text = { Text(name) }, onClick = {
                        sessionState.attoSelectedPreset = name
                        if (ipEv.isFinite()) sessionState.attoIonizationPotential = format(ipEv, 3)
                        gasExpanded = false
                    })
                }
            }
        }
        NumberField("Ionization potential Iₚ", sessionState.attoIonizationPotential, {
            sessionState.attoIonizationPotential = it
            sessionState.attoSelectedPreset = "Custom"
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

        NumberField(
            label = "NIR streaking intensity I_IR",
            value = streakingIntensity,
            onChange = { streakingIntensity = it },
            suffix = "W/cm²",
            showDecadeStepper = true
        )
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

        // --- Gas Jet & HHG Phase Matching ---
        Text("Gas Jet & HHG Phase-Matching", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

        val gasTarget = StrongFieldPhysics.hhgGasTargets.getOrElse(selectedHhgTargetIdx) { StrongFieldPhysics.hhgGasTargets[2] }
        ExposedDropdownMenuBox(expanded = hhgTargetExpanded, onExpandedChange = { hhgTargetExpanded = !hhgTargetExpanded }) {
            OutlinedTextField(
                value = gasTarget.name,
                onValueChange = {},
                readOnly = true,
                label = { Text("HHG Gas Medium") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(hhgTargetExpanded) },
                modifier = Modifier
                    .menuAnchor()
                    .fillMaxWidth()
            )
            ExposedDropdownMenu(expanded = hhgTargetExpanded, onDismissRequest = { hhgTargetExpanded = false }) {
                StrongFieldPhysics.hhgGasTargets.forEachIndexed { idx, g ->
                    DropdownMenuItem(text = { Text("${g.name} (σ≈${g.typicalCrossSectionMb} Mb)") }, onClick = {
                        selectedHhgTargetIdx = idx
                        hhgTargetExpanded = false
                    })
                }
            }
        }

        NumberField("Harmonic order q", hhgHarmonicOrder, { hhgHarmonicOrder = it }, "order")
        NumberField("Gas backing/cell pressure", hhgPressureMbar, { hhgPressureMbar = it }, "mbar")
        NumberField("Gas temperature", hhgTempK, { hhgTempK = it }, "K")
        NumberField("Ionization fraction η", hhgIonizationPct, { hhgIonizationPct = it }, "%")
        NumberField("Rayleigh length z_R (for Gouy)", sessionState.attoRayleighLengthMm, { sessionState.attoRayleighLengthMm = it }, "mm")

        val hOrder = hhgHarmonicOrder.toIntOrNull()
        val pMbar = hhgPressureMbar.toDoubleOrNull()
        val tK = hhgTempK.toDoubleOrNull()
        val etaPct = hhgIonizationPct.toDoubleOrNull()
        val zRMm = sessionState.attoRayleighLengthMm.toDoubleOrNull()

        if (wl != null && wl > 0 && hOrder != null && hOrder > 0 && pMbar != null && pMbar > 0 && tK != null && tK > 0 && etaPct != null) {
            val pm = StrongFieldPhysics.calculateGasJetPhaseMatching(
                wavelengthNm = wl,
                harmonicOrder = hOrder,
                pressureMbar = pMbar,
                temperatureK = tK,
                ionizationFractionPercent = etaPct,
                deltaPerAtm = gasTarget.deltaPerAtm,
                crossSectionMb = gasTarget.typicalCrossSectionMb,
                rayleighLengthMm = zRMm
            )
            ResultsCard(
                title = "Gas Jet Phase-Matching & Absorption",
                rows = listOf(
                    "Gas number density N" to "${sci(pm.numberDensityCm3)} cm⁻³",
                    "Absorption length L_abs" to "${format(pm.absorptionLengthMm, 2)} mm",
                    "Optimal medium length (3 L_abs)" to "${format(pm.optimalMediumLengthMm, 2)} mm",
                    "Coherence length L_coh" to if (pm.coherenceLengthMm > 1e4) "> 10 m" else "${format(pm.coherenceLengthMm, 2)} mm",
                    "Critical ionization η_crit" to "${format(pm.criticalIonizationPercent, 2)}%"
                )
            )
            Text(pm.regimeNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        HorizontalDivider()

        // --- XUV Flux Converter ---
        Text("XUV Photon Flux & Pulse Energy", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SegmentedButton(selected = xuvFluxMode == 0, onClick = { xuvFluxMode = 0 }, shape = SegmentedButtonDefaults.itemShape(0, 2)) {
                Text("Energy → Photons")
            }
            SegmentedButton(selected = xuvFluxMode == 1, onClick = { xuvFluxMode = 1 }, shape = SegmentedButtonDefaults.itemShape(1, 2)) {
                Text("Photons → Energy")
            }
        }
        NumberField("XUV photon energy", xuvPhotonEnergyEv, { xuvPhotonEnergyEv = it }, "eV")
        if (xuvFluxMode == 0) {
            NumberField("XUV pulse energy", xuvPulseEnergyNj, { xuvPulseEnergyNj = it }, "nJ")
        } else {
            NumberField("Photons per pulse", xuvPhotonsPerPulse, { xuvPhotonsPerPulse = it }, "ph/shot", showDecadeStepper = true)
        }
        NumberField("Repetition rate (optional)", xuvRepRateKhz, { xuvRepRateKhz = it }, "kHz")

        val xEv = xuvPhotonEnergyEv.toDoubleOrNull()
        val xRep = xuvRepRateKhz.toDoubleOrNull()
        val xuvRes = if (xEv != null && xEv > 0) {
            if (xuvFluxMode == 0) {
                xuvPulseEnergyNj.toDoubleOrNull()?.takeIf { it > 0 }?.let {
                    StrongFieldPhysics.calculateXuvFluxFromEnergy(xEv, it, xRep)
                }
            } else {
                xuvPhotonsPerPulse.toDoubleOrNull()?.takeIf { it > 0 }?.let {
                    StrongFieldPhysics.calculateXuvFluxFromPhotons(xEv, it, xRep)
                }
            }
        } else null

        if (xuvRes != null) {
            val rows = mutableListOf(
                "XUV wavelength" to "${format(xuvRes.xuvWavelengthNm, 3)} nm",
                "Pulse energy" to "${format(xuvRes.pulseEnergyNj, 4)} nJ",
                "Photons / pulse" to sci(xuvRes.photonsPerPulse)
            )
            xuvRes.photonsPerSecond?.let { rows.add("Photon flux" to "${sci(it)} ph/s") }
            xuvRes.averagePowerUw?.let { rows.add("Average XUV power" to "${format(it, 2)} µW") }
            ResultsCard(title = "XUV Photon Flux Results", rows = rows)
        }

        HorizontalDivider()

        // --- Metallic Filters Plot ---
        if (wl != null && wl > 0) {
            val hw0 = StrongFieldPhysics.photonEnergyEv(wl)
            FilterTransmissionPlotCard(fundamentalPhotonEv = hw0)
        }

        FormulaCard(
            formulas = listOf(
                "RABBITT sideband E_2q" to "2q ℏω₀ - Iₚ",
                "Phase sensitivity dτ/dφ" to "1 / (2 ω₀)  [as/rad]",
                "Streaking energy shift ΔE" to "-p₀ A(t) = -√(2 E_k) A(t)",
                "Absorption length L_abs" to "1 / (N σ)",
                "Optimal HHG medium" to "L_med ≥ 3 L_abs (Constant 1999)",
                "XUV photons / pulse" to "E_pulse / (ℏω_XUV)"
            )
        )
    }
}
