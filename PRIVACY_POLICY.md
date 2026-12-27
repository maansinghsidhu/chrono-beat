# Privacy Policy — ChronoBeat

**Effective Date:** December 27, 2026  
**Developer:** Northfield Software LTD (`maanindersinghsidhu@gmail.com`)  
**Address:** 89 Queens Head Road, Birmingham, United Kingdom

## 1. Local-First Acoustic Processing
ChronoBeat (`com.northfield.chronobeat`) processes microphone audio exclusively in memory using an on-device 48 kHz DSP pipeline (2–14 kHz bandpass filter, adaptive noise gate, BPH autocorrelation, rate drift, beat error, and lift-angle amplitude calculation). Raw audio buffers are **never recorded to disk, stored, or transmitted** to any server.

## 2. Local Storage
Your Watch Vault entries, 6-position COSC timing sessions, caliber presets, noise-gate thresholds, and preferences are stored locally on your device using Android Room and DataStore. You may export or import JSON backups and CSV/PDF reports at any time using the Android system file picker.

## 3. Optional Google Sign-In & Cloud Sync
Google Sign-In (Android Credential Manager + Firebase Auth tenant `chrono-beat-q1slc`) and Firestore bench sync (named database `chrono-beat`) are strictly optional. When you choose to sign in and sync, only your structured Watch Vault profiles and timing session summaries are stored under your tenant-isolated user record.

## 4. Optional AI Caliber Lookup (Gemini 2.5 Flash)
When you explicitly invoke **Analyze Caliber**, your typed reference query and any dial/caseback photo you select via Android Photo Picker are sent to Firebase AI Logic (`gemini-2.5-flash`) solely to identify probable caliber specifications and regulation triage. No continuous background capture occurs.

## 5. Google Play Billing
In-app subscriptions and lifetime upgrades (`chronobeat_pro_monthly`, `chronobeat_pro_yearly`, `chronobeat_pro_lifetime`) are processed securely through Google Play Billing. Northfield Software LTD never collects or stores payment card numbers.

## 6. Data Deletion & Contact
You can delete watches or timing sessions directly inside ChronoBeat, clear local app data in Android Settings, or request deletion of optional cloud records by emailing **maanindersinghsidhu@gmail.com**.
