package com.xx.attocalc.data

import android.content.SharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test

class AttoCalcSessionStateTest {

    private lateinit var sessionState: AttoCalcSessionState
    private lateinit var fakePrefs: FakeSharedPreferences

    @Before
    fun setUp() {
        fakePrefs = FakeSharedPreferences()
        sessionState = AttoCalcSessionState(fakePrefs)
    }

    @Test
    fun testGlobalLaserParameterSync() {
        sessionState.syncLaserParametersGlobally(
            wavelengthNm = "1030",
            pulseDurationFs = "25",
            intensityWcm2 = "4.0e14"
        )
        assertEquals("1030", sessionState.sfWavelength)
        assertEquals("25", sessionState.sfPulseDuration)
        assertEquals("4.0e14", sessionState.sfIntensity)
        assertEquals("1030", sessionState.dispWavelength)
        assertEquals("25", sessionState.dispInitialDuration)
        assertEquals("1030", sessionState.beamWavelength)
        assertEquals("25", sessionState.beamPulseDurationFs)
        assertEquals("1030", sessionState.attoWavelength)
    }

    @Test
    fun testBeamFocusToStrongFieldCrossTabTransfer() {
        sessionState.sendBeamFocusToStrongField(
            wavelengthNm = "1800",
            peakIntensityWcm2 = "3.5e14",
            pulseDurationFs = "18"
        )
        assertEquals("1800", sessionState.sfWavelength)
        assertEquals("3.5e14", sessionState.sfIntensity)
        assertEquals("18", sessionState.sfPulseDuration)
        assertEquals(AttoCalcSessionState.TAB_STRONG_FIELD, sessionState.requestedTabIndex)
    }

    @Test
    fun testCustomGasTargetsAdditionAndRetrieval() {
        val initialSize = sessionState.allGasPresets().size
        sessionState.addCustomGas(
            name = "Sulfur Hexafluoride (SF₆)",
            ipEv = 15.32,
            crossSectionMb = 35.0,
            deltaPerAtm = 3.1e-4
        )
        assertEquals(initialSize + 1, sessionState.allGasPresets().size)
        val customGas = sessionState.customGases.firstOrNull { it.name == "Sulfur Hexafluoride (SF₆)" }
        assertNotNull(customGas)
        assertEquals(15.32, customGas!!.ipEv, 1e-4)

        // Test deletion
        sessionState.deleteCustomGas(customGas.id)
        assertEquals(initialSize, sessionState.allGasPresets().size)
    }

    @Test
    fun testCustomSellmeierMaterialAdditionAndRetrieval() {
        val initialSize = sessionState.allSellmeierMaterials().size
        sessionState.addCustomMaterial(
            name = "Test Fluoride Crystal",
            b1 = 0.8, c1 = 0.005,
            b2 = 0.3, c2 = 0.012,
            b3 = 1.2, c3 = 110.0
        )
        assertEquals(initialSize + 1, sessionState.allSellmeierMaterials().size)
        val customMat = sessionState.customMaterials.firstOrNull { it.name == "Test Fluoride Crystal" }
        assertNotNull(customMat)
        assertEquals(0.8, customMat!!.b1, 1e-4)

        // Test deletion
        sessionState.deleteCustomMaterial(customMat.id)
        assertEquals(initialSize, sessionState.allSellmeierMaterials().size)
    }
}

class FakeSharedPreferences : SharedPreferences {
    private val map = mutableMapOf<String, Any?>()

    override fun getAll(): Map<String, *> = map
    override fun getString(key: String?, defValue: String?): String? = map[key] as? String ?: defValue
    override fun getStringSet(key: String?, defValues: Set<String>?): Set<String>? = map[key] as? Set<String> ?: defValues
    override fun getInt(key: String?, defValue: Int): Int = map[key] as? Int ?: defValue
    override fun getLong(key: String?, defValue: Long): Long = map[key] as? Long ?: defValue
    override fun getFloat(key: String?, defValue: Float): Float = map[key] as? Float ?: defValue
    override fun getBoolean(key: String?, defValue: Boolean): Boolean = map[key] as? Boolean ?: defValue
    override fun contains(key: String?): Boolean = map.containsKey(key)
    override fun edit(): SharedPreferences.Editor = EditorImpl()
    override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
    override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}

    inner class EditorImpl : SharedPreferences.Editor {
        override fun putString(key: String?, value: String?): SharedPreferences.Editor { if (key != null) map[key] = value; return this }
        override fun putStringSet(key: String?, values: Set<String>?): SharedPreferences.Editor { if (key != null) map[key] = values; return this }
        override fun putInt(key: String?, value: Int): SharedPreferences.Editor { if (key != null) map[key] = value; return this }
        override fun putLong(key: String?, value: Long): SharedPreferences.Editor { if (key != null) map[key] = value; return this }
        override fun putFloat(key: String?, value: Float): SharedPreferences.Editor { if (key != null) map[key] = value; return this }
        override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor { if (key != null) map[key] = value; return this }
        override fun remove(key: String?): SharedPreferences.Editor { map.remove(key); return this }
        override fun clear(): SharedPreferences.Editor { map.clear(); return this }
        override fun commit(): Boolean = true
        override fun apply() {}
    }
}
