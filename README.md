# AttoCalc

[![Android](https://img.shields.io/badge/Platform-Android-3DDC84.svg?style=flat&logo=android)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Language-Kotlin-7F52FF.svg?style=flat&logo=kotlin)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4.svg?style=flat&logo=jetpackcompose)](https://developer.android.com/jetpack/compose)
[![License](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

**AttoCalc** is a modern, 100% offline Android calculator and physics toolkit designed for **Atomic, Molecular, and Optical (AMO) Physics, Strong-Field Laser Science, and Attosecond Physics**, built natively with Kotlin and Jetpack Compose.

---

## 📸 Media & Visuals

| 14 Tool Grid | Attosecond Streaking | RABBITT Simulator | HHG Phase Matching |
|:---:|:---:|:---:|:---:|
| ![Home Grid](play_store_assets/screenshots/01_home_grid.png) | ![Attosecond Streaking](play_store_assets/screenshots/02_attosecond_streaking.png) | ![RABBITT Simulator](play_store_assets/screenshots/03_rabbitt_simulator.png) | ![HHG Phase Matching](play_store_assets/screenshots/04_gas_jet_phase_matching.png) |

| ADK Ionization | Beam Caustic $w(z)$ | Dispersion Stack | Physical Constants |
|:---:|:---:|:---:|:---:|
| ![ADK Ionization](play_store_assets/screenshots/05_strong_field_adk.png) | ![Beam Caustic](play_store_assets/screenshots/06_beam_focus_caustic.png) | ![Dispersion Stack](play_store_assets/screenshots/07_dispersion_compressors.png) | ![AMO Constants](play_store_assets/screenshots/08_amo_constants.png) |

---

## 🛠️ Features & Calculators

The main screen presents **14 primary tool cards** in a responsive grid layout. Select any tool to open it, or use the top app bar for saved beamline presets, physical constants, and theme controls.

### 1. Attosecond Science Suite
- **Attosecond Streaking**: Computes vector potential ($A_0$), maximum energy shift ($\Delta E$), and streaking slope ($dE_k/dt$). Features a 2D delay–energy trace simulator with customizable IR pulse duration in femtoseconds or optical cycles (spanning $-1.5\tau$ to $+1.5\tau$). Export traces as high-resolution PNG plots or raw CSV data.
- **RABBITT**: Evaluates sideband photoelectron spectrum ($E_{2q}$, $E_k$, $T_{\text{osc}}$, phase-to-delay sensitivity in $\text{as/rad}$). Interactive phase-controlled energy-versus-delay trace displaying neighboring even sidebands and adjacent odd-harmonic signals.
- **HHG Phase Matching**: Calculates gas number density $N(P,T)$, absorption length ($L_{\text{abs}}$), optimal medium length ($3 L_{\text{abs}}$), coherence length ($L_{\text{coh}}$ with neutral, plasma, and Gouy phase mismatch terms), and critical plasma ionization ($\eta_{\text{crit}}$). Includes a log-scaled pressure diagnostic plot highlighting current pressure and $3L_{\text{abs}}$ bounds.
- **Filter Transmission**: Interactive multi-element filter transmission spectrum $T(E)$ and high-harmonic comb (10–120 eV) with metal foil models ($\text{Al}$, $\text{Zr}$, $\text{Ti}$, $\text{Sn}$, $\text{In}$, $\text{Mg}$, $\text{Si}$, $\text{C}$).
- **XUV Photon Flux**: Bidirectional converter between XUV pulse energy and photon count, calculating photon flux ($\text{ph/s}$) and average XUV power.

### 2. Strong Field Physics
- **Laser Parameters**: Instant calculation of photon energy, optical frequency, optical period, and minimum photon order.
- **Field & Intensity**: Electric field amplitude ($\text{V/m}$ and atomic units $\text{a.u.}$).
- **Ponderomotive Energy & Keldysh Gauge**: Computes $U_p$ and Keldysh parameter $\gamma = \sqrt{I_p / 2U_p}$ with an interactive **Keldysh Regime Gauge** ($\gamma < 1$ tunneling vs. $\gamma > 1$ multiphoton).
- **Ionization & Cutoffs**: Direct electron cutoff ($2U_p$), rescattering cutoff ($10U_p$), and HHG semiclassical cutoff ($I_p + 3.17 U_p$).
- **BSI & ADK Tunneling**: Barrier Suppression Ionization threshold field ($E_{\text{crit}}$) and intensity ($I_{\text{crit}}$). ADK rate ($w_{\text{ADK}}$) with Lanczos gamma evaluation, pulse-integrated yield ($\eta_{\text{pulse}}$), and an interactive **ADK Yield $\eta(t)$ vs. Pulse Envelope** plot.
- **Target Presets**: Built-in atomic and molecular targets ($\text{He}$, $\text{Ne}$, $\text{Ar}$, $\text{Kr}$, $\text{Xe}$, $\text{H}_2$, $\text{N}_2$, $\text{O}_2$, $\text{H}_2\text{O}$, $\text{CO}_2$).

### 3. Dispersion & Pulse Compression
- **Direct GDD & Material Broadening**: Single-material pulse broadening ($\tau_{\text{out}}$), stretch factor ($S$), chirp parameter ($C$), GVD ($k''$), TOD ($k'''$), and CEP slip ($\Delta\phi_{\text{CEP}}$).
- **Multi-Element Beamline Stack**: Chain multiple optical components and air paths to compute cumulative GDD ($\text{fs}^2$), TOD ($\text{fs}^3$), CEP slip, and pulse broadening.
- **Compressors**: Treacy diffraction grating pair (GDD, TOD, diffracted & Littrow angles) and Brewster prism pair compressors.
- **Wavelength Tune**: Scans residual material/compressor GDD and TOD to estimate quadratic-phase pulse duration across laser bandwidth.
- **Sellmeier Database**: Built-in dispersion for Fused Silica, $\text{CaF}_2$, N-BK7, SF10, SF11, $\text{MgF}_2$, $\text{LiF}$, Sapphire ($\text{Al}_2\text{O}_3$), and Air (1 atm, 15 °C).

### 4. Transform Limit & Optical Cycles
- **Transform Limit**: Bidirectional pulse duration $\leftrightarrow$ bandwidth conversion for Gaussian ($0.441$) and $\text{sech}^2$ ($0.315$) pulse profiles. Compare measured pulse duration to the transform limit for Gaussian-equivalent $|GDD|$ estimates.
- **Bandwidth Conversions**: Interconvert wavelength bandwidth ($\Delta \lambda$), frequency bandwidth ($\Delta \nu$), and energy bandwidth ($\Delta E$).
- **Optical Cycles**: Convert central wavelength to optical period and frequency, and calculate FWHM pulse duration in optical cycles or vice-versa.

### 5. Beam Propagation & Optics
- **Beam & Focus**: Direct Spot FWHM and Focusing Lens ($f, D, M^2$) modes for waist ($w_0$), spot FWHM, $f/\#$, average power ($P_{\text{avg}}$), peak intensity ($I_0$), and electric field ($E_0$).
- **Caustic Plot & Relativistic Scaling**: Rayleigh length ($z_R$), depth of focus ($2z_R$), electron quiver amplitude ($x_0$), interactive **Gaussian Beam Caustic $w(z)$** plot, and normalized vector potential ($a_0$) with relativistic scaling ($\gamma_{\text{rel}}$, $U_p^{\text{rel}}$, $n_c$).
- **B-Integral & Self-Focusing**: Accumulated nonlinear phase shift $B = \frac{2\pi}{\lambda_0} n_2 I_0 L$, Townes/Marburger critical power $P_{\text{crit}}$, and $P_{\text{peak}}/P_{\text{crit}}$ ratio with $n_2$ database for solids and gases.
- **Pump-Probe**: Bidirectional delay stage conversions ($\Delta t \leftrightarrow \Delta x$) for double-pass ($N=2$) retroreflectors and single-pass ($N=1$) delay lines.

### 6. Spectrometers & Unit Conversion
- **Spectrometers**: Electron Time-of-Flight (**eTOF**), Velocity Map Imaging (**VMI**), and XUV Grazing-Incidence Grating resolution and calibration models.
- **Unit Converter**: Universal multi-unit converter for Energy, Intensity, Electric Field, Time, Length, Fluence, Power, Repetition Rate, and Peak Power across SI and Atomic Units (a.u.).

---

## 💡 Workflow & Mobile Ergonomics

- **Cross-Tab Laser Workflow**: Sync wavelength ($\lambda_0$) and pulse duration ($\tau_0$) globally across all calculators, or push beam parameters ($I_0, \lambda_0, \tau_0, z_R$) directly from **Beam & Focus** into **Strong Field**, **B-Integral**, and **Attosecond Science**.
- **Side-by-Side Beamline Comparison**: Contrast two laser beamline setups (Setup A vs Setup B) side-by-side with an interactive comparison matrix ($\lambda_0, \tau_0, T_{\text{opt}}, I_0, E_0, U_p, \gamma, E_{\text{cutoff}}$) and ratio badges.
- **Custom Target Species & Materials**: Define and save custom atomic/molecular gases ($I_p$, cross-section, dispersion) and custom Sellmeier optical materials ($B_i, C_i$) that automatically merge into tab dropdown menus.
- **Saved Experiment Presets**: Save and reload lab setups locally with built-in presets for Ti:Sa 800 nm Ar HHG, Yb 1030 nm Ne, and Mid-IR 1800 nm He.
- **AMO Physical Constants Sheet**: One-tap modal sheet for fundamental SI and atomic-unit constants ($E_h, a_0, \tau_{\text{a.u.}}, E_{\text{a.u.}}, I_{\text{a.u.}}, hc, c, h, m_e, e, \varepsilon_0, k_B, N_A$) with instant copy.
- **Exporting Options**: Export calculation summaries as Markdown or **LaTeX tables**, save trace plots as PNG images, export numerical simulation series as CSV files, and utilize `÷10` / `×10` decade steppers for swift scientific-notation adjustments.

---

## 🚀 Building & Running

1. Clone the repository:
   ```bash
   git clone https://github.com/physicsnik/AttoCalc.git
   cd AttoCalc
   ```
2. Open in **Android Studio** (Gradle 9.x, Kotlin 2.x, Android SDK 36+).
3. Build and run on an Android device or emulator running Android 8.0 (API 26) or higher:
   ```bash
   ./gradlew installDebug
   ```

---

## 🔬 Scientific Foundations

- Plane-wave peak intensity: $I = \frac{1}{2} c \varepsilon_0 E_0^2$
- Ponderomotive energy: $U_p [\text{eV}] = 9.337 \times 10^{-14} I [\text{W/cm}^2] \lambda^2 [\mu\text{m}^2]$
- Keldysh parameter: $\gamma = \sqrt{I_p / (2 U_p)}$
- Semiclassical HHG cutoff: $E_{\text{cutoff}} = I_p + 3.17 U_p$
- ADK Ionization Rate: $w_{\text{ADK}} = C_{n^*, l^*}^2 I_p \left(\frac{2 E_0}{E}\right)^{2n^* - |m| - 1} \exp\left(-\frac{2 E_0}{3 E}\right)$
- Sellmeier Refractive Index: $n^2(\lambda) = 1 + \sum \frac{B_i \lambda^2}{\lambda^2 - C_i}$

---

## 📜 Legal & Support

- **App Website**: [https://physicsnik.github.io/AttoCalc/](https://physicsnik.github.io/AttoCalc/)
- **Privacy Policy**: [https://physicsnik.github.io/AttoCalc/privacy.html](https://physicsnik.github.io/AttoCalc/privacy.html)
- **Terms of Service**: [https://physicsnik.github.io/AttoCalc/terms.html](https://physicsnik.github.io/AttoCalc/terms.html)
- **Contact & Feedback**: [physicsnik@gmail.com](mailto:physicsnik@gmail.com)
