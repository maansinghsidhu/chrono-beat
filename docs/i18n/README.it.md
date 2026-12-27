# ChronoBeat (`com.northfield.chronobeat`)

Cronocomparatore acustico professionale e analizzatore di marcia per orologi meccanici per Android, sviluppato con Kotlin, Jetpack Compose, Material 3 e un motore audio DSP a 48 kHz ad alte prestazioni.

## Panoramica
ChronoBeat colma il divario tra i costosi cronocomparatori elettronici da banco e la comodità mobile. Elaborando i ticchettii acustici di scappamento in tempo reale tramite un filtro passa-banda regolabile a 2-14 kHz e un noise gate adattivo, ChronoBeat calcola all'istante lo scarto di marcia (secondi/giorno), l'errore di battito (millisecondi) e l'ampiezza compensata dall'angolo d'alzata su 6 diverse posizioni dell'orologio.

## Architettura principale &amp; Funzionalità avanzate
- **Console in Ottone &amp; Zaffiro**: Visualizzazione divisa tra oscilloscopio dal vivo e traccia su carta termica a matrice di punti scorrevole.
- **Pipeline audio DSP a 48 kHz**: Acquisizione con buffer circolare, analisi FFT a latenza zero e rilevamento automatico BPH tramite autocorrelazione (18000–36000 A/h).
- **Superpoteri nativi Android**:
  - Tile Impostazioni rapide per il workflow COSC a 6 posizioni.
  - Widget Glance per il riepilogo della precisione dell'orologio meccanico attivo.
  - Commutation del profilo di guadagno Piezo / USB-C.
- **Monetizzazione a due livelli**:
  - *Livello gratuito*: Traccia del cronocomparatore acustico offline illimitata, preset di calibri comuni ed esportazione CSV per singola sessione.
  - *Livello Pro*: Ricerca calibro con foto tramite Firebase AI Logic (`gemini-2.5-flash`), sincronizzazione cloud tramite Firebase Auth &amp; Firestore e certificati di cronocomparazione PDF a 6 posizioni firmati.

## Comandi di compilazione &amp; verifica
```powershell
# Compila la variante di debug FOSS
.\gradlew :app:assembleFossDebug

# Esegui la verifica QA completa
.\scripts\verify-app.ps1 -AppSlug chrono-beat
```

## Licenza
Licenza Apache 2.0 - Copyright 2026 Northfield Software LTD.
