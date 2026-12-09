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
fun SpectrometerTab(sessionState: AttoCalcSessionState) {
    var modeIndex by rememberSaveable { mutableIntStateOf(0) } // 0 = eTOF, 1 = VMI, 2 = XUV Grating

    // eTOF state
    var etofDirection by rememberSaveable { mutableIntStateOf(0) } // 0 = E -> t, 1 = t -> E
    var etofEnergyEv by rememberSaveable { mutableStateOf("20.0") }
    var etofTimeNs by rememberSaveable { mutableStateOf("377.0") }
    var etofDriftM by rememberSaveable { mutableStateOf("1.0") }
    var etofBiasV by rememberSaveable { mutableStateOf("0.0") }
    var etofDtNs by rememberSaveable { mutableStateOf("1.0") }

    // VMI state
    var vmiDirection by rememberSaveable { mutableIntStateOf(0) } // 0 = E -> r, 1 = r -> E
    var vmiEnergyEv by rememberSaveable { mutableStateOf("15.0") }
    var vmiRadiusMm by rememberSaveable { mutableStateOf("29.88") }
    var vmiRepellerV by rememberSaveable { mutableStateOf("2000") }
    var vmiDriftMm by rememberSaveable { mutableStateOf("300") }
    var vmiGeomFactor by rememberSaveable { mutableStateOf("1.15") }

    // XUV Grating state
    var gratingGrooves by rememberSaveable { mutableStateOf("1200") }
    var gratingGrazingDeg by rememberSaveable { mutableStateOf("3.0") }
    var gratingOrder by rememberSaveable { mutableStateOf("1") }
    var gratingDetectorMm by rememberSaveable { mutableStateOf("235") }
    var gratingHarmonicOrder by rememberSaveable { mutableStateOf("25") }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Spectrometer & Detector Calibration", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Text("Calibrate Electron Time-of-Flight (eTOF), Velocity Map Imaging (VMI), and grazing-incidence XUV grating spectrometers.")

        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SegmentedButton(selected = modeIndex == 0, onClick = { modeIndex = 0 }, shape = SegmentedButtonDefaults.itemShape(0, 3)) {
                Text("eTOF")
            }
            SegmentedButton(selected = modeIndex == 1, onClick = { modeIndex = 1 }, shape = SegmentedButtonDefaults.itemShape(1, 3)) {
                Text("VMI")
            }
            SegmentedButton(selected = modeIndex == 2, onClick = { modeIndex = 2 }, shape = SegmentedButtonDefaults.itemShape(2, 3)) {
                Text("XUV Grating")
            }
        }

        when (modeIndex) {
            0 -> {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    SegmentedButton(selected = etofDirection == 0, onClick = { etofDirection = 0 }, shape = SegmentedButtonDefaults.itemShape(0, 2)) {
                        Text("Energy → TOF")
                    }
                    SegmentedButton(selected = etofDirection == 1, onClick = { etofDirection = 1 }, shape = SegmentedButtonDefaults.itemShape(1, 2)) {
                        Text("TOF → Energy")
                    }
                }

                if (etofDirection == 0) {
                    NumberField("Kinetic energy E_k", etofEnergyEv, { etofEnergyEv = it }, "eV")
                } else {
                    NumberField("Flight time t", etofTimeNs, { etofTimeNs = it }, "ns")
                }
                NumberField("Drift length L", etofDriftM, { etofDriftM = it }, "m")
                NumberField("Drift bias (± accel/retard)", etofBiasV, { etofBiasV = it }, "V")
                NumberField("Timing resolution Δt (opt.)", etofDtNs, { etofDtNs = it }, "ns")

                val len = etofDriftM.toDoubleOrNull()
                val bias = etofBiasV.toDoubleOrNull() ?: 0.0
                val dt = etofDtNs.toDoubleOrNull()
                val res = if (len != null && len > 0) {
                    runCatching {
                        if (etofDirection == 0) {
                            etofEnergyEv.toDoubleOrNull()?.takeIf { it >= 0.0 }?.let {
                                StrongFieldPhysics.calculateEtofFromEnergy(it, len, bias, dt)
                            }
                        } else {
                            etofTimeNs.toDoubleOrNull()?.takeIf { it > 0.0 }?.let {
                                StrongFieldPhysics.calculateEtofFromFlightTime(it, len, bias, dt)
                            }
                        }
                    }.getOrNull()
                } else null

                if (res == null) {
                    Text("Enter valid drift parameters (and ensure kinetic energy exceeds retardation bias).", color = MaterialTheme.colorScheme.error)
                } else {
                    val rows = mutableListOf(
                        "Kinetic energy E_k" to "${format(res.kineticEnergyEv, 4)} eV",
                        "Drift energy (E_k + qV)" to "${format(res.driftEnergyEv, 4)} eV",
                        "Flight time t" to "${format(res.flightTimeNs, 2)} ns",
                        "Electron velocity v" to "${format(res.velocityKmS, 2)} km/s"
                    )
                    res.energyResolutionEv?.let { dE ->
                        rows.add("Energy resolution ΔE" to "${format(dE, 4)} eV (${format(res.relativeResolutionPercent ?: 0.0, 2)}%)")
                    }
                    ResultsCard(title = "eTOF Calibration Results", rows = rows)
                }
            }

            1 -> {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    SegmentedButton(selected = vmiDirection == 0, onClick = { vmiDirection = 0 }, shape = SegmentedButtonDefaults.itemShape(0, 2)) {
                        Text("Energy → Radius")
                    }
                    SegmentedButton(selected = vmiDirection == 1, onClick = { vmiDirection = 1 }, shape = SegmentedButtonDefaults.itemShape(1, 2)) {
                        Text("Radius → Energy")
                    }
                }

                if (vmiDirection == 0) {
                    NumberField("Kinetic energy E_k", vmiEnergyEv, { vmiEnergyEv = it }, "eV")
                } else {
                    NumberField("Detector hit radius r", vmiRadiusMm, { vmiRadiusMm = it }, "mm")
                }
                NumberField("Repeller voltage V_rep", vmiRepellerV, { vmiRepellerV = it }, "V")
                NumberField("Flight length L", vmiDriftMm, { vmiDriftMm = it }, "mm")
                NumberField("Geometry factor G_VMI", vmiGeomFactor, { vmiGeomFactor = it }, "")

                val vRep = vmiRepellerV.toDoubleOrNull()
                val lMm = vmiDriftMm.toDoubleOrNull()
                val g = vmiGeomFactor.toDoubleOrNull()
                val res = if (vRep != null && vRep != 0.0 && lMm != null && lMm > 0 && g != null && g > 0) {
                    runCatching {
                        if (vmiDirection == 0) {
                            vmiEnergyEv.toDoubleOrNull()?.takeIf { it >= 0.0 }?.let {
                                StrongFieldPhysics.calculateVmiFromEnergy(it, vRep, lMm, g)
                            }
                        } else {
                            vmiRadiusMm.toDoubleOrNull()?.takeIf { it >= 0.0 }?.let {
                                StrongFieldPhysics.calculateVmiFromRadius(it, vRep, lMm, g)
                            }
                        }
                    }.getOrNull()
                } else null

                if (res == null) {
                    Text("Enter valid VMI spectrometer values.", color = MaterialTheme.colorScheme.error)
                } else {
                    ResultsCard(
                        title = "VMI Calibration Results",
                        rows = listOf(
                            "Kinetic energy E_k" to "${format(res.kineticEnergyEv, 4)} eV",
                            "Detector radius r" to "${format(res.hitRadiusMm, 3)} mm",
                            "Electron velocity v" to "${format(res.velocityKmS, 2)} km/s",
                            "Momentum p" to "${format(res.momentumAu, 4)} a.u."
                        )
                    )
                }
            }

            2 -> {
                LaserPresetRow(
                    currentWavelength = sessionState.specWavelength,
                    onSelectWavelength = { sessionState.specWavelength = it }
                )
                NumberField("Driving wavelength λ₀", sessionState.specWavelength, { sessionState.specWavelength = it }, "nm")
                NumberField("Harmonic order q", gratingHarmonicOrder, { gratingHarmonicOrder = it }, "order")
                NumberField("Groove density N", gratingGrooves, { gratingGrooves = it }, "lines/mm")
                NumberField("Grazing incidence angle θ_in", gratingGrazingDeg, { gratingGrazingDeg = it }, "deg")
                NumberField("Diffraction order m", gratingOrder, { gratingOrder = it }, "")
                NumberField("Grating-to-MCP distance L_det", gratingDetectorMm, { gratingDetectorMm = it }, "mm")

                val driveWl = sessionState.specWavelength.toDoubleOrNull()
                val qOrder = gratingHarmonicOrder.toIntOrNull()
                val nLines = gratingGrooves.toDoubleOrNull()
                val thetaIn = gratingGrazingDeg.toDoubleOrNull()
                val mOrder = gratingOrder.toIntOrNull()
                val lDet = gratingDetectorMm.toDoubleOrNull()

                if (driveWl != null && driveWl > 0 && qOrder != null && qOrder > 0 &&
                    nLines != null && nLines > 0 && thetaIn != null && thetaIn > 0 && thetaIn < 89 &&
                    mOrder != null && mOrder != 0 && lDet != null && lDet > 0
                ) {
                    val xuvWl = driveWl / qOrder
                    val gRes = runCatching {
                        StrongFieldPhysics.calculateXuvGrazingGrating(xuvWl, nLines, thetaIn, mOrder, lDet)
                    }.getOrNull()

                    if (gRes == null) {
                        Text("Selected harmonic wavelength falls outside the grating diffraction range.", color = MaterialTheme.colorScheme.error)
                    } else {
                        ResultsCard(
                            title = "Harmonic H$qOrder on XUV Grating",
                            rows = listOf(
                                "XUV wavelength λ_q" to "${format(gRes.wavelengthNm, 3)} nm",
                                "XUV photon energy" to "${format(gRes.photonEnergyEv, 3)} eV",
                                "Grazing exit angle θ_out" to "${format(gRes.grazingOutAngleDeg, 2)}°",
                                "Deflection from 0-order" to "${format(gRes.deflectionFromZeroOrderDeg, 2)}°",
                                "Detector position y" to "${format(gRes.detectorPositionMm, 2)} mm",
                                "Linear dispersion dλ/dy" to "${format(gRes.linearDispersionNmPerMm, 4)} nm/mm"
                            )
                        )

                        // Nearby odd-harmonic detector table
                        val nearbyOrders = ((-2..2).map { qOrder + 2 * it }).filter { it >= 3 }
                        val combRows = nearbyOrders.mapNotNull { order ->
                            runCatching {
                                val r = StrongFieldPhysics.calculateXuvGrazingGrating(driveWl / order, nLines, thetaIn, mOrder, lDet)
                                "H$order (${format(r.photonEnergyEv, 1)} eV / ${format(r.wavelengthNm, 2)} nm)" to "${format(r.detectorPositionMm, 2)} mm"
                            }.getOrNull()
                        }
                        if (combRows.isNotEmpty()) {
                            ResultsCard(title = "Harmonic Positions on Detector", rows = combRows)
                        }
                    }
                }
            }
        }
        HorizontalDivider()

        FormulaCard(
            formulas = listOf(
                "eTOF flight time" to "t = L / √(2(E_k + qV)/m_e)",
                "eTOF energy resolution" to "ΔE / E_drift = 2 Δt / t",
                "VMI hit radius" to "r = G_VMI · L · √(E_k / |V_rep|)",
                "Grazing grating eq." to "cos θ_out = cos θ_in - m λ / d",
                "Detector offset" to "y = L_det · tan(θ_out - θ_in)"
            )
        )
    }
}
