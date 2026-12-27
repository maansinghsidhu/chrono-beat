# ChronoBeat (`com.northfield.chronobeat`)

Professioneller akustischer Uhren-Zeitwaagen und mechanischer Uhren-Ganganalysator für Android, entwickelt mit Kotlin, Jetpack Compose, Material 3 und einer hochleistungsfähigen 48-kHz-DSP-Audio-Engine.

## Übersicht
ChronoBeat schließt die Lücke zwischen teuren elektronischen Tisch-Zeitwaagen und mobiler Bequemlichkeit. Durch die Verarbeitung live erfasster akustischer Hemmungsschläge über einen einstellbaren 2–14-kHz-Bandpassfilter und eine adaptive Rauschsperre berechnet ChronoBeat sofort die Gangabweichung (Sekunden/Tag), den Abfallfehler (Millisekunden) und die hebewinkelkompensierte Amplitude in 6 verschiedenen Uhrenpositionen.

## Hauptarchitektur &amp; Besonderheiten
- **Konsolen-Design in Messing &amp; Saphir**: Geteilte Ansicht für Live-Oszilloskop und rollendes Punktmatrix-Thermopapier-Diagramm.
- **48-kHz-DSP-Audio-Pipeline**: Ringpuffer-Erfassung mit Latenzfreier FFT-Prüfung und Autokorrelations-BPH-Automatikkennung (18000–36000 BPH).
- **Native Android-Superkräfte**:
  - Schnellzugriffskachel für den 6-Positionen-COSC-Workflow.
  - Glance-Widget für die Ganggenauigkeitsübersicht aktiver mechanischer Uhren.
  - Umschaltung des Piezo-/USB-C-Verstärkungsprofils.
- **Zweistufige Monetarisierung**:
  - *Free-Stufe*: 100 % offline unbegrenzte akustische Zeitwaagen-Kurve, gängige Kalibervorlagen und CSV-Export für Einzelsitzungen.
  - *Pro-Stufe*: Firebase AI Logic (`gemini-2.5-flash`) Foto-Kalibersuche, Cloud-Synchronisierung via Firebase Auth &amp; Firestore sowie gebrandete PDF-6-Positionen-Zeitmessungszertifikate.

## Build- &amp; Verifikationsbefehle
```powershell
# FOSS-Debug-Variante bauen
.\gradlew :app:assembleFossDebug

# Vollständige QA-Überprüfung ausführen
.\scripts\verify-app.ps1 -AppSlug chrono-beat
```

## Lizenz
Apache License 2.0 - Copyright 2026 Northfield Software LTD.
