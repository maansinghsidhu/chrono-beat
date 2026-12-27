# ChronoBeat (`com.northfield.chronobeat`)

Professional horological acoustic timegrapher and mechanical watch rate analyzer for Android, built with Kotlin, Jetpack Compose, Material 3, and a high-performance 48 kHz DSP audio engine.

## Overview
ChronoBeat bridges the gap between expensive bench-top electronic timegraphers and mobile convenience. By processing live acoustic escapement ticks through a 2-14 kHz adjustable bandpass filter and adaptive noise gate, ChronoBeat calculates instant rate drift (seconds/day), beat error (milliseconds), and lift-angle-compensated amplitude across 6 distinct watch positions.

## Key Architecture & Superpowers
- **Horological Brass & Sapphire Console**: Split-pane live oscilloscope and rolling dot-matrix thermal-paper trace canvas.
- **48 kHz DSP Audio Pipeline**: Ring buffer capture with zero-latency FFT inspection and autocorrelation BPH auto-detection (18000–36000 BPH).
- **Native Android Superpowers**:
  - 6-Position COSC Workflow Quick Settings Tile.
  - Glance Widget for active mechanical watch accuracy summary.
  - Piezo / USB-C gain profile switching.
- **Two-Tier Monetization**:
  - *Free Tier*: 100% offline unlimited acoustic timegrapher trace, common caliber presets, and single-session CSV export.
  - *Pro Tier*: Firebase AI Logic (`gemini-2.5-flash`) photo caliber lookup, cloud sync via Firebase Auth & Firestore, and branded PDF 6-position timing certificates.

## Build & Verify Commands
```powershell
# Build FOSS debug variant
.\gradlew :app:assembleFossDebug

# Run full QA verification
.\scripts\verify-app.ps1 -AppSlug chrono-beat
```

## License
Apache License 2.0 - Copyright 2026 Northfield Software LTD.
