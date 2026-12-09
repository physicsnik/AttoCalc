package com.xx.attocalc.physics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StrongFieldPhysicsTest {
    @Test fun photonEnergyAt800Nm() = assertEquals(1.54980248, StrongFieldPhysics.photonEnergyEv(800.0), 1e-6)
    @Test fun wavelengthFromEv() = assertEquals(800.0, StrongFieldPhysics.wavelengthNmFromEv(1.54980248), 1e-4)
    @Test fun upAt800NmAnd1e14() = assertEquals(5.97568, StrongFieldPhysics.ponderomotiveEnergyEv(1e14, 800.0), 1e-5)
    @Test fun fieldAt1e14() = assertEquals(0.05338, StrongFieldPhysics.fieldAu(1e14), 1e-4)
    @Test fun keldyshForCo2() = assertEquals(1.0737, StrongFieldPhysics.keldysh(1e14, 800.0, 13.778), 1e-3)

    @Test fun bsiCriticalIntensityForAr() {
        val iCrit = StrongFieldPhysics.bsiCriticalIntensityWcm2(15.760)
        assertEquals(2.47e14, iCrit, 1e13)
    }

    @Test fun adkRatePositiveForStrongField() {
        val rate = StrongFieldPhysics.adkRatePerSecond(1e14, 15.760)
        assertTrue("ADK rate should be positive for strong field", rate > 0.0)
    }

    @Test fun integratedPulseIonizationYield() {
        // Low intensity: negligible ionization
        val lowRes = StrongFieldPhysics.calculateIntegratedIonizationYield(
            peakIntensityWcm2 = 1e12,
            pulseDurationFs = 30.0,
            ionizationPotentialEv = 15.760,
        )
        assertEquals(0.0, lowRes.ionizationFractionPercent, 1e-4)

        // Moderate strong field: measurable ionization yield
        val modRes = StrongFieldPhysics.calculateIntegratedIonizationYield(
            peakIntensityWcm2 = 1.5e14,
            pulseDurationFs = 30.0,
            ionizationPotentialEv = 15.760,
        )
        assertTrue("Yield should be positive for 1.5e14 W/cm²", modRes.ionizationFractionPercent > 0.0)

        // Ultra-high intensity: complete ionization saturation
        val satRes = StrongFieldPhysics.calculateIntegratedIonizationYield(
            peakIntensityWcm2 = 1e16,
            pulseDurationFs = 30.0,
            ionizationPotentialEv = 15.760,
        )
        assertTrue("Yield should saturate near 100% at 1e16 W/cm²", satRes.isSaturated)
        assertEquals(100.0, satRes.ionizationFractionPercent, 0.5)
    }

    @Test fun gaussianBeamCalculation() {
        val (peakIntensityWcm2, _, rayleighLengthUm) = StrongFieldPhysics.calculateGaussianBeam(
            wavelengthNm = 800.0,
            pulseEnergyUj = 1000.0,
            pulseDurationFs = 30.0,
            beamDiameterFwhmUm = 50.0 * 1.17741002,
        )
        assertTrue(peakIntensityWcm2 > 1e14)
        assertEquals(9.817, rayleighLengthUm, 1e-2)
    }

    @Test fun transformLimitCalculation() {
        val resGaussian = StrongFieldPhysics.calculateTransformLimitFromDuration(800.0, 30.0, StrongFieldPhysics.PulseShape.GAUSSIAN)
        assertEquals(31.40, resGaussian.wavelengthBandwidthNm, 1e-1)

        val resSech = StrongFieldPhysics.calculateTransformLimitFromDuration(800.0, 30.0, StrongFieldPhysics.PulseShape.SECH2)
        assertEquals(22.40, resSech.wavelengthBandwidthNm, 1e-1)
    }

    @Test fun pumpProbeTimingCalculation() {
        val resDelay = StrongFieldPhysics.calculatePumpProbeFromDelay(100.0, isRetroreflector = true)
        assertEquals(14.990, resDelay.stageDisplacementUm, 1e-2)

        val resStage = StrongFieldPhysics.calculatePumpProbeFromStageDisplacement(14.990, isRetroreflector = true)
        assertEquals(100.0, resStage.timeDelayFs, 1e-1)
    }

    @Test fun dispersionBroadeningCalculation() {
        val res = StrongFieldPhysics.calculateDispersion(30.0, 500.0)
        assertEquals(55.09, res.broadenedDurationFs, 1e-1)
    }

    @Test fun sellmeierGvdCalculation() {
        val fusedSilica = StrongFieldPhysics.opticalMaterials[0]
        val gvd = StrongFieldPhysics.calculateGvdFromSellmeier(800.0, fusedSilica)
        assertEquals(36.1, gvd, 0.5)

        val lif = StrongFieldPhysics.opticalMaterials[6]
        val gvdLif800 = StrongFieldPhysics.calculateGvdFromSellmeier(800.0, lif)
        assertEquals(20.4, gvdLif800, 0.5)

        val gvdLif200 = StrongFieldPhysics.calculateGvdFromSellmeier(200.0, lif)
        assertEquals(147.2, gvdLif200, 0.5)
    }

    @Test fun rabbittCalculation() {
        val res = StrongFieldPhysics.calculateRabbitt(800.0, 15.76, 24)
        assertEquals(37.195, res.sidebandPhotonEnergyEv, 1e-2)
        assertEquals(21.435, res.sidebandPhotoelectronKineticEnergyEv, 1e-2)
        assertEquals(212.3, res.phaseToDelaySensitivityAsPerRad, 1.0)
    }

    @Test fun attosecondStreakingCalculation() {
        val res = StrongFieldPhysics.calculateAttosecondStreaking(1e12, 800.0, 30.0)
        assertTrue(res.vectorPotentialA0Au > 0.0)
        assertTrue(res.maxEnergyShiftEv > 0.0)
    }

    @Test fun criticalIonizationCalculation() {
        val res = StrongFieldPhysics.calculateCriticalIonization(800.0)
        assertEquals(3.50, res.criticalIonizationPercent, 0.5)
        assertTrue(StrongFieldPhysics.metallicFilters.isNotEmpty())
    }

    @Test fun bIntegralCalculation() {
        val fsMaterial = StrongFieldPhysics.nonlinearMaterials[0]
        val res = StrongFieldPhysics.calculateBIntegral(
            wavelengthNm = 800.0,
            peakIntensityWcm2 = 1e11,
            mediumThicknessMm = 5.0,
            n0 = fsMaterial.n0,
            n2Cm2W = fsMaterial.n2Cm2W,
            pulseEnergyUj = 1000.0,
            pulseDurationFs = 30.0
        )
        // B = 2pi * 1e6 * 2.7e-16 * 1e11 * 5 / 800 = 1.06 rad
        assertEquals(1.06, res.bIntegralRad, 0.05)
        // P_crit for fused silica at 800nm is ~2.45 MW
        assertEquals(2.45, res.criticalPowerMw, 0.1)
    }

    @Test fun opticsToFocusAndRelativisticScaling() {
        val res = StrongFieldPhysics.calculateGaussianBeamFromOptics(
            wavelengthNm = 800.0,
            pulseEnergyUj = 1000.0,
            pulseDurationFs = 30.0,
            inputDiameter1e2Mm = 10.0,
            focalLengthMm = 500.0,
            mSquared = 1.0,
            repetitionRateKhz = 1.0,
        )
        // w0 = 800e-6 * 500 / (pi * 5) = 0.025465 mm = 25.465 um
        assertEquals(25.465, res.waistRadiusUm, 0.05)
        assertEquals(1.0, res.averagePowerW ?: 0.0, 1e-4)
        assertEquals(50.0, res.fNumber, 1e-3)
        assertTrue(res.peakIntensityWcm2 > 1e15)
        assertTrue(res.criticalPlasmaDensityCm3 > 1e21)
        assertTrue(res.relativisticUpEv > 0.0)
        assertEquals(1.0, StrongFieldPhysics.relativisticGamma(0.0), 1e-6)
    }

    @Test fun multiElementDispersionAndCompressors() {
        val silica = StrongFieldPhysics.opticalMaterials[0]
        val tod = StrongFieldPhysics.calculateTodFromSellmeier(800.0, silica)
        assertEquals(27.5, tod, 2.5)

        val stack = listOf(
            StrongFieldPhysics.OpticalStackItem(silica, 2.0),
            StrongFieldPhysics.OpticalStackItem(StrongFieldPhysics.opticalMaterials[1], 3.0),
        )
        val beamline = StrongFieldPhysics.calculateBeamlineDispersion(30.0, 800.0, stack)
        assertTrue(beamline.totalGddFs2 > 100.0)
        assertTrue(beamline.totalTodFs3 > 50.0)
        assertTrue(beamline.broadenedDurationFs > 30.0)

        val grating = StrongFieldPhysics.calculateTreacyGratingCompressor(
            wavelengthNm = 800.0,
            grooveDensityLinesPerMm = 1200.0,
            incidenceAngleDeg = 35.0,
            perpendicularSeparationMm = 100.0,
            doublePass = true,
        )
        assertTrue("Grating compressor GDD must be negative", grating.gddFs2 < -1e4)
        assertTrue("Grating compressor TOD must be positive", grating.todFs3 > 0.0)

        val prism = StrongFieldPhysics.calculatePrismCompressor(
            wavelengthNm = 800.0,
            material = silica,
            apexToApexSeparationMm = 400.0,
            glassInsertionMm = 5.0,
            doublePass = true,
        )
        assertTrue("Prism compressor net GDD should be negative at 400 mm separation", prism.gddFs2 < 0.0)
    }

    @Test fun gasJetPhaseMatchingAndXuvFlux() {
        val ar = StrongFieldPhysics.hhgGasTargets[2]
        val pm = StrongFieldPhysics.calculateGasJetPhaseMatching(
            wavelengthNm = 800.0,
            harmonicOrder = 25,
            pressureMbar = 50.0,
            temperatureK = 300.0,
            ionizationFractionPercent = 2.0,
            deltaPerAtm = ar.deltaPerAtm,
            crossSectionMb = ar.typicalCrossSectionMb,
            rayleighLengthMm = 10.0,
        )
        assertTrue(pm.numberDensityCm3 > 1e18)
        assertTrue(pm.absorptionLengthMm > 0.1)
        assertEquals(3.0 * pm.absorptionLengthMm, pm.optimalMediumLengthMm, 1e-4)
        assertTrue(pm.coherenceLengthMm > 0.0)

        val flux = StrongFieldPhysics.calculateXuvFluxFromEnergy(
            photonEnergyEv = 38.75,
            pulseEnergyNj = 1.0,
            repetitionRateKhz = 1.0,
        )
        assertTrue(flux.photonsPerPulse > 1e8)
        assertEquals(1.0, flux.averagePowerUw ?: 0.0, 1e-3)
        val back = StrongFieldPhysics.calculateXuvFluxFromPhotons(38.75, flux.photonsPerPulse, 1.0)
        assertEquals(1.0, back.pulseEnergyNj, 1e-6)
    }

    @Test fun spectrometerCalibrationModels() {
        val etof = StrongFieldPhysics.calculateEtofFromEnergy(
            kineticEnergyEv = 20.0,
            driftLengthM = 1.0,
            biasVoltageV = 0.0,
            timeResolutionNs = 1.0,
        )
        val etofBack = StrongFieldPhysics.calculateEtofFromFlightTime(
            flightTimeNs = etof.flightTimeNs,
            driftLengthM = 1.0,
            biasVoltageV = 0.0,
            timeResolutionNs = 1.0,
        )
        assertEquals(20.0, etofBack.kineticEnergyEv, 1e-4)
        assertTrue((etof.energyResolutionEv ?: 0.0) > 0.0)

        val vmi = StrongFieldPhysics.calculateVmiFromEnergy(
            kineticEnergyEv = 15.0,
            repellerVoltageV = 2000.0,
            driftLengthMm = 300.0,
            geometryFactor = 1.15,
        )
        val vmiBack = StrongFieldPhysics.calculateVmiFromRadius(
            hitRadiusMm = vmi.hitRadiusMm,
            repellerVoltageV = 2000.0,
            driftLengthMm = 300.0,
            geometryFactor = 1.15,
        )
        assertEquals(15.0, vmiBack.kineticEnergyEv, 1e-4)

        val grating = StrongFieldPhysics.calculateXuvGrazingGrating(
            wavelengthNm = 30.0,
            grooveDensityLinesPerMm = 1200.0,
            grazingIncidenceDeg = 3.0,
            diffractionOrder = 1,
            detectorDistanceMm = 235.0,
        )
        assertTrue(grating.grazingOutAngleDeg > 3.0)
        assertTrue(grating.detectorPositionMm > 0.0)
        assertTrue(grating.linearDispersionNmPerMm > 0.0)
    }

    @Test fun curveSamplersProduceValidBounds() {
        val adk = StrongFieldPhysics.sampleAdkPulseCurve(2e14, 30.0, 15.76)
        assertTrue(adk.size > 50)
        assertTrue(adk.last().ionizationFraction in 0.0..1.0)

        val caustic = StrongFieldPhysics.sampleBeamCaustic(25.0, 5.0)
        assertEquals(25.0, caustic[caustic.size / 2].radiusUm, 1e-4)

        val transAl = StrongFieldPhysics.metallicFilterTransmission("Aluminum (Al)", 40.0)
        assertTrue(transAl > 0.3)
    }
}
