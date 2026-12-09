package com.xx.attocalc.ui

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apps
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.xx.attocalc.R
import com.xx.attocalc.data.AttoCalcSessionState
import com.xx.attocalc.ui.components.AdBannerBar
import com.xx.attocalc.ui.components.AllToolsBottomSheet
import com.xx.attocalc.ui.components.AmoConstantsBottomSheet
import com.xx.attocalc.ui.components.CalculatorTabInfo
import com.xx.attocalc.ui.components.ExperimentPresetsBottomSheet
import com.xx.attocalc.ui.tabs.*
import com.xx.attocalc.ui.theme.AppThemeMode
import com.xx.attocalc.ui.theme.StrongFieldTheme
import kotlinx.coroutines.launch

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
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showingSettings by rememberSaveable { mutableStateOf(false) }
    var showingExitConfirmation by rememberSaveable { mutableStateOf(false) }
    var showingConstantsSheet by remember { mutableStateOf(false) }
    var showingPresetsSheet by remember { mutableStateOf(false) }
    var showingAllToolsSheet by remember { mutableStateOf(false) }

    val tabs = remember {
        listOf(
            CalculatorTabInfo("Strong Field", "Strong field calculator", "Up, Keldysh, HHG cutoff, BSI & ADK yield"),
            CalculatorTabInfo("Dispersion", "Dispersion calculator", "GDD/TOD stack, Sellmeier, grating & prism"),
            CalculatorTabInfo("Transform Limit", "Transform limit calculator", "Pulse duration ↔ bandwidth (Gaussian & sech²)"),
            CalculatorTabInfo("Pump-Probe", "Pump-probe calculator", "Delay stage translation & optical path"),
            CalculatorTabInfo("Beam & Focus", "Beam and focus calculator", "Waist, lens focus, caustic & relativistic a₀"),
            CalculatorTabInfo("Attosecond Science", "Attosecond science calculator", "RABBITT, streaking, gas jet HHG & XUV flux"),
            CalculatorTabInfo("B-Integral", "B-integral calculator", "Nonlinear phase shift & critical power P_crit"),
            CalculatorTabInfo("Spectrometers", "Spectrometer calibration calculator", "eTOF, VMI & XUV grazing grating"),
            CalculatorTabInfo("Unit Converter", "Unit converter", "SI & atomic units (a.u.) conversion")
        )
    }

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
                            IconButton(
                                onClick = { showingAllToolsSheet = true },
                                modifier = Modifier.semantics {
                                    contentDescription = "Browse all calculator tools"
                                }
                            ) {
                                Icon(Icons.Default.Apps, contentDescription = null)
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
                CalculatorContent(
                    tabs = tabs,
                    sessionState = sessionState,
                    selectedTab = selectedTab,
                    onTabSelected = { selectedTab = it },
                    modifier = Modifier.padding(padding)
                )
            }
        }
    }

    if (showingConstantsSheet) {
        AmoConstantsBottomSheet(onDismiss = { showingConstantsSheet = false })
    }
    if (showingPresetsSheet) {
        ExperimentPresetsBottomSheet(sessionState = sessionState, onDismiss = { showingPresetsSheet = false })
    }
    if (showingAllToolsSheet) {
        AllToolsBottomSheet(
            tabs = tabs,
            selectedTab = selectedTab,
            onSelectTab = { selectedTab = it },
            onDismiss = { showingAllToolsSheet = false }
        )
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
    tabs: List<CalculatorTabInfo>,
    sessionState: AttoCalcSessionState,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(initialPage = selectedTab, pageCount = { tabs.size })
    val chipScrollState = rememberScrollState()
    val scope = rememberCoroutineScope()

    // Sync pager -> selectedTab
    LaunchedEffect(pagerState.currentPage) {
        if (selectedTab != pagerState.currentPage) {
            onTabSelected(pagerState.currentPage)
        }
    }

    // Sync selectedTab -> pager
    LaunchedEffect(selectedTab) {
        if (pagerState.currentPage != selectedTab) {
            pagerState.animateScrollToPage(selectedTab)
        }
        val approxOffset = (selectedTab * 160).coerceAtMost(chipScrollState.maxValue)
        chipScrollState.animateScrollTo(approxOffset)
    }

    // Handle cross-tab jump requests (e.g., from Beam & Focus "Send to...")
    LaunchedEffect(sessionState.requestedTabIndex) {
        val target = sessionState.requestedTabIndex
        if (target in tabs.indices) {
            onTabSelected(target)
            sessionState.requestedTabIndex = -1
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(chipScrollState)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            tabs.forEachIndexed { index, tab ->
                FilterChip(
                    selected = selectedTab == index,
                    onClick = {
                        onTabSelected(index)
                        scope.launch { pagerState.animateScrollToPage(index) }
                    },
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

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            beyondViewportPageCount = 1
        ) { page ->
            Box(Modifier.fillMaxSize()) {
                when (page) {
                    AttoCalcSessionState.TAB_STRONG_FIELD -> StrongFieldTab(sessionState)
                    AttoCalcSessionState.TAB_DISPERSION -> DispersionTab(sessionState)
                    AttoCalcSessionState.TAB_TRANSFORM_LIMIT -> TransformLimitTab(sessionState)
                    AttoCalcSessionState.TAB_PUMP_PROBE -> PumpProbeTab()
                    AttoCalcSessionState.TAB_BEAM_FOCUS -> BeamFocusTab(sessionState)
                    AttoCalcSessionState.TAB_ATTOSECOND_SCIENCE -> AttosecondScienceTab(sessionState)
                    AttoCalcSessionState.TAB_B_INTEGRAL -> BIntegralTab(sessionState)
                    AttoCalcSessionState.TAB_SPECTROMETER -> SpectrometerTab(sessionState)
                    AttoCalcSessionState.TAB_UNIT_CONVERTER -> UnitConverterTab()
                }
            }
        }
    }
}
