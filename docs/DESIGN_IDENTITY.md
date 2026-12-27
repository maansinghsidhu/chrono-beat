# ChronoBeat — Design Identity & Bespoke Craft Contract

- **App Name:** ChronoBeat (`com.northfield.chronobeat`)
- **Design Archetype:** *Horological Brass & Sapphire Bench Instrument* (Tactile Instrument)
- **UX Navigation Paradigm:** **Split-Pane Live Oscilloscope & Escapement Trace Console**

## 1. Visual Mood & Anti-Slop Differentiation
ChronoBeat is engineered to feel like a physical Swiss watchmaker's bench timegrapher (Witschi / Greiner acoustic timing hardware) translated into a precision Material 3 instrument:
- Warm parchment thermal-paper surface (`#F6F3EC`) in Light mode and deep anodized bench slate (`#111315`) in Dark mode.
- Burnished Horological Brass (`#7F5914` Light primary / `#B8862D` Dark primary) paired with Sapphire Steel (`#2C5E6B` Light secondary / `#5CA3B5` Dark secondary) for crisp instrument callouts, COSC status badges, and active trace indicators.
- Zero generic 4-tab bottom-nav scaffolding. The live acoustic oscilloscope & slanted dot-matrix thermal-paper roll stay anchored in the primary split pane while the lower/right bench deck switches seamlessly across **6-Position COSC**, **Caliber & Gain**, and **Session Log**.

## 2. Verified Color Tokens (`>= 4.5:1` WCAG AA Contrast)
- **Light Mode:**
  - `surface` / `background`: `#F6F3EC` (Warm Horological Paper)
  - `surfaceContainerLow`: `#EFEAE0`, `surfaceContainer`: `#E7E1D3`, `surfaceContainerHigh`: `#DDD5C4`
  - `onSurface` / `onBackground`: `#14181D` (~15.4:1 on `#F6F3EC`)
  - `onSurfaceVariant`: `#484D54` (~7.6:1 on `#F6F3EC`)
  - `primary`: `#7F5914` (Burnished Brass — 5.32:1 on `#F6F3EC`, 5.87:1 with `#FFFFFF` `onPrimary`)
  - `primaryContainer`: `#F3DFB3`, `onPrimaryContainer`: `#281A00` (>10:1)
  - `secondary`: `#2C5E6B` (Sapphire Steel — 6.52:1 on `#F6F3EC`, 7.19:1 with `#FFFFFF` `onSecondary`)
  - `tertiary`: `#3A6641` (COSC Certified Emerald — 6.4:1 on `#F6F3EC`, 6.5:1 with `#FFFFFF`)
  - `error`: `#A82820` (5.9:1 on `#F6F3EC`, 6.1:1 with `#FFFFFF`)
- **Dark Mode:**
  - `surface` / `background`: `#111315` (Anodized Bench Slate)
  - `surfaceContainerLow`: `#181B1F`, `surfaceContainer`: `#1E2228`, `surfaceContainerHigh`: `#272C33`
  - `onSurface` / `onBackground`: `#F3EFE6` (~16.4:1 on `#111315`)
  - `onSurfaceVariant`: `#B7BCC4` (~9.5:1 on `#111315`)
  - `primary`: `#D4A243` (Luminous Horological Brass — 7.6:1 on `#111315`), `onPrimary`: `#14181D` (7.1:1)
  - `primaryContainer`: `#4B360B`, `onPrimaryContainer`: `#F8E6BE`
  - `secondary`: `#6BB6C9` (7.7:1 on `#111315`), `onSecondary`: `#0A1A1F`
  - `tertiary`: `#73C685` (8.5:1 on `#111315`), `onTertiary`: `#0B2111`
  - `error`: `#F28B82`, `onError`: `#2B0806`
- **Dynamic Color:** Optional toggle in Settings (defaults `false` so ChronoBeat's Horological Brass & Sapphire identity is unmistakable out of the box).

## 3. Typography & Tabular Numerals
- **Display & UI Sans:** Instrument Sans (`res/font/instrument_sans_*.ttf` or geometric sans fallback) for crisp watchmaker headers and labels.
- **Instrument Numerals & Readouts:** JetBrains Mono (`res/font/jetbrains_mono_*.ttf` or monospace fallback) with `fontFeatureSettings = "tnum"` applied to every rate (`s/d`), beat error (`ms`), amplitude (`°`), frequency (`BPH`), lift angle (`°`), and timer readout so digits never jitter at 60 fps.
- **150% Font Scale Resilience:** All HUD cards, segmented controls, and paywall tiers wrap cleanly (`FlowRow` / `verticalScroll` / `maxLines` with graceful wrapping, never fixed cramped pixel heights).

## 4. Signature Interactive Canvas & Tactile Haptics
- **Dual-Stage Timegrapher Canvas (`TimegrapherCanvas`):**
  1. **Upper Thermal-Paper Dot-Matrix Roll:** Slanted live dot-matrix trace plotting tick/tock phase drift across elapsed seconds (`+` gain slopes upward, `-` loss slopes downward, beat error splits into parallel dual lines) with printed `0 s/d` reference gridlines.
  2. **Lower Live Tick/Tock Impulse Oscilloscope + Draggable Noise-Gate Threshold Line:** High-frequency bandpass waveform showing sharp escapement impulses (`tick` in Brass, `tock` in Sapphire) with an interactive **draggable noise-gate threshold slider** overlaid on the oscilloscope floor; dragging triggers `HapticFeedbackType.TextHandleMove`.

## 5. Native Android Superpowers
1. **6-Position COSC Workflow Quick Settings Tile (`CoscTileService`):** One-tap tile to launch directly into the 6-position COSC bench sequence (`DU`, `DD`, `CU`, `CD`, `CL`, `CR`).
2. **Piezo / USB-C Mic Gain Profile Switcher + App Shortcuts (`shortcuts.xml`):** Persistent acoustic front-end gain profiles (`Internal Mic`, `Clip-On Piezo`, `USB-C Preamp`) and static launcher shortcuts for Live Capture, 6-Pos COSC, and AI Caliber Lookup.
3. **Glance Watch-Collection Accuracy Summary Widget (`ChronoBeatWidget`):** Resizable Material 3 Glance home-screen widget showing the active watch, BPH, mean rate (`s/d`), beat error (`ms`), and COSC pass/review badge.
