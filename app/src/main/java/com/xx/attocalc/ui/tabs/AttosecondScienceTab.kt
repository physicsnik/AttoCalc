package com.xx.attocalc.ui.tabs

import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.xx.attocalc.data.AttoCalcSessionState
import com.xx.attocalc.physics.StrongFieldPhysics
import com.xx.attocalc.ui.components.RabbittDelayEnergyTracePlotCard
import com.xx.attocalc.ui.components.AttosecondStreakingTracePlotCard
import com.xx.attocalc.ui.components.FilterTransmissionPlotCard
import com.xx.attocalc.ui.components.FormulaCard
import com.xx.attocalc.ui.components.GasJetScanPlotCard
import com.xx.attocalc.ui.components.GasJetScanPlotSeries
import com.xx.attocalc.ui.components.LaserPresetRow
import com.xx.attocalc.ui.components.NumberField
import com.xx.attocalc.ui.components.ResultsCard
import com.xx.attocalc.ui.components.createAttosecondStreakingTraceBitmap
import com.xx.attocalc.ui.components.createRabbittTraceBitmap
import com.xx.attocalc.ui.components.format
import com.xx.attocalc.ui.components.presets
import com.xx.attocalc.ui.components.sci
import java.io.IOException

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttosecondScienceTab(
    sessionState: AttoCalcSessionState,
    selectedSectionIndex: Int,
) {
    val context = LocalContext.current
    var pendingTraceBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pendingTraceCsv by remember { mutableStateOf<String?>(null) }
    var pendingRabbittBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pendingRabbittCsv by remember { mutableStateOf<String?>(null) }
    val saveTraceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri: Uri? ->
        val bitmap = pendingTraceBitmap
        if (uri != null && bitmap != null) {
            try {
                val output = context.contentResolver.openOutputStream(uri)
                    ?: throw IOException("Could not open the selected file.")
                output.use {
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) {
                        throw IOException("Could not encode the streaking plot.")
                    }
                }
                Toast.makeText(context, "Streaking plot saved.", Toast.LENGTH_SHORT).show()
            } catch (error: IOException) {
                Toast.makeText(context, "Could not save plot: ${error.message}", Toast.LENGTH_LONG).show()
            } catch (error: SecurityException) {
                Toast.makeText(context, "Permission denied while saving the plot.", Toast.LENGTH_LONG).show()
            } finally {
                bitmap.recycle()
                pendingTraceBitmap = null
            }
        } else {
            bitmap?.recycle()
            pendingTraceBitmap = null
        }
    }
    val saveTraceDataLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        val csv = pendingTraceCsv
        if (uri != null && csv != null) {
            try {
                val output = context.contentResolver.openOutputStream(uri)
                    ?: throw IOException("Could not open the selected file.")
                output.writer(Charsets.UTF_8).use { it.write(csv) }
                Toast.makeText(context, "Streaking data saved.", Toast.LENGTH_SHORT).show()
            } catch (error: IOException) {
                Toast.makeText(context, "Could not save data: ${error.message}", Toast.LENGTH_LONG).show()
            } catch (error: SecurityException) {
                Toast.makeText(context, "Permission denied while saving data.", Toast.LENGTH_LONG).show()
            } finally {
                pendingTraceCsv = null
            }
        } else {
            pendingTraceCsv = null
        }
    }
    val saveRabbittPlotLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri: Uri? ->
        val bitmap = pendingRabbittBitmap
        if (uri != null && bitmap != null) {
            try {
                val output = context.contentResolver.openOutputStream(uri)
                    ?: throw IOException("Could not open the selected file.")
                output.use {
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) {
                        throw IOException("Could not encode the RABBITT plot.")
                    }
                }
                Toast.makeText(context, "RABBITT plot saved.", Toast.LENGTH_SHORT).show()
            } catch (error: IOException) {
                Toast.makeText(context, "Could not save plot: ${error.message}", Toast.LENGTH_LONG).show()
            } catch (error: SecurityException) {
                Toast.makeText(context, "Permission denied while saving the plot.", Toast.LENGTH_LONG).show()
            } finally {
                bitmap.recycle()
                pendingRabbittBitmap = null
            }
        } else {
            bitmap?.recycle()
            pendingRabbittBitmap = null
        }
    }
    val saveRabbittDataLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        val csv = pendingRabbittCsv
        if (uri != null && csv != null) {
            try {
                val output = context.contentResolver.openOutputStream(uri)
                    ?: throw IOException("Could not open the selected file.")
                output.writer(Charsets.UTF_8).use { it.write(csv) }
                Toast.makeText(context, "RABBITT data saved.", Toast.LENGTH_SHORT).show()
            } catch (error: IOException) {
                Toast.makeText(context, "Could not save data: ${error.message}", Toast.LENGTH_LONG).show()
            } catch (error: SecurityException) {
                Toast.makeText(context, "Permission denied while saving data.", Toast.LENGTH_LONG).show()
            } finally {
                pendingRabbittCsv = null
            }
        } else {
            pendingRabbittCsv = null
        }
    }

    var sidebandOrderInput by rememberSaveable { mutableStateOf("24") }
    var rabbittPhaseDeg by rememberSaveable { mutableStateOf("0") }
    var rabbittBandwidthEv by rememberSaveable { mutableStateOf("1.0") }
    var gasExpanded by remember { mutableStateOf(false) }

    var streakingIntensity by rememberSaveable { mutableStateOf("1e12") }
    var photoelectronKe by rememberSaveable { mutableStateOf("30.0") }
    var streakingDurationInput by rememberSaveable { mutableStateOf("2.0") }
    var streakingDurationInCycles by rememberSaveable { mutableStateOf(true) }
    var streakingXuvDurationAs by rememberSaveable { mutableStateOf("200") }
    var streakingXuvBandwidthEv by rememberSaveable { mutableStateOf("5.0") }
    var streakingXuvChirpEvPerFs by rememberSaveable { mutableStateOf("0.0") }
    var streakingCepDeg by rememberSaveable { mutableStateOf("0.0") }

    // Gas Jet & Phase-Matching inputs
    var hhgTargetExpanded by remember { mutableStateOf(false) }
    var selectedHhgTargetIdx by rememberSaveable { mutableIntStateOf(2) } // Argon default
    var hhgHarmonicOrder by rememberSaveable { mutableStateOf("25") }
    var hhgPressureMbar by rememberSaveable { mutableStateOf("50") }
    var hhgScanMinPressureMbar by rememberSaveable { mutableStateOf("10") }
    var hhgScanMaxPressureMbar by rememberSaveable { mutableStateOf("100") }
    var hhgMediumLengthMm by rememberSaveable { mutableStateOf("3") }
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
        Text(
            when (selectedSectionIndex) {
                0 -> "RABBITT"
                1 -> "Attosecond Streaking"
                2 -> "HHG Phase matching"
                3 -> "Energy ↔ Photons"
                else -> "Filter Transmission"
            },
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold
        )

        LaserPresetRow(
            currentWavelength = sessionState.attoWavelength,
            onSelectWavelength = { sessionState.attoWavelength = it }
        )

        // --- RABBITT ---
        if (selectedSectionIndex == 0) {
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
                if (rab.sidebandPhotoelectronKineticEnergyEv > 0.0) {
                    NumberField(
                        "Relative two-photon phase φ",
                        rabbittPhaseDeg,
                        { rabbittPhaseDeg = it },
                        "deg"
                    )
                    NumberField(
                        "Sideband energy width (FWHM)",
                        rabbittBandwidthEv,
                        { rabbittBandwidthEv = it },
                        "eV"
                    )
                    val phaseDeg = rabbittPhaseDeg.toDoubleOrNull()
                    val bandwidthEv = rabbittBandwidthEv.toDoubleOrNull()
                    if (phaseDeg != null && phaseDeg.isFinite() &&
                        bandwidthEv != null && bandwidthEv.isFinite() && bandwidthEv > 0.0
                    ) {
                        val trace = remember(wl, ip, sbOrder, phaseDeg, bandwidthEv) {
                            StrongFieldPhysics.sampleRabbittTrace(
                                wavelengthNm = wl,
                                ionizationPotentialEv = ip,
                                sidebandOrder = sbOrder,
                                relativePhaseDeg = phaseDeg,
                                sidebandBandwidthEv = bandwidthEv
                            )
                        }
                        RabbittDelayEnergyTracePlotCard(
                            trace = trace,
                            relativePhaseDeg = phaseDeg,
                            phaseToDelaySensitivityAsPerRad = rab.phaseToDelaySensitivityAsPerRad,
                            sidebandEnergyEv = rab.sidebandPhotoelectronKineticEnergyEv,
                            onSavePlot = {
                                pendingRabbittBitmap?.recycle()
                                pendingRabbittBitmap = createRabbittTraceBitmap(
                                    trace = trace,
                                    relativePhaseDeg = phaseDeg,
                                    sidebandEnergyEv = rab.sidebandPhotoelectronKineticEnergyEv
                                )
                                saveRabbittPlotLauncher.launch("rabbitt-delay-energy-trace.png")
                            },
                            onSaveData = {
                                pendingRabbittCsv = buildString {
                                    appendLine("delay_fs,energy_eV,relative_signal,mean_energy_eV")
                                    for (delayIndex in 0 until trace.delayCount) {
                                        val delayFs = trace.minDelayFs +
                                            (trace.maxDelayFs - trace.minDelayFs) *
                                            delayIndex / (trace.delayCount - 1)
                                        for (energyIndex in 0 until trace.energyCount) {
                                            val energyEv = trace.minEnergyEv +
                                                (trace.maxEnergyEv - trace.minEnergyEv) *
                                                energyIndex / (trace.energyCount - 1)
                                            append(delayFs)
                                            append(',')
                                            append(energyEv)
                                            append(',')
                                            append(trace.signalAt(delayIndex, energyIndex))
                                            append(',')
                                            appendLine(trace.meanEnergyEvByDelay[delayIndex])
                                        }
                                    }
                                }
                                saveRabbittDataLauncher.launch("rabbitt-delay-energy-trace.csv")
                            }
                        )
                    } else {
                        Text(
                            "Enter a finite phase and a positive sideband energy width to simulate the RABBITT trace.",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                } else {
                    Text(
                        "This sideband is below the ionization threshold. Increase the sideband order to show the delay–energy trace.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

        }

        // --- Streaking ---
        if (selectedSectionIndex == 1) {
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

            Text("Delay–Energy Trace Simulator", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "Explore how the XUV pulse samples the few-cycle streaking field.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !streakingDurationInCycles,
                    onClick = { streakingDurationInCycles = false },
                    label = { Text("Femtoseconds") }
                )
                FilterChip(
                    selected = streakingDurationInCycles,
                    onClick = { streakingDurationInCycles = true },
                    label = { Text("Optical cycles") }
                )
            }
            NumberField(
                "IR pulse duration (intensity FWHM)",
                streakingDurationInput,
                { streakingDurationInput = it },
                if (streakingDurationInCycles) "cycles" else "fs"
            )
            if (streakingDurationInCycles && wl != null && wl.isFinite() && wl > 0) {
                val durationCycles = streakingDurationInput.toDoubleOrNull()
                if (durationCycles != null && durationCycles.isFinite() && durationCycles > 0) {
                    Text(
                        "Equivalent duration: ${format(durationCycles * StrongFieldPhysics.opticalPeriodFs(wl), 2)} fs",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            NumberField("XUV pulse duration (FWHM)", streakingXuvDurationAs, { streakingXuvDurationAs = it }, "as")
            NumberField("XUV energy bandwidth (FWHM)", streakingXuvBandwidthEv, { streakingXuvBandwidthEv = it }, "eV")
            NumberField(
                "Linear XUV energy chirp",
                streakingXuvChirpEvPerFs,
                { streakingXuvChirpEvPerFs = it },
                "eV/fs"
            )
            NumberField("IR carrier-envelope phase", streakingCepDeg, { streakingCepDeg = it }, "deg")

            val durationInput = streakingDurationInput.toDoubleOrNull()
            val irDurationFs = durationInput?.let {
                if (streakingDurationInCycles && wl != null && wl.isFinite() && wl > 0) {
                    it * StrongFieldPhysics.opticalPeriodFs(wl)
                } else {
                    it
                }
            }
            val xuvDurationAs = streakingXuvDurationAs.toDoubleOrNull()
            val xuvBandwidthEv = streakingXuvBandwidthEv.toDoubleOrNull()
            val xuvChirpEvPerFs = streakingXuvChirpEvPerFs.toDoubleOrNull()
            val cepDeg = streakingCepDeg.toDoubleOrNull()
            if (wl != null && strI0 != null && keVal != null &&
                irDurationFs != null && xuvDurationAs != null && xuvBandwidthEv != null &&
                xuvChirpEvPerFs != null && cepDeg != null &&
                wl.isFinite() && strI0.isFinite() && keVal.isFinite() && irDurationFs.isFinite() &&
                xuvDurationAs.isFinite() && xuvBandwidthEv.isFinite() && xuvChirpEvPerFs.isFinite() &&
                cepDeg.isFinite() && wl > 0 && strI0 > 0 && keVal > 0 &&
                irDurationFs > 0 && xuvDurationAs > 0 && xuvBandwidthEv > 0
            ) {
                val trace = remember(
                    wl, strI0, keVal, irDurationFs, xuvDurationAs, xuvBandwidthEv, xuvChirpEvPerFs, cepDeg
                ) {
                    StrongFieldPhysics.sampleAttosecondStreakingTrace(
                        irIntensityWcm2 = strI0,
                        irWavelengthNm = wl,
                        photoelectronKineticEnergyEv = keVal,
                        irPulseDurationFs = irDurationFs,
                        xuvPulseDurationAs = xuvDurationAs,
                        xuvBandwidthEv = xuvBandwidthEv,
                        xuvChirpEvPerFs = xuvChirpEvPerFs,
                        carrierEnvelopePhaseDeg = cepDeg
                    )
                }
                val maxShiftEv = StrongFieldPhysics.calculateAttosecondStreaking(strI0, wl, keVal).maxEnergyShiftEv
                AttosecondStreakingTracePlotCard(
                    trace = trace,
                    initialEnergyEv = keVal,
                    maxEnergyShiftEv = maxShiftEv,
                    onSavePlot = {
                        pendingTraceBitmap?.recycle()
                        pendingTraceBitmap = createAttosecondStreakingTraceBitmap(trace, keVal)
                        saveTraceLauncher.launch("attosecond-streaking-trace.png")
                    },
                    onSaveData = {
                        pendingTraceCsv = buildString {
                            appendLine("delay_fs,energy_eV,relative_signal")
                            for (delayIndex in 0 until trace.delayCount) {
                                val delayFs = trace.minDelayFs +
                                    (trace.maxDelayFs - trace.minDelayFs) * delayIndex / (trace.delayCount - 1)
                                for (energyIndex in 0 until trace.energyCount) {
                                    val energyEv = trace.minEnergyEv +
                                        (trace.maxEnergyEv - trace.minEnergyEv) * energyIndex / (trace.energyCount - 1)
                                    append(delayFs)
                                    append(',')
                                    append(energyEv)
                                    append(',')
                                    appendLine(trace.signalAt(delayIndex, energyIndex))
                                }
                            }
                        }
                        saveTraceDataLauncher.launch("attosecond-streaking-trace.csv")
                    }
                )
            } else {
                Text(
                    "Enter finite values; durations, bandwidth, wavelength, intensity, and electron energy must be positive.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Text(
                "Classical momentum mapping with a Gaussian IR envelope, adjustable carrier-envelope phase, Gaussian XUV time gate and energy bandwidth, and linear energy chirp. This is an illustrative model, not a TDSE simulation.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

        }

        // --- Gas Jet & HHG Phase Matching ---
        if (selectedSectionIndex == 2) {
            Text("Gas Jet & HHG Phase-Matching", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            val hhgTargets = sessionState.allHhgGasTargets()
            val gasTarget = hhgTargets.getOrElse(selectedHhgTargetIdx) { hhgTargets.firstOrNull() ?: StrongFieldPhysics.hhgGasTargets[2] }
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
                    hhgTargets.forEachIndexed { idx, g ->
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

            if (wl != null && wl.isFinite() && wl > 0 &&
                hOrder != null && hOrder > 0 &&
                pMbar != null && pMbar.isFinite() && pMbar > 0 &&
                tK != null && tK.isFinite() && tK > 0 &&
                etaPct != null && etaPct.isFinite() && etaPct in 0.0..100.0 &&
                (zRMm == null || (zRMm.isFinite() && zRMm > 0))
            ) {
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
                        "Neutral dispersion Δk" to "${format(pm.neutralPhaseMismatchPerMm, 4)} mm⁻¹",
                        "Plasma dispersion Δk" to "${format(pm.plasmaPhaseMismatchPerMm, 4)} mm⁻¹",
                        "Gouy contribution Δk" to "${format(pm.gouyPhaseMismatchPerMm, 4)} mm⁻¹",
                        "Total phase mismatch Δk" to "${format(pm.phaseMismatchPerMm, 4)} mm⁻¹",
                        "Critical ionization η_crit" to "${format(pm.criticalIonizationPercent, 2)}%"
                    )
                )
                Text(pm.regimeNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Scan controls", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                NumberField("Pressure scan minimum", hhgScanMinPressureMbar, { hhgScanMinPressureMbar = it }, "mbar")
                NumberField("Pressure scan maximum", hhgScanMaxPressureMbar, { hhgScanMaxPressureMbar = it }, "mbar")
                NumberField("Medium length for scans", hhgMediumLengthMm, { hhgMediumLengthMm = it }, "mm")
                val scanMin = hhgScanMinPressureMbar.toDoubleOrNull()
                val scanMax = hhgScanMaxPressureMbar.toDoubleOrNull()
                val scanLength = hhgMediumLengthMm.toDoubleOrNull()
                if (scanMin != null && scanMax != null && scanLength != null &&
                    scanMin.isFinite() && scanMax.isFinite() && scanLength.isFinite() &&
                    scanMin > 0 && scanMax > scanMin && scanLength > 0
                ) {
                    val pressureLogMin = kotlin.math.ln(scanMin)
                    val pressureLogRange = kotlin.math.ln(scanMax) - pressureLogMin
                    val pressureSamples = (0..80).map { index ->
                        val fraction = index / 80.0
                        kotlin.math.exp(pressureLogMin + pressureLogRange * fraction)
                    }
                    val pressureFactors = pressureSamples.map { pressure ->
                        val scanResult = StrongFieldPhysics.calculateGasJetPhaseMatching(
                            wavelengthNm = wl,
                            harmonicOrder = hOrder,
                            pressureMbar = pressure,
                            temperatureK = tK,
                            ionizationFractionPercent = etaPct,
                            deltaPerAtm = gasTarget.deltaPerAtm,
                            crossSectionMb = gasTarget.typicalCrossSectionMb,
                            rayleighLengthMm = zRMm
                        )
                        StrongFieldPhysics.calculateGasJetDiagnosticFactors(
                            scanResult.absorptionLengthMm,
                            scanResult.phaseMismatchPerMm,
                            scanLength
                        )
                    }
                    val currentPressureMarker = if (pMbar in scanMin..scanMax) {
                        (kotlin.math.ln(pMbar) - pressureLogMin) / pressureLogRange
                    } else null
                    val pressureMid = kotlin.math.sqrt(scanMin * scanMax)
                    GasJetScanPlotCard(
                        title = "Pressure scan",
                        subtitle = "Diagnostic factors at fixed medium length L = ${format(scanLength, 2)} mm (0 = none, 1 = ideal)",
                        xAxisLabel = "Gas pressure (mbar, logarithmic scale)",
                        xTickLabels = listOf(format(scanMin, 1), format(pressureMid, 1), format(scanMax, 1)),
                        series = listOf(
                            GasJetScanPlotSeries(
                                "Absorption amplitude",
                                MaterialTheme.colorScheme.primary,
                                pressureFactors.map { it.absorptionAmplitude }
                            ),
                            GasJetScanPlotSeries(
                                "Phase match",
                                MaterialTheme.colorScheme.secondary,
                                pressureFactors.map { it.phaseMatching }
                            )
                        ),
                        markerFraction = currentPressureMarker,
                        markerLabel = "current pressure ${format(pMbar, 1)} mbar"
                    )
                    val lengthSamples = (0..80).map { scanLength * it / 80.0 }
                    val lengthFactors = lengthSamples.map { length ->
                        if (length <= 0.0) {
                            StrongFieldPhysics.GasJetDiagnosticFactors(1.0, 1.0)
                        } else {
                            StrongFieldPhysics.calculateGasJetDiagnosticFactors(
                                pm.absorptionLengthMm,
                                pm.phaseMismatchPerMm,
                                length
                            )
                        }
                    }
                    val optimalLengthMarker = pm.optimalMediumLengthMm / scanLength
                    GasJetScanPlotCard(
                        title = "Interaction-length scan",
                        subtitle = "At ${format(pMbar, 1)} mbar: each factor is shown separately (0 = none, 1 = ideal)",
                        xAxisLabel = "Medium length (mm)",
                        xTickLabels = listOf("0", format(scanLength / 2.0, 2), format(scanLength, 2)),
                        series = listOf(
                            GasJetScanPlotSeries(
                                "Absorption amplitude",
                                MaterialTheme.colorScheme.primary,
                                lengthFactors.map { it.absorptionAmplitude }
                            ),
                            GasJetScanPlotSeries(
                                "Phase match",
                                MaterialTheme.colorScheme.secondary,
                                lengthFactors.map { it.phaseMatching }
                            )
                        ),
                        markerFraction = optimalLengthMarker,
                        markerLabel = "3 L_abs = ${format(pm.optimalMediumLengthMm, 2)} mm"
                    )
                    Text(
                        "Absorption amplitude = exp(−L/2L_abs); phase match = sinc²(ΔkL/2). These are separate idealized diagnostics, not predicted HHG yield. Dashed markers appear when their values are within the plotted range.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        "Scan bounds and interaction length must be finite and positive; maximum pressure must exceed minimum.",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            } else {
                Text(
                    "Enter finite positive wavelength, pressure, and temperature; harmonic order must be positive, ionization must be 0–100%, and Rayleigh length must be positive when supplied.",
                    color = MaterialTheme.colorScheme.error
                )
            }

        }

        // --- XUV Flux Converter ---
        if (selectedSectionIndex == 3) {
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

        }

        // --- Metallic Filters Plot ---
        if (selectedSectionIndex == 4) {
            Text("Metallic Filter Transmission", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (wl != null && wl > 0) {
                val hw0 = StrongFieldPhysics.photonEnergyEv(wl)
                FilterTransmissionPlotCard(fundamentalPhotonEv = hw0)
            }
        }

        if (selectedSectionIndex != 4) {
            FormulaCard(
                formulas = when (selectedSectionIndex) {
                    0 -> listOf(
                        "RABBITT sideband E_2q" to "2q ℏω₀ - Iₚ",
                        "Phase sensitivity dτ/dφ" to "1 / (2 ω₀)  [as/rad]"
                    )
                    1 -> listOf(
                        "Streaking energy shift ΔE" to "-p₀ A(t) = -√(2 E_k) A(t)",
                        "Streaked electron energy" to "E_k(t) = E₀ - p₀A(t) + A²(t)/2",
                        "IR vector potential" to "A(t) = A₀ exp[-2 ln(2) (t/τ_IR)²] sin(ωt + CEP)",
                        "Linear XUV chirp" to "ΔE_XUV(t) = α t"
                    )
                    2 -> listOf(
                        "Absorption length L_abs" to "1 / (N σ)",
                        "Optimal HHG medium" to "L_med ≥ 3 L_abs (Constant 1999)"
                    )
                    else -> listOf(
                        "XUV photons / pulse" to "E_pulse / (ℏω_XUV)"
                    )
                }
            )
        }
    }
}
