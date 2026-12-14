package com.xx.attocalc.ui.tabs

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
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

private data class StackRowState(
    val id: Long,
    val materialIndex: Int,
    val thicknessMm: String,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DispersionTab(sessionState: AttoCalcSessionState) {
    var gddInput by rememberSaveable { mutableStateOf("500") }
    var thicknessInput by rememberSaveable { mutableStateOf("10") }
    var dispersionModeIndex by rememberSaveable { mutableIntStateOf(0) } // 0=Direct, 1=Material, 2=Stack, 3=Compressors

    var materialExpanded by remember { mutableStateOf(false) }
    var selectedMaterialIndex by rememberSaveable { mutableIntStateOf(0) }

    // Stack builder state
    val stackItems = remember {
        mutableStateListOf(
            StackRowState(1L, 0, "2.0"),     // 2 mm Fused Silica
            StackRowState(2L, 1, "5.0"),     // 5 mm CaF2
            StackRowState(3L, 8, "3000.0"),  // 3 m Air
        )
    }
    var nextStackId by rememberSaveable { mutableLongStateOf(4L) }

    // Compressor state
    var compressorTypeIndex by rememberSaveable { mutableIntStateOf(0) } // 0=Grating, 1=Prism
    var grooveDensity by rememberSaveable { mutableStateOf("1200") }
    var incidenceAngle by rememberSaveable { mutableStateOf("35") }
    var gratingSepMm by rememberSaveable { mutableStateOf("100") }
    var doublePassCompressor by rememberSaveable { mutableStateOf(true) }
    var prismMatIndex by rememberSaveable { mutableIntStateOf(0) }
    var prismMatExpanded by remember { mutableStateOf(false) }
    var prismSepMm by rememberSaveable { mutableStateOf("400") }
    var prismInsertionMm by rememberSaveable { mutableStateOf("5") }
    var scanMaterialIndex by rememberSaveable { mutableIntStateOf(0) }
    var scanMaterialExpanded by remember { mutableStateOf(false) }
    var scanStartNm by rememberSaveable { mutableStateOf("700") }
    var scanEndNm by rememberSaveable { mutableStateOf("900") }
    var compensationGdd by rememberSaveable { mutableStateOf("0") }
    var compensationTod by rememberSaveable { mutableStateOf("0") }

    val materials = sessionState.allSellmeierMaterials()
    val currentMaterial = materials.getOrElse(selectedMaterialIndex) { materials[0] }
    val modeLabels = listOf("Direct GDD", "Single Material", "Beamline Stack", "Compressors", "Wavelength Tune")

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Dispersion, Beamline & Compressors", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Text("Compute pulse broadening, multi-element GDD/TOD/CEP slip, or grating/prism compressor dispersion.")

        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            modeLabels.forEachIndexed { idx, label ->
                FilterChip(
                    selected = dispersionModeIndex == idx,
                    onClick = { dispersionModeIndex = idx },
                    label = { Text(label) }
                )
            }
        }

        if (dispersionModeIndex != 0) {
            LaserPresetRow(
                currentWavelength = sessionState.dispWavelength,
                onSelectWavelength = { sessionState.dispWavelength = it }
            )
            NumberField("Wavelength λ₀", sessionState.dispWavelength, { sessionState.dispWavelength = it }, "nm")
        }

        if (dispersionModeIndex != 3) {
            NumberField("Initial duration τ₀", sessionState.dispInitialDuration, { sessionState.dispInitialDuration = it }, "fs")
        }

        val tau0Val = sessionState.dispInitialDuration.toDoubleOrNull()
        val wl = sessionState.dispWavelength.toDoubleOrNull()

        when (dispersionModeIndex) {
            0 -> {
                NumberField("Group delay dispersion GDD", gddInput, { gddInput = it }, "fs²")
                val totalGddVal = gddInput.toDoubleOrNull()
                if (tau0Val != null && tau0Val > 0 && totalGddVal != null) {
                    val res = StrongFieldPhysics.calculateDispersion(tau0Val, totalGddVal, null)
                    ResultsCard(
                        title = "Pulse Broadening Results",
                        rows = listOf(
                            "Initial duration τ₀" to "${format(res.initialDurationFs, 2)} fs",
                            "Total GDD" to "${format(res.totalGddFs2, 1)} fs²",
                            "Broadened duration τ_out" to "${format(res.broadenedDurationFs, 2)} fs",
                            "Stretch factor S" to format(res.stretchFactor, 3),
                            "Chirp parameter C" to format(res.chirpParameterC, 3)
                        )
                    )
                }
            }

            1 -> {
                ExposedDropdownMenuBox(expanded = materialExpanded, onExpandedChange = { materialExpanded = !materialExpanded }) {
                    OutlinedTextField(
                        value = currentMaterial.name,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Optical Material") },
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
                NumberField("Thickness L", thicknessInput, { thicknessInput = it }, "mm")

                val thick = thicknessInput.toDoubleOrNull()
                if (wl != null && wl > 0 && thick != null && thick > 0 && tau0Val != null && tau0Val > 0) {
                    val n = StrongFieldPhysics.calculateRefractiveIndex(wl, currentMaterial)
                    val gvd = StrongFieldPhysics.calculateGvdFromSellmeier(wl, currentMaterial)
                    val tod = StrongFieldPhysics.calculateTodFromSellmeier(wl, currentMaterial)
                    val cepPerMm = StrongFieldPhysics.calculateCepSlipRadPerMm(wl, currentMaterial)
                    val res = StrongFieldPhysics.calculateDispersion(tau0Val, gvd * thick, gvd)
                    ResultsCard(
                        title = "Material Dispersion Results",
                        rows = listOf(
                            "Refractive index n(λ)" to format(n, 5),
                            "Material GVD (k'')" to "${format(gvd, 2)} fs²/mm",
                            "Material TOD (k''')" to "${format(tod, 2)} fs³/mm",
                            "Total GDD" to "${format(res.totalGddFs2, 1)} fs²",
                            "Total TOD" to "${format(tod * thick, 1)} fs³",
                            "Total CEP slip Δφ_CEP" to "${format(cepPerMm * thick, 2)} rad",
                            "Broadened duration τ_out" to "${format(res.broadenedDurationFs, 2)} fs",
                            "Stretch factor S" to format(res.stretchFactor, 3),
                            "Chirp parameter C" to format(res.chirpParameterC, 3)
                        )
                    )
                }
            }

            2 -> {
                Text("Optical Elements in Beam Path", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                stackItems.forEachIndexed { idx, item ->
                    var itemExpanded by remember { mutableStateOf(false) }
                    val mat = materials.getOrElse(item.materialIndex) { materials[0] }
                    ElevatedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Element ${idx + 1}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                IconButton(
                                    onClick = { if (stackItems.size > 1) stackItems.removeAt(idx) },
                                    enabled = stackItems.size > 1
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Remove element ${idx + 1}")
                                }
                            }
                            ExposedDropdownMenuBox(expanded = itemExpanded, onExpandedChange = { itemExpanded = !itemExpanded }) {
                                OutlinedTextField(
                                    value = mat.name,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Material") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(itemExpanded) },
                                    modifier = Modifier
                                        .menuAnchor()
                                        .fillMaxWidth()
                                )
                                ExposedDropdownMenu(expanded = itemExpanded, onDismissRequest = { itemExpanded = false }) {
                                    materials.forEachIndexed { mIdx, optMat ->
                                        DropdownMenuItem(text = { Text(optMat.name) }, onClick = {
                                            stackItems[idx] = item.copy(materialIndex = mIdx)
                                            itemExpanded = false
                                        })
                                    }
                                }
                            }
                            NumberField(
                                label = "Thickness",
                                value = item.thicknessMm,
                                onChange = { newVal -> stackItems[idx] = item.copy(thicknessMm = newVal) },
                                suffix = "mm"
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        stackItems.add(StackRowState(nextStackId++, 0, "1.0"))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Add Optical Element")
                }

                val parsedElements = stackItems.mapNotNull { row ->
                    val t = row.thicknessMm.toDoubleOrNull()
                    if (t != null && t >= 0.0) StrongFieldPhysics.OpticalStackItem(materials[row.materialIndex], t)
                    else null
                }
                if (wl != null && wl > 0 && tau0Val != null && tau0Val > 0 && parsedElements.size == stackItems.size) {
                    val res = StrongFieldPhysics.calculateBeamlineDispersion(tau0Val, wl, parsedElements)
                    ResultsCard(
                        title = "Cumulative Beamline Dispersion",
                        rows = listOf(
                            "Total GDD" to "${format(res.totalGddFs2, 1)} fs²",
                            "Total TOD" to "${format(res.totalTodFs3, 1)} fs³",
                            "Total CEP slip Δφ_CEP" to "${format(res.totalCepSlipRad, 2)} rad",
                            "Broadened duration τ_out" to "${format(res.broadenedDurationFs, 2)} fs",
                            "Stretch factor S" to format(res.stretchFactor, 3),
                            "Chirp parameter C" to format(res.chirpParameterC, 3)
                        )
                    )
                }
            }

            3 -> {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = compressorTypeIndex == 0,
                        onClick = { compressorTypeIndex = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                    ) {
                        Text("Treacy Grating Pair")
                    }
                    SegmentedButton(
                        selected = compressorTypeIndex == 1,
                        onClick = { compressorTypeIndex = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                    ) {
                        Text("Prism Pair")
                    }
                }

                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = doublePassCompressor,
                        onClick = { doublePassCompressor = true },
                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                    ) {
                        Text("Double Pass (2×)")
                    }
                    SegmentedButton(
                        selected = !doublePassCompressor,
                        onClick = { doublePassCompressor = false },
                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                    ) {
                        Text("Single Pass (1×)")
                    }
                }

                if (compressorTypeIndex == 0) {
                    NumberField("Groove density N", grooveDensity, { grooveDensity = it }, "lines/mm")
                    NumberField("Incidence angle θ_i", incidenceAngle, { incidenceAngle = it }, "deg")
                    NumberField("Perpendicular separation G", gratingSepMm, { gratingSepMm = it }, "mm")

                    val nLines = grooveDensity.toDoubleOrNull()
                    val thetaI = incidenceAngle.toDoubleOrNull()
                    val sep = gratingSepMm.toDoubleOrNull()
                    if (wl != null && wl > 0 && nLines != null && nLines > 0 && thetaI != null && sep != null && sep > 0) {
                        val gratingRes = runCatching {
                            StrongFieldPhysics.calculateTreacyGratingCompressor(wl, nLines, thetaI, sep, doublePassCompressor)
                        }.getOrNull()
                        if (gratingRes == null) {
                            Text("No real diffraction order for these grating parameters.", color = MaterialTheme.colorScheme.error)
                        } else {
                            ResultsCard(
                                title = "Grating Pair Compressor",
                                rows = listOf(
                                    "Diffracted angle θ_d" to "${format(gratingRes.diffractedAngleDeg, 2)}°",
                                    "Littrow angle θ_L" to "${format(gratingRes.littrowAngleDeg, 2)}°",
                                    "Net GDD (${gratingRes.passes}×)" to "${format(gratingRes.gddFs2, 1)} fs²",
                                    "Net TOD (${gratingRes.passes}×)" to "${format(gratingRes.todFs3, 1)} fs³"
                                )
                            )
                        }
                    }
                } else {
                    val pMat = materials.getOrElse(prismMatIndex) { materials[0] }
                    ExposedDropdownMenuBox(expanded = prismMatExpanded, onExpandedChange = { prismMatExpanded = !prismMatExpanded }) {
                        OutlinedTextField(
                            value = pMat.name,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Prism Material") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(prismMatExpanded) },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = prismMatExpanded, onDismissRequest = { prismMatExpanded = false }) {
                            materials.take(7).forEachIndexed { idx, mat ->
                                DropdownMenuItem(text = { Text(mat.name) }, onClick = {
                                    prismMatIndex = idx
                                    prismMatExpanded = false
                                })
                            }
                        }

                    }
                    NumberField("Apex-to-apex separation L_p", prismSepMm, { prismSepMm = it }, "mm")
                    NumberField("Glass insertion e", prismInsertionMm, { prismInsertionMm = it }, "mm")

                    val pSep = prismSepMm.toDoubleOrNull()
                    val pIns = prismInsertionMm.toDoubleOrNull()
                    if (wl != null && wl > 0 && pSep != null && pSep > 0 && pIns != null && pIns >= 0) {
                        val pRes = StrongFieldPhysics.calculatePrismCompressor(wl, pMat, pSep, pIns, doublePassCompressor)
                        ResultsCard(
                            title = "Brewster Prism Pair Compressor",
                            rows = listOf(
                                "Brewster angle θ_B" to "${format(pRes.brewsterAngleDeg, 2)}°",
                                "Geometric GDD" to "${format(pRes.geometricGddFs2, 1)} fs²",
                                "Material insertion GDD" to "${format(pRes.materialGddFs2, 1)} fs²",
                                "Net compressor GDD" to "${format(pRes.gddFs2, 1)} fs²"
                            )
                        )
                    }
                }
            }

            4 -> {
                Text(
                    "Scan the selected material's GDD/TOD across wavelength with constant compressor compensation.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ExposedDropdownMenuBox(
                    expanded = scanMaterialExpanded,
                    onExpandedChange = { scanMaterialExpanded = !scanMaterialExpanded }
                ) {
                    OutlinedTextField(
                        value = materials.getOrElse(scanMaterialIndex) { materials[0] }.name,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Dispersive material") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(scanMaterialExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = scanMaterialExpanded,
                        onDismissRequest = { scanMaterialExpanded = false }
                    ) {
                        materials.forEachIndexed { index, material ->
                            DropdownMenuItem(
                                text = { Text(material.name) },
                                onClick = {
                                    scanMaterialIndex = index
                                    scanMaterialExpanded = false
                                }
                            )
                        }
                    }
                }
                NumberField("Material thickness", thicknessInput, { thicknessInput = it }, "mm")
                NumberField("Scan start wavelength", scanStartNm, { scanStartNm = it }, "nm")
                NumberField("Scan end wavelength", scanEndNm, { scanEndNm = it }, "nm")
                NumberField("Compressor GDD compensation", compensationGdd, { compensationGdd = it }, "fs²")
                NumberField("Compressor TOD compensation", compensationTod, { compensationTod = it }, "fs³")

                val startNm = scanStartNm.toDoubleOrNull()
                val endNm = scanEndNm.toDoubleOrNull()
                val thicknessMm = thicknessInput.toDoubleOrNull()
                val compGdd = compensationGdd.toDoubleOrNull()
                val compTod = compensationTod.toDoubleOrNull()
                val scanMaterial = materials.getOrElse(scanMaterialIndex) { materials[0] }
                if (startNm != null && endNm != null && thicknessMm != null &&
                    compGdd != null && compTod != null &&
                    startNm.isFinite() && endNm.isFinite() && thicknessMm.isFinite() &&
                    compGdd.isFinite() && compTod.isFinite() &&
                    startNm > 0 && endNm > startNm && thicknessMm > 0 &&
                    tau0Val != null && tau0Val > 0
                ) {
                    val scanValues = (0..8).map { index ->
                        val wavelengthNm = startNm + (endNm - startNm) * index / 8.0
                        val materialGdd = StrongFieldPhysics.calculateGvdFromSellmeier(wavelengthNm, scanMaterial) *
                            thicknessMm
                        val materialTod = StrongFieldPhysics.calculateTodFromSellmeier(wavelengthNm, scanMaterial) *
                            thicknessMm
                        val residualGdd = materialGdd + compGdd
                        val residualTod = materialTod + compTod
                        val result = StrongFieldPhysics.calculateDispersion(tau0Val, residualGdd)
                        Triple(wavelengthNm, residualGdd, residualTod) to result.broadenedDurationFs
                    }
                    if (scanValues.all { (values, durationFs) ->
                            values.first.isFinite() && values.second.isFinite() &&
                                values.third.isFinite() && durationFs.isFinite()
                        }
                    ) {
                        val scanRows = scanValues.map { (values, durationFs) ->
                            "${format(values.first, 1)} nm" to
                                "GDD ${format(values.second, 1)} fs² · TOD ${format(values.third, 1)} fs³ · τ ${format(durationFs, 2)} fs"
                        }
                        ResultsCard(title = "Residual Dispersion vs Wavelength", rows = scanRows)
                        Text(
                            "Assumes compressor GDD/TOD stay constant over the scan; duration uses quadratic phase only, so TOD contributes to the table but not the duration estimate.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            "The selected material model is not valid across this wavelength range; choose a different range or material.",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                } else {
                    Text(
                        "Enter finite values, a positive material thickness, and an end wavelength greater than the start.",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
        HorizontalDivider()

        FormulaCard(
            formulas = listOf(
                "Broadened duration τ_out" to "τ₀ √(1 + C²)",
                "Chirp parameter C" to "4 ln(2) GDD / τ₀²",
                "Material GVD k''" to "(λ₀³ / (2π c²)) (d²n / dλ²)",
                "CEP slip / mm" to "2π (n_g - n) / λ₀",
                "Treacy grating GDD (1×)" to "-λ₀³ G / (2π c² d² cos³θ_d)",
                "Brewster prism GDD (2×)" to "(λ₀³ / 2π c²) (-4 L_p (dn/dλ)²) + e·k''"
            )
        )
    }
}
