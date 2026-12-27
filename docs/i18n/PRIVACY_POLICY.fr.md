# Politique de Confidentialité — ChronoBeat

**Date d'entrée en vigueur :** 27 décembre 2026  
**Développeur :** Northfield Software LTD (`maanindersinghsidhu@gmail.com`)  
**Adresse :** 89 Queens Head Road, Birmingham, Royaume-Uni

## 1. Traitement acoustique local
ChronoBeat (`com.northfield.chronobeat`) traite l'audio du microphone exclusivement en mémoire à l'aide d'un pipeline DSP à 48 kHz sur l'appareil (filtre passe-bande 2–14 kHz, porte de bruit adaptative, autocorrélation BPH, dérive de marche, repère et calcul d'amplitude par angle de levée). Les tampons audio bruts ne sont **jamais enregistrés sur disque, stockés ou transmis** à un quelconque serveur.

## 2. Stockage local
Vos entrées dans le coffre de montres, sessions de mesure COSC à 6 positions, préréglages de calibres, seuils de porte de bruit et préférences sont stockés localement sur votre appareil via Android Room et DataStore. Vous pouvez exporter ou importer des sauvegardes JSON et des rapports CSV/PDF à tout moment via le sélecteur de fichiers du système Android.

## 3. Connexion Google facultative & synchronisation cloud
La connexion Google (Android Credential Manager + locataire Firebase Auth `chrono-beat-q1slc`) et la synchronisation de banc via Firestore (base de données nommée `chrono-beat`) sont strictement facultatives. Lorsque vous choisissez de vous connecter et de synchroniser, seuls vos profils structurés du coffre de montres et vos résumés de sessions de mesure sont stockés sous votre enregistrement utilisateur isolé par locataire.

## 4. Recherche de calibre par IA facultative (Gemini 2.5 Flash)
Lorsque vous invoquez explicitement **Analyser le calibre**, votre requête de texte de référence et toute photo de cadran ou de fond de boîte sélectionnée via le sélecteur de photos Android sont envoyées à Firebase AI Logic (`gemini-2.5-flash`) uniquement pour identifier les spécifications probables du calibre et le diagnostic de réglage. Aucune capture continue en arrière-plan n'a lieu.

## 5. Facturation Google Play
Les abonnements intégrés et mises à niveau à vie (`chronobeat_pro_monthly`, `chronobeat_pro_yearly`, `chronobeat_pro_lifetime`) sont traités en toute sécurité via Google Play Billing. Northfield Software LTD ne collecte ni ne stocke jamais de numéros de cartes de paiement.

## 6. Suppression des données et contact
Vous pouvez supprimer des montres ou des sessions de mesure directement dans ChronoBeat, effacer les données locales de l'application dans les Paramètres Android ou demander la suppression des enregistrements cloud facultatifs en envoyant un e-mail à **maanindersinghsidhu@gmail.com**.