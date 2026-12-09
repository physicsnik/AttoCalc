package com.xx.attocalc.ui

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.xx.attocalc.R
import com.xx.attocalc.ui.components.AdBannerBar
import com.xx.attocalc.ui.tabs.*
import com.xx.attocalc.ui.theme.AppThemeMode
import com.xx.attocalc.ui.theme.StrongFieldTheme

private const val PREFERENCES_NAME = "attocalc_preferences"
private const val KEY_ONBOARDING_COMPLETE = "onboarding_complete"
private const val KEY_THEME_MODE = "theme_mode"
private const val KEY_CONFIRM_EXIT = "confirm_exit"
private const val KEY_FONT_SCALE = "font_scale"

private data class CalculatorTab(val title: String, val contentDescription: String)

@Composable
fun StrongFieldApp(onExitConfirmed: () -> Unit) {
    val context = LocalContext.current
    val preferences = remember(context) {
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    }

    var onboardingComplete by remember {
        mutableStateOf(preferences.getBoolean(KEY_ONBOARDING_COMPLETE, false))
    }
    var themeMode by remember {
        mutableStateOf(AppThemeMode.fromPreference(preferences.getString(KEY_THEME_MODE, null)))
    }
    var confirmExit by remember {
        mutableStateOf(preferences.getBoolean(KEY_CONFIRM_EXIT, true))
    }
    var fontScale by remember {
        mutableFloatStateOf(preferences.getFloat(KEY_FONT_SCALE, 1f).coerceIn(0.85f, 1.35f))
    }

    StrongFieldTheme(themeMode) {
        val density = LocalDensity.current
        CompositionLocalProvider(
            LocalDensity provides Density(density.density, density.fontScale * fontScale)
        ) {
            if (!onboardingComplete) {
                OnboardingScreen(
                    onFinish = {
                        preferences.edit().putBoolean(KEY_ONBOARDING_COMPLETE, true).apply()
                        onboardingComplete = true
                    }
                )
            } else {
                CalculatorHome(
                    themeMode = themeMode,
                    onThemeModeChange = { mode ->
                        preferences.edit().putString(KEY_THEME_MODE, mode.preferenceValue).apply()
                        themeMode = mode
                    },
                    confirmExit = confirmExit,
                    onConfirmExitChange = { enabled ->
                        preferences.edit().putBoolean(KEY_CONFIRM_EXIT, enabled).apply()
                        confirmExit = enabled
                    },
                    fontScale = fontScale,
                    onFontScaleChange = { scale ->
                        val boundedScale = scale.coerceIn(0.85f, 1.35f)
                        preferences.edit().putFloat(KEY_FONT_SCALE, boundedScale).apply()
                        fontScale = boundedScale
                    },
                    onReplayOnboarding = {
                        preferences.edit().putBoolean(KEY_ONBOARDING_COMPLETE, false).apply()
                        onboardingComplete = false
                    },
                    onExitConfirmed = onExitConfirmed
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalculatorHome(
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
    confirmExit: Boolean,
    onConfirmExitChange: (Boolean) -> Unit,
    fontScale: Float,
    onFontScaleChange: (Float) -> Unit,
    onReplayOnboarding: () -> Unit,
    onExitConfirmed: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showingSettings by rememberSaveable { mutableStateOf(false) }
    var showingExitConfirmation by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = showingSettings || confirmExit) {
        if (showingExitConfirmation) {
            showingExitConfirmation = false
        } else if (showingSettings) {
            showingSettings = false
        } else {
            showingExitConfirmation = true
        }
    }

    Column(Modifier.fillMaxSize()) {
        if (!showingSettings) AdBannerBar()
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            if (showingSettings) stringResource(R.string.settings_title)
                            else stringResource(R.string.app_name)
                        )
                    },
                    navigationIcon = {
                        if (showingSettings) {
                            IconButton(
                                onClick = { showingSettings = false },
                                modifier = Modifier.semantics {
                                    contentDescription = "Back to calculator"
                                }
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                            }
                        }
                    },
                    actions = {
                        if (!showingSettings) {
                            val (themeIcon, themeTint) = when (themeMode) {
                                AppThemeMode.SYSTEM -> Icons.Default.BrightnessAuto to MaterialTheme.colorScheme.onSurface
                                AppThemeMode.DARK -> Icons.Default.DarkMode to MaterialTheme.colorScheme.primary
                                AppThemeMode.LIGHT -> Icons.Default.WbSunny to MaterialTheme.colorScheme.tertiary
                            }
                            IconButton(
                                onClick = {
                                    val nextMode = when (themeMode) {
                                        AppThemeMode.SYSTEM -> AppThemeMode.DARK
                                        AppThemeMode.DARK -> AppThemeMode.LIGHT
                                        AppThemeMode.LIGHT -> AppThemeMode.SYSTEM
                                    }
                                    onThemeModeChange(nextMode)
                                    Toast.makeText(
                                        context,
                                        context.getString(
                                            R.string.theme_changed_message,
                                            context.getString(nextMode.labelResource)
                                        ),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                modifier = Modifier.semantics {
                                    contentDescription = context.getString(
                                        R.string.toggle_theme_mode_description,
                                        context.getString(themeMode.labelResource)
                                    )
                                }
                            ) {
                                Icon(
                                    imageVector = themeIcon,
                                    contentDescription = null,
                                    tint = themeTint
                                )
                            }
                            IconButton(
                                onClick = { showingSettings = true },
                                modifier = Modifier.semantics {
                                    contentDescription = "Open settings"
                                }
                            ) {
                                Icon(Icons.Default.Settings, contentDescription = null)
                            }
                        }
                    }
                )
            }
        ) { padding ->
            if (showingSettings) {
                SettingsScreen(
                    confirmExit = confirmExit,
                    onConfirmExitChange = onConfirmExitChange,
                    fontScale = fontScale,
                    onFontScaleChange = onFontScaleChange,
                    onReplayOnboarding = onReplayOnboarding,
                    modifier = Modifier.padding(padding)
                )
            } else {
                CalculatorContent(
                    selectedTab = selectedTab,
                    onTabSelected = { selectedTab = it },
                    modifier = Modifier.padding(padding)
                )
            }
        }
    }

    if (showingExitConfirmation) {
        AlertDialog(
            onDismissRequest = { showingExitConfirmation = false },
            title = { Text(stringResource(R.string.exit_confirmation_title)) },
            text = { Text(stringResource(R.string.exit_confirmation_message)) },
            confirmButton = {
                TextButton(onClick = onExitConfirmed) {
                    Text(stringResource(R.string.exit_button))
                }
            },
            dismissButton = {
                TextButton(onClick = { showingExitConfirmation = false }) {
                    Text(stringResource(R.string.cancel_button))
                }
            }
        )
    }
}

@Composable
private fun CalculatorContent(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = listOf(
        CalculatorTab("Strong Field", "Strong field calculator"),
        CalculatorTab("Dispersion", "Dispersion calculator"),
        CalculatorTab("Transform Limit", "Transform limit calculator"),
        CalculatorTab("Pump-Probe", "Pump-probe calculator"),
        CalculatorTab("Beam & Focus", "Beam and focus calculator"),
        CalculatorTab("Attosecond Science", "Attosecond science calculator"),
        CalculatorTab("B-Integral", "B-integral calculator"),
        CalculatorTab("Unit Converter", "Unit converter")
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            tabs.forEachIndexed { index, tab ->
                FilterChip(
                    selected = selectedTab == index,
                    onClick = { onTabSelected(index) },
                    label = { Text(tab.title, maxLines = 1) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .semantics {
                            contentDescription = tab.contentDescription
                            role = Role.Tab
                            selected = selectedTab == index
                        }
                )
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
