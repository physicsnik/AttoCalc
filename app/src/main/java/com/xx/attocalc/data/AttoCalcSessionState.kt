package com.xx.attocalc.data

import android.content.SharedPreferences
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.xx.attocalc.physics.StrongFieldPhysics
import com.xx.attocalc.ui.components.Preset
import com.xx.attocalc.ui.components.presets
import org.json.JSONArray
import org.json.JSONObject

data class ExperimentPreset(
    val id: String,
    val name: String,
    val wavelengthNm: String,
    val intensityWcm2: String,
    val pulseDurationFs: String,
    val pulseEnergyUj: String,
    val beamDiameterFwhmUm: String,
    val gasPreset: String,
    val ionizationPotentialEv: String,
)

data class CustomGasPreset(
    val id: String,
    val name: String,
    val ipEv: Double,
    val absCrossSectionMb: Double = 22.0,
    val deltaPerAtm: Double = 2.8e-4,
)

data class CustomMaterialPreset(
    val id: String,
    val name: String,
    val b1: Double, val c1: Double,
    val b2: Double, val c2: Double,
    val b3: Double, val c3: Double,
)

@Stable
class AttoCalcSessionState(
    private val preferences: SharedPreferences,
) {
    // --- Strong Field Tab ---
    var sfWavelength by mutableStateOf("800")
    var sfIntensity by mutableStateOf("1e14")
    var sfPulseDuration by mutableStateOf("30")
    var sfIonizationPotential by mutableStateOf("13.778")
    var sfSelectedPreset by mutableStateOf("CO₂")

    // --- Dispersion Tab ---
    var dispInitialDuration by mutableStateOf("30")
    var dispWavelength by mutableStateOf("800")

    // --- Transform Limit Tab ---
    var tlWavelength by mutableStateOf("800")
    var tlPulseDuration by mutableStateOf("30")

    // --- Beam & Focus Tab ---
    var beamWavelength by mutableStateOf("800")
    var beamPulseEnergyUj by mutableStateOf("1000")
    var beamPulseDurationFs by mutableStateOf("30")
    var beamDiameterFwhmUm by mutableStateOf("58.87")

    // --- Attosecond Science Tab ---
    var attoWavelength by mutableStateOf("800")
    var attoIonizationPotential by mutableStateOf("15.760")
    var attoSelectedPreset by mutableStateOf("Ar")
    var attoRayleighLengthMm by mutableStateOf("9.817")

    // --- B-Integral Tab ---
    var bIntWavelength by mutableStateOf("800")
    var bIntIntensity by mutableStateOf("1e11")
    var bIntPulseEnergy by mutableStateOf("1000")
    var bIntPulseDuration by mutableStateOf("30")

    // --- Spectrometer Tab ---
    var specWavelength by mutableStateOf("800")

    // --- Active Tab Index (for cross-tab jump) ---
    var requestedTabIndex by mutableIntStateOf(-1)

    // --- Saved Experiment Presets ---
    val savedPresets = mutableStateListOf<ExperimentPreset>()

    // --- Custom Species & Materials ---
    val customGases = mutableStateListOf<CustomGasPreset>()
    val customMaterials = mutableStateListOf<CustomMaterialPreset>()

    // --- Ads Enabled State ---
    var adsEnabled by mutableStateOf(preferences.getBoolean(KEY_ADS_ENABLED, true))
        private set

    fun toggleAdsEnabled(): Boolean {
        val newState = !adsEnabled
        adsEnabled = newState
        runCatching {
            preferences.edit().putBoolean(KEY_ADS_ENABLED, newState).apply()
        }
        return newState
    }

    init {
        runCatching { loadPresets() }
        runCatching { loadCustomGases() }
        runCatching { loadCustomMaterials() }
        if (savedPresets.isEmpty()) {
            savedPresets.addAll(defaultExperimentPresets())
        }
    }

    fun sendBeamFocusToStrongField(
        wavelengthNm: String,
        peakIntensityWcm2: String,
        pulseDurationFs: String,
        navigateToTab: Boolean = true,
    ) {
        sfWavelength = wavelengthNm
        sfIntensity = peakIntensityWcm2
        sfPulseDuration = pulseDurationFs
        if (navigateToTab) requestedTabIndex = TAB_STRONG_FIELD
    }

    fun sendBeamFocusToBIntegral(
        wavelengthNm: String,
        peakIntensityWcm2: String,
        pulseEnergyUj: String,
        pulseDurationFs: String,
        navigateToTab: Boolean = true,
    ) {
        bIntWavelength = wavelengthNm
        bIntIntensity = peakIntensityWcm2
        bIntPulseEnergy = pulseEnergyUj
        bIntPulseDuration = pulseDurationFs
        if (navigateToTab) requestedTabIndex = TAB_B_INTEGRAL
    }

    fun sendBeamFocusToAttoScience(
        wavelengthNm: String,
        rayleighLengthMm: String,
        navigateToTab: Boolean = true,
    ) {
        attoWavelength = wavelengthNm
        attoRayleighLengthMm = rayleighLengthMm
        if (navigateToTab) requestedTabIndex = TAB_ATTOSECOND_SCIENCE
    }

    fun syncLaserParametersGlobally(
        wavelengthNm: String,
        pulseDurationFs: String,
        intensityWcm2: String? = null,
    ) {
        sfWavelength = wavelengthNm
        sfPulseDuration = pulseDurationFs
        dispWavelength = wavelengthNm
        dispInitialDuration = pulseDurationFs
        tlWavelength = wavelengthNm
        tlPulseDuration = pulseDurationFs
        beamWavelength = wavelengthNm
        beamPulseDurationFs = pulseDurationFs
        attoWavelength = wavelengthNm
        bIntWavelength = wavelengthNm
        bIntPulseDuration = pulseDurationFs
        specWavelength = wavelengthNm
        if (intensityWcm2 != null) {
            sfIntensity = intensityWcm2
        }
    }

    fun applyExperimentPreset(preset: ExperimentPreset) {
        syncLaserParametersGlobally(
            wavelengthNm = preset.wavelengthNm,
            pulseDurationFs = preset.pulseDurationFs,
            intensityWcm2 = preset.intensityWcm2,
        )
        beamPulseEnergyUj = preset.pulseEnergyUj
        beamDiameterFwhmUm = preset.beamDiameterFwhmUm
        bIntPulseEnergy = preset.pulseEnergyUj
        sfSelectedPreset = preset.gasPreset
        sfIonizationPotential = preset.ionizationPotentialEv
        attoSelectedPreset = preset.gasPreset
        attoIonizationPotential = preset.ionizationPotentialEv
    }

    fun saveCurrentAsPreset(name: String): ExperimentPreset {
        val trimmed = name.trim().ifEmpty { "Lab Setup ${savedPresets.size + 1}" }
        val preset = ExperimentPreset(
            id = System.currentTimeMillis().toString(),
            name = trimmed,
            wavelengthNm = sfWavelength,
            intensityWcm2 = sfIntensity,
            pulseDurationFs = sfPulseDuration,
            pulseEnergyUj = beamPulseEnergyUj,
            beamDiameterFwhmUm = beamDiameterFwhmUm,
            gasPreset = sfSelectedPreset,
            ionizationPotentialEv = sfIonizationPotential,
        )
        savedPresets.add(0, preset)
        persistPresets()
        return preset
    }

    fun deletePreset(id: String) {
        savedPresets.removeAll { it.id == id }
        persistPresets()
    }

    fun addCustomGas(name: String, ipEv: Double, crossSectionMb: Double = 22.0, deltaPerAtm: Double = 2.8e-4) {
        if (name.isBlank() || ipEv <= 0.0) return
        val gas = CustomGasPreset(
            id = System.currentTimeMillis().toString(),
            name = name.trim(),
            ipEv = ipEv,
            absCrossSectionMb = crossSectionMb,
            deltaPerAtm = deltaPerAtm,
        )
        customGases.add(0, gas)
        persistCustomGases()
    }

    fun deleteCustomGas(id: String) {
        customGases.removeAll { it.id == id }
        persistCustomGases()
    }

    fun addCustomMaterial(
        name: String,
        b1: Double, c1: Double,
        b2: Double, c2: Double,
        b3: Double, c3: Double,
    ) {
        if (name.isBlank()) return
        val mat = CustomMaterialPreset(
            id = System.currentTimeMillis().toString(),
            name = name.trim(),
            b1 = b1, c1 = c1,
            b2 = b2, c2 = c2,
            b3 = b3, c3 = c3,
        )
        customMaterials.add(0, mat)
        persistCustomMaterials()
    }

    fun deleteCustomMaterial(id: String) {
        customMaterials.removeAll { it.id == id }
        persistCustomMaterials()
    }

    fun allGasPresets(): List<Preset> {
        val user = customGases.map { Preset(it.name, it.ipEv) }
        return presets + user
    }

    fun allHhgGasTargets(): List<StrongFieldPhysics.HhgGasTarget> {
        val user = customGases.map { StrongFieldPhysics.HhgGasTarget(it.name, it.deltaPerAtm, it.absCrossSectionMb) }
        return StrongFieldPhysics.hhgGasTargets + user
    }

    fun allSellmeierMaterials(): List<StrongFieldPhysics.SellmeierCoefficients> {
        val user = customMaterials.map {
            StrongFieldPhysics.SellmeierCoefficients(it.name, it.b1, it.c1, it.b2, it.c2, it.b3, it.c3)
        }
        return StrongFieldPhysics.opticalMaterials + user
    }

    private fun loadPresets() {
        savedPresets.clear()
        val raw = preferences.getString(KEY_EXPERIMENT_PRESETS, null)
        if (raw == null) {
            savedPresets.addAll(defaultExperimentPresets())
            persistPresets()
            return
        }
        runCatching {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                savedPresets.add(
                    ExperimentPreset(
                        id = obj.optString("id", i.toString()),
                        name = obj.optString("name", "Preset"),
                        wavelengthNm = obj.optString("wavelengthNm", "800"),
                        intensityWcm2 = obj.optString("intensityWcm2", "1e14"),
                        pulseDurationFs = obj.optString("pulseDurationFs", "30"),
                        pulseEnergyUj = obj.optString("pulseEnergyUj", "1000"),
                        beamDiameterFwhmUm = obj.optString("beamDiameterFwhmUm", "58.87"),
                        gasPreset = obj.optString("gasPreset", "Ar"),
                        ionizationPotentialEv = obj.optString("ionizationPotentialEv", "15.760"),
                    )
                )
            }
        }
    }

    private fun persistPresets() {
        val array = JSONArray()
        savedPresets.forEach { p ->
            array.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("wavelengthNm", p.wavelengthNm)
                    put("intensityWcm2", p.intensityWcm2)
                    put("pulseDurationFs", p.pulseDurationFs)
                    put("pulseEnergyUj", p.pulseEnergyUj)
                    put("beamDiameterFwhmUm", p.beamDiameterFwhmUm)
                    put("gasPreset", p.gasPreset)
                    put("ionizationPotentialEv", p.ionizationPotentialEv)
                }
            )
        }
        preferences.edit().putString(KEY_EXPERIMENT_PRESETS, array.toString()).apply()
    }

    private fun loadCustomGases() {
        customGases.clear()
        val raw = preferences.getString(KEY_CUSTOM_GASES, null) ?: return
        runCatching {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                customGases.add(
                    CustomGasPreset(
                        id = obj.optString("id", i.toString()),
                        name = obj.optString("name", "Custom Gas"),
                        ipEv = obj.optDouble("ipEv", 15.0),
                        absCrossSectionMb = obj.optDouble("absCrossSectionMb", 22.0),
                        deltaPerAtm = obj.optDouble("deltaPerAtm", 2.8e-4),
                    )
                )
            }
        }
    }

    private fun persistCustomGases() {
        runCatching {
            val array = JSONArray()
            customGases.forEach { g ->
                array.put(
                    JSONObject().apply {
                        put("id", g.id)
                        put("name", g.name)
                        put("ipEv", g.ipEv)
                        put("absCrossSectionMb", g.absCrossSectionMb)
                        put("deltaPerAtm", g.deltaPerAtm)
                    }
                )
            }
            preferences.edit().putString(KEY_CUSTOM_GASES, array.toString()).apply()
        }
    }

    private fun loadCustomMaterials() {
        customMaterials.clear()
        val raw = preferences.getString(KEY_CUSTOM_MATERIALS, null) ?: return
        runCatching {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                customMaterials.add(
                    CustomMaterialPreset(
                        id = obj.optString("id", i.toString()),
                        name = obj.optString("name", "Custom Material"),
                        b1 = obj.optDouble("b1", 1.0),
                        c1 = obj.optDouble("c1", 0.01),
                        b2 = obj.optDouble("b2", 0.0),
                        c2 = obj.optDouble("c2", 0.0),
                        b3 = obj.optDouble("b3", 0.0),
                        c3 = obj.optDouble("c3", 0.0),
                    )
                )
            }
        }
    }

    private fun persistCustomMaterials() {
        runCatching {
            val array = JSONArray()
            customMaterials.forEach { m ->
                array.put(
                    JSONObject().apply {
                        put("id", m.id)
                        put("name", m.name)
                        put("b1", m.b1)
                        put("c1", m.c1)
                        put("b2", m.b2)
                        put("c2", m.c2)
                        put("b3", m.b3)
                        put("c3", m.c3)
                    }
                )
            }
            preferences.edit().putString(KEY_CUSTOM_MATERIALS, array.toString()).apply()
        }
    }

    companion object {
        private const val KEY_EXPERIMENT_PRESETS = "experiment_presets_v1"
        private const val KEY_CUSTOM_GASES = "custom_gases_v1"
        private const val KEY_CUSTOM_MATERIALS = "custom_materials_v1"
        private const val KEY_ADS_ENABLED = "ads_enabled_v1"

        const val TAB_STRONG_FIELD = 0
        const val TAB_DISPERSION = 1
        const val TAB_TRANSFORM_LIMIT = 2
        const val TAB_BEAM_FOCUS = 3
        const val TAB_B_INTEGRAL = 4
        const val TAB_PUMP_PROBE = 5
        const val TAB_ATTOSECOND_SCIENCE = 6
        const val TAB_SPECTROMETER = 7
        const val TAB_UNIT_CONVERTER = 8
        const val TAB_OPTICAL_CYCLE = 9

        private fun defaultExperimentPresets() = listOf(
            ExperimentPreset(
                id = "default_tisa_ar",
                name = "Ti:Sa 800 nm • Ar HHG",
                wavelengthNm = "800",
                intensityWcm2 = "2.0e14",
                pulseDurationFs = "30",
                pulseEnergyUj = "1000",
                beamDiameterFwhmUm = "58.87",
                gasPreset = "Ar",
                ionizationPotentialEv = "15.760",
            ),
            ExperimentPreset(
                id = "default_yb_ne",
                name = "Yb 1030 nm • Ne High-Cutoff",
                wavelengthNm = "1030",
                intensityWcm2 = "4.0e14",
                pulseDurationFs = "25",
                pulseEnergyUj = "1500",
                beamDiameterFwhmUm = "50.0",
                gasPreset = "Ne",
                ionizationPotentialEv = "21.565",
            ),
            ExperimentPreset(
                id = "default_mir_he",
                name = "Mid-IR 1800 nm • He Water Window",
                wavelengthNm = "1800",
                intensityWcm2 = "3.5e14",
                pulseDurationFs = "18",
                pulseEnergyUj = "800",
                beamDiameterFwhmUm = "45.0",
                gasPreset = "He",
                ionizationPotentialEv = "24.587",
            ),
        )
    }
}
