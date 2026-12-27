# ChronoBeat (`chrono-beat`) — Bespoke Commercial Google Play Specification

- **Global Portfolio Number:** App #17 of 150 (Wave 1 · Position #17/30)
- **Package ID:** `com.northfield.chronobeat`
- **Google Play Title (`<= 30` chars):** `ChronoBeat: Watch Timegrapher`
- **Cluster & Pillar:** `B4` — Audio DSP, Acoustic Physics, Timegrapher, Bioacoustics & Signal Labs (Pillar B — Multimodal AI Scanner, Vision, Audio & Document Studios)
- **Research Rubric Score:** **94/100**
- **Firebase Blaze Project:** `fleet-02-maani`
- **Identity Platform Auth Tenant ID (`FIREBASE_TENANT_ID`):** `chrono-beat-q1slc`
- **Named Cloud Firestore Database ID (`FIRESTORE_DATABASE_ID`):** `chrono-beat`
- **Privacy Policy URL:** `https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#chrono-beat`

---

## 1. Market Research & Competitor Gap Evidence
- **Value Proposition:** Bench-grade mechanical watch rate, beat-error & 6-position acoustic timegrapher
- **Competitor Gap Verified:** Play Store incumbents (Watch Accuracy Meter, Pallera, Watch Timegrapher by Vertex, Timegrapher by Timerity) draw frequent 1-star complaints for ambient room noise false-triggering, manual lift-angle guesswork skewing amplitude readings, and 60-second snapshot limits with no 6-position COSC workflow or service history log.
- **Primary ASO Keyword:** `watch timegrapher`
- **Secondary ASO Keywords:** `mechanical watch accuracy`, `beat error meter`, `watch rate tester`

## 2. Strictly Bespoke UX & Visual Identity (ZERO Starter Templates Allowed)
- **UX Navigation Paradigm (Build Ground-Up):** **Split-Pane Live Oscilloscope & Escapement Trace Console**
- **Design Archetype:** Horological Brass & Sapphire Bench Instrument
- **Verified Light/Dark Brand Palette (`>= 4.5:1` WCAG Contrast):**
  - Light Surface: `#F6F3EC` · Dark Surface: `#111315`
  - Primary Accent: `#B8862D` · Secondary Accent: `#2C5E6B`
- **Typography Pairing:** Instrument Sans + JetBrains Mono (use `fontFeatureSettings = "tnum"` on all numeric metrics/calculators).
- **Signature Custom Compose `Canvas` / Interactive Control:** Slanted dot-matrix thermal-paper timegrapher roll paired with a live tick/tock impulse oscilloscope and draggable noise-gate threshold slider
- **Native Android Superpower:** 6-Position COSC Workflow Quick Settings Tile, USB-C/Clip-On Piezo Mic Gain Profile Switcher, and Glance Watch-Collection Accuracy Summary Widget
- **Permissions Policy:** `android.permission.RECORD_AUDIO`

## 3. Core Pure-Kotlin Domain Engine
48 kHz PCM ring buffer with 2-14 kHz bandpass filter, adaptive SNR tick/tock impulse separator, autocorrelation BPH auto-detector (18000-36000 BPH), linear-regression rate drift (s/day), beat-error (ms), and lift-angle-compensated amplitude estimator across 6 watch positions.

## 4. Two-Tier Commercial Value & Monetization (Google Play Billing Library v8)

### Generous Free Tier (100% Offline-Capable, Zero Forced Login, Zero Ads)
- 100% offline unlimited-duration acoustic timegrapher trace (rate s/d, beat-error ms, BPH) with zero login wall or ads
- Built-in common caliber preset picker (NH35, ETA 2824, Miyota 9015, 7S26) and manual lift-angle/noise-gate calibration
- Interactive dual-trace dot-matrix paper roll with live tick/tock envelope view and single-watch session summary
- Basic CSV and plain-text measurement summary export via Android Share sheet

### High-Converting Paid Pro Tier (`com.android.billingclient:billing-ktx:8.0.0`)
- **Play Billing Product IDs & Pricing:**
  - Monthly Subscription (`chronobeat_pro_monthly`): `$4.99/mo`
  - Annual Subscription (`chronobeat_pro_yearly`): `$29.99/yr` *(highlighted best-value plan)*
  - Lifetime One-Time Unlock (`chronobeat_pro_lifetime`): `$59.99`
- **Pro Features:**
- Firebase AI Logic (gemini-2.5-flash) photo-to-caliber lift-angle lookup and acoustic regulation/demagnetize diagnostics
- Multi-device cloud backup and watchmaker bench sync via Firebase Auth (Google Sign-In) and Named Cloud Firestore DB
- Branded watchmaker-ready PDF 6-position timing certificate and zipped CSV/trace bundle export
- Unlimited watch vault with historical rate-drift analytics, service-interval tracking, and positional delta comparison matrix
- **Firebase AI Logic (`com.google.firebase:firebase-ai` -> `gemini-2.5-flash`):**
  Multimodal dial/caseback photo analysis via Firebase AI Logic (gemini-2.5-flash) using Android Photo Picker to identify probable caliber BPH, factory lift angle, and COSC/manufacturer tolerance JSON, plus plain-English regulation vs. service triage.
  *(Must support deterministic offline/CI preview fallback when `google-services.json` is absent in untrusted PR CI or device is offline, and live `Firebase.ai.generativeModel("gemini-2.5-flash")` when `google-services.json` is present!)*
- **Multi-Device Cloud Sync (Identity Platform Tenant + Named Firestore DB):**
  - Tenant-scoped `FirebaseAuth`: `FirebaseAuth.getInstance().apply { tenantId = BuildConfig.FIREBASE_TENANT_ID }` + Google Credential Manager sign-in (strictly optional in Settings/Sync — never block cold start!).
  - Named `FirebaseFirestore`: `FirebaseFirestore.getInstance(FirebaseApp.getInstance(), BuildConfig.FIRESTORE_DATABASE_ID)` syncing owner-scoped collections (`watches`, `timing_sessions`, `position_runs`) under `/users/{uid}/records/<collection>/items/{docId}`, `/users/{uid}/backups/{docId}`, `/users/{uid}/preferences/{docId}`, and `/users/{uid}/ai_history/{docId}`.

## 5. Required Skills for This App's Dedicated Builder Chat
- `android-design-craft`
- `ui-ux-craft`
- `firebase-ai-logic-basics`
- `firebase-auth-basics`
- `firestore-rules-author`
- `android-qa-testing`
- `android-release-aso`
- `release-readiness-gate`

## 6. Mandatory Maestro KVM E2E Flows
- `.maestro/01-live-timegrapher-capture.yaml`
- `.maestro/02-lift-angle-caliber-preset.yaml`
- `.maestro/03-six-position-session-export.yaml`
