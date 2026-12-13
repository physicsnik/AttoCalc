package com.xx.attocalc.ui.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.xx.attocalc.physics.StrongFieldPhysics
import com.xx.attocalc.ui.components.FormulaCard
import com.xx.attocalc.ui.components.NumberField
import com.xx.attocalc.ui.components.ResultsCard
import com.xx.attocalc.ui.components.format

@Composable
fun OpticalCycleTab() {
    var wavelengthInput by rememberSaveable { mutableStateOf("800") }
    var durationInput by rememberSaveable { mutableStateOf("5") }
    var cyclesInput by rememberSaveable { mutableStateOf("2") }
    var inputMode by rememberSaveable { mutableStateOf(0) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Optical Cycle Calculator", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Text("Convert wavelength, optical period, pulse duration, and optical cycles.")
        NumberField("Wavelength", wavelengthInput, { wavelengthInput = it }, "nm")

        SingleChoiceSegmentedButtonRow {
            SegmentedButton(
                selected = inputMode == 0,
                onClick = { inputMode = 0 },
                shape = SegmentedButtonDefaults.itemShape(0, 2)
            ) {
                Text("Duration → Cycles")
            }
            SegmentedButton(
                selected = inputMode == 1,
                onClick = { inputMode = 1 },
                shape = SegmentedButtonDefaults.itemShape(1, 2)
            ) {
                Text("Cycles → Duration")
            }
        }

        val wavelengthNm = wavelengthInput.toDoubleOrNull()
        if (inputMode == 0) {
            NumberField("Pulse duration (intensity FWHM)", durationInput, { durationInput = it }, "fs")
        } else {
            NumberField("Optical cycles", cyclesInput, { cyclesInput = it }, "cycles")
        }

        if (wavelengthNm != null && wavelengthNm.isFinite() && wavelengthNm > 0) {
            val periodFs = StrongFieldPhysics.opticalPeriodFs(wavelengthNm)
            val frequencyThz = 1_000.0 / periodFs
            val inputValue = (if (inputMode == 0) durationInput else cyclesInput).toDoubleOrNull()
            if (inputValue != null && inputValue.isFinite() && inputValue > 0) {
                val durationFs = if (inputMode == 0) inputValue else inputValue * periodFs
                val opticalCycles = if (inputMode == 0) inputValue / periodFs else inputValue
                ResultsCard(
                    title = "Optical Timing Results",
                    rows = listOf(
                        "Wavelength" to "${format(wavelengthNm, 3)} nm",
                        "Optical period" to "${format(periodFs, 4)} fs",
                        "Frequency" to "${format(frequencyThz, 4)} THz",
                        "Pulse duration" to "${format(durationFs, 4)} fs",
                        "Cycles within intensity FWHM" to format(opticalCycles, 4)
                    )
                )
                Text(
                    "Cycle count is the intensity-FWHM duration divided by one optical period; it is not the number of full cycles across the pulse tails.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    "Enter a finite, positive ${if (inputMode == 0) "pulse duration" else "cycle count"}.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        } else {
            Text(
                "Enter a finite, positive wavelength.",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }

        FormulaCard(
            formulas = listOf(
                "Optical period" to "T = λ / c",
                "Optical frequency" to "ν = c / λ",
                "Number of cycles" to "N = τ / T",
                "Pulse duration" to "τ = N · T"
            )
        )
    }
}
