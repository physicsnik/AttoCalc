package com.xinhua.strongfieldconverter.physics

import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object StrongFieldPhysics {
    const val HC_EV_NM = 1239.8419843320026
    const val AU_FIELD_VM = 5.14220675112e11
    const val INTENSITY_PER_AU_W_CM2 = 3.5094452e16
    const val HARTREE_EV = 27.211386245981
    const val EV_TO_J = 1.602176634e-19
    const val EV_TO_WAVENUMBER_CM = 8065.543937
    const val EV_TO_KELVIN = 11604.518121
    const val PLANCK_EV_S = 4.135667696e-15
    const val AU_TIME_S = 2.4188843265864e-17
    const val BOHR_RADIUS_ANGSTROM = 0.5291772109

    fun photonEnergyEv(wavelengthNm: Double) = HC_EV_NM / requirePositive(wavelengthNm)
    fun wavelengthNmFromEv(energyEv: Double) = HC_EV_NM / requirePositive(energyEv)
    fun frequencyHzFromEv(energyEv: Double) = requirePositive(energyEv) / PLANCK_EV_S
    fun fieldAu(intensityWcm2: Double) = sqrt(requireNonNegative(intensityWcm2) / INTENSITY_PER_AU_W_CM2)
    fun fieldVm(intensityWcm2: Double) = fieldAu(intensityWcm2) * AU_FIELD_VM

    fun ponderomotiveEnergyEv(intensityWcm2: Double, wavelengthNm: Double): Double {
        val wavelengthUm = requirePositive(wavelengthNm) / 1000.0
        return 9.337e-14 * requireNonNegative(intensityWcm2) * wavelengthUm * wavelengthUm
    }

    fun keldysh(intensityWcm2: Double, wavelengthNm: Double, ionizationPotentialEv: Double): Double {
        val up = ponderomotiveEnergyEv(intensityWcm2, wavelengthNm)
        require(up > 0.0) { "Intensity must be greater than zero." }
        return sqrt(requirePositive(ionizationPotentialEv) / (2.0 * up))
    }

    fun opticalPeriodFs(wavelengthNm: Double) = requirePositive(wavelengthNm) / 299.792458
    fun minimumPhotonOrder(ionizationPotentialEv: Double, photonEnergyEv: Double) =
        ceil(requirePositive(ionizationPotentialEv) / requirePositive(photonEnergyEv)).toInt()

    // --- Barrier Suppression Ionization (BSI / OBI) ---
    fun bsiCriticalFieldAu(ionizationPotentialEv: Double, residualCharge: Int = 1): Double {
        val ipAu = requirePositive(ionizationPotentialEv) / HARTREE_EV
        val z = requirePositive(residualCharge.toDouble()).toInt()
        return (ipAu * ipAu) / (4.0 * z)
    }

    fun bsiCriticalIntensityWcm2(ionizationPotentialEv: Double, residualCharge: Int = 1): Double {
        val fCritAu = bsiCriticalFieldAu(ionizationPotentialEv, residualCharge)
        return fCritAu * fCritAu * INTENSITY_PER_AU_W_CM2
    }

    // --- ADK Ionization Rate ---
    fun lnGamma(x: Double): Double {
        val p = doubleArrayOf(
            676.5203681218851, -1259.139216722289, 771.3234287776531,
            -176.61502916214059, 12.507343278686905, -0.13857109526572012,
            9.984369578019571e-6, 1.5056327351493116e-7,
        )
        var y = x
        if (y < 0.5) return ln(Math.PI) - ln(sin(Math.PI * y)) - lnGamma(1.0 - y)
        y -= 1.0
        var base = 0.99999999999980993
        for (i in p.indices) {
            base += p[i] / (y + i + 1)
        }
        val t = (y + p.size) - 0.5
        return (0.5 * ln(2.0 * Math.PI) + (y + 0.5) * ln(t)) - t + ln(base)
    }

    fun gamma(x: Double) = exp(lnGamma(x))

    fun adkRatePerSecond(intensityWcm2: Double, ionizationPotentialEv: Double, residualCharge: Int = 1): Double {
        val fieldAu = fieldAu(intensityWcm2)
        if (fieldAu <= 1e-12) return 0.0
        val ipAu = requirePositive(ionizationPotentialEv) / HARTREE_EV
        val z = requirePositive(residualCharge.toDouble())
        val nStar = z / sqrt(2.0 * ipAu)
        val cNstarSq = 2.0.pow(2.0 * nStar) / (nStar * gamma(2.0 * nStar + 1.0))
        val kappa = sqrt(2.0 * ipAu)
        val exponent = -2.0 * kappa.pow(3.0) / (3.0 * fieldAu)
        if (exponent < -700.0) return 0.0
        val pref = cNstarSq * ipAu * sqrt(3.0 * fieldAu / (Math.PI * kappa.pow(3.0)))
        val factor = (2.0 * kappa.pow(3.0) / fieldAu).pow(2.0 * nStar - 1.0)
        val rateAu = pref * factor * exp(exponent)
        return rateAu / AU_TIME_S
    }

    // --- Integrated Pulse Ionization Yield ---
    data class IntegratedIonizationResult(
        val ionizationFractionPercent: Double,
        val ionizationFraction: Double,
        val totalIntegratedRate: Double,
        val isSaturated: Boolean,
    )

    fun calculateIntegratedIonizationYield(
        peakIntensityWcm2: Double,
        pulseDurationFs: Double,
        ionizationPotentialEv: Double,
        residualCharge: Int = 1,
        steps: Int = 200,
    ): IntegratedIonizationResult {
        val i0 = requireNonNegative(peakIntensityWcm2)
        val tauS = requirePositive(pulseDurationFs) * 1e-15
        val ip = requirePositive(ionizationPotentialEv)

        if (i0 <= 0.0) {
            return IntegratedIonizationResult(
                ionizationFractionPercent = 0.0,
                ionizationFraction = 0.0,
                totalIntegratedRate = 0.0,
                isSaturated = false,
            )
        }

        val tMin = -3.0 * tauS
        val tMax = 3.0 * tauS
        val dt = (tMax - tMin) / steps
        val alpha = 4.0 * ln(2.0) / (tauS * tauS)

        var integral = 0.0
        for (i in 0..steps) {
            val t = tMin + i * dt
            val intensityT = i0 * exp(-alpha * t * t)
            val rate = adkRatePerSecond(intensityT, ip, residualCharge)
            val weight = if (i == 0 || i == steps) 0.5 else 1.0
            integral += weight * rate * dt
        }

        val fraction = 1.0 - exp(-integral)
        val percent = fraction * 100.0

        return IntegratedIonizationResult(
            ionizationFractionPercent = percent,
            ionizationFraction = fraction,
            totalIntegratedRate = integral,
            isSaturated = percent >= 99.0,
        )
    }

    // --- Gaussian Beam Optics ---
    data class GaussianBeamResult(
        val peakIntensityWcm2: Double,
        val peakElectricFieldVm: Double,
        val rayleighLengthMm: Double,
        val confocalParameterMm: Double,
        val spotAreaCm2: Double,
        val quiverAmplitudeAngstrom: Double,
        val normalizedVectorPotentialA0: Double,
    )

    fun calculateGaussianBeam(
        wavelengthNm: Double,
        pulseEnergyUj: Double,
        pulseDurationFs: Double,
        beamDiameterFwhmUm: Double,
    ): GaussianBeamResult {
        val wlNm = requirePositive(wavelengthNm)
        val energyJ = requirePositive(pulseEnergyUj) * 1e-6
        val durationS = requirePositive(pulseDurationFs) * 1e-15
        val fwhmUm = requirePositive(beamDiameterFwhmUm)
        val waistUm = fwhmUm / 1.17741002
        val waistCm = waistUm * 1e-4
        val wavelengthUm = wlNm / 1000.0

        val temporalFactor = sqrt(Math.PI / (4.0 * ln(2.0)))
        val peakPowerWatts = energyJ / (durationS * temporalFactor)

        val spotAreaCm2 = Math.PI * waistCm * waistCm
        val peakIntensityWcm2 = 2.0 * peakPowerWatts / spotAreaCm2

        val fieldVm = fieldVm(peakIntensityWcm2)
        val fieldAuVal = fieldAu(peakIntensityWcm2)

        // waistUm in um, wlNm in nm -> (pi * waistUm^2) / wlNm is in mm
        val rayleighLengthMm = (Math.PI * waistUm * waistUm) / wlNm
        val confocalParameterMm = 2.0 * rayleighLengthMm

        val photonEv = photonEnergyEv(wlNm)
        val omegaAu = photonEv / HARTREE_EV
        val quiverAu = fieldAuVal / (omegaAu * omegaAu)
        val quiverAngstrom = quiverAu * BOHR_RADIUS_ANGSTROM

        val a0 = 0.855e-9 * wavelengthUm * sqrt(peakIntensityWcm2)

        return GaussianBeamResult(
            peakIntensityWcm2 = peakIntensityWcm2,
            peakElectricFieldVm = fieldVm,
            rayleighLengthMm = rayleighLengthMm,
            confocalParameterMm = confocalParameterMm,
            spotAreaCm2 = spotAreaCm2,
            quiverAmplitudeAngstrom = quiverAngstrom,
            normalizedVectorPotentialA0 = a0,
        )
    }

    // --- Pulse Bandwidth & Transform Limit ---
    enum class PulseShape(val tbp: Double) {
        GAUSSIAN(0.441271),
        SECH2(0.314826),
    }

    data class TransformLimitResult(
        val pulseDurationFs: Double,
        val wavelengthBandwidthNm: Double,
        val frequencyBandwidthThz: Double,
        val energyBandwidthEv: Double,
        val timeBandwidthProduct: Double,
    )

    fun calculateTransformLimitFromDuration(
        centralWavelengthNm: Double,
        pulseDurationFs: Double,
        shape: PulseShape = PulseShape.GAUSSIAN,
    ): TransformLimitResult {
        val wl = requirePositive(centralWavelengthNm)
        val tau = requirePositive(pulseDurationFs)
        val tbp = shape.tbp
        val dNuThz = (tbp * 1000.0) / tau
        val dLambdaNm = (dNuThz * wl * wl) / 299792.458
        val dEv = 4.135667696e-3 * dNuThz
        return TransformLimitResult(tau, dLambdaNm, dNuThz, dEv, tbp)
    }

    fun calculateTransformLimitFromWavelengthBandwidth(
        centralWavelengthNm: Double,
        bandwidthNm: Double,
        shape: PulseShape = PulseShape.GAUSSIAN,
    ): TransformLimitResult {
        val wl = requirePositive(centralWavelengthNm)
        val dLambda = requirePositive(bandwidthNm)
        val tbp = shape.tbp
        val dNuThz = (299792.458 * dLambda) / (wl * wl)
        val tauFs = (tbp * 1000.0) / dNuThz
        val dEv = 4.135667696e-3 * dNuThz
        return TransformLimitResult(tauFs, dLambda, dNuThz, dEv, tbp)
    }

    // --- Pump-Probe Timing & Stage Displacement ---
    data class PumpProbeTimingResult(
        val timeDelayFs: Double,
        val timeDelayPs: Double,
        val opticalPathDisplacementUm: Double,
        val stageDisplacementUm: Double,
        val stageDisplacementMm: Double,
        val passes: Int,
    )

    fun calculatePumpProbeFromDelay(
        delayFs: Double,
        isRetroreflector: Boolean = true,
    ): PumpProbeTimingResult {
        val dt = requirePositive(delayFs)
        val passes = if (isRetroreflector) 2 else 1
        val cUmFs = 0.299792458
        val pathUm = dt * cUmFs
        val stageUm = pathUm / passes
        return PumpProbeTimingResult(
            timeDelayFs = dt,
            timeDelayPs = dt / 1000.0,
            opticalPathDisplacementUm = pathUm,
            stageDisplacementUm = stageUm,
            stageDisplacementMm = stageUm / 1000.0,
            passes = passes,
        )
    }

    fun calculatePumpProbeFromStageDisplacement(
        stageDisplacementUm: Double,
        isRetroreflector: Boolean = true,
    ): PumpProbeTimingResult {
        val stageUm = requirePositive(stageDisplacementUm)
        val passes = if (isRetroreflector) 2 else 1
        val cUmFs = 0.299792458
        val pathUm = stageUm * passes
        val dt = pathUm / cUmFs
        return PumpProbeTimingResult(
            timeDelayFs = dt,
            timeDelayPs = dt / 1000.0,
            opticalPathDisplacementUm = pathUm,
            stageDisplacementUm = stageUm,
            stageDisplacementMm = stageUm / 1000.0,
            passes = passes,
        )
    }

    // --- Dispersion & Sellmeier Materials (refractiveindex.info standard coefficients) ---
    data class SellmeierCoefficients(
        val name: String,
        val b1: Double, val c1: Double,
        val b2: Double, val c2: Double,
        val b3: Double, val c3: Double,
    )

    val opticalMaterials = listOf(
        SellmeierCoefficients("Fused Silica (SiO₂)", 0.6961663, 0.00467914826, 0.4079426, 0.0135120631, 0.8974794, 97.9340025),
        SellmeierCoefficients("Calcium Fluoride (CaF₂)", 0.5675888, 0.00252643, 0.4710914, 0.01003909, 3.8484723, 1200.556),
        SellmeierCoefficients("N-BK7 (BK7)", 1.03961212, 0.0060069867, 0.231792344, 0.0200179144, 1.01046945, 103.560653),
        SellmeierCoefficients("SF10", 1.62153902, 0.0122241457, 0.256287572, 0.0595736775, 1.64447552, 121.419947),
        SellmeierCoefficients("SF11", 1.73759244, 0.013188707, 0.313747346, 0.0623068143, 1.89877871, 155.23629),
        SellmeierCoefficients("Magnesium Fluoride (MgF₂)", 0.48755108, 0.00186774, 0.39875031, 0.00891753, 2.3120353, 560.0125),
        SellmeierCoefficients("Lithium Fluoride (LiF) [Li 1976]", 0.92549, 0.07376 * 0.07376, 6.96747, 32.790 * 32.790, 0.0, 1.0),
    )

    private fun refractiveIndexSellmeier(lamUm: Double, material: SellmeierCoefficients): Double {
        val lam2 = lamUm * lamUm
        val t1 = (material.b1 * lam2) / (lam2 - material.c1)
        val t2 = (material.b2 * lam2) / (lam2 - material.c2)
        val t3 = if (material.b3 != 0.0) (material.b3 * lam2) / (lam2 - material.c3) else 0.0
        return sqrt(1.0 + t1 + t2 + t3)
    }

    fun calculateGvdFromSellmeier(wavelengthNm: Double, material: SellmeierCoefficients): Double {
        val lamUm = requirePositive(wavelengthNm) / 1000.0
        val n = refractiveIndexSellmeier(lamUm, material)
        val h = 1e-5
        val nPlus = refractiveIndexSellmeier(lamUm + h, material)
        val nMinus = refractiveIndexSellmeier(lamUm - h, material)
        val d2nDlam2 = (nPlus - 2.0 * n + nMinus) / (h * h)
        val cUmFs = 0.299792458
        return (lamUm.pow(3.0) / (2.0 * Math.PI * cUmFs * cUmFs)) * d2nDlam2 * 1000.0
    }

    data class DispersionResult(
        val initialDurationFs: Double,
        val totalGddFs2: Double,
        val broadenedDurationFs: Double,
        val stretchFactor: Double,
        val chirpParameterC: Double,
        val materialGvdFs2Mm: Double?,
    )

    fun calculateDispersion(
        initialDurationFs: Double,
        gddFs2: Double,
        materialGvdFs2Mm: Double? = null,
    ): DispersionResult {
        val tau0 = requirePositive(initialDurationFs)
        val fourLn2 = 2.772588722239781
        val chirpC = (fourLn2 * gddFs2) / (tau0 * tau0)
        val stretch = sqrt(1.0 + chirpC * chirpC)
        val tauOut = tau0 * stretch
        return DispersionResult(
            initialDurationFs = tau0,
            totalGddFs2 = gddFs2,
            broadenedDurationFs = tauOut,
            stretchFactor = stretch,
            chirpParameterC = chirpC,
            materialGvdFs2Mm = materialGvdFs2Mm,
        )
    }

    // --- Nonlinear Optics & B-Integral / Self-Focusing ---
    data class NonlinearMaterial(
        val name: String,
        val n0: Double,
        val n2Cm2W: Double,
    )

    val nonlinearMaterials = listOf(
        NonlinearMaterial("Fused Silica (SiO₂)", 1.453, 2.7e-16),
        NonlinearMaterial("Sapphire (Al₂O₃)", 1.760, 3.1e-16),
        NonlinearMaterial("Calcium Fluoride (CaF₂)", 1.433, 1.9e-16),
        NonlinearMaterial("N-BK7 (BK7)", 1.517, 3.4e-16),
        NonlinearMaterial("YAG Crystal", 1.820, 6.2e-16),
        NonlinearMaterial("Air (1 bar)", 1.00027, 3.0e-19),
        NonlinearMaterial("Argon (1 bar)", 1.00028, 1.0e-19),
        NonlinearMaterial("Custom", 1.500, 2.5e-16),
    )

    data class BIntegralResult(
        val bIntegralRad: Double,
        val criticalPowerMw: Double,
        val criticalPowerGw: Double,
        val laserPeakPowerMw: Double,
        val peakPowerRatio: Double,
        val safetyAssessment: String,
    )

    fun calculateBIntegral(
        wavelengthNm: Double,
        peakIntensityWcm2: Double,
        mediumThicknessMm: Double,
        n0: Double,
        n2Cm2W: Double,
        pulseEnergyUj: Double? = null,
        pulseDurationFs: Double? = null,
    ): BIntegralResult {
        val wlNm = requirePositive(wavelengthNm)
        val i0 = requirePositive(peakIntensityWcm2)
        val thicknessMm = requirePositive(mediumThicknessMm)
        val refIndex0 = requirePositive(n0)
        val refIndex2 = requirePositive(n2Cm2W)

        val bRad = (2.0 * Math.PI * 1e6 * refIndex2 * i0 * thicknessMm) / wlNm

        val wlCm = wlNm * 1e-7
        val pCritWatts = (3.77 * wlCm * wlCm) / (8.0 * Math.PI * refIndex0 * refIndex2)
        val pCritMw = pCritWatts / 1e6
        val pCritGw = pCritWatts / 1e9

        var pPeakMw = 0.0
        var ratio = 0.0
        if (pulseEnergyUj != null && pulseDurationFs != null && pulseEnergyUj > 0 && pulseDurationFs > 0) {
            val energyJ = pulseEnergyUj * 1e-6
            val durationS = pulseDurationFs * 1e-15
            val temporalFactor = sqrt(Math.PI / (4.0 * ln(2.0)))
            val pPeakWatts = energyJ / (durationS * temporalFactor)
            pPeakMw = pPeakWatts / 1e6
            ratio = pPeakWatts / pCritWatts
        }

        val assessment = when {
            bRad < 1.0 -> "Low B-integral (< 1 rad): Minimal nonlinear phase shift. Ideal for high-power laser beam propagation."
            bRad <= 3.0 -> "Moderate B-integral (1-3 rad): Acceptable phase shift; minor spatial self-phase modulation."
            bRad <= 5.0 -> "High B-integral (3-5 rad): High risk of small-scale self-focusing & spatial beam degradation."
            else -> "CRITICAL B-INTEGRAL (> 5 rad): Extreme risk of beam collapse, optical breakdown, and damage!"
        }

        return BIntegralResult(
            bIntegralRad = bRad,
            criticalPowerMw = pCritMw,
            criticalPowerGw = pCritGw,
            laserPeakPowerMw = pPeakMw,
            peakPowerRatio = ratio,
            safetyAssessment = assessment,
        )
    }

    // --- RABBITT & Photoelectron Spectrum ---
    data class RabbittResult(
        val fundamentalPhotonEnergyEv: Double,
        val sidebandOrder: Int,
        val sidebandPhotonEnergyEv: Double,
        val sidebandPhotoelectronKineticEnergyEv: Double,
        val lowerOddHarmonicEv: Double,
        val upperOddHarmonicEv: Double,
        val oscillationPeriodFs: Double,
        val phaseToDelaySensitivityAsPerRad: Double,
    )

    fun calculateRabbitt(
        wavelengthNm: Double,
        ionizationPotentialEv: Double,
        sidebandOrder: Int,
    ): RabbittResult {
        val wl = requirePositive(wavelengthNm)
        val ip = requirePositive(ionizationPotentialEv)
        val q = requirePositive(sidebandOrder.toDouble()).toInt()
        val hw0 = photonEnergyEv(wl)

        val sbPhoton = q * hw0
        val sbKe = sbPhoton - ip
        val lowerOdd = (q - 1) * hw0
        val upperOdd = (q + 1) * hw0

        val tOscFs = opticalPeriodFs(wl) / 2.0
        val sensAsRad = (opticalPeriodFs(wl) * 1000.0) / (4.0 * Math.PI)

        return RabbittResult(
            fundamentalPhotonEnergyEv = hw0,
            sidebandOrder = q,
            sidebandPhotonEnergyEv = sbPhoton,
            sidebandPhotoelectronKineticEnergyEv = sbKe,
            lowerOddHarmonicEv = lowerOdd,
            upperOddHarmonicEv = upperOdd,
            oscillationPeriodFs = tOscFs,
            phaseToDelaySensitivityAsPerRad = sensAsRad,
        )
    }

    // --- Attosecond Streaking ---
    data class StreakingResult(
        val vectorPotentialA0Au: Double,
        val maxEnergyShiftEv: Double,
        val maxStreakingSlopeEvPerAs: Double,
        val electronMomentumAu: Double,
    )

    fun calculateAttosecondStreaking(
        irIntensityWcm2: Double,
        irWavelengthNm: Double,
        photoelectronKineticEnergyEv: Double,
    ): StreakingResult {
        val i0 = requirePositive(irIntensityWcm2)
        val wl = requirePositive(irWavelengthNm)
        val keEv = requirePositive(photoelectronKineticEnergyEv)

        val hw0Ev = photonEnergyEv(wl)
        val hw0Au = hw0Ev / HARTREE_EV
        val f0Au = fieldAu(i0)
        val a0Au = f0Au / hw0Au

        val keAu = keEv / HARTREE_EV
        val p0Au = sqrt(2.0 * keAu)

        val maxShiftAu = p0Au * a0Au + 0.5 * a0Au * a0Au
        val maxShiftEv = maxShiftAu * HARTREE_EV

        val slopeAu = p0Au * f0Au
        val slopeEvAs = (slopeAu * HARTREE_EV) / (AU_TIME_S * 1e18)

        return StreakingResult(
            vectorPotentialA0Au = a0Au,
            maxEnergyShiftEv = maxShiftEv,
            maxStreakingSlopeEvPerAs = slopeEvAs,
            electronMomentumAu = p0Au,
        )
    }

    // --- Critical Ionization & Phase Matching ---
    data class CriticalIonizationResult(
        val criticalIonizationPercent: Double,
        val plasmaDispersionNote: String,
    )

    fun calculateCriticalIonization(
        wavelengthNm: Double,
        gasDispersionDeltaPerAtm: Double = 2.8e-4,
    ): CriticalIonizationResult {
        val wlM = requirePositive(wavelengthNm) * 1e-9
        val delta = requirePositive(gasDispersionDeltaPerAtm)
        val reM = 2.8179403262e-15
        val nAtmM3 = 2.6867811e25
        val ratio = (reM * nAtmM3 * wlM * wlM) / (2.0 * Math.PI * delta)
        val etaCrit = (1.0 / (1.0 + ratio)) * 100.0
        return CriticalIonizationResult(
            criticalIonizationPercent = etaCrit,
            plasmaDispersionNote = "Ionization above ${String.format(java.util.Locale.US, "%.2f", etaCrit)}% causes plasma dispersion to exceed neutral gas dispersion, suppressing coherent HHG buildup.",
        )
    }

    // --- Attosecond Metallic Thin-Film Filter Database ---
    data class MetallicFilter(
        val element: String,
        val passbandEv: String,
        val edgeNote: String,
    )

    val metallicFilters = listOf(
        MetallicFilter("Aluminum (Al)", "15 - 72.7 eV", "L2,3 absorption edge at 72.7 eV; blocks fundamental IR"),
        MetallicFilter("Zirconium (Zr)", "60 - 100 eV", "N2,3 absorption edge; high transmission for 70-90 eV"),
        MetallicFilter("Titanium (Ti)", "30 - 45 eV", "M2,3 absorption edge; transmits 30-42 eV plateau"),
        MetallicFilter("Tin (Sn)", "15 - 24 eV", "N4,5 absorption edge; selects low-order harmonics"),
        MetallicFilter("Indium (In)", "11 - 16.5 eV", "Passband for VUV harmonics near threshold"),
        MetallicFilter("Silicon (Si)", "30 - 99 eV", "L2,3 absorption edge at 99 eV"),
    )

    private fun requirePositive(value: Double): Double {
        require(value.isFinite() && value > 0.0) { "Value must be finite and positive." }
        return value
    }
    private fun requireNonNegative(value: Double): Double {
        require(value.isFinite() && value >= 0.0) { "Value must be finite and non-negative." }
        return value
    }
}
