# AttoCalc

**AttoCalc** is a modern, comprehensive offline Android calculator and toolkit for **Atomic, Molecular, and Optical (AMO) Physics, Strong-Field Laser Science, and Attosecond Physics**, built with Kotlin and Jetpack Compose.

## 🛠️ Features & Tools

The eight calculators are available from a horizontally scrollable tab bar. The app also includes a first-run introduction and settings for light/dark/system themes, adjustable text size, exit confirmation, replaying the introduction, and sharing AttoCalc.

1. **Strong Field**:
   - Photon energy, frequency, optical period, and minimum photon order.
   - Electric field amplitude ($V/m$ and atomic units).
   - Ponderomotive energy ($U_p$) and Keldysh parameter ($\gamma$).
   - Direct-electron cutoff ($2U_p$), rescattering cutoff ($10U_p$), and HHG semiclassical cutoff ($I_p + 3.17 U_p$).
   - Barrier Suppression Ionization (BSI) threshold field ($E_{\text{crit}}$) and intensity ($I_{\text{crit}}$).
   - ADK tunneling ionization rate ($w_{\text{ADK}}$) using Lanczos gamma function.
   - Presets for rare gases and molecules (He, Ne, Ar, Kr, Xe, $\text{H}_2$, $\text{N}_2$, $\text{O}_2$, $\text{H}_2\text{O}$, $\text{CO}_2$).

2. **Beam & Focus**:
   - Gaussian beam ($1/e^2$) waist radius $w_0$ and spatial FWHM ($1.177 w_0$).
   - Peak intensity ($I_0$) and peak electric field ($E_0$).
   - Rayleigh length ($z_R$) and depth of focus ($2 z_R$) in millimeters.
   - Electron quiver amplitude ($x_0$) in Å & nm and normalized vector potential ($a_0$).

3. **Transform Limit**:
   - Pulse bandwidth $\leftrightarrow$ duration conversion for **Gaussian** ($0.441$) and **$\text{sech}^2$** ($0.315$) pulse shapes.
   - Conversions between wavelength bandwidth ($\Delta \lambda$), frequency bandwidth ($\Delta \nu$), and energy bandwidth ($\Delta E$).

4. **Pump-Probe Timing**:
   - Delay stage calculations ($\Delta t \leftrightarrow \Delta x$) for retroreflector (double-pass, $N=2$) and single-pass ($N=1$) delay lines.

5. **Dispersion**:
   - Pulse broadening ($\tau_{\text{out}}$), stretch factor ($S$), and chirp parameter ($C$) from direct GDD ($\text{fs}^2$) or material GVD ($k''$) $\times$ thickness ($L$).
   - Built-in Sellmeier dispersion material database for **Fused Silica, CaF₂, N-BK7, SF10, SF11, $\text{MgF}_2$, and $\text{LiF}$**.

6. **AttoScience (Attosecond Science)**:
   - RABBITT sideband photoelectron spectrum ($E_{2q}$, $E_k$, $T_{\text{osc}}$, phase-to-delay sensitivity $\text{as/rad}$).
   - Attosecond streaking parameter estimator (vector potential $A_0$, max energy shift $\Delta E$, streaking slope $dE/dt$).
   - Critical ionization fraction ($\eta_{\text{crit}}$) for HHG phase matching.
   - Attosecond thin-film metallic filter passband database (Al, Zr, Ti, Sn, In, Si).

7. **B-Integral & Self-Focusing**:
   - Accumulated nonlinear phase shift $B = \frac{2\pi}{\lambda_0} n_2 I_0 L$.
   - Townes/Marburger critical power for self-focusing $P_{\text{crit}} = \frac{3.77 \lambda_0^2}{8 \pi n_0 n_2}$ (MW & GW).
   - Nonlinear index ($n_2$) database for solids and noble gases with safety assessment feedback.

8. **UnitConvt (AMO Unit Converter)**:
   - Universal multi-unit converter across SI and Atomic Units (a.u.) for Energy, Intensity, Electric Field, Time, and Length.

## 🚀 Open and Run
1. Open the project folder in Android Studio (Android Gradle Plugin 9.4.0, Gradle 9.x, JDK 17, Android SDK 36+).
2. Let Gradle sync, then run the `app` configuration on an emulator or physical device.

## 🔬 Scientific Conventions
- Plane-wave peak intensity: $I = \frac{1}{2} c \varepsilon_0 E_0^2$.
- Ponderomotive energy: $U_p[\text{eV}] = 9.337 \times 10^{-14} I[\text{W/cm}^2] \lambda^2[\mu\text{m}^2]$.
- Keldysh parameter: $\gamma = \sqrt{I_p / (2 U_p)}$.
- HHG semiclassical cutoff: $E_{\text{cutoff}} = I_p + 3.17 U_p$.
- Sellmeier refractive index: $n^2(\lambda) = 1 + \sum \frac{B_i \lambda^2}{\lambda^2 - C_i}$.

## 📜 Legal & Support
- [Privacy Policy](privacy.html)
- [Terms of Service](terms.html)
- Contact / Support: [physicsnik@gmail.com](mailto:physicsnik@gmail.com)
