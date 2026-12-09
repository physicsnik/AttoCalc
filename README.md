# AttoCalc

**AttoCalc** is a modern, comprehensive offline Android calculator and toolkit for **Atomic, Molecular, and Optical (AMO) Physics, Strong-Field Laser Science, and Attosecond Physics**, built with Kotlin and Jetpack Compose.

## 🛠️ Features & Tools

Nine specialized calculators are accessible via a horizontally scrollable tab bar, swipeable pager, or the **All Tools** grid picker. AttoCalc also includes:

- **Cross-Tab Laser Workflow**: Sync $\lambda_0$ & $\tau_0$ across all tabs, or push computed focus parameters ($I_0$, $\lambda_0$, $\tau_0$, $z_R$) directly from **Beam & Focus** into **Strong Field**, **B-Integral**, and **Attosecond Science**.
- **Saved Experiment Presets**: Save, load, and manage beamline setups locally (including built-in presets for Ti:Sa 800 nm Ar HHG, Yb 1030 nm Ne, and Mid-IR 1800 nm He).
- **AMO Physical Constants Sheet**: Searchable quick-reference modal for fundamental SI & atomic-unit constants ($E_h$, $a_0$, $\tau_{\text{a.u.}}$, $E_{\text{a.u.}}$, $I_{\text{a.u.}}$, $hc$, $c$, $h$, $m_e$, $e$, $\varepsilon_0$, $k_B$, $N_A$) with one-tap copy.
- **Result Card Export & Mobile Ergonomics**: Copy results as Markdown or **LaTeX tables**, share text summaries, use `÷10` / `×10` decade steppers on scientific-notation fields, and customize light/dark/system themes and text size.

### Calculators

1. **Strong Field**:
   - Photon energy, frequency, optical period, and minimum photon order.
   - Electric field amplitude ($\text{V/m}$ and atomic units).
   - Ponderomotive energy ($U_p$) and Keldysh parameter ($\gamma$) with an interactive **Keldysh Regime Gauge**.
   - Direct-electron cutoff ($2U_p$), rescattering cutoff ($10U_p$), and HHG semiclassical cutoff ($I_p + 3.17 U_p$).
   - Barrier Suppression Ionization (BSI) threshold field ($E_{\text{crit}}$) and intensity ($I_{\text{crit}}$).
   - ADK tunneling ionization rate ($w_{\text{ADK}}$) using Lanczos gamma function, pulse-integrated ionization yield ($\eta_{\text{pulse}}$), and an interactive **ADK Yield $\eta(t)$ vs. Pulse Envelope** plot.
   - Presets for rare gases and molecules (He, Ne, Ar, Kr, Xe, $\text{H}_2$, $\text{N}_2$, $\text{O}_2$, $\text{H}_2\text{O}$, $\text{CO}_2$).

