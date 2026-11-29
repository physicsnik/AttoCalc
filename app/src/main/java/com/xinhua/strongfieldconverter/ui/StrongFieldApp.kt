package com.xinhua.strongfieldconverter.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.xinhua.strongfieldconverter.ui.components.AdBannerBar
import com.xinhua.strongfieldconverter.ui.tabs.*

@Composable
fun StrongFieldApp() {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val row1 = listOf("Strong Field", "Dispersion", "TransLimit", "Pump-Probe")
    val row2 = listOf("Beam&Focus", "AttoScience", "B-Integral", "UnitConvt")

    Column(Modifier.fillMaxSize()) {
        AdBannerBar()
        Scaffold { padding ->
            Column(
                Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            row1.forEachIndexed { index, title ->
                                ElevatedFilterChip(
                                    selected = selectedTab == index,
                                    onClick = { selectedTab = index },
                                    label = {
                                        Text(
                                            title,
                                            maxLines = 1,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(28.dp)
                                )
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            row2.forEachIndexed { index, title ->
                                val actualIndex = index + 4
                                ElevatedFilterChip(
                                    selected = selectedTab == actualIndex,
                                    onClick = { selectedTab = actualIndex },
                                    label = {
                                        Text(
                                            title,
                                            maxLines = 1,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selectedTab == actualIndex) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(28.dp)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider()

                Box(Modifier.fillMaxSize()) {
                    when (selectedTab) {
                        0 -> StrongFieldTab()
                        1 -> DispersionTab()
                        2 -> TransformLimitTab()
                        3 -> PumpProbeTab()
                        4 -> BeamFocusTab()
                        5 -> AttosecondScienceTab()
                        6 -> BIntegralTab()
                        7 -> UnitConverterTab()
                    }
                }
            }
        }
    }
}
