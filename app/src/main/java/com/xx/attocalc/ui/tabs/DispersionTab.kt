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
import com.xx.attocalc.physics.StrongFieldPhysics
import com.xx.attocalc.ui.components.FormulaCard
import com.xx.attocalc.ui.components.LaserPresetRow
import com.xx.attocalc.ui.components.NumberField
import com.xx.attocalc.ui.components.ResultsCard
import com.xx.attocalc.ui.components.format

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DispersionTab() {
    var initialDuration by rememberSaveable { mutableStateOf("30") }
    var gddInput by rememberSaveable { mutableStateOf("500") }
    var thicknessInput by rememberSaveable { mutableStateOf("10") }
    var wavelengthInput by rememberSaveable { mutableStateOf("800") }
    var dispersionModeIndex by rememberSaveable { mutableIntStateOf(0) }

    var materialExpanded by remember { mutableStateOf(false) }
    var selectedMaterialIndex by rememberSaveable { mutableIntStateOf(0) }

    val materials = StrongFieldPhysics.opticalMaterials
    val currentMaterial = materials.getOrElse(selectedMaterialIndex) { materials[0] }

    val neutralSegmentColors = SegmentedButtonDefaults.colors(
        activeContainerColor = MaterialTheme.colorScheme.secondaryContainer,
        activeContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        inactiveContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant
    )

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Dispersion & Pulse Broadening", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Text("Calculate pulse broadening and stretch factor due to group delay dispersion (GDD).")

        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SegmentedButton(selected = dispersionModeIndex == 0, onClick = { dispersionModeIndex = 0 }, shape = SegmentedButtonDefaults.itemShape(0, 2), colors = neutralSegmentColors) {
                Text("Direct GDD", fontWeight = FontWeight.Medium)
            }
            SegmentedButton(selected = dispersionModeIndex == 1, onClick = { dispersionModeIndex = 1 }, shape = SegmentedButtonDefaults.itemShape(1, 2), colors = neutralSegmentColors) {
                Text("Material Sellmeier GVD", fontWeight = FontWeight.Medium)
            }
        }

        if (dispersionModeIndex == 1) {
            LaserPresetRow(currentWavelength = wavelengthInput, onSelectWavelength = { wavelengthInput = it })
        }

        NumberField("Initial duration τ₀", initialDuration, { initialDuration = it }, "fs")

        val tau0Val = initialDuration.toDoubleOrNull()

        val totalGddVal: Double?
        val matGvd: Double?

        if (dispersionModeIndex == 0) {
            NumberField("Group delay dispersion GDD", gddInput, { gddInput = it }, "fs²")
            totalGddVal = gddInput.toDoubleOrNull()
            matGvd = null
        } else {
            ExposedDropdownMenuBox(expanded = materialExpanded, onExpandedChange = { materialExpanded = !materialExpanded }) {
                OutlinedTextField(
                    value = currentMaterial.name,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Optical Material") },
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
            NumberField("Wavelength λ", wavelengthInput, { wavelengthInput = it }, "nm")
            NumberField("Thickness L", thicknessInput, { thicknessInput = it }, "mm")

            val wl = wavelengthInput.toDoubleOrNull()
            val thick = thicknessInput.toDoubleOrNull()
            if (wl != null && wl > 0 && thick != null && thick > 0) {
                matGvd = StrongFieldPhysics.calculateGvdFromSellmeier(wl, currentMaterial)
                totalGddVal = matGvd * thick
            } else {
                matGvd = null
                totalGddVal = null
            }
        }

        if (tau0Val != null && tau0Val > 0 && totalGddVal != null) {
            val res = StrongFieldPhysics.calculateDispersion(tau0Val, totalGddVal, matGvd)
            val resultRows = mutableListOf(
                "Initial duration τ₀" to "${format(res.initialDurationFs, 2)} fs",
            )
            if (res.materialGvdFs2Mm != null) {
                resultRows.add("Material GVD (k'')" to "${format(res.materialGvdFs2Mm, 2)} fs²/mm")
            }
            resultRows.addAll(
                listOf(
                    "Total GDD" to "${format(res.totalGddFs2, 1)} fs²",
                    "Broadened duration τ_out" to "${format(res.broadenedDurationFs, 2)} fs",
                    "Stretch factor S" to format(res.stretchFactor, 3),
                    "Chirp parameter C" to format(res.chirpParameterC, 3)
                )
            )
            ResultsCard(
                title = "Pulse Broadening Results",
                rows = resultRows
            )
        }
        HorizontalDivider()

        FormulaCard(
            formulas = listOf(
                "Broadened duration τ_out" to "τ₀ √(1 + C²)",
                "Chirp parameter C" to "4 ln(2) GDD / τ₀²",
                "Total GDD" to "k'' · L",
                "Group velocity dispersion k''" to "(λ₀³ / (2π c²)) (d²n / dλ²)",
                "Stretch factor S" to "τ_out / τ₀"
            )
        )
    }
}