2. **Dispersion**:
   - **Direct GDD** and **Single Material** modes for pulse broadening ($\tau_{\text{out}}$), stretch factor ($S$), chirp parameter ($C$), GVD ($k''$), TOD ($k'''$), and CEP slip ($\Delta\phi_{\text{CEP}}$).
   - **Multi-Element Beamline Stack**: Chain multiple optical elements and air paths to compute cumulative GDD ($\text{fs}^2$), TOD ($\text{fs}^3$), CEP slip, and pulse broadening.
   - **Compressors**: Treacy diffraction grating pair (GDD, TOD, diffracted & Littrow angles) and Brewster prism pair compressors.
   - Built-in Sellmeier/dispersion database for **Fused Silica, CaF₂, N-BK7, SF10, SF11, $\text{MgF}_2$, $\text{LiF}$, Sapphire ($\text{Al}_2\text{O}_3$), and Air (1 atm, 15 °C)**.

3. **Transform Limit**:
   - Bidirectional pulse bandwidth $\leftrightarrow$ duration conversion for **Gaussian** ($0.441$) and **$\text{sech}^2$** ($0.315$) pulse shapes.
   - Conversions between wavelength bandwidth ($\Delta \lambda$), frequency bandwidth ($\Delta \nu$), and energy bandwidth ($\Delta E$).

4. **Pump-Probe**:
   - Bidirectional delay stage calculations ($\Delta t \leftrightarrow \Delta x$) for retroreflector (double-pass, $N=2$) and single-pass ($N=1$) delay lines.

5. **Beam & Focus**:
   - **Direct Spot FWHM** and **Focusing Lens ($f, D, M^2$)** modes for Gaussian beam waist ($w_0$), spot FWHM ($1.177 w_0$), $f/\#$, average power ($P_{\text{avg}}$), peak intensity ($I_0$), and electric field ($E_0$).
   - Rayleigh length ($z_R$), depth of focus ($2 z_R$), electron quiver amplitude ($x_0$), and interactive **Gaussian Beam Caustic $w(z)$** plot.
   - Normalized vector potential ($a_0$) with **Relativistic Scaling** ($\gamma_{\text{rel}}$, relativistic $U_p^{\text{rel}}$, and critical plasma density $n_c$).

6. **Attosecond Science**:
   - **RABBITT**: Sideband photoelectron spectrum ($E_{2q}$, $E_k$, $T_{\text{osc}}$, phase-to-delay sensitivity $\text{as/rad}$).
   - **Attosecond Streaking**: Vector potential ($A_0$), max energy shift ($\Delta E$), and streaking slope ($dE_k/dt$).
   - **Gas Jet & HHG Phase-Matching**: Gas number density $N(P,T)$, absorption length ($L_{\text{abs}}$), optimal medium length ($3 L_{\text{abs}}$), coherence length ($L_{\text{coh}}$ with Gouy term), and critical ionization ($\eta_{\text{crit}}$) for He, Ne, Ar, Kr, and Xe.
   - **XUV Photon Flux**: Bidirectional XUV pulse energy $\leftrightarrow$ photons/pulse converter with photon flux ($\text{ph/s}$) and average XUV power.
   - **Metallic Filters**: Interactive **Filter Transmission $T(E)$ & HHG Harmonic Comb** plot (10–120 eV) for Al, Zr, Ti, Sn, In, and Si.

7. **B-Integral**:
   - Accumulated nonlinear phase shift $B = \frac{2\pi}{\lambda_0} n_2 I_0 L$.
   - Townes/Marburger critical power for self-focusing $P_{\text{crit}} = \frac{3.77 \lambda_0^2}{8 \pi n_0 n_2}$ (MW & GW) and $P_{\text{peak}}/P_{\text{crit}}$ ratio.
   - Nonlinear index ($n_2$) database for solids and gases with safety assessment feedback.

8. **Spectrometers**:
   - **Electron Time-of-Flight (eTOF)**: Bidirectional $E_k \leftrightarrow t$ conversion with drift length, acceleration/retardation bias, and energy resolution ($\Delta E$).
   - **Velocity Map Imaging (VMI)**: Bidirectional $E_k \leftrightarrow r$ calibration with repeller voltage, flight length, and geometry factor.
   - **XUV Grazing-Incidence Grating**: Diffraction exit angle, linear dispersion ($d\lambda/dy$), and detector positions across nearby odd HHG orders.

9. **Unit Converter**:
   - Universal multi-unit converter across SI and Atomic Units (a.u.) for Energy, Intensity, Electric Field, Time, and Length.

## 🚀 Open and Run
1. Open the project folder in Android Studio (Android Gradle Plugin 9.4.0, Gradle 9.x, JDK 17, Android SDK 36+).
2. Let Gradle sync, then run the `app` configuration on an emulator or physical device.

## 🔬 Scientific Conventions
- Plane-wave peak intensity: $I = \frac{1}{2} c \varepsilon_0 E_0^2$.
- Ponderomotive energy: $U_p[\text{eV}] = 9.337 \times 10^{-14} I[\text{W/cm}^2] \lambda^2[\mu\text{m}^2]$; relativistic $U_p^{\text{rel}} = m_e c^2 (\sqrt{1 + a_0^2/2} - 1)$.
- Keldysh parameter: $\gamma = \sqrt{I_p / (2 U_p)}$.
- HHG semiclassical cutoff: $E_{\text{cutoff}} = I_p + 3.17 U_p$.
- Sellmeier refractive index: $n^2(\lambda) = 1 + \sum \frac{B_i \lambda^2}{\lambda^2 - C_i}$ (with Peck & Reeder 1972 dispersion for dry air).
- Grazing-incidence grating equation: $\cos\theta_{\text{out}} = \cos\theta_{\text{in}} - \frac{m\lambda}{d}$.

## 📜 Legal & Support
- [Privacy Policy](privacy.html)
- [Terms of Service](terms.html)
- Contact / Support: [physicsnik@gmail.com](mailto:physicsnik@gmail.com)
