# Datenschutzrichtlinie — ChronoBeat

**Gültig ab:** 27. Dezember 2026  
**Entwickler:** Northfield Software LTD (`maanindersinghsidhu@gmail.com`)  
**Adresse:** 89 Queens Head Road, Birmingham, Vereinigtes Königreich

## 1. Lokale akustische Verarbeitung
ChronoBeat (`com.northfield.chronobeat`) verarbeitet Mikrofonaudio ausschließlich im Arbeitsspeicher über eine geräteinterne 48-kHz-DSP-Pipeline (2–14-kHz-Bandpassfilter, adaptive Rauschsperre, BPH-Autokorrelation, Gangabweichung, Abfallfehler und Hebewinkel-Amplitudenberechnung). Rohe Audiobuffer werden **niemals auf der Festplatte gespeichert, zwischengespeichert oder an Server übertragen**.

## 2. Lokale Speicherung
Ihre Einträge im Uhrentresor, die 6-Positionen-COSC-Zeitsitzungen, Kalibervorlagen, Rauschsperren-Schwellenwerte und Einstellungen werden lokal auf Ihrem Gerät mittels Android Room und DataStore gespeichert. Sie können jederzeit JSON-Backups sowie CSV-/PDF-Berichte über den Android-System-Dateiauswahldialog exportieren oder importieren.

## 3. Optionale Google-Anmeldung &amp; Cloud-Synchronisierung
Die Google-Anmeldung (Android Credential Manager + Firebase Auth Tenant `chrono-beat-q1slc`) und die Firestore-Prüfstandssynchronisierung (benannte Datenbank `chrono-beat`) sind streng optional. Wenn Sie sich für die Anmeldung und Synchronisierung entscheiden, werden nur Ihre strukturierten Uhrentresor-Profile und Zeitsitzungs-Zusammenfassungen unter Ihrem mandantenisolierten Benutzerdatensatz gespeichert.

## 4. Optionale KI-Kalibersuche (Gemini 2.5 Flash)
Wenn Sie explizit **Kaliber analysieren** aufrufen, werden Ihre eingegebene Referenzanfrage und ein von Ihnen über den Android Photo Picker ausgewähltes Zifferblatt- oder Gehäusebodenfoto an Firebase AI Logic (`gemini-2.5-flash`) übermittelt, um ausschließlich wahrscheinliche Kaliberspezifikationen und Regulierungstriage zu ermitteln. Es findet keine kontinuierliche Hintergrundaufnahme statt.

## 5. Google Play Billing
In-App-Abonnements und lebenslange Upgrades (`chronobeat_pro_monthly`, `chronobeat_pro_yearly`, `chronobeat_pro_lifetime`) werden sicher über Google Play Billing abgewickelt. Northfield Software LTD erfasst oder speichert niemals Zahlungskartennummern.

## 6. Datenlöschung &amp; Kontakt
Sie können Uhren oder Zeitsitzungen direkt in ChronoBeat löschen, lokale App-Daten in den Android-Einstellungen zurücksetzen oder die Löschung optionaler Cloud-Datensätze per E-Mail an **maanindersinghsidhu@gmail.com** anfordern.
