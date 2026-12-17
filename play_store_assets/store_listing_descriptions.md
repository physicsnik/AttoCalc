# Google Play Store Listing & Release Notes

## 📱 App Title (Max 30 characters)
**AttoCalc: AMO Laser Physics**

---

## 📝 Short Description (Max 80 characters)
**AMO, strong-field laser science & attosecond physics toolkit with 14 calculators.**

---

## 🌐 Store Listing URLs (Google Play Console)
- **App Website**: `https://physicsnik.github.io/AttoCalc/`
- **Privacy Policy URL**: `https://physicsnik.github.io/AttoCalc/privacy.html`
- **Terms of Service URL**: `https://physicsnik.github.io/AttoCalc/terms.html`
- **Developer Support Email**: `physicsnik@gmail.com`

---

## 📄 Full Description (Max 4000 characters)

**AttoCalc** is a comprehensive, 100% offline Android calculator and scientific toolkit built for researchers, optical engineers, and students in **Atomic, Molecular, and Optical (AMO) Physics, Strong-Field Laser Science, and Attosecond Science**.

### 🔬 14 Integrated Physics Calculators

1. **Attosecond Streaking**: Vector potential ($A_0$), max energy shift ($\Delta E$), streaking slope ($dE_k/dt$), and an interactive 2D delay–energy trace simulator with customizable IR pulse duration in fs or optical cycles. Export traces as PNG plots or CSV data.
2. **RABBITT**: Sideband photoelectron spectrum ($E_{2q}$, $E_k$, $T_{\text{osc}}$, phase-to-delay sensitivity in as/rad), and phase-controlled energy-versus-delay trace simulation.
3. **HHG Phase Matching**: Gas number density $N(P,T)$, absorption length ($L_{\text{abs}}$), optimal medium length ($3L_{\text{abs}}$), coherence length ($L_{\text{coh}}$ with neutral, plasma, & Gouy mismatch terms), critical ionization ($\eta_{\text{crit}}$), and log-scaled pressure diagnostic plot.
4. **Filter Transmission**: Interactive metal foil filter stack transmission $T(E)$ (10–120 eV) overlaying high-harmonic combs (Al, Zr, Ti, Sn, In, Mg, Si, C).
5. **XUV Photon Flux**: Bidirectional conversion between XUV pulse energy and photon count, calculating photon flux (ph/s) and average power.
6. **Strong Field Physics**: Ponderomotive energy ($U_p$), Keldysh parameter ($\gamma$) with interactive Keldysh Gauge, direct ($2U_p$), rescattering ($10U_p$), and HHG cutoff ($I_p + 3.17 U_p$), BSI threshold ($E_{\text{crit}}, I_{\text{crit}}$), ADK tunneling rate ($w_{\text{ADK}}$), pulse-integrated yield ($\eta_{\text{pulse}}$), and ADK yield $\eta(t)$ envelope plot.
7. **Spectrometers**: Electron Time-of-Flight (eTOF), Velocity Map Imaging (VMI), and XUV Grazing-Incidence Grating energy, flight time, and position calibration.
8. **Beam & Focus**: Spot FWHM, focusing lens ($f, D, M^2$), peak intensity ($I_0$), E-field ($E_0$), Rayleigh length ($z_R$), electron quiver amplitude ($x_0$), Gaussian beam caustic $w(z)$ plot, and relativistic scaling ($a_0, \gamma_{\text{rel}}, U_p^{\text{rel}}, n_c$).
9. **Transform Limit**: Bidirectional pulse duration $\leftrightarrow$ bandwidth converter for Gaussian ($0.441$) and $\text{sech}^2$ ($0.315$) profiles with GDD estimates and bandwidth unit interconversions ($\Delta\lambda, \Delta\nu, \Delta E$).
10. **Optical Cycles**: Central wavelength to optical period/frequency, and pulse duration to optical cycle count.
11. **Dispersion & Beamline Stack**: Direct GDD, single material broadening, multi-element beamline stack (GDD, TOD, CEP slip), Treacy grating pair & Brewster prism compressors, and Sellmeier database (Fused Silica, CaF2, N-BK7, SF10, SF11, MgF2, LiF, Sapphire, Air).
12. **Pump-Probe**: Bidirectional delay stage calculations ($\Delta t \leftrightarrow \Delta x$) for double-pass ($N=2$) and single-pass ($N=1$) delay lines.
13. **B-Integral & Critical Power**: Nonlinear phase shift $B$, self-focusing critical power $P_{\text{crit}}$, and $P_{\text{peak}}/P_{\text{crit}}$ ratio with $n_2$ gas/solid database.
14. **Unit Converter**: Universal converter across SI and Atomic Units (a.u.) for Energy, Intensity, Field, Time, Length, Fluence, Power, and Rep Rate.

### ⚡ Mobile Ergonomics & Laboratory Workflow
- **Cross-Tab Laser Workflow**: Sync $\lambda_0$ & $\tau_0$ across all tabs, or push focus parameters directly into Strong Field, B-Integral, and Attosecond Science.
- **Saved Experiment Presets**: Built-in setups (Ti:Sa 800nm, Yb 1030nm, Mid-IR 1800nm) + custom preset save/load.
- **AMO Physical Constants Reference**: Searchable modal for fundamental constants ($E_h, a_0, \tau_{\text{a.u.}}, E_{\text{a.u.}}, I_{\text{a.u.}}, hc, c, h, m_e, e, \varepsilon_0, k_B, N_A$) with one-tap copy.
- **Result Exporting**: Export summaries to Markdown & LaTeX tables, save plots as PNG images, export CSV trace series, and use `÷10` / `×10` decade steppers.
- **100% Offline & Ad-Supported**: Designed for light & dark themes with offline computation.

---

## 🎁 Release Notes / What's New (v1.0.47)

### 📌 Compact Play Console Release Note (Copy-Paste Ready)
```text
Welcome to the first official production release of AttoCalc!
✨ What's New:
• Interactive plot touch crosshairs & floating tooltips
• Lab-grade OLED dark mode & global laser status bar
• Side-by-Side laser beamline comparison tool
• Custom gas target & Sellmeier material database manager
• Enhanced unit converter (THz, optical cycles in fs, MV/cm)
• 14 offline AMO physics calculators with AdMob support
```

### Detailed Release Notes
- **Production Release**: Official production release featuring live AdMob integration and streamlined offline performance.
- **Interactive Plot Tooltips & Crosshairs**: Touch and drag crosshair inspection with floating coordinate badges across 2D RABBITT & Attosecond Streaking spectrograms, ADK ionization yield envelopes $\eta(t)$, and Gaussian beam caustics $w(z)$.
- **Lab-Grade OLED Dark Mode**: Refined high-contrast dark theme (`#030712` OLED black) with electric neon cyan and atto gold accents.
- **Global Laser Parameter Status Bar**: Collapsible quick-reference bar for at-a-glance visibility and one-tap synchronization of $\lambda_0, \tau_0, I_0$ across all calculators.
- **Enhanced Unit Converter**: Added THz frequency conversion, optical cycle calculation in femtoseconds ($T_{\text{opt}}$), and MV/cm electric field units.
- **Side-by-Side Laser Beamline Comparison**: Contrast two laser setups side-by-side with ratio matrix badges ($\lambda_0, \tau_0, I_0, U_p, \gamma, E_{\text{cutoff}}$) and one-tap loading.
- **Custom Species & Sellmeier Materials Manager**: Save custom target gas species ($I_p$) and custom optical dispersion materials ($B_i, C_i$) that automatically merge into calculator dropdowns.
