package com.xx.attocalc.physics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AttosecondSciencePhysicsTest {

    @Test
    fun testRabbittPhysicsCalculation() {
        val rab = StrongFieldPhysics.calculateRabbitt(
            wavelengthNm = 800.0,
            ionizationPotentialEv = 15.760,
            sidebandOrder = 24
        )
        assertEquals(1.5498, rab.fundamentalPhotonEnergyEv, 1e-3)
        assertEquals(24, rab.sidebandOrder)
        assertEquals(37.195, rab.sidebandPhotonEnergyEv, 1e-2)
        assertEquals(21.435, rab.sidebandPhotoelectronKineticEnergyEv, 1e-2)
        assertEquals(1.334, rab.oscillationPeriodFs, 1e-3)
        assertTrue(rab.phaseToDelaySensitivityAsPerRad > 200.0)
    }

    @Test
    fun testAttosecondStreakingPhysicsCalculation() {
        val str = StrongFieldPhysics.calculateAttosecondStreaking(
            irIntensityWcm2 = 1.0e12,
            irWavelengthNm = 800.0,
            photoelectronKineticEnergyEv = 30.0
        )
        assertTrue(str.vectorPotentialA0Au > 0.0)
        assertTrue(str.maxEnergyShiftEv > 0.0)
        assertTrue(str.maxStreakingSlopeEvPerAs > 0.0)
        assertEquals(1.485, str.electronMomentumAu, 1e-2)
    }

    @Test
    fun testStreakingTraceSampling() {
        val trace = StrongFieldPhysics.sampleAttosecondStreakingTrace(
            irIntensityWcm2 = 1.0e12,
            irWavelengthNm = 800.0,
            photoelectronKineticEnergyEv = 30.0,
            irPulseDurationFs = 30.0,
            xuvPulseDurationAs = 250.0,
            xuvBandwidthEv = 4.0,
            xuvChirpEvPerFs = 0.0,
            delaySamples = 50,
            energySamples = 40
        )
        assertNotNull(trace)
        assertEquals(50, trace.delayCount)
        assertEquals(40, trace.energyCount)
        assertEquals(2000, trace.normalizedSignal.size)
        assertTrue(trace.maxEnergyEv > trace.minEnergyEv)
    }

    @Test
    fun testRabbittTraceSampling() {
        val trace = StrongFieldPhysics.sampleRabbittTrace(
            wavelengthNm = 800.0,
            ionizationPotentialEv = 15.760,
            sidebandOrder = 24,
            relativePhaseDeg = 45.0,
            sidebandBandwidthEv = 1.2,
            delaySamples = 40,
            energySamples = 30
        )
        assertNotNull(trace)
        assertEquals(40, trace.delayCount)
        assertEquals(30, trace.energyCount)
        assertEquals(1200, trace.normalizedSignal.size)
    }

    @Test
    fun testGasJetPhaseMatching() {
        val pm = StrongFieldPhysics.calculateGasJetPhaseMatching(
            wavelengthNm = 800.0,
            harmonicOrder = 21,
            pressureMbar = 100.0,
            temperatureK = 293.15,
            ionizationFractionPercent = 1.5,
            rayleighLengthMm = 10.0,
            deltaPerAtm = 2.8e-4,
            crossSectionMb = 22.0
        )
        assertTrue(pm.numberDensityCm3 > 1e17)
        assertTrue(pm.absorptionLengthMm > 0.0)
        assertEquals(3.0 * pm.absorptionLengthMm, pm.optimalMediumLengthMm, 1e-4)
        assertTrue(pm.coherenceLengthMm > 0.0)
    }

    @Test
    fun testXuvPhotonFluxCalculations() {
        val flux = StrongFieldPhysics.calculateXuvFluxFromEnergy(
            photonEnergyEv = 40.0,
            pulseEnergyNj = 5.0,
            repetitionRateKhz = 1.0
        )
        assertTrue(flux.photonsPerPulse > 1e8)
        assertTrue((flux.photonsPerSecond ?: 0.0) > 1e11)
        assertEquals(5.0, (flux.averagePowerUw ?: 0.0), 1e-2)

        val fluxBack = StrongFieldPhysics.calculateXuvFluxFromPhotons(
            photonEnergyEv = 40.0,
            photonsPerPulse = flux.photonsPerPulse,
            repetitionRateKhz = 1.0
        )
        assertEquals(5.0, fluxBack.pulseEnergyNj, 1e-4)
    }
}
