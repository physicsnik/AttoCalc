package com.xx.attocalc.ui.components

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.graphics.vector.ImageVector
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
    val icon: ImageVector,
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

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        tab.icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(if (compactCards) 16.dp else 18.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        tab.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontSize = if (compactCards) 13.sp else 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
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
