package com.xx.attocalc.physics

import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

object StrongFieldPhysics {
    const val ELECTRON_REST_ENERGY_EV = 510998.950
    const val ELECTRON_MASS_KG = 9.1093837015e-31
    const val ELEMENTARY_CHARGE_C = 1.602176634e-19
    const val SPEED_OF_LIGHT_M_S = 299792458.0
    const val BOLTZMANN_J_K = 1.380649e-23
    const val VACUUM_PERMITTIVITY_F_M = 8.8541878128e-12
    const val AVOGADRO_PER_MOL = 6.02214076e23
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
        SellmeierCoefficients("Sapphire (Al₂O₃, o-ray)", 1.4313493, 0.0052799261, 0.65054713, 0.0142382647, 5.3414021, 325.017834),
        SellmeierCoefficients("Air (1 atm, 15 °C)", 0.05792105e-3, 238.0185.let { 1.0 / it }, 0.00167917e-3, 57.362.let { 1.0 / it }, 0.0, 1.0),
    )

    private fun refractiveIndexSellmeier(lamUm: Double, material: SellmeierCoefficients): Double {
        if (material.name.startsWith("Air")) {
            // Peck & Reeder (1972) dispersion formula for dry air at 15 °C, 1 atm
            val invLam2 = 1.0 / (lamUm * lamUm)
            val nMinus1 = (5791817.0 / (238.0185 - invLam2) + 167909.0 / (57.362 - invLam2)) * 1e-8
            return 1.0 + nMinus1
        }
        val lam2 = lamUm * lamUm
        val t1 = (material.b1 * lam2) / (lam2 - material.c1)
        val t2 = (material.b2 * lam2) / (lam2 - material.c2)
        val t3 = if (material.b3 != 0.0) (material.b3 * lam2) / (lam2 - material.c3) else 0.0
        return sqrt(1.0 + t1 + t2 + t3)
    }

    fun calculateRefractiveIndex(wavelengthNm: Double, material: SellmeierCoefficients): Double {
        return refractiveIndexSellmeier(requirePositive(wavelengthNm) / 1000.0, material)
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

    fun calculateTodFromSellmeier(wavelengthNm: Double, material: SellmeierCoefficients): Double {
        val lamUm = requirePositive(wavelengthNm) / 1000.0
        val h = 1e-4
        val nP2 = refractiveIndexSellmeier(lamUm + 2.0 * h, material)
        val nP1 = refractiveIndexSellmeier(lamUm + h, material)
        val n0 = refractiveIndexSellmeier(lamUm, material)
        val nM1 = refractiveIndexSellmeier(lamUm - h, material)
        val nM2 = refractiveIndexSellmeier(lamUm - 2.0 * h, material)
        val d2nDlam2 = (nP1 - 2.0 * n0 + nM1) / (h * h)
        val d3nDlam3 = (nP2 - 2.0 * nP1 + 2.0 * nM1 - nM2) / (2.0 * h * h * h)
        val cUmFs = 0.299792458
        return -(lamUm.pow(4.0) / (4.0 * Math.PI * Math.PI * cUmFs.pow(3.0))) *
            (3.0 * d2nDlam2 + lamUm * d3nDlam3) * 1000.0
    }

    fun calculateCepSlipRadPerMm(wavelengthNm: Double, material: SellmeierCoefficients): Double {
        val lamUm = requirePositive(wavelengthNm) / 1000.0
        val h = 1e-5
        val n = refractiveIndexSellmeier(lamUm, material)
        val dnDlam = (refractiveIndexSellmeier(lamUm + h, material) - refractiveIndexSellmeier(lamUm - h, material)) / (2.0 * h)
        val ng = n - lamUm * dnDlam
        return 2.0 * Math.PI * (ng - n) / (lamUm * 1e-3) // 1 mm = 1e3 um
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

    data class GaussianBIntegralResult(
        val rayleighLengthMm: Double,
        val axialAverageFactor: Double,
        val weightedBIntegralRad: Double,
    )

    fun calculateGaussianWeightedBIntegral(
        peakBIntegralRad: Double,
        wavelengthNm: Double,
        mediumThicknessMm: Double,
        linearRefractiveIndex: Double,
        waistRadiusUm: Double,
    ): GaussianBIntegralResult {
        require(peakBIntegralRad.isFinite() && peakBIntegralRad >= 0.0) {
            "Peak B-integral must be finite and non-negative."
        }
        val wavelength = requirePositive(wavelengthNm)
        val lengthMm = requirePositive(mediumThicknessMm)
        val refractiveIndex = requirePositive(linearRefractiveIndex)
        val waistMm = requirePositive(waistRadiusUm) * 1e-3
        val rayleighMm = Math.PI * refractiveIndex * waistMm * waistMm / (wavelength * 1e-6)
        val axialFactor = (2.0 * rayleighMm / lengthMm) * atan(lengthMm / (2.0 * rayleighMm))
        return GaussianBIntegralResult(
            rayleighLengthMm = rayleighMm,
            axialAverageFactor = axialFactor,
            weightedBIntegralRad = peakBIntegralRad * axialFactor / (2.0 * sqrt(2.0)),
        )
    }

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

    data class RabbittTrace(
        val minDelayFs: Double,
        val maxDelayFs: Double,
        val minEnergyEv: Double,
        val maxEnergyEv: Double,
        val delayCount: Int,
        val energyCount: Int,
        val normalizedSignal: FloatArray,
        val meanEnergyEvByDelay: DoubleArray,
        val nearbySidebandOrders: IntArray,
        val nearbySidebandEnergiesEv: DoubleArray,
        val oddHarmonicOrders: IntArray,
        val oddHarmonicEnergiesEv: DoubleArray,
        val oscillationPeriodFs: Double,
    ) {
        fun signalAt(delayIndex: Int, energyIndex: Int): Float =
            normalizedSignal[delayIndex * energyCount + energyIndex]
    }

    fun sampleRabbittTrace(
        wavelengthNm: Double,
        ionizationPotentialEv: Double,
        sidebandOrder: Int,
        relativePhaseDeg: Double,
        sidebandBandwidthEv: Double,
        modulationDepth: Double = 0.8,
        delaySamples: Int = 161,
        energySamples: Int = 101,
        cycles: Int = 2,
    ): RabbittTrace {
        val wavelength = requirePositive(wavelengthNm)
        val ionizationPotential = requirePositive(ionizationPotentialEv)
        val order = requirePositive(sidebandOrder.toDouble()).toInt()
        require(relativePhaseDeg.isFinite()) { "Relative phase must be finite." }
        val bandwidth = requirePositive(sidebandBandwidthEv)
        require(modulationDepth.isFinite() && modulationDepth in 0.0..1.0) {
            "Modulation depth must be between 0 and 1."
        }
        require(delaySamples >= 2 && energySamples >= 2) {
            "Trace dimensions must each be at least 2."
        }
        require(cycles > 0) { "The number of cycles must be positive." }

        val photonEnergyEv = photonEnergyEv(wavelength)
        val sidebandEnergyEv = order * photonEnergyEv - ionizationPotential
        require(sidebandEnergyEv > 0.0) {
            "The selected sideband must be above the ionization threshold."
        }
        val nearbyOrders = longArrayOf(order.toLong() - 2L, order.toLong(), order.toLong() + 2L)
            .filter { it in 1..Int.MAX_VALUE.toLong() }
            .map { it.toInt() }
        val nearbyEnergiesEv = nearbyOrders.map { it * photonEnergyEv - ionizationPotential }
        val visibleSidebands = nearbyOrders.zip(nearbyEnergiesEv).filter { it.second > 0.0 }
        val oddOrders = longArrayOf(order.toLong() - 1L, order.toLong() + 1L)
            .filter { it in 1..Int.MAX_VALUE.toLong() }
            .map { it.toInt() }
        val oddEnergiesEv = oddOrders.map { it * photonEnergyEv - ionizationPotential }
        val visibleOddHarmonics = oddOrders.zip(oddEnergiesEv).filter { it.second > 0.0 }
        val oscillationPeriodFs = opticalPeriodFs(wavelength) / 2.0
        val halfSpanFs = oscillationPeriodFs * cycles / 2.0
        val phaseRad = Math.toRadians(relativePhaseDeg)
        val energySigmaEv = bandwidth / 2.354820045
        val visiblePeakEnergies = visibleSidebands.map { it.second } + visibleOddHarmonics.map { it.second }
        val minEnergyEv = (visiblePeakEnergies.minOrNull()!! - 4.0 * energySigmaEv).coerceAtLeast(0.0)
        val maxEnergyEv = visiblePeakEnergies.maxOrNull()!! + 4.0 * energySigmaEv
        val energyStepEv = (maxEnergyEv - minEnergyEv) / (energySamples - 1)
        val signal = FloatArray(delaySamples * energySamples)
        var maximumSignal = 0.0
        val meanEnergy = DoubleArray(delaySamples)
        val oddHarmonicSigmaEv = energySigmaEv

        for (delayIndex in 0 until delaySamples) {
            val delayFs = -halfSpanFs + 2.0 * halfSpanFs * delayIndex / (delaySamples - 1)
            var weightedMeanEnergy = 0.0
            var totalSignal = 0.0
            for (energyIndex in 0 until energySamples) {
                val energyEv = minEnergyEv + energyIndex * energyStepEv
                val index = delayIndex * energySamples + energyIndex
                var intensity = 0.0
                for ((nearbyOrder, centerEnergyEv) in visibleSidebands) {
                    val normalizedEnergy = (energyEv - centerEnergyEv) / energySigmaEv
                    val spectralEnvelope = exp(-0.5 * normalizedEnergy * normalizedEnergy)
                    val neighboringPhase = phaseRad +
                        Math.PI * ((nearbyOrder.toLong() - order.toLong()) / 2L)
                    val interference = 1.0 + modulationDepth *
                        cos(2.0 * Math.PI * delayFs / oscillationPeriodFs + neighboringPhase)
                    val componentSignal = spectralEnvelope * interference
                    intensity += componentSignal
                    weightedMeanEnergy += componentSignal * centerEnergyEv
                    totalSignal += componentSignal
                }
                for ((_, centerEnergyEv) in visibleOddHarmonics) {
                    val normalizedEnergy = (energyEv - centerEnergyEv) / oddHarmonicSigmaEv
                    val oddHarmonicSignal = 2.0 * exp(-0.5 * normalizedEnergy * normalizedEnergy)
                    intensity += oddHarmonicSignal
                    weightedMeanEnergy += oddHarmonicSignal * centerEnergyEv
                    totalSignal += oddHarmonicSignal
                }
                signal[index] = intensity.toFloat()
                maximumSignal = maxOf(maximumSignal, intensity)
            }
            meanEnergy[delayIndex] = if (totalSignal > 0.0) weightedMeanEnergy / totalSignal else sidebandEnergyEv
        }
        if (maximumSignal > 0.0) {
            for (index in signal.indices) signal[index] = (signal[index] / maximumSignal).toFloat()
        }

        return RabbittTrace(
            minDelayFs = -halfSpanFs,
            maxDelayFs = halfSpanFs,
            minEnergyEv = minEnergyEv,
            maxEnergyEv = maxEnergyEv,
            delayCount = delaySamples,
            energyCount = energySamples,
            normalizedSignal = signal,
            meanEnergyEvByDelay = meanEnergy,
            nearbySidebandOrders = visibleSidebands.map { it.first }.toIntArray(),
            nearbySidebandEnergiesEv = visibleSidebands.map { it.second }.toDoubleArray(),
            oddHarmonicOrders = visibleOddHarmonics.map { it.first }.toIntArray(),
            oddHarmonicEnergiesEv = visibleOddHarmonics.map { it.second }.toDoubleArray(),
            oscillationPeriodFs = oscillationPeriodFs,
        )
    }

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
        val lowerOdd = (q - 1.0) * hw0
        val upperOdd = (q + 1.0) * hw0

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

    data class StreakingTrace(
        val minDelayFs: Double,
        val maxDelayFs: Double,
        val minEnergyEv: Double,
        val maxEnergyEv: Double,
        val delayCount: Int,
        val energyCount: Int,
        val normalizedSignal: FloatArray,
        val meanEnergyEvByDelay: DoubleArray,
    ) {
        fun signalAt(delayIndex: Int, energyIndex: Int): Float =
            normalizedSignal[delayIndex * energyCount + energyIndex]
    }

    fun sampleAttosecondStreakingTrace(
        irIntensityWcm2: Double,
        irWavelengthNm: Double,
        photoelectronKineticEnergyEv: Double,
        irPulseDurationFs: Double,
        xuvPulseDurationAs: Double,
        xuvBandwidthEv: Double,
        xuvChirpEvPerFs: Double,
        carrierEnvelopePhaseDeg: Double = 0.0,
        delaySamples: Int = 161,
        energySamples: Int = 121,
    ): StreakingTrace {
        val irDurationFs = requirePositive(irPulseDurationFs)
        val xuvDurationFs = requirePositive(xuvPulseDurationAs / 1000.0)
        val bandwidthEv = requirePositive(xuvBandwidthEv)
        require(xuvChirpEvPerFs.isFinite()) { "XUV chirp must be finite." }
        require(carrierEnvelopePhaseDeg.isFinite()) { "Carrier-envelope phase must be finite." }
        require(delaySamples >= 2 && energySamples >= 2) { "Trace dimensions must each be at least 2." }

        val streaking = calculateAttosecondStreaking(
            irIntensityWcm2 = irIntensityWcm2,
            irWavelengthNm = irWavelengthNm,
            photoelectronKineticEnergyEv = photoelectronKineticEnergyEv,
        )
        val opticalPeriodFs = opticalPeriodFs(irWavelengthNm)
        val omegaPerFs = 2.0 * Math.PI / opticalPeriodFs
        val carrierEnvelopePhaseRad = Math.toRadians(carrierEnvelopePhaseDeg)
        val minDelayFs = -1.5 * irDurationFs
        val maxDelayFs = 1.5 * irDurationFs
        val xuvSigmaFs = xuvDurationFs / 2.354820045
        val energySigmaEv = bandwidthEv / 2.354820045
        val maxShiftEv = streaking.maxEnergyShiftEv
        val chirpRangeEv = abs(xuvChirpEvPerFs) * 3.0 * xuvSigmaFs
        val halfEnergyRangeEv = maxOf(1.0, maxShiftEv + chirpRangeEv + 4.0 * energySigmaEv)
        val minEnergyEv = (photoelectronKineticEnergyEv - halfEnergyRangeEv).coerceAtLeast(0.0)
        val maxEnergyEv = photoelectronKineticEnergyEv + halfEnergyRangeEv
        val energyStepEv = (maxEnergyEv - minEnergyEv) / (energySamples - 1)
        val emissionSamples = 25
        val emissionOffsetsFs = DoubleArray(emissionSamples) { i ->
            val normalizedOffset = -3.0 + 6.0 * i / (emissionSamples - 1)
            normalizedOffset * xuvSigmaFs
        }
        val emissionWeights = DoubleArray(emissionSamples) { i ->
            exp(-0.5 * (emissionOffsetsFs[i] / xuvSigmaFs).pow(2))
        }
        val signal = FloatArray(delaySamples * energySamples)
        val meanEnergy = DoubleArray(delaySamples)
        var maximumSignal = 0.0

        for (delayIndex in 0 until delaySamples) {
            val delayFs = minDelayFs + (maxDelayFs - minDelayFs) * delayIndex / (delaySamples - 1)
            var weightedMeanEnergy = 0.0
            var totalEmissionWeight = 0.0
            for (emissionIndex in 0 until emissionSamples) {
                val emissionOffsetFs = emissionOffsetsFs[emissionIndex]
                val emissionWeight = emissionWeights[emissionIndex]
                val timeFs = delayFs + emissionOffsetFs
                val fieldEnvelope = exp(-2.0 * ln(2.0) * (timeFs / irDurationFs).pow(2))
                val vectorPotentialAu = streaking.vectorPotentialA0Au *
                    fieldEnvelope * sin(omegaPerFs * timeFs + carrierEnvelopePhaseRad)
                val streakShiftEv = (
                    -streaking.electronMomentumAu * vectorPotentialAu +
                        0.5 * vectorPotentialAu * vectorPotentialAu
                    ) * HARTREE_EV
                val emittedEnergyEv = photoelectronKineticEnergyEv +
                    xuvChirpEvPerFs * emissionOffsetFs + streakShiftEv
                weightedMeanEnergy += emittedEnergyEv * emissionWeight
                totalEmissionWeight += emissionWeight

                val firstEnergyIndex = (((emittedEnergyEv - 4.0 * energySigmaEv - minEnergyEv) / energyStepEv)
                    .toInt()).coerceIn(0, energySamples - 1)
                val lastEnergyIndex = (((emittedEnergyEv + 4.0 * energySigmaEv - minEnergyEv) / energyStepEv)
                    .toInt()).coerceIn(0, energySamples - 1)
                for (energyIndex in firstEnergyIndex..lastEnergyIndex) {
                    val energyEv = minEnergyEv + energyIndex * energyStepEv
                    val normalizedOffset = (energyEv - emittedEnergyEv) / energySigmaEv
                    val contribution = emissionWeight * exp(-0.5 * normalizedOffset * normalizedOffset)
                    val signalIndex = delayIndex * energySamples + energyIndex
                    signal[signalIndex] += contribution.toFloat()
                    maximumSignal = maxOf(maximumSignal, signal[signalIndex].toDouble())
                }
            }
            meanEnergy[delayIndex] = weightedMeanEnergy / totalEmissionWeight
        }

        if (maximumSignal > 0.0) {
            for (i in signal.indices) signal[i] = (signal[i] / maximumSignal.toFloat()).coerceIn(0f, 1f)
        }
        return StreakingTrace(
            minDelayFs = minDelayFs,
            maxDelayFs = maxDelayFs,
            minEnergyEv = minEnergyEv,
            maxEnergyEv = maxEnergyEv,
            delayCount = delaySamples,
            energyCount = energySamples,
            normalizedSignal = signal,
            meanEnergyEvByDelay = meanEnergy,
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

    // --- Interactive Curve Samplers ---
    data class IonizationCurvePoint(
        val timeFs: Double,
        val normalizedEnvelope: Double,
        val ionizationFraction: Double,
    )

    fun sampleAdkPulseCurve(
        peakIntensityWcm2: Double,
        pulseDurationFs: Double,
        ionizationPotentialEv: Double,
        residualCharge: Int = 1,
        samples: Int = 80,
    ): List<IonizationCurvePoint> {
        val i0 = requireNonNegative(peakIntensityWcm2)
        val tauFs = requirePositive(pulseDurationFs)
        val ip = requirePositive(ionizationPotentialEv)
        val tMinFs = -2.2 * tauFs
        val tMaxFs = 2.2 * tauFs
        val dtFs = (tMaxFs - tMinFs) / samples
        val dtS = dtFs * 1e-15
        val alpha = 4.0 * ln(2.0) / (tauFs * tauFs)
        val result = ArrayList<IonizationCurvePoint>(samples + 1)
        var integral = 0.0
        var prevRate = 0.0
        for (i in 0..samples) {
            val tFs = tMinFs + i * dtFs
            val env = exp(-alpha * tFs * tFs)
            val rate = if (i0 > 0.0) adkRatePerSecond(i0 * env, ip, residualCharge) else 0.0
            if (i > 0) {
                integral += 0.5 * (prevRate + rate) * dtS
            }
            prevRate = rate
            result.add(IonizationCurvePoint(tFs, env, 1.0 - exp(-integral)))
        }
        return result
    }

    data class BeamCausticPoint(
        val zMm: Double,
        val radiusUm: Double,
    )

    fun sampleBeamCaustic(
        waistUm: Double,
        rayleighLengthMm: Double,
        steps: Int = 60,
    ): List<BeamCausticPoint> {
        val w0 = requirePositive(waistUm)
        val zR = requirePositive(rayleighLengthMm)
        val zMin = -2.2 * zR
        val zMax = 2.2 * zR
        val dz = (zMax - zMin) / steps
        return (0..steps).map { i ->
            val z = zMin + i * dz
            val w = w0 * sqrt(1.0 + (z / zR) * (z / zR))
            BeamCausticPoint(z, w)
        }
    }

    fun metallicFilterTransmission(elementName: String, energyEv: Double): Double {
        if (energyEv <= 0.0) return 0.0
        return when {
            elementName.startsWith("Aluminum") -> when {
                energyEv < 15.0 -> (energyEv / 15.0).pow(3.0) * 0.05
                energyEv <= 72.7 -> 0.58 * exp(-((energyEv - 45.0) / 55.0).pow(2.0)) + 0.12
                else -> 0.03 * exp(-(energyEv - 72.7) / 18.0)
            }
            elementName.startsWith("Zirconium") -> when {
                energyEv < 48.0 -> 0.02
                energyEv in 48.0..60.0 -> 0.02 + 0.46 * ((energyEv - 48.0) / 12.0)
                energyEv in 60.0..100.0 -> 0.52 * exp(-((energyEv - 82.0) / 28.0).pow(2.0))
                else -> 0.08 * exp(-(energyEv - 100.0) / 25.0)
            }
            elementName.startsWith("Titanium") -> when {
                energyEv < 24.0 -> 0.02
                energyEv in 24.0..30.0 -> 0.02 + 0.36 * ((energyEv - 24.0) / 6.0)
                energyEv in 30.0..45.0 -> 0.42
                else -> 0.04 * exp(-(energyEv - 45.0) / 12.0)
            }
            elementName.startsWith("Tin") -> when {
                energyEv < 13.0 -> 0.02
                energyEv in 13.0..15.0 -> 0.02 + 0.42 * ((energyEv - 13.0) / 2.0)
                energyEv in 15.0..24.0 -> 0.45 * exp(-((energyEv - 19.5) / 8.0).pow(2.0))
                else -> 0.02
            }
            elementName.startsWith("Indium") -> when {
                energyEv < 10.0 -> 0.01
                energyEv in 10.0..16.5 -> 0.40 * exp(-((energyEv - 13.5) / 4.5).pow(2.0))
                else -> 0.01
            }
            elementName.startsWith("Silicon") -> when {
                energyEv < 25.0 -> 0.02
                energyEv in 25.0..30.0 -> 0.02 + 0.45 * ((energyEv - 25.0) / 5.0)
                energyEv in 30.0..99.0 -> 0.55 * exp(-((energyEv - 70.0) / 48.0).pow(2.0))
                else -> 0.03
            }
            else -> 0.0
        }.coerceIn(0.0, 1.0)
    }

    // --- Optics-to-Focus & Relativistic Scaling ---
    data class OpticsFocusResult(
        val waistRadiusUm: Double,
        val waistDiameterUm: Double,
        val beamDiameterFwhmUm: Double,
        val rayleighLengthMm: Double,
        val confocalParameterMm: Double,
        val peakIntensityWcm2: Double,
        val peakElectricFieldVm: Double,
        val spotAreaCm2: Double,
        val quiverAmplitudeAngstrom: Double,
        val normalizedVectorPotentialA0: Double,
        val averagePowerW: Double?,
        val fNumber: Double,
        val relativisticGamma: Double,
        val relativisticUpEv: Double,
        val criticalPlasmaDensityCm3: Double,
    )

    fun relativisticGamma(a0: Double): Double = sqrt(1.0 + 0.5 * a0 * a0)

    fun relativisticPonderomotiveEnergyEv(a0: Double): Double =
        ELECTRON_REST_ENERGY_EV * (relativisticGamma(a0) - 1.0)

    fun criticalPlasmaDensityCm3(wavelengthNm: Double): Double {
        val wlUm = requirePositive(wavelengthNm) / 1000.0
        return 1.11485e21 / (wlUm * wlUm)
    }

    fun calculateGaussianBeamFromOptics(
        wavelengthNm: Double,
        pulseEnergyUj: Double,
        pulseDurationFs: Double,
        inputDiameter1e2Mm: Double,
        focalLengthMm: Double,
        mSquared: Double = 1.0,
        repetitionRateKhz: Double? = null,
    ): OpticsFocusResult {
        val wlNm = requirePositive(wavelengthNm)
        val wlMm = wlNm * 1e-6
        val dInMm = requirePositive(inputDiameter1e2Mm)
        val fMm = requirePositive(focalLengthMm)
        val m2 = requirePositive(mSquared)
        val wInMm = dInMm / 2.0

        val waistMm = (m2 * wlMm * fMm) / (Math.PI * wInMm)
        val waistUm = waistMm * 1000.0
        val fwhmUm = waistUm * 1.17741002
        val base = calculateGaussianBeam(wlNm, pulseEnergyUj, pulseDurationFs, fwhmUm)
        val rayleighM2Mm = base.rayleighLengthMm / m2
        val avgPower = repetitionRateKhz?.takeIf { it > 0.0 }?.let { pulseEnergyUj * it * 1e-3 }

        val a0 = base.normalizedVectorPotentialA0
        return OpticsFocusResult(
            waistRadiusUm = waistUm,
            waistDiameterUm = 2.0 * waistUm,
            beamDiameterFwhmUm = fwhmUm,
            rayleighLengthMm = rayleighM2Mm,
            confocalParameterMm = 2.0 * rayleighM2Mm,
            peakIntensityWcm2 = base.peakIntensityWcm2,
            peakElectricFieldVm = base.peakElectricFieldVm,
            spotAreaCm2 = base.spotAreaCm2,
            quiverAmplitudeAngstrom = base.quiverAmplitudeAngstrom,
            normalizedVectorPotentialA0 = a0,
            averagePowerW = avgPower,
            fNumber = fMm / dInMm,
            relativisticGamma = relativisticGamma(a0),
            relativisticUpEv = relativisticPonderomotiveEnergyEv(a0),
            criticalPlasmaDensityCm3 = criticalPlasmaDensityCm3(wlNm),
        )
    }

    // --- Multi-Element Dispersion Stack & Compressors ---
    data class OpticalStackItem(
        val material: SellmeierCoefficients,
        val thicknessMm: Double,
    )

    data class BeamlineDispersionResult(
        val initialDurationFs: Double,
        val totalGddFs2: Double,
        val totalTodFs3: Double,
        val totalCepSlipRad: Double,
        val broadenedDurationFs: Double,
        val stretchFactor: Double,
        val chirpParameterC: Double,
    )

    fun calculateBeamlineDispersion(
        initialDurationFs: Double,
        wavelengthNm: Double,
        elements: List<OpticalStackItem>,
    ): BeamlineDispersionResult {
        val tau0 = requirePositive(initialDurationFs)
        val wl = requirePositive(wavelengthNm)
        var totalGdd = 0.0
        var totalTod = 0.0
        var totalCep = 0.0
        for (item in elements) {
            if (item.thicknessMm > 0.0) {
                totalGdd += calculateGvdFromSellmeier(wl, item.material) * item.thicknessMm
                totalTod += calculateTodFromSellmeier(wl, item.material) * item.thicknessMm
                totalCep += calculateCepSlipRadPerMm(wl, item.material) * item.thicknessMm
            }
        }
        val disp = calculateDispersion(tau0, totalGdd, null)
        return BeamlineDispersionResult(
            initialDurationFs = tau0,
            totalGddFs2 = totalGdd,
            totalTodFs3 = totalTod,
            totalCepSlipRad = totalCep,
            broadenedDurationFs = disp.broadenedDurationFs,
            stretchFactor = disp.stretchFactor,
            chirpParameterC = disp.chirpParameterC,
        )
    }

    data class GratingCompressorResult(
        val diffractedAngleDeg: Double,
        val littrowAngleDeg: Double,
        val gddFs2: Double,
        val todFs3: Double,
        val passes: Int,
    )

    fun calculateTreacyGratingCompressor(
        wavelengthNm: Double,
        grooveDensityLinesPerMm: Double,
        incidenceAngleDeg: Double,
        perpendicularSeparationMm: Double,
        doublePass: Boolean = true,
    ): GratingCompressorResult {
        val wlUm = requirePositive(wavelengthNm) / 1000.0
        val linesMm = requirePositive(grooveDensityLinesPerMm)
        val dUm = 1000.0 / linesMm
        val sepUm = requirePositive(perpendicularSeparationMm) * 1000.0
        val thetaIRad = Math.toRadians(incidenceAngleDeg)
        val sinThetaD = (wlUm / dUm) - sin(thetaIRad)
        require(abs(sinThetaD) < 0.9999) { "No real diffraction order for these grating parameters." }
        val thetaDRad = kotlin.math.asin(sinThetaD)
        val cosThetaD = cos(thetaDRad)
        val cUmFs = 0.299792458

        val passes = if (doublePass) 2 else 1
        val gdd1 = -(wlUm.pow(3.0) * sepUm) / (2.0 * Math.PI * cUmFs * cUmFs * dUm * dUm * cosThetaD.pow(3.0))
        val tod1 = -gdd1 * (3.0 * wlUm / (2.0 * Math.PI * cUmFs)) * (1.0 + (wlUm * sinThetaD) / (dUm * cosThetaD * cosThetaD))
        val sinLittrow = (wlUm / (2.0 * dUm)).coerceIn(-0.9999, 0.9999)

        return GratingCompressorResult(
            diffractedAngleDeg = Math.toDegrees(thetaDRad),
            littrowAngleDeg = Math.toDegrees(kotlin.math.asin(sinLittrow)),
            gddFs2 = gdd1 * passes,
            todFs3 = tod1 * passes,
            passes = passes,
        )
    }

    data class PrismCompressorResult(
        val gddFs2: Double,
        val geometricGddFs2: Double,
        val materialGddFs2: Double,
        val brewsterAngleDeg: Double,
    )

    fun calculatePrismCompressor(
        wavelengthNm: Double,
        material: SellmeierCoefficients,
        apexToApexSeparationMm: Double,
        glassInsertionMm: Double,
        doublePass: Boolean = true,
    ): PrismCompressorResult {
        val wlUm = requirePositive(wavelengthNm) / 1000.0
        val h = 1e-5
        val n = refractiveIndexSellmeier(wlUm, material)
        val dnDlam = (refractiveIndexSellmeier(wlUm + h, material) - refractiveIndexSellmeier(wlUm - h, material)) / (2.0 * h)
        val sepUm = requirePositive(apexToApexSeparationMm) * 1000.0
        val insMm = requireNonNegative(glassInsertionMm)
        val cUmFs = 0.299792458
        val passFactor = if (doublePass) 1.0 else 0.5
        // Double-pass Brewster prism pair: GDD = (lambda^3 / (2*pi*c^2)) * (-4 * L_p * (dn/dlambda)^2) + e * k''
        val geoGdd = passFactor * (wlUm.pow(3.0) / (2.0 * Math.PI * cUmFs * cUmFs)) * (-4.0 * sepUm * dnDlam * dnDlam)
        val matGdd = passFactor * calculateGvdFromSellmeier(wavelengthNm, material) * insMm
        return PrismCompressorResult(
            gddFs2 = geoGdd + matGdd,
            geometricGddFs2 = geoGdd,
            materialGddFs2 = matGdd,
            brewsterAngleDeg = Math.toDegrees(atan(n)),
        )
    }

    // --- Gas Jet, HHG Phase-Matching & XUV Flux ---
    data class HhgGasTarget(
        val name: String,
        val deltaPerAtm: Double,
        val typicalCrossSectionMb: Double,
    )

    val hhgGasTargets = listOf(
        HhgGasTarget("Helium (He)", 3.5e-5, 2.5),
        HhgGasTarget("Neon (Ne)", 6.7e-5, 7.0),
        HhgGasTarget("Argon (Ar)", 2.8e-4, 22.0),
        HhgGasTarget("Krypton (Kr)", 4.3e-4, 28.0),
        HhgGasTarget("Xenon (Xe)", 7.0e-4, 30.0),
    )

    data class GasJetPhaseMatchingResult(
        val numberDensityCm3: Double,
        val absorptionLengthMm: Double,
        val optimalMediumLengthMm: Double,
        val coherenceLengthMm: Double,
        val phaseMismatchPerMm: Double,
        val neutralPhaseMismatchPerMm: Double,
        val plasmaPhaseMismatchPerMm: Double,
        val gouyPhaseMismatchPerMm: Double,
        val criticalIonizationPercent: Double,
        val regimeNote: String,
    )

    data class GasJetDiagnosticFactors(
        val absorptionAmplitude: Double,
        val phaseMatching: Double,
    )

    fun calculateGasJetDiagnosticFactors(
        absorptionLengthMm: Double,
        phaseMismatchPerMm: Double,
        interactionLengthMm: Double,
    ): GasJetDiagnosticFactors {
        val lAbsMm = requirePositive(absorptionLengthMm)
        val deltaKPerMm = phaseMismatchPerMm.also {
            require(it.isFinite()) { "Phase mismatch must be finite." }
        }
        val lengthMm = requirePositive(interactionLengthMm)
        val phaseArgument = deltaKPerMm * lengthMm / 2.0
        val sinc = if (abs(phaseArgument) < 1e-10) {
            1.0
        } else {
            sin(phaseArgument) / phaseArgument
        }
        return GasJetDiagnosticFactors(
            absorptionAmplitude = exp(-lengthMm / (2.0 * lAbsMm)),
            phaseMatching = (sinc * sinc).coerceIn(0.0, 1.0),
        )
    }

    fun calculateGasJetPhaseMatching(
        wavelengthNm: Double,
        harmonicOrder: Int,
        pressureMbar: Double,
        temperatureK: Double,
        ionizationFractionPercent: Double,
        deltaPerAtm: Double,
        crossSectionMb: Double,
        rayleighLengthMm: Double? = null,
    ): GasJetPhaseMatchingResult {
        val wlM = requirePositive(wavelengthNm) * 1e-9
        val q = requirePositive(harmonicOrder.toDouble()).toInt()
        val pPa = requirePositive(pressureMbar) * 100.0
        val tempK = requirePositive(temperatureK)
        val eta = (ionizationFractionPercent / 100.0).coerceIn(0.0, 1.0)
        val sigmaM2 = requirePositive(crossSectionMb) * 1e-22 // 1 Mb = 10^-18 cm^2 = 10^-22 m^2

        val densityM3 = pPa / (BOLTZMANN_J_K * tempK)
        val densityCm3 = densityM3 * 1e-6

        val lAbsMm = (1.0 / (densityM3 * sigmaM2)) * 1000.0
        val lOptMm = 3.0 * lAbsMm

        val pAtm = pPa / 101325.0
        val reM = 2.8179403262e-15
        val nAtmM3 = 2.6867811e25
        val neutralDeltaKPerMm = (2.0 * Math.PI * q / wlM) *
            pAtm * (1.0 - eta) * deltaPerAtm * 1e-3
        val plasmaDeltaKPerMm = -(2.0 * Math.PI * q / wlM) *
            pAtm * eta * (reM * nAtmM3 * wlM * wlM) / (2.0 * Math.PI) * 1e-3
        val deltaKGouyPerM = if (rayleighLengthMm != null && rayleighLengthMm > 0.0) {
            -q / (rayleighLengthMm * 1e-3)
        } else 0.0
        val gouyDeltaKPerMm = deltaKGouyPerM * 1e-3
        val totalDeltaKPerMm = neutralDeltaKPerMm + plasmaDeltaKPerMm + gouyDeltaKPerMm
        val lCohMm = if (abs(totalDeltaKPerMm) > 1e-9) Math.PI / abs(totalDeltaKPerMm) else 1e6

        val critEta = calculateCriticalIonization(wavelengthNm, deltaPerAtm).criticalIonizationPercent
        val note = when {
            lCohMm >= 3.0 * lAbsMm -> "Absorption-limited (L_coh ≫ L_abs): Optimal HHG yield achieved at L_med ≈ 3 L_abs."
            lCohMm < lAbsMm -> "Phase-mismatch limited (L_coh < L_abs): Adjust pressure, focus, or ionization to lengthen L_coh."
            else -> "Balanced regime: Medium length between L_coh and 3 L_abs optimizes harmonic buildup."
        }

        return GasJetPhaseMatchingResult(
            numberDensityCm3 = densityCm3,
            absorptionLengthMm = lAbsMm,
            optimalMediumLengthMm = lOptMm,
            coherenceLengthMm = lCohMm,
            phaseMismatchPerMm = totalDeltaKPerMm,
            neutralPhaseMismatchPerMm = neutralDeltaKPerMm,
            plasmaPhaseMismatchPerMm = plasmaDeltaKPerMm,
            gouyPhaseMismatchPerMm = gouyDeltaKPerMm,
            criticalIonizationPercent = critEta,
            regimeNote = note,
        )
    }

    data class XuvFluxResult(
        val photonEnergyEv: Double,
        val xuvWavelengthNm: Double,
        val pulseEnergyNj: Double,
        val photonsPerPulse: Double,
        val photonsPerSecond: Double?,
        val averagePowerUw: Double?,
    )

    fun calculateXuvFluxFromEnergy(
        photonEnergyEv: Double,
        pulseEnergyNj: Double,
        repetitionRateKhz: Double? = null,
    ): XuvFluxResult {
        val eEv = requirePositive(photonEnergyEv)
        val eNj = requirePositive(pulseEnergyNj)
        val eJ = eNj * 1e-9
        val photonJ = eEv * ELEMENTARY_CHARGE_C
        val photons = eJ / photonJ
        val repHz = repetitionRateKhz?.takeIf { it > 0.0 }?.times(1000.0)
        return XuvFluxResult(
            photonEnergyEv = eEv,
            xuvWavelengthNm = wavelengthNmFromEv(eEv),
            pulseEnergyNj = eNj,
            photonsPerPulse = photons,
            photonsPerSecond = repHz?.let { photons * it },
            averagePowerUw = repHz?.let { eJ * it * 1e6 },
        )
    }

    fun calculateXuvFluxFromPhotons(
        photonEnergyEv: Double,
        photonsPerPulse: Double,
        repetitionRateKhz: Double? = null,
    ): XuvFluxResult {
        val eEv = requirePositive(photonEnergyEv)
        val photons = requirePositive(photonsPerPulse)
        val eJ = photons * eEv * ELEMENTARY_CHARGE_C
        return calculateXuvFluxFromEnergy(eEv, eJ * 1e9, repetitionRateKhz)
    }

    // --- Spectrometer & Detector Calibration (eTOF, VMI, XUV Grating) ---
    data class EtofResult(
        val kineticEnergyEv: Double,
        val driftEnergyEv: Double,
        val flightTimeNs: Double,
        val velocityKmS: Double,
        val energyResolutionEv: Double?,
        val relativeResolutionPercent: Double?,
    )

    fun calculateEtofFromEnergy(
        kineticEnergyEv: Double,
        driftLengthM: Double,
        biasVoltageV: Double = 0.0,
        timeResolutionNs: Double? = null,
    ): EtofResult {
        val ke = requireNonNegative(kineticEnergyEv)
        val len = requirePositive(driftLengthM)
        val eDrift = ke + biasVoltageV
        require(eDrift > 0.0) { "Retardation bias exceeds electron kinetic energy (electron cannot reach detector)." }
        val vMs = sqrt((2.0 * eDrift * ELEMENTARY_CHARGE_C) / ELECTRON_MASS_KG)
        val tNs = (len / vMs) * 1e9
        val dE = timeResolutionNs?.takeIf { it > 0.0 }?.let { dt -> 2.0 * eDrift * (dt / tNs) }
        val rel = dE?.let { (it / eDrift) * 100.0 }
        return EtofResult(
            kineticEnergyEv = ke,
            driftEnergyEv = eDrift,
            flightTimeNs = tNs,
            velocityKmS = vMs / 1000.0,
            energyResolutionEv = dE,
            relativeResolutionPercent = rel,
        )
    }

    fun calculateEtofFromFlightTime(
        flightTimeNs: Double,
        driftLengthM: Double,
        biasVoltageV: Double = 0.0,
        timeResolutionNs: Double? = null,
    ): EtofResult {
        val tNs = requirePositive(flightTimeNs)
        val len = requirePositive(driftLengthM)
        val vMs = len / (tNs * 1e-9)
        val eDrift = (0.5 * ELECTRON_MASS_KG * vMs * vMs) / ELEMENTARY_CHARGE_C
        val ke = eDrift - biasVoltageV
        val dE = timeResolutionNs?.takeIf { it > 0.0 }?.let { dt -> 2.0 * eDrift * (dt / tNs) }
        val rel = dE?.let { (it / eDrift) * 100.0 }
        return EtofResult(
            kineticEnergyEv = ke,
            driftEnergyEv = eDrift,
            flightTimeNs = tNs,
            velocityKmS = vMs / 1000.0,
            energyResolutionEv = dE,
            relativeResolutionPercent = rel,
        )
    }

    data class VmiResult(
        val kineticEnergyEv: Double,
        val hitRadiusMm: Double,
        val velocityKmS: Double,
        val momentumAu: Double,
    )

    fun calculateVmiFromEnergy(
        kineticEnergyEv: Double,
        repellerVoltageV: Double,
        driftLengthMm: Double,
        geometryFactor: Double = 1.15,
    ): VmiResult {
        val ke = requireNonNegative(kineticEnergyEv)
        val vRep = requirePositive(abs(repellerVoltageV))
        val lenMm = requirePositive(driftLengthMm)
        val g = requirePositive(geometryFactor)
        val radiusMm = g * lenMm * sqrt(ke / vRep)
        val vMs = sqrt((2.0 * ke * ELEMENTARY_CHARGE_C) / ELECTRON_MASS_KG)
        val pAu = sqrt(2.0 * (ke / HARTREE_EV))
        return VmiResult(ke, radiusMm, vMs / 1000.0, pAu)
    }

    fun calculateVmiFromRadius(
        hitRadiusMm: Double,
        repellerVoltageV: Double,
        driftLengthMm: Double,
        geometryFactor: Double = 1.15,
    ): VmiResult {
        val rMm = requireNonNegative(hitRadiusMm)
        val vRep = requirePositive(abs(repellerVoltageV))
        val lenMm = requirePositive(driftLengthMm)
        val g = requirePositive(geometryFactor)
        val ratio = rMm / (g * lenMm)
        val ke = vRep * ratio * ratio
        val vMs = sqrt((2.0 * ke * ELEMENTARY_CHARGE_C) / ELECTRON_MASS_KG)
        val pAu = sqrt(2.0 * (ke / HARTREE_EV))
        return VmiResult(ke, rMm, vMs / 1000.0, pAu)
    }

    data class XuvGratingResult(
        val photonEnergyEv: Double,
        val wavelengthNm: Double,
        val grazingOutAngleDeg: Double,
        val deflectionFromZeroOrderDeg: Double,
        val detectorPositionMm: Double,
        val linearDispersionNmPerMm: Double,
    )

    fun calculateXuvGrazingGrating(
        wavelengthNm: Double,
        grooveDensityLinesPerMm: Double,
        grazingIncidenceDeg: Double,
        diffractionOrder: Int = 1,
        detectorDistanceMm: Double = 235.0,
    ): XuvGratingResult {
        val wlNm = requirePositive(wavelengthNm)
        val dNm = 1e6 / requirePositive(grooveDensityLinesPerMm)
        val thetaInRad = Math.toRadians(grazingIncidenceDeg)
        val cosThetaOut = cos(thetaInRad) - (diffractionOrder * wlNm) / dNm
        require(cosThetaOut in -0.9999..0.9999) { "Wavelength is outside the grating diffraction range." }
        val thetaOutRad = acos(cosThetaOut)
        val deflectionRad = thetaOutRad - thetaInRad
        val lDet = requirePositive(detectorDistanceMm)
        val yMm = lDet * tan(deflectionRad)
        // d(lambda)/dy = (d * sin(thetaOut)) / (m * L_det / cos^2(deflection))
        val angularDispRadPerNm = abs(diffractionOrder) / (dNm * sin(thetaOutRad).coerceAtLeast(1e-6))
        val dyDlamMmPerNm = lDet * angularDispRadPerNm / (cos(deflectionRad).pow(2.0).coerceAtLeast(1e-6))
        return XuvGratingResult(
            photonEnergyEv = photonEnergyEv(wlNm),
            wavelengthNm = wlNm,
            grazingOutAngleDeg = Math.toDegrees(thetaOutRad),
            deflectionFromZeroOrderDeg = Math.toDegrees(deflectionRad),
            detectorPositionMm = yMm,
            linearDispersionNmPerMm = 1.0 / dyDlamMmPerNm,
        )
    }

    // --- Fundamental AMO Constants Reference ---
    data class AmoConstant(
        val symbol: String,
        val name: String,
        val valueDisplay: String,
        val unit: String,
        val copyValue: String,
    )

    val amoConstants = listOf(
        AmoConstant("E_h", "Hartree energy (1 a.u.)", "27.211386", "eV", "27.211386245981"),
        AmoConstant("a₀", "Bohr radius (1 a.u. length)", "0.529177", "Å", "0.5291772109"),
        AmoConstant("τ_a.u.", "Atomic unit of time", "24.188843", "as", "24.188843265864"),
        AmoConstant("E_a.u.", "Atomic unit of electric field", "5.142207e11", "V/m", "5.14220675112e11"),
        AmoConstant("I_a.u.", "Atomic unit of intensity", "3.509445e16", "W/cm²", "3.5094452e16"),
        AmoConstant("hc", "Photon energy-wavelength product", "1239.8420", "eV·nm", "1239.8419843320026"),
        AmoConstant("c", "Speed of light in vacuum", "299792458", "m/s", "299792458"),
        AmoConstant("h", "Planck constant", "4.135668e-15", "eV·s", "4.135667696e-15"),
        AmoConstant("m_e c²", "Electron rest energy", "510998.95", "eV", "510998.950"),
        AmoConstant("m_e", "Electron mass", "9.109384e-31", "kg", "9.1093837015e-31"),
        AmoConstant("e", "Elementary charge", "1.602177e-19", "C", "1.602176634e-19"),
        AmoConstant("ε₀", "Vacuum electric permittivity", "8.854188e-12", "F/m", "8.8541878128e-12"),
        AmoConstant("k_B", "Boltzmann constant", "1.380649e-23", "J/K", "1.380649e-23"),
        AmoConstant("N_A", "Avogadro constant", "6.022141e23", "mol⁻¹", "6.02214076e23"),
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
