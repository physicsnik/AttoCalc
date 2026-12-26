package com.xx.attocalc.ui

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.xx.attocalc.R
import com.xx.attocalc.data.AttoCalcSessionState
import com.xx.attocalc.ui.components.AdBannerBar
import com.xx.attocalc.ui.components.AllToolsDashboard
import com.xx.attocalc.ui.components.AmoConstantsBottomSheet
import com.xx.attocalc.ui.components.CalculatorTabInfo
import com.xx.attocalc.ui.components.CompareBeamlinesBottomSheet
import com.xx.attocalc.ui.components.ExperimentPresetsBottomSheet
import com.xx.attocalc.ui.components.ManageCustomSpeciesBottomSheet
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import com.xx.attocalc.ui.tabs.*
import com.xx.attocalc.ui.theme.AppThemeMode
import com.xx.attocalc.ui.theme.StrongFieldTheme

private const val PREFERENCES_NAME = "attocalc_preferences"
private const val KEY_ONBOARDING_COMPLETE = "onboarding_complete"
private const val KEY_THEME_MODE = "theme_mode"
private const val KEY_CONFIRM_EXIT = "confirm_exit"
private const val KEY_FONT_SCALE = "font_scale"

@Composable
fun StrongFieldApp(onExitConfirmed: () -> Unit) {
    val context = LocalContext.current
    val preferences = remember(context) {
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    }
    val sessionState = remember(preferences) {
        AttoCalcSessionState(preferences)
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
                    sessionState = sessionState,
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
    sessionState: AttoCalcSessionState,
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
    var selectedTab by rememberSaveable { mutableStateOf<Int?>(null) }
    var selectedAttosecondSection by rememberSaveable { mutableIntStateOf(0) }
    var showingSettings by rememberSaveable { mutableStateOf(false) }
    var showingExitConfirmation by rememberSaveable { mutableStateOf(false) }
    var showingConstantsSheet by remember { mutableStateOf(false) }
    var showingPresetsSheet by remember { mutableStateOf(false) }
    var showingCompareSheet by remember { mutableStateOf(false) }
    var showingCustomSpeciesSheet by remember { mutableStateOf(false) }

    val tabs = remember {
        listOf(
            CalculatorTabInfo(
                "Attosecond Streaking",
                "Attosecond streaking calculator",
                "Streaking parameters and delay-energy trace",
                AttoCalcSessionState.TAB_ATTOSECOND_SCIENCE,
                attosecondSectionIndex = 1,
                shortTitle = "Streaking"
            ),
            CalculatorTabInfo(
                "RABBITT",
                "RABBITT calculator",
                "Sidebands, phase and delay trace",
                AttoCalcSessionState.TAB_ATTOSECOND_SCIENCE,
                attosecondSectionIndex = 0,
                shortTitle = "RABBITT"
            ),
            CalculatorTabInfo(
                "HHG Phase matching",
                "HHG phase matching calculator",
                "HHG absorption, coherence & ionization",
                AttoCalcSessionState.TAB_ATTOSECOND_SCIENCE,
                attosecondSectionIndex = 2,
                shortTitle = "Phase matching"
            ),
            CalculatorTabInfo(
                "Filter Transmission",
                "XUV filter transmission calculator",
                "Filter transmission and HHG comb",
                AttoCalcSessionState.TAB_ATTOSECOND_SCIENCE,
                attosecondSectionIndex = 4,
                shortTitle = "Filter"
            ),
            CalculatorTabInfo("Strong Field", "Strong field calculator", "Up, Keldysh, cutoff, BSI & ADK", AttoCalcSessionState.TAB_STRONG_FIELD, shortTitle = "Strong Field"),
            CalculatorTabInfo("Spectrometers", "Spectrometer calibration calculator", "eTOF, VMI & XUV grating", AttoCalcSessionState.TAB_SPECTROMETER, shortTitle = "Spectrometers"),
            CalculatorTabInfo(
                "Energy ↔ Photons",
                "XUV energy and photon converter",
                "XUV pulse energy and photon count",
                AttoCalcSessionState.TAB_ATTOSECOND_SCIENCE,
                attosecondSectionIndex = 3,
                shortTitle = "Photons"
            ),
            CalculatorTabInfo("Beam & Focus", "Beam and focus calculator", "Waist, focus, caustic & a₀", AttoCalcSessionState.TAB_BEAM_FOCUS, shortTitle = "Beam & Focus"),
            CalculatorTabInfo("Transform Limit", "Transform limit calculator", "Pulse duration ↔ bandwidth", AttoCalcSessionState.TAB_TRANSFORM_LIMIT, shortTitle = "Transform Limit"),
            CalculatorTabInfo("Optical Cycles", "Optical cycle calculator", "Wavelength, period & pulse cycles", AttoCalcSessionState.TAB_OPTICAL_CYCLE, shortTitle = "Optical Cycles"),
            CalculatorTabInfo("Dispersion", "Dispersion calculator", "GDD/TOD, Sellmeier, gratings & prisms", AttoCalcSessionState.TAB_DISPERSION, shortTitle = "Dispersion"),
            CalculatorTabInfo("Pump-Probe", "Pump-probe calculator", "Delay stage & optical path", AttoCalcSessionState.TAB_PUMP_PROBE, shortTitle = "Pump-Probe"),
            CalculatorTabInfo("B-Integral", "B-integral calculator", "Nonlinear phase & critical power", AttoCalcSessionState.TAB_B_INTEGRAL, shortTitle = "B-Integral"),
            CalculatorTabInfo("Unit Converter", "Unit converter", "SI & atomic units", AttoCalcSessionState.TAB_UNIT_CONVERTER, shortTitle = "Unit Converter"),
        )
    }

    BackHandler(enabled = showingSettings || selectedTab != null || confirmExit) {
        if (showingExitConfirmation) {
            showingExitConfirmation = false
        } else if (showingSettings) {
            showingSettings = false
        } else if (selectedTab != null) {
            selectedTab = null
        } else {
            showingExitConfirmation = true
        }
    }

    var titleClickCount by remember { mutableIntStateOf(0) }
    var lastTitleClickTime by remember { mutableLongStateOf(0L) }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
    ) {
        if (!showingSettings && sessionState.adsEnabled) AdBannerBar()
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = if (showingSettings) stringResource(R.string.settings_title)
                            else selectedTab?.let { activeIndex ->
                                tabs.firstOrNull {
                                    it.calculatorIndex == activeIndex &&
                                        (activeIndex != AttoCalcSessionState.TAB_ATTOSECOND_SCIENCE ||
                                            it.attosecondSectionIndex == selectedAttosecondSection)
                                }?.shortTitle ?: "Attosecond Science"
                            } ?: stringResource(R.string.app_name),
                            modifier = Modifier.clickable {
                                val now = System.currentTimeMillis()
                                if (now - lastTitleClickTime > 2500L) {
                                    titleClickCount = 1
                                } else {
                                    titleClickCount++
                                }
                                lastTitleClickTime = now

                                if (titleClickCount >= 5) {
                                    titleClickCount = 0
                                    val adsOn = sessionState.toggleAdsEnabled()
                                    val msg = if (adsOn) "Ads enabled" else "Ads disabled"
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    },
                    navigationIcon = {
                        if (showingSettings || selectedTab != null) {
                            IconButton(
                                onClick = {
                                    if (showingSettings) showingSettings = false else selectedTab = null
                                },
                                modifier = Modifier.semantics {
                                    contentDescription = if (showingSettings) {
                                        "Back to calculator"
                                    } else {
                                        "Back to all tools"
                                    }
                                }
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                            }
                        }
                    },
                    actions = {
                        if (!showingSettings) {
                            IconButton(
                                onClick = { showingCompareSheet = true },
                                modifier = Modifier.semantics {
                                    contentDescription = "Compare laser beamline setups"
                                }
                            ) {
                                Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = null)
                            }
                            IconButton(
                                onClick = { showingPresetsSheet = true },
                                modifier = Modifier.semantics {
                                    contentDescription = "Open saved experiment presets"
                                }
                            ) {
                                Icon(Icons.Default.Bookmarks, contentDescription = null)
                            }
                            IconButton(
                                onClick = { showingConstantsSheet = true },
                                modifier = Modifier.semantics {
                                    contentDescription = "Open AMO physical constants reference"
                                }
                            ) {
                                Icon(Icons.Default.Functions, contentDescription = null)
                            }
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
                val activeTab = selectedTab
                if (activeTab == null) {
                    AllToolsDashboard(
                        tabs = tabs,
                        onSelectTab = {
                            selectedTab = it.calculatorIndex
                            it.attosecondSectionIndex?.let { section ->
                                selectedAttosecondSection = section
                            }
                        },
                        modifier = Modifier.padding(padding)
                    )
                } else {
                    CalculatorContent(
                        sessionState = sessionState,
                        selectedTab = activeTab,
                        onTabSelected = {
                            selectedTab = it
                            if (it == AttoCalcSessionState.TAB_ATTOSECOND_SCIENCE &&
                                selectedAttosecondSection !in 0..3
                            ) {
                                selectedAttosecondSection = 0
                            }
                        },
                        attosecondSection = selectedAttosecondSection,
                        modifier = Modifier.padding(padding)
                    )
                }
            }
        }
    }

    if (showingConstantsSheet) {
        AmoConstantsBottomSheet(onDismiss = { showingConstantsSheet = false })
    }
    if (showingPresetsSheet) {
        ExperimentPresetsBottomSheet(
            sessionState = sessionState,
            onDismiss = { showingPresetsSheet = false },
            onOpenCustomSpecies = { showingCustomSpeciesSheet = true }
        )
    }
    if (showingCompareSheet) {
        CompareBeamlinesBottomSheet(sessionState = sessionState, onDismiss = { showingCompareSheet = false })
    }
    if (showingCustomSpeciesSheet) {
        ManageCustomSpeciesBottomSheet(sessionState = sessionState, onDismiss = { showingCustomSpeciesSheet = false })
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
    sessionState: AttoCalcSessionState,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    attosecondSection: Int,
    modifier: Modifier = Modifier
) {
    // Handle cross-tab jump requests (e.g., from Beam & Focus "Send to...")
    LaunchedEffect(sessionState.requestedTabIndex) {
        val target = sessionState.requestedTabIndex
        if (target in 0..AttoCalcSessionState.TAB_OPTICAL_CYCLE) {
            onTabSelected(target)
            sessionState.requestedTabIndex = -1
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            when (selectedTab) {
                AttoCalcSessionState.TAB_STRONG_FIELD -> StrongFieldTab(sessionState)
                AttoCalcSessionState.TAB_DISPERSION -> DispersionTab(sessionState)
                AttoCalcSessionState.TAB_TRANSFORM_LIMIT -> TransformLimitTab(sessionState)
                AttoCalcSessionState.TAB_PUMP_PROBE -> PumpProbeTab()
                AttoCalcSessionState.TAB_BEAM_FOCUS -> BeamFocusTab(sessionState)
                AttoCalcSessionState.TAB_ATTOSECOND_SCIENCE -> AttosecondScienceTab(
                    sessionState = sessionState,
                    selectedSectionIndex = attosecondSection
                )
                AttoCalcSessionState.TAB_B_INTEGRAL -> BIntegralTab(sessionState)
                AttoCalcSessionState.TAB_SPECTROMETER -> SpectrometerTab(sessionState)
                AttoCalcSessionState.TAB_UNIT_CONVERTER -> UnitConverterTab()
                AttoCalcSessionState.TAB_OPTICAL_CYCLE -> OpticalCycleTab()
            }
        }
    }
}
