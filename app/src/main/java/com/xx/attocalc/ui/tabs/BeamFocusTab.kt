package com.xx.attocalc.ui.tabs

import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.xx.attocalc.data.AttoCalcSessionState
import com.xx.attocalc.physics.StrongFieldPhysics
import com.xx.attocalc.ui.components.BeamCausticPlotCard
import com.xx.attocalc.ui.components.FormulaCard
import com.xx.attocalc.ui.components.LaserPresetRow
import com.xx.attocalc.ui.components.NumberField
import com.xx.attocalc.ui.components.ResultsCard
import com.xx.attocalc.ui.components.format
import com.xx.attocalc.ui.components.sci

@Composable
fun BeamFocusTab(sessionState: AttoCalcSessionState) {
    val context = LocalContext.current
    var focusInputMode by rememberSaveable { mutableIntStateOf(0) } // 0 = Direct FWHM, 1 = Focusing Lens
    var inputDiameter1e2Mm by rememberSaveable { mutableStateOf("10.0") }
    var focalLengthMm by rememberSaveable { mutableStateOf("500") }
    var mSquaredInput by rememberSaveable { mutableStateOf("1.1") }
    var repRateKhzInput by rememberSaveable { mutableStateOf("1.0") }

    val wl = sessionState.beamWavelength.toDoubleOrNull()
    val energy = sessionState.beamPulseEnergyUj.toDoubleOrNull()
    val duration = sessionState.beamPulseDurationFs.toDoubleOrNull()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Gaussian beam and laser focus", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Text("Calculate peak intensity, Rayleigh range, caustic profile, and relativistic scaling at focus.")

        LaserPresetRow(
            currentWavelength = sessionState.beamWavelength,
            onSelectWavelength = { sessionState.beamWavelength = it }
        )

        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = focusInputMode == 0,
                onClick = { focusInputMode = 0 },
                shape = SegmentedButtonDefaults.itemShape(0, 2)
            ) {
                Text("Direct Spot FWHM")
            }
            SegmentedButton(
                selected = focusInputMode == 1,
                onClick = { focusInputMode = 1 },
                shape = SegmentedButtonDefaults.itemShape(1, 2)
            ) {
                Text("Focusing Lens (f, D, M²)")
            }
        }

        NumberField("Wavelength", sessionState.beamWavelength, { sessionState.beamWavelength = it }, "nm")
        NumberField("Pulse energy", sessionState.beamPulseEnergyUj, { sessionState.beamPulseEnergyUj = it }, "µJ")
        NumberField("Pulse duration (FWHM)", sessionState.beamPulseDurationFs, { sessionState.beamPulseDurationFs = it }, "fs")

        if (focusInputMode == 0) {
            NumberField("Beam diameter FWHM", sessionState.beamDiameterFwhmUm, { sessionState.beamDiameterFwhmUm = it }, "µm")
            val fwhm = sessionState.beamDiameterFwhmUm.toDoubleOrNull()
            if (wl == null || energy == null || duration == null || fwhm == null || wl <= 0 || energy <= 0 || duration <= 0 || fwhm <= 0) {
                Text("Enter positive numerical values for all laser pulse parameters.", color = MaterialTheme.colorScheme.error)
            } else {
                val res = StrongFieldPhysics.calculateGaussianBeam(wl, energy, duration, fwhm)
                val waistUm = fwhm / 1.17741002
                val waistDiameterUm = 2.0 * waistUm
                val rayleighStr = if (res.rayleighLengthMm >= 1.0) "${format(res.rayleighLengthMm, 3)} mm" else "${format(res.rayleighLengthMm * 1000.0, 1)} µm"
                val confocalStr = if (res.confocalParameterMm >= 1.0) "${format(res.confocalParameterMm, 3)} mm" else "${format(res.confocalParameterMm * 1000.0, 1)} µm"
                val relGamma = StrongFieldPhysics.relativisticGamma(res.normalizedVectorPotentialA0)
                val relUpEv = StrongFieldPhysics.relativisticPonderomotiveEnergyEv(res.normalizedVectorPotentialA0)
                val nc = StrongFieldPhysics.criticalPlasmaDensityCm3(wl)

                ResultsCard(
                    title = "Focusing & Relativistic Results",
                    rows = listOf(
                        "Beam diameter FWHM" to "${format(fwhm, 2)} µm",
                        "Waist diameter 2w₀ (1/e²)" to "${format(waistDiameterUm, 2)} µm",
                        "Peak intensity I₀" to "${sci(res.peakIntensityWcm2)} W/cm²",
                        "Peak electric field" to "${sci(res.peakElectricFieldVm)} V/m",
                        "Rayleigh length z_R" to rayleighStr,
                        "Depth of focus (2 z_R)" to confocalStr,
                        "Spot area π w₀² (1/e²)" to "${sci(res.spotAreaCm2)} cm²",
                        "Quiver amplitude x₀" to "${format(res.quiverAmplitudeAngstrom, 3)} Å (${format(res.quiverAmplitudeAngstrom / 10.0, 4)} nm)",
                        "Normalized vector potential a₀" to sci(res.normalizedVectorPotentialA0),
                        "Relativistic γ_rel" to format(relGamma, 6),
                        "Relativistic Uₚ" to "${format(relUpEv, 3)} eV",
                        "Critical plasma density n_c" to "${sci(nc)} cm⁻³"
                    )
                )

                BeamCausticPlotCard(waistUm = waistUm, rayleighLengthMm = res.rayleighLengthMm)

                CrossTabSendRow(
                    onSendStrongField = {
                        sessionState.sendBeamFocusToStrongField(
                            wavelengthNm = sessionState.beamWavelength,
                            peakIntensityWcm2 = sci(res.peakIntensityWcm2),
                            pulseDurationFs = sessionState.beamPulseDurationFs,
                        )
                        Toast.makeText(context, "Sent I₀, λ₀, τ to Strong Field", Toast.LENGTH_SHORT).show()
                    },
                    onSendBIntegral = {
                        sessionState.sendBeamFocusToBIntegral(
                            wavelengthNm = sessionState.beamWavelength,
                            peakIntensityWcm2 = sci(res.peakIntensityWcm2),
                            pulseEnergyUj = sessionState.beamPulseEnergyUj,
                            pulseDurationFs = sessionState.beamPulseDurationFs,
                        )
                        Toast.makeText(context, "Sent beam parameters to B-Integral", Toast.LENGTH_SHORT).show()
                    },
                    onSendAtto = {
                        sessionState.sendBeamFocusToAttoScience(
                            wavelengthNm = sessionState.beamWavelength,
                            rayleighLengthMm = format(res.rayleighLengthMm, 3),
                        )
                        Toast.makeText(context, "Sent λ₀ & z_R to Attosecond Science", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        } else {
            NumberField("Input diameter D (1/e²)", inputDiameter1e2Mm, { inputDiameter1e2Mm = it }, "mm")
            NumberField("Focal length f", focalLengthMm, { focalLengthMm = it }, "mm")
            NumberField("Beam quality factor M²", mSquaredInput, { mSquaredInput = it }, "")
            NumberField("Repetition rate (optional)", repRateKhzInput, { repRateKhzInput = it }, "kHz")

            val dIn = inputDiameter1e2Mm.toDoubleOrNull()
            val fLen = focalLengthMm.toDoubleOrNull()
            val m2 = mSquaredInput.toDoubleOrNull()
            val rep = repRateKhzInput.toDoubleOrNull()

            if (wl == null || energy == null || duration == null || dIn == null || fLen == null || m2 == null ||
                wl <= 0 || energy <= 0 || duration <= 0 || dIn <= 0 || fLen <= 0 || m2 < 1.0
            ) {
                Text("Enter positive values (with M² ≥ 1.0).", color = MaterialTheme.colorScheme.error)
            } else {
                val res = StrongFieldPhysics.calculateGaussianBeamFromOptics(
                    wavelengthNm = wl,
                    pulseEnergyUj = energy,
                    pulseDurationFs = duration,
                    inputDiameter1e2Mm = dIn,
                    focalLengthMm = fLen,
                    mSquared = m2,
                    repetitionRateKhz = rep
                )
                val rayleighStr = if (res.rayleighLengthMm >= 1.0) "${format(res.rayleighLengthMm, 3)} mm" else "${format(res.rayleighLengthMm * 1000.0, 1)} µm"
                val confocalStr = if (res.confocalParameterMm >= 1.0) "${format(res.confocalParameterMm, 3)} mm" else "${format(res.confocalParameterMm * 1000.0, 1)} µm"

                val rows = mutableListOf(
                    "Focused waist radius w₀" to "${format(res.waistRadiusUm, 2)} µm",
                    "Waist diameter 2w₀ (1/e²)" to "${format(res.waistDiameterUm, 2)} µm",
                    "Focused spot FWHM" to "${format(res.beamDiameterFwhmUm, 2)} µm",
                    "Effective f/#" to "f/${format(res.fNumber, 1)}",
                    "Peak intensity I₀" to "${sci(res.peakIntensityWcm2)} W/cm²",
                    "Peak electric field" to "${sci(res.peakElectricFieldVm)} V/m",
                    "Rayleigh length z_R" to rayleighStr,
                    "Depth of focus (2 z_R)" to confocalStr
                )
                if (res.averagePowerW != null) {
                    rows.add("Average power P_avg" to "${format(res.averagePowerW, 3)} W")
                }
                rows.addAll(
                    listOf(
                        "Quiver amplitude x₀" to "${format(res.quiverAmplitudeAngstrom, 3)} Å",
                        "Normalized vector potential a₀" to sci(res.normalizedVectorPotentialA0),
                        "Relativistic γ_rel" to format(res.relativisticGamma, 6),
                        "Relativistic Uₚ" to "${format(res.relativisticUpEv, 3)} eV",
                        "Critical plasma density n_c" to "${sci(res.criticalPlasmaDensityCm3)} cm⁻³"
                    )
                )

                ResultsCard(title = "Optics-to-Focus & Relativistic Results", rows = rows)

                BeamCausticPlotCard(waistUm = res.waistRadiusUm, rayleighLengthMm = res.rayleighLengthMm)

                CrossTabSendRow(
                    onSendStrongField = {
                        sessionState.beamDiameterFwhmUm = format(res.beamDiameterFwhmUm, 2)
                        sessionState.sendBeamFocusToStrongField(
                            wavelengthNm = sessionState.beamWavelength,
                            peakIntensityWcm2 = sci(res.peakIntensityWcm2),
                            pulseDurationFs = sessionState.beamPulseDurationFs,
                        )
                        Toast.makeText(context, "Sent I₀, λ₀, τ to Strong Field", Toast.LENGTH_SHORT).show()
                    },
                    onSendBIntegral = {
                        sessionState.beamDiameterFwhmUm = format(res.beamDiameterFwhmUm, 2)
                        sessionState.sendBeamFocusToBIntegral(
                            wavelengthNm = sessionState.beamWavelength,
                            peakIntensityWcm2 = sci(res.peakIntensityWcm2),
                            pulseEnergyUj = sessionState.beamPulseEnergyUj,
                            pulseDurationFs = sessionState.beamPulseDurationFs,
                        )
                        Toast.makeText(context, "Sent beam parameters to B-Integral", Toast.LENGTH_SHORT).show()
                    },
                    onSendAtto = {
                        sessionState.sendBeamFocusToAttoScience(
                            wavelengthNm = sessionState.beamWavelength,
                            rayleighLengthMm = format(res.rayleighLengthMm, 3),
                        )
                        Toast.makeText(context, "Sent λ₀ & z_R to Attosecond Science", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }
        HorizontalDivider()

        FormulaCard(
            formulas = listOf(
                "Lens focus waist w₀" to "M² λ₀ f / (π w_in)",
                "Beam diameter FWHM" to "√(2 ln 2) · w₀ ≈ 1.1774 w₀",
                "Peak intensity I₀" to "2 P_peak / (π w₀²)",
                "Rayleigh length z_R" to "π w₀² / (M² λ₀)",
                "Relativistic Uₚ" to "m_e c² (√(1 + a₀²/2) - 1)",
                "Critical density n_c" to "1.115×10²¹ / λ²[µm²] cm⁻³"
            )
        )
    }
}

@Composable
private fun CrossTabSendRow(
    onSendStrongField: () -> Unit,
    onSendBIntegral: () -> Unit,
    onSendAtto: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            "Use computed focus in another calculator:",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(onClick = onSendStrongField) {
                Text("Strong Field")
                Spacer(Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
            }
            FilledTonalButton(onClick = onSendBIntegral) {
                Text("B-Integral")
                Spacer(Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
            }
            FilledTonalButton(onClick = onSendAtto) {
                Text("Atto Science (z_R)")
                Spacer(Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
            }
        }
    }
}
