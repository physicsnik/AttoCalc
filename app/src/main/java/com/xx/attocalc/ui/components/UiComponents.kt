package com.xx.attocalc.ui.components

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

data class Preset(val name: String, val ipEv: Double)

val presets = listOf(
    Preset("Custom", Double.NaN),
    Preset("He", 24.587),
    Preset("Ne", 21.565),
    Preset("Ar", 15.760),
    Preset("Kr", 14.000),
    Preset("Xe", 12.130),
    Preset("H₂", 15.426),
    Preset("N₂", 15.581),
    Preset("O₂", 12.070),
    Preset("H₂O", 12.621),
    Preset("CO₂", 13.778)
)

data class LaserPreset(val label: String, val wavelengthNm: String)

val laserPresets = listOf(
    LaserPreset("400 nm (SHG)", "400"),
    LaserPreset("800 nm (Ti:Sa)", "800"),
    LaserPreset("1030 nm (Yb)", "1030"),
    LaserPreset("1550 nm (Er)", "1550"),
    LaserPreset("1800 nm (MIR)", "1800"),
    LaserPreset("2000 nm (Ho)", "2000"),
    LaserPreset("3900 nm (Mid-IR)", "3900")
)

@Composable
fun LaserPresetRow(
    currentWavelength: String,
    onSelectWavelength: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Quick Wavelength Presets:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            laserPresets.forEach { preset ->
                FilterChip(
                    selected = currentWavelength == preset.wavelengthNm,
                    onClick = { onSelectWavelength(preset.wavelengthNm) },
                    label = { Text(preset.label, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
    }
}

@Composable
fun NumberField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    suffix: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            label = { Text(label) },
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        Text(suffix, modifier = Modifier.width(62.dp))
    }
}

@Composable
fun ResultsCard(
    title: String,
    rows: List<Pair<String, String>>,
    modifier: Modifier = Modifier,
) {
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current

    ElevatedCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = {
                            val textToCopy = buildString {
                                appendLine("**$title**")
                                rows.forEach { (name, value) ->
                                    appendLine("- $name: $value")
                                }
                            }
                            clipboardManager.setText(AnnotatedString(textToCopy))
                            Toast.makeText(context, "Results copied to clipboard", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copy Results",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            val textToShare = buildString {
                                appendLine(title)
                                rows.forEach { (name, value) ->
                                    appendLine("$name: $value")
                                }
                            }
                            val sendIntent = Intent().apply {
                                action = Intent.ACTION_SEND
                                putExtra(Intent.EXTRA_TEXT, textToShare)
                                type = "text/plain"
                            }
                            val shareIntent = Intent.createChooser(sendIntent, "Share Results")
                            context.startActivity(shareIntent)
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share Results",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            rows.forEach { (name, value) ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(name, modifier = Modifier.weight(1f))
                    Text(value, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun FormulaCard(
    formulas: List<Pair<String, String>>,
    modifier: Modifier = Modifier,
    title: String = "Physics Reference & Formulas"
) {
    var expanded by remember { mutableStateOf(false) }

    OutlinedCard(
        onClick = { expanded = !expanded },
        modifier = modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand"
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    Modifier.padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HorizontalDivider()
                    formulas.forEach { (label, formula) ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, modifier = Modifier.weight(0.4f))
                            Text(formula, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(0.6f))
                        }
                    }
                }
            }
        }
    }
}

fun format(value: Double, digits: Int): String = String.format(Locale.US, "%.${digits}f", value)
fun sci(value: Double): String = String.format(Locale.US, "%.4e", value)

@Composable
fun AdBannerBar() {
    val context = LocalContext.current
    var isAdInitialized by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            try {
                MobileAds.initialize(context.applicationContext) {}
                withContext(Dispatchers.Main) {
                    isAdInitialized = true
                }
            } catch (_: Throwable) {
                // Ignore initialization failures gracefully
            }
        }
    }

    if (isAdInitialized) {
        AndroidView(
            modifier = Modifier.fillMaxWidth(),
            factory = { ctx ->
                try {
                    AdView(ctx).apply {
                        val displayMetrics = ctx.resources.displayMetrics
                        val density = if (displayMetrics.density > 0f) displayMetrics.density else 1.0f
                        val adWidth = (displayMetrics.widthPixels / density).toInt().coerceAtLeast(320)
                        setAdSize(AdSize(adWidth, 50))
                        adUnitId = "ca-app-pub-3940256099942544/6300978111"
                        post {
                            try {
                                loadAd(AdRequest.Builder().build())
                            } catch (_: Throwable) {
                            }
                        }
                    }
                } catch (_: Throwable) {
                    android.view.View(ctx)
                }
            }
        )
    }
}
