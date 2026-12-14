package com.xx.attocalc.ui.tabs

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.xx.attocalc.data.AttoCalcSessionState
import com.xx.attocalc.physics.StrongFieldPhysics
import com.xx.attocalc.ui.components.AdkIonizationPlotCard
import com.xx.attocalc.ui.components.FormulaCard
import com.xx.attocalc.ui.components.LaserPresetRow
import com.xx.attocalc.ui.components.NumberField
import com.xx.attocalc.ui.components.ResultsCard
import com.xx.attocalc.ui.components.format
import com.xx.attocalc.ui.components.presets
import com.xx.attocalc.ui.components.sci
import kotlin.math.sqrt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StrongFieldTab(sessionState: AttoCalcSessionState) {
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(false) }

    val lambda = sessionState.sfWavelength.toDoubleOrNull()
    val laserIntensity = sessionState.sfIntensity.toDoubleOrNull()
    val tauFs = sessionState.sfPulseDuration.toDoubleOrNull()
    val ip = sessionState.sfIonizationPotential.toDoubleOrNull()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Strong-field and ionization parameters", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Text("Enter wavelength, peak intensity, pulse duration, and ionization potential. Results update immediately.")

        LaserPresetRow(
            currentWavelength = sessionState.sfWavelength,
            onSelectWavelength = { sessionState.sfWavelength = it }
        )

        NumberField("Wavelength", sessionState.sfWavelength, { sessionState.sfWavelength = it }, "nm")
        NumberField(
            label = "Peak intensity",
            value = sessionState.sfIntensity,
            onChange = { sessionState.sfIntensity = it },
            suffix = "W/cm²",
            showDecadeStepper = true
        )
        NumberField("Pulse duration (FWHM)", sessionState.sfPulseDuration, { sessionState.sfPulseDuration = it }, "fs")

        ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
            OutlinedTextField(
                value = sessionState.sfSelectedPreset,
                onValueChange = {},
                readOnly = true,
                label = { Text("Ionization-potential preset") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                modifier = Modifier
                    .menuAnchor()
                    .fillMaxWidth()
            )
            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                for ((name, ipEv) in sessionState.allGasPresets()) {
                    DropdownMenuItem(text = { Text(name) }, onClick = {
                        sessionState.sfSelectedPreset = name
                        if (ipEv.isFinite()) sessionState.sfIonizationPotential = format(ipEv, 3)
                        expanded = false
                    })
                }
            }
        }
        NumberField("Ionization potential", sessionState.sfIonizationPotential, {
            sessionState.sfIonizationPotential = it
            sessionState.sfSelectedPreset = "Custom"
        }, "eV")

        FilledTonalButton(
            onClick = {
                sessionState.syncLaserParametersGlobally(
                    wavelengthNm = sessionState.sfWavelength,
                    pulseDurationFs = sessionState.sfPulseDuration,
                    intensityWcm2 = sessionState.sfIntensity
                )
                Toast.makeText(context, "Synced λ₀ & τ₀ across all calculators", Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Sync λ₀ & τ₀ to All Tabs")
        }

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

            AdkIonizationPlotCard(
                peakIntensityWcm2 = laserIntensity,
                pulseDurationFs = tauFs,
                ionizationPotentialEv = ip,
                keldyshGamma = gamma
            )
            val normalizedVectorPotential = 0.855e-9 * (lambda / 1000.0) * sqrt(laserIntensity)
            val bsiRatio = laserIntensity / bsiIntensity
            val adkGuidance = when {
                gamma >= 2.0 ->
                    "ADK is a tunneling model; γ ≥ 2 indicates a multiphoton-dominated regime, so treat its rate and pulse yield as qualitative."
                gamma >= 1.0 ->
                    "γ is near or above 1: non-adiabatic and multiphoton effects can limit quasistatic ADK accuracy."
                bsiRatio >= 1.0 ->
                    "Intensity is at or above the estimated barrier-suppression threshold; tunneling-only ADK assumptions are not reliable."
                else ->
                    "ADK is a quasistatic tunneling estimate. Check γ, barrier suppression, and the assumed single-active-electron model for your target."
            }
            val cutoffGuidance = if (normalizedVectorPotential >= 0.1) {
                "a₀ = ${format(normalizedVectorPotential, 3)}; nonrelativistic simple-man cutoff estimates may need relativistic corrections."
            } else {
                "a₀ = ${format(normalizedVectorPotential, 3)}; nonrelativistic cutoff scaling is appropriate as a first estimate."
            }
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Model validity", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    Text(adkGuidance, style = MaterialTheme.typography.bodySmall)
                    Text(cutoffGuidance, style = MaterialTheme.typography.bodySmall)
                    Text(
                        "These are regime checks, not uncertainty bounds; ADK also assumes a single active electron and neglects propagation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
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
