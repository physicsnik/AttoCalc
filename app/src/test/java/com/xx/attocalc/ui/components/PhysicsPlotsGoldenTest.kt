package com.xx.attocalc.ui.components

import com.xx.attocalc.physics.StrongFieldPhysics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhysicsPlotsGoldenTest {

    @Test
    fun testRabbittTraceSamplingAndProperties() {
        val trace = StrongFieldPhysics.sampleRabbittTrace(
            wavelengthNm = 800.0,
            ionizationPotentialEv = 15.760,
            sidebandOrder = 24,
            relativePhaseDeg = 45.0,
            sidebandBandwidthEv = 1.2,
            delaySamples = 30,
            energySamples = 30
        )
        assertNotNull(trace)
        assertEquals(30, trace.delayCount)
        assertEquals(30, trace.energyCount)
        assertTrue(trace.maxEnergyEv > trace.minEnergyEv)
    }

    @Test
    fun testAttosecondStreakingTraceSamplingAndProperties() {
        val trace = StrongFieldPhysics.sampleAttosecondStreakingTrace(
            irIntensityWcm2 = 1.0e12,
            irWavelengthNm = 800.0,
            photoelectronKineticEnergyEv = 30.0,
            irPulseDurationFs = 30.0,
            xuvPulseDurationAs = 250.0,
            xuvBandwidthEv = 4.0,
            xuvChirpEvPerFs = 0.0,
            delaySamples = 30,
            energySamples = 30
        )
        assertNotNull(trace)
        assertEquals(30, trace.delayCount)
        assertEquals(30, trace.energyCount)
        assertTrue(trace.maxEnergyEv > trace.minEnergyEv)
    }
}
