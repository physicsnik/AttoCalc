package com.xx.attocalc.ui.tabs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.xx.attocalc.physics.StrongFieldPhysics
import com.xx.attocalc.ui.components.FormulaCard
import com.xx.attocalc.ui.components.ResultsCard
import com.xx.attocalc.ui.components.format
import com.xx.attocalc.ui.components.sci

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnitConverterTab() {
    val categories = listOf(
        "Energy", "Intensity", "Electric Field", "Time", "Length",
        "Fluence", "Average Power", "Repetition Rate", "Peak Power"
    )
    var selectedCategory by rememberSaveable { mutableIntStateOf(0) }
    var inputValue by rememberSaveable { mutableStateOf("1.0") }

    val categoryUnits = when (selectedCategory) {
        0 -> listOf("eV", "Hartree (a.u.)", "Joules (J)", "Wavelength (nm)", "Wavenumber (cm⁻¹)", "Frequency (THz)", "Temperature (K)")
        1 -> listOf("W/cm²", "W/m²", "Atomic Units (a.u.)")
        2 -> listOf("V/m", "V/cm", "MV/cm", "Atomic Units (a.u.)")
        3 -> listOf("Attoseconds (as)", "Femtoseconds (fs)", "Picoseconds (ps)", "Atomic Units (a.u.)")
        4 -> listOf("Nanometers (nm)", "Micrometers (µm)", "Ångströms (Å)", "Bohr radius a₀ (a.u.)")
        5 -> listOf("J/cm²", "J/m²", "mJ/cm²")
        6, 8 -> listOf("W", "mW", "kW", "MW", "GW")
        else -> listOf("Hz", "kHz", "MHz", "GHz")
    }

    var selectedUnitIndex by rememberSaveable(selectedCategory) { mutableIntStateOf(0) }
    var unitDropdownExpanded by remember { mutableStateOf(false) }

    val numVal = inputValue.toDoubleOrNull()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("AMO atomic & SI unit converter", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            categories.forEachIndexed { index, cat ->
                FilterChip(
                    selected = selectedCategory == index,
                    onClick = {
                        selectedCategory = index
                        selectedUnitIndex = 0
                    },
                    label = { Text(cat, style = MaterialTheme.typography.bodySmall) }
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = inputValue, onValueChange = { inputValue = it }, label = { Text("Input Value") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                singleLine = true, modifier = Modifier.weight(1f)
            )

            ExposedDropdownMenuBox(
                expanded = unitDropdownExpanded,
                onExpandedChange = { unitDropdownExpanded = !unitDropdownExpanded },
                modifier = Modifier.weight(1f)
            ) {
                OutlinedTextField(
                    value = categoryUnits.getOrElse(selectedUnitIndex) { "" }, onValueChange = {}, readOnly = true,
                    label = { Text("Source Unit") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(unitDropdownExpanded) },
                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = unitDropdownExpanded, onDismissRequest = { unitDropdownExpanded = false }) {
                    categoryUnits.forEachIndexed { idx, u ->
                        DropdownMenuItem(text = { Text(u) }, onClick = {
                            selectedUnitIndex = idx
                            unitDropdownExpanded = false
                        })
                    }
                }
            }
        }

        if (numVal == null || !numVal.isFinite() || numVal <= 0.0) {
            Text("Enter a finite, positive number to convert.", color = MaterialTheme.colorScheme.error)
        } else {
            val conversions = calculateConversions(selectedCategory, numVal, selectedUnitIndex)
            ResultsCard(
                title = "Converted Units",
                rows = conversions
            )
        }

        HorizontalDivider()

        FormulaCard(
            formulas = listOf(
                "1 Hartree (a.u.)" to "27.2114 eV",
                "1 a.u. Electric Field" to "5.1422×10¹¹ V/m",
                "1 a.u. Intensity" to "3.5094×10¹⁶ W/cm²",
                "1 a.u. Time" to "24.1888 as",
                "1 Bohr radius a₀" to "0.52918 Å"
            )
        )
    }
}

private fun calculateConversions(categoryIndex: Int, valIn: Double, unitIdx: Int): List<Pair<String, String>> {
    return when (categoryIndex) {
        0 -> { // Energy
            val ev = when (unitIdx) {
                0 -> valIn
                1 -> valIn * StrongFieldPhysics.HARTREE_EV
                2 -> valIn / StrongFieldPhysics.EV_TO_J
                3 -> StrongFieldPhysics.HC_EV_NM / valIn
                4 -> valIn / StrongFieldPhysics.EV_TO_WAVENUMBER_CM
                5 -> (valIn * 1e12) * StrongFieldPhysics.PLANCK_EV_S
                else -> valIn / StrongFieldPhysics.EV_TO_KELVIN
            }
            val hz = StrongFieldPhysics.frequencyHzFromEv(ev)
            val thz = hz / 1e12
            val opticalCycleFs = if (thz > 0.0) 1000.0 / thz else 0.0
            listOf(
                "eV" to format(ev, 5),
                "Hartree (a.u.)" to format(ev / StrongFieldPhysics.HARTREE_EV, 6),
                "Joules (J)" to sci(ev * StrongFieldPhysics.EV_TO_J),
                "Wavelength (nm)" to format(StrongFieldPhysics.HC_EV_NM / ev, 4),
                "Wavenumber (cm⁻¹)" to format(ev * StrongFieldPhysics.EV_TO_WAVENUMBER_CM, 2),
                "Frequency (THz)" to sci(thz),
                "Optical cycle (fs)" to format(opticalCycleFs, 4),
                "Temperature (K)" to format(ev * StrongFieldPhysics.EV_TO_KELVIN, 2)
            )
        }
        1 -> { // Intensity
            val wCm2 = when (unitIdx) {
                0 -> valIn
                1 -> valIn / 1e4
                else -> valIn * StrongFieldPhysics.INTENSITY_PER_AU_W_CM2
            }
            listOf(
                "W/cm²" to sci(wCm2),
                "W/m²" to sci(wCm2 * 1e4),
                "Atomic Units (a.u.)" to format(wCm2 / StrongFieldPhysics.INTENSITY_PER_AU_W_CM2, 6)
            )
        }
        2 -> { // Electric Field
            val vm = when (unitIdx) {
                0 -> valIn
                1 -> valIn * 100.0
                2 -> valIn * 1e8
                else -> valIn * StrongFieldPhysics.AU_FIELD_VM
            }
            listOf(
                "V/m" to sci(vm),
                "V/cm" to sci(vm / 100.0),
                "MV/cm" to sci(vm / 1e8),
                "Atomic Units (a.u.)" to format(vm / StrongFieldPhysics.AU_FIELD_VM, 6)
            )
        }
        3 -> { // Time
            val fs = when (unitIdx) {
                0 -> valIn / 1000.0
                1 -> valIn
                2 -> valIn * 1000.0
                else -> (valIn * StrongFieldPhysics.AU_TIME_S) * 1e15
            }
            listOf(
                "Attoseconds (as)" to format(fs * 1000.0, 3),
                "Femtoseconds (fs)" to format(fs, 5),
                "Picoseconds (ps)" to format(fs / 1000.0, 6),
                "Atomic Units (a.u.)" to format((fs * 1e-15) / StrongFieldPhysics.AU_TIME_S, 4)
            )
        }
        4 -> { // Length
            val nm = when (unitIdx) {
                0 -> valIn
                1 -> valIn * 1000.0
                2 -> valIn / 10.0
                else -> (valIn * StrongFieldPhysics.BOHR_RADIUS_ANGSTROM) / 10.0
            }
            listOf(
                "Nanometers (nm)" to format(nm, 5),
                "Micrometers (µm)" to format(nm / 1000.0, 6),
                "Ångströms (Å)" to format(nm * 10.0, 5),
                "Bohr radius a₀ (a.u.)" to format((nm * 10.0) / StrongFieldPhysics.BOHR_RADIUS_ANGSTROM, 5)
            )
        }
        5 -> { // Fluence
            val joulesPerCm2 = when (unitIdx) {
                0 -> valIn
                1 -> valIn / 1e4
                else -> valIn / 1e3
            }
            listOf(
                "J/cm²" to format(joulesPerCm2, 6),
                "J/m²" to format(joulesPerCm2 * 1e4, 5),
                "mJ/cm²" to format(joulesPerCm2 * 1e3, 5)
            )
        }
        6, 8 -> { // Average and peak power share SI units
            val watts = when (unitIdx) {
                0 -> valIn
                1 -> valIn / 1e3
                2 -> valIn * 1e3
                3 -> valIn * 1e6
                else -> valIn * 1e9
            }
            listOf(
                "W" to sci(watts),
                "mW" to sci(watts * 1e3),
                "kW" to sci(watts / 1e3),
                "MW" to sci(watts / 1e6),
                "GW" to sci(watts / 1e9)
            )
        }
        else -> { // Repetition rate
            val hertz = when (unitIdx) {
                0 -> valIn
                1 -> valIn * 1e3
                2 -> valIn * 1e6
                else -> valIn * 1e9
            }
            listOf(
                "Hz" to sci(hertz),
                "kHz" to sci(hertz / 1e3),
                "MHz" to sci(hertz / 1e6),
                "GHz" to sci(hertz / 1e9)
            )
        }
    }
}
