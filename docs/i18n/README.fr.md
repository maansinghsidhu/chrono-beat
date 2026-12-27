# ChronoBeat (`com.northfield.chronobeat`)

Chronocomparateur acoustique professionnel pour l'horlogerie et analyseur de marche de montres mécaniques pour Android, développé avec Kotlin, Jetpack Compose, Material 3 et un moteur audio DSP haute performance à 48 kHz.

## Aperçu
ChronoBeat comble le fossé entre les chronocomparateurs électroniques de banc onéreux et la portabilité mobile. En traitant les battements acoustiques de l'échappement en direct via un filtre passe-bande réglable de 2 à 14 kHz et une porte de bruit adaptative, ChronoBeat calcule la dérive de marche instantanée (secondes/jour), le repère (millisecondes) et l'amplitude compensée par l'angle de levée sur 6 positions de montre distinctes.

## Architecture clé et points forts
- **Console Laiton Horloger & Saphir** : Oscilloscope en direct double panneau et écran de tracé sur papier thermique à matrice de points déroulante.
- **Moteur audio DSP à 48 kHz** : Tampon circulaire avec inspection FFT à zéro latence et autodétection BPH par autocorrélation (18000–36000 BPH).
- **Superpouvoirs natifs Android** :
  - Tuile de paramètres rapides pour le flux COSC à 6 positions.
  - Widget Glance pour le résumé de précision de la montre mécanique active.
  - Commutation de profil de gain piézo / USB-C.
- **Monétisation à double niveau** :
  - *Niveau Gratuit* : Chronocomparateur acoustique illimité 100 % hors ligne, préréglages de calibres courants et export CSV d'une seule session.
  - *Niveau Pro* : Recherche photo de calibres par Firebase AI Logic (`gemini-2.5-flash`), synchronisation cloud via Firebase Auth & Firestore et certificats de chronométrie COSC PDF personnalisés.

## Commandes de build et vérification
```powershell
# Compiler la variante de débogage FOSS
.\gradlew :app:assembleFossDebug

# Exécuter la vérification QA complète
.\scripts\verify-app.ps1 -AppSlug chrono-beat
```

## Licence
Licence Apache 2.0 - Copyright 2026 Northfield Software LTD.