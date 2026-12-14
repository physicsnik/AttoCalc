package com.xx.attocalc.ui.components

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xx.attocalc.data.AttoCalcSessionState
import com.xx.attocalc.physics.StrongFieldPhysics

data class CalculatorTabInfo(
    val title: String,
    val contentDescription: String,
    val subtitle: String,
    val calculatorIndex: Int,
    val attosecondSectionIndex: Int? = null,
    val shortTitle: String = title,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AmoConstantsBottomSheet(
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current

    val filtered = remember(query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) StrongFieldPhysics.amoConstants
        else StrongFieldPhysics.amoConstants.filter {
            it.symbol.lowercase().contains(q) ||
                it.name.lowercase().contains(q) ||
                it.unit.lowercase().contains(q)
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Fundamental AMO & Physical Constants",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search constants (e.g. Hartree, Bohr, Planck)") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.symbol }) { item ->
                    ElevatedCard(Modifier.fillMaxWidth()) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "${item.symbol} — ${item.name}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "${item.valueDisplay} ${item.unit}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(item.copyValue))
                                    Toast.makeText(context, "Copied ${item.symbol} = ${item.copyValue}", Toast.LENGTH_SHORT).show()
                                }
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy ${item.symbol}")
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExperimentPresetsBottomSheet(
    sessionState: AttoCalcSessionState,
    onDismiss: () -> Unit,
    onOpenCustomSpecies: (() -> Unit)? = null,
) {
    var presetName by remember { mutableStateOf("") }
    val context = LocalContext.current

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Experiment Presets & Beamline Profiles",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Save your current laser & gas parameters or load a profile across all tabs.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it },
                    label = { Text("New setup name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                FilledTonalButton(
                    onClick = {
                        val saved = sessionState.saveCurrentAsPreset(presetName)
                        presetName = ""
                        Toast.makeText(context, "Saved \"${saved.name}\"", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Save")
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Saved Profiles (${sessionState.savedPresets.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                if (onOpenCustomSpecies != null) {
                    TextButton(onClick = {
                        onDismiss()
                        onOpenCustomSpecies()
                    }) {
                        Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Custom Gases & Materials")
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 300.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(sessionState.savedPresets, key = { it.id }) { preset ->
                    ElevatedCard(
                        onClick = {
                            sessionState.applyExperimentPreset(preset)
                            Toast.makeText(context, "Applied \"${preset.name}\" across tabs", Toast.LENGTH_SHORT).show()
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(preset.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "λ=${preset.wavelengthNm} nm • I₀=${preset.intensityWcm2} W/cm² • τ=${preset.pulseDurationFs} fs • ${preset.gasPreset}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { sessionState.deletePreset(preset.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete preset ${preset.name}")
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompareBeamlinesBottomSheet(
    sessionState: AttoCalcSessionState,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current

    var nameA by remember { mutableStateOf("Setup A (Current)") }
    var wlA by remember { mutableStateOf(sessionState.sfWavelength) }
    var tauA by remember { mutableStateOf(sessionState.sfPulseDuration) }
    var intA by remember { mutableStateOf(sessionState.sfIntensity) }
    var waistA by remember { mutableStateOf(sessionState.beamDiameterFwhmUm) }
    var ipA by remember { mutableStateOf(sessionState.sfIonizationPotential) }

    var nameB by remember { mutableStateOf("Setup B (Yb 1030nm)") }
    var wlB by remember { mutableStateOf("1030") }
    var tauB by remember { mutableStateOf("25") }
    var intB by remember { mutableStateOf("4.0e14") }
    var waistB by remember { mutableStateOf("50.0") }
    var ipB by remember { mutableStateOf("21.565") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                "Side-by-Side Beamline Comparison",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Compare peak intensity, ponderomotive energy, Keldysh parameter, HHG cutoff, and beam caustic parameters between two laser setups.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = nameB.contains("800"),
                    onClick = {
                        nameB = "Ti:Sa 800nm"
                        wlB = "800"; tauB = "30"; intB = "2.0e14"; waistB = "58.87"; ipB = "15.760"
                    },
                    label = { Text("Ti:Sa 800nm") }
                )
                FilterChip(
                    selected = nameB.contains("1030"),
                    onClick = {
                        nameB = "Yb 1030nm"
                        wlB = "1030"; tauB = "25"; intB = "4.0e14"; waistB = "50.0"; ipB = "21.565"
                    },
                    label = { Text("Yb 1030nm") }
                )
                FilterChip(
                    selected = nameB.contains("1800"),
                    onClick = {
                        nameB = "Mid-IR 1800nm"
                        wlB = "1800"; tauB = "18"; intB = "3.5e14"; waistB = "45.0"; ipB = "24.587"
                    },
                    label = { Text("Mid-IR 1800nm") }
                )
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Configuration Parameters", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = nameA, onValueChange = { nameA = it },
                            label = { Text("Setup A Name") }, singleLine = true, modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = nameB, onValueChange = { nameB = it },
                            label = { Text("Setup B Name") }, singleLine = true, modifier = Modifier.weight(1f)
                        )
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = wlA, onValueChange = { wlA = it }, label = { Text("A λ₀ (nm)") }, singleLine = true, modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = wlB, onValueChange = { wlB = it }, label = { Text("B λ₀ (nm)") }, singleLine = true, modifier = Modifier.weight(1f)
                        )
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = tauA, onValueChange = { tauA = it }, label = { Text("A τ₀ (fs)") }, singleLine = true, modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = tauB, onValueChange = { tauB = it }, label = { Text("B τ₀ (fs)") }, singleLine = true, modifier = Modifier.weight(1f)
                        )
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = intA, onValueChange = { intA = it }, label = { Text("A I₀ (W/cm²)") }, singleLine = true, modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = intB, onValueChange = { intB = it }, label = { Text("B I₀ (W/cm²)") }, singleLine = true, modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            val wA = wlA.toDoubleOrNull(); val tA = tauA.toDoubleOrNull(); val iA = intA.toDoubleOrNull(); val iIpA = ipA.toDoubleOrNull()
            val wB = wlB.toDoubleOrNull(); val tB = tauB.toDoubleOrNull(); val iB = intB.toDoubleOrNull(); val iIpB = ipB.toDoubleOrNull()

            if (wA != null && tA != null && iA != null && iIpA != null &&
                wB != null && tB != null && iB != null && iIpB != null) {

                val upA = StrongFieldPhysics.ponderomotiveEnergyEv(iA, wA)
                val gammaA = StrongFieldPhysics.keldysh(iA, wA, iIpA)
                val cutoffA = iIpA + 3.17 * upA
                val tOptA = StrongFieldPhysics.opticalPeriodFs(wA)
                val e0A = StrongFieldPhysics.fieldVm(iA)

                val upB = StrongFieldPhysics.ponderomotiveEnergyEv(iB, wB)
                val gammaB = StrongFieldPhysics.keldysh(iB, wB, iIpB)
                val cutoffB = iIpB + 3.17 * upB
                val tOptB = StrongFieldPhysics.opticalPeriodFs(wB)
                val e0B = StrongFieldPhysics.fieldVm(iB)

                Text("Comparison Matrix", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Parameter", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.2f))
                            Text("Setup A", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Text("Setup B", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Text("Ratio (B/A)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.9f))
                        }
                        HorizontalDivider()

                        ComparisonMetricRow("Wavelength λ₀", "${wA.toInt()} nm", "${wB.toInt()} nm", ratioString(wB / wA))
                        ComparisonMetricRow("Pulse duration τ₀", "${tA.toInt()} fs", "${tB.toInt()} fs", ratioString(tB / tA))
                        ComparisonMetricRow("Optical period T_opt", "${format(tOptA, 2)} fs", "${format(tOptB, 2)} fs", ratioString(tOptB / tOptA))
                        ComparisonMetricRow("Peak intensity I₀", sci(iA), sci(iB), ratioString(iB / iA))
                        ComparisonMetricRow("Peak E-field E₀", "${sci(e0A)} V/m", "${sci(e0B)} V/m", ratioString(e0B / e0A))
                        ComparisonMetricRow("Ponderomotive Up", "${format(upA, 2)} eV", "${format(upB, 2)} eV", ratioString(upB / upA))
                        ComparisonMetricRow("Keldysh γ", format(gammaA, 2), format(gammaB, 2), ratioString(gammaB / gammaA))
                        ComparisonMetricRow("HHG Cutoff", "${format(cutoffA, 1)} eV", "${format(cutoffB, 1)} eV", ratioString(cutoffB / cutoffA))
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            sessionState.syncLaserParametersGlobally(wlA, tauA, intA)
                            Toast.makeText(context, "Loaded Setup A into active session", Toast.LENGTH_SHORT).show()
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Apply Setup A")
                    }
                    Button(
                        onClick = {
                            sessionState.syncLaserParametersGlobally(wlB, tauB, intB)
                            Toast.makeText(context, "Loaded Setup B into active session", Toast.LENGTH_SHORT).show()
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Apply Setup B")
                    }
                }
            }
        }
    }
}

@Composable
fun GlobalLaserStatusBar(
    sessionState: AttoCalcSessionState,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Surface(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f),
        tonalElevation = 2.dp
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Badge(containerColor = MaterialTheme.colorScheme.primary) {
                        Text("λ: ${sessionState.sfWavelength} nm", color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelSmall)
                    }
                    Badge(containerColor = MaterialTheme.colorScheme.secondary) {
                        Text("τ: ${sessionState.sfPulseDuration} fs", color = MaterialTheme.colorScheme.onSecondary, style = MaterialTheme.typography.labelSmall)
                    }
                    Badge(containerColor = MaterialTheme.colorScheme.tertiary) {
                        Text("I: ${sessionState.sfIntensity} W/cm²", color = MaterialTheme.colorScheme.onTertiary, style = MaterialTheme.typography.labelSmall)
                    }
                }
                TextButton(onClick = { expanded = !expanded }) {
                    Text(if (expanded) "Hide" else "Sync", style = MaterialTheme.typography.labelSmall)
                }
            }
            if (expanded) {
                Spacer(Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Global lab sync active across all calculators", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = {
                        sessionState.syncLaserParametersGlobally(
                            wavelengthNm = sessionState.sfWavelength,
                            pulseDurationFs = sessionState.sfPulseDuration,
                            intensityWcm2 = sessionState.sfIntensity
                        )
                    }) {
                        Text("Push to All Tabs", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun ComparisonMetricRow(param: String, valA: String, valB: String, ratio: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(param, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1.2f))
        Text(valA, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Text(valB, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Surface(
            shape = MaterialTheme.shapes.extraSmall,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.weight(0.9f)
        ) {
            Text(
                ratio,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }
    }
}

private fun ratioString(ratio: Double): String {
    if (!ratio.isFinite() || ratio <= 0.0) return "-"
    return String.format(java.util.Locale.US, "%.2fx", ratio)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageCustomSpeciesBottomSheet(
    sessionState: AttoCalcSessionState,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }

    var gasName by remember { mutableStateOf("") }
    var gasIp by remember { mutableStateOf("") }
    var gasCrossSection by remember { mutableStateOf("22.0") }

    var matName by remember { mutableStateOf("") }
    var matB1 by remember { mutableStateOf("") }
    var matC1 by remember { mutableStateOf("") }
    var matB2 by remember { mutableStateOf("") }
    var matC2 by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                "Manage Custom Gases & Optical Materials",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Add custom species or Sellmeier materials to use across Strong Field, HHG Phase Matching, and Dispersion calculators.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }) {
                    Text("Custom Gases (${sessionState.customGases.size})", modifier = Modifier.padding(12.dp))
                }
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }) {
                    Text("Custom Materials (${sessionState.customMaterials.size})", modifier = Modifier.padding(12.dp))
                }
            }

            if (selectedTab == 0) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Add Custom Gas / Target Species", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = gasName, onValueChange = { gasName = it },
                                label = { Text("Species Name (e.g. SF₆)") }, singleLine = true, modifier = Modifier.weight(1.2f)
                            )
                            OutlinedTextField(
                                value = gasIp, onValueChange = { gasIp = it },
                                label = { Text("Ip (eV)") }, singleLine = true, modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = gasCrossSection, onValueChange = { gasCrossSection = it },
                                label = { Text("HHG Cross-Section (Mb)") }, singleLine = true, modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            FilledTonalButton(onClick = {
                                val ip = gasIp.toDoubleOrNull()
                                if (gasName.isNotBlank() && ip != null && ip > 0) {
                                    sessionState.addCustomGas(
                                        name = gasName,
                                        ipEv = ip,
                                        crossSectionMb = gasCrossSection.toDoubleOrNull() ?: 22.0
                                    )
                                    gasName = ""; gasIp = ""
                                    Toast.makeText(context, "Added custom gas target", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Please enter valid species name and Ip", Toast.LENGTH_SHORT).show()
                                }
                            }) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Text("Add Gas")
                            }
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(sessionState.customGases, key = { it.id }) { g ->
                        ElevatedCard(Modifier.fillMaxWidth()) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(g.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("Ip = ${g.ipEv} eV • σ = ${g.absCrossSectionMb} Mb", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { sessionState.deleteCustomGas(g.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete ${g.name}")
                                }
                            }
                        }
                    }
                }
            } else {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Add Custom Sellmeier Material", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = matName, onValueChange = { matName = it },
                            label = { Text("Material Name (e.g. Custom Glass)") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(value = matB1, onValueChange = { matB1 = it }, label = { Text("B₁") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = matC1, onValueChange = { matC1 = it }, label = { Text("C₁ (μm²)") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(value = matB2, onValueChange = { matB2 = it }, label = { Text("B₂") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = matC2, onValueChange = { matC2 = it }, label = { Text("C₂ (μm²)") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        FilledTonalButton(
                            onClick = {
                                val b1V = matB1.toDoubleOrNull() ?: 0.0
                                val c1V = matC1.toDoubleOrNull() ?: 0.0
                                val b2V = matB2.toDoubleOrNull() ?: 0.0
                                val c2V = matC2.toDoubleOrNull() ?: 0.0
                                if (matName.isNotBlank() && (b1V != 0.0 || b2V != 0.0)) {
                                    sessionState.addCustomMaterial(matName, b1V, c1V, b2V, c2V, 0.0, 0.0)
                                    matName = ""; matB1 = ""; matC1 = ""; matB2 = ""; matC2 = ""
                                    Toast.makeText(context, "Added custom optical material", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Please enter valid material name & B coefficients", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Text("Add Material")
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(sessionState.customMaterials, key = { it.id }) { m ->
                        ElevatedCard(Modifier.fillMaxWidth()) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(m.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("B₁=${m.b1}, C₁=${m.c1}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { sessionState.deleteCustomMaterial(m.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete ${m.name}")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AllToolsDashboard(
    tabs: List<CalculatorTabInfo>,
    onSelectTab: (CalculatorTabInfo) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        CalculatorToolCards(
            tabs = tabs,
            selectedTab = null,
            onSelectTab = onSelectTab,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun CalculatorToolCards(
    tabs: List<CalculatorTabInfo>,
    selectedTab: CalculatorTabInfo?,
    onSelectTab: (CalculatorTabInfo) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .then(modifier)
    ) {
        val spacing = 8.dp
        val minimumCardWidth = 144.dp
        val columns = ((maxWidth + spacing) / (minimumCardWidth + spacing))
            .toInt()
            .coerceAtLeast(1)
        val rows = tabs.chunked(columns)
        val cardHeight = (maxHeight - spacing * (rows.size - 1)).coerceAtLeast(0.dp) / rows.size
        val compactCards = cardHeight < 76.dp

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(spacing)
        ) {
            rows.forEach { rowTabs ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(cardHeight),
                    horizontalArrangement = Arrangement.spacedBy(spacing)
                ) {
                    rowTabs.forEach { tab ->
                        val colors = if (tab == selectedTab) {
                            CardDefaults.elevatedCardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        } else {
                            CardDefaults.elevatedCardColors()
                        }
                        ElevatedCard(
                            onClick = { onSelectTab(tab) },
                            colors = colors,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            Column(
                                Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 8.dp, vertical = if (compactCards) 5.dp else 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    tab.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontSize = if (compactCards) 13.sp else 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    tab.subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontSize = if (compactCards) 11.sp else 12.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = if (compactCards) 2 else 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    repeat(columns - rowTabs.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
