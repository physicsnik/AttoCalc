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
import com.xx.attocalc.ui.components.NumberField
import com.xx.attocalc.ui.components.ResultsCard
import com.xx.attocalc.ui.components.format

@Composable
fun PumpProbeTab() {
    var isRetroreflector by rememberSaveable { mutableStateOf(true) }
    var timeDelayInput by rememberSaveable { mutableStateOf("100") }
    var stageDisplacementInput by rememberSaveable { mutableStateOf("15") }
    var timingInputModeIndex by rememberSaveable { mutableIntStateOf(0) }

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
        Text("Pump-Probe Timing & Delay Stage", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Text("Convert translation stage displacement to time delay and optical path change.")

        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SegmentedButton(selected = isRetroreflector, onClick = { isRetroreflector = true }, shape = SegmentedButtonDefaults.itemShape(0, 2), colors = neutralSegmentColors) {
                Text("Retroreflector (2-Pass)", fontWeight = FontWeight.Medium)
            }
            SegmentedButton(selected = !isRetroreflector, onClick = { isRetroreflector = false }, shape = SegmentedButtonDefaults.itemShape(1, 2), colors = neutralSegmentColors) {
                Text("Single Pass (1-Pass)", fontWeight = FontWeight.Medium)
            }
        }

        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SegmentedButton(selected = timingInputModeIndex == 0, onClick = { timingInputModeIndex = 0 }, shape = SegmentedButtonDefaults.itemShape(0, 2), colors = neutralSegmentColors) {
                Text("Time Delay → Stage", fontWeight = FontWeight.Medium)
            }
            SegmentedButton(selected = timingInputModeIndex == 1, onClick = { timingInputModeIndex = 1 }, shape = SegmentedButtonDefaults.itemShape(1, 2), colors = neutralSegmentColors) {
                Text("Stage → Time Delay", fontWeight = FontWeight.Medium)
            }
        }

        if (timingInputModeIndex == 0) {
            NumberField("Time delay Δt", timeDelayInput, { timeDelayInput = it }, "fs")
            val dt = timeDelayInput.toDoubleOrNull()
            if (dt != null && dt > 0) {
                val res = StrongFieldPhysics.calculatePumpProbeFromDelay(dt, isRetroreflector)
                ResultsCard(
                    title = "Delay Stage Results",
                    rows = listOf(
                        "Time delay Δt" to "${format(res.timeDelayFs, 2)} fs (${format(res.timeDelayPs, 4)} ps)",
                        "Optical path displacement ΔL" to "${format(res.opticalPathDisplacementUm, 3)} µm",
                        "Stage displacement Δx" to "${format(res.stageDisplacementUm, 3)} µm (${format(res.stageDisplacementMm, 5)} mm)",
                        "Pass count N" to "${res.passes} pass(es)"
                    )
                )
            }
        } else {
            NumberField("Stage displacement Δx", stageDisplacementInput, { stageDisplacementInput = it }, "µm")
            val dx = stageDisplacementInput.toDoubleOrNull()
            if (dx != null && dx > 0) {
                val res = StrongFieldPhysics.calculatePumpProbeFromStageDisplacement(dx, isRetroreflector)
                ResultsCard(
                    title = "Delay Stage Results",
                    rows = listOf(
                        "Time delay Δt" to "${format(res.timeDelayFs, 2)} fs (${format(res.timeDelayPs, 4)} ps)",
                        "Optical path displacement ΔL" to "${format(res.opticalPathDisplacementUm, 3)} µm",
                        "Stage displacement Δx" to "${format(res.stageDisplacementUm, 3)} µm (${format(res.stageDisplacementMm, 5)} mm)",
                        "Pass count N" to "${res.passes} pass(es)"
                    )
                )
            }
        }
        HorizontalDivider()

        FormulaCard(
            formulas = listOf(
                "Time delay Δt" to "N · Δx / c",
                "Optical path change ΔL" to "N · Δx",
                "Retroreflector pass count" to "N = 2",
                "Single pass count" to "N = 1",
                "Conversion rule" to "1 µm stage (N=2) = 6.671 fs"
            )
        )
    }
}
