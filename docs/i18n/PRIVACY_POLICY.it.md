# Informativa sulla privacy — ChronoBeat

**Data di entrata in vigore:** 27 dicembre 2026  
**Sviluppatore:** Northfield Software LTD (`maanindersinghsidhu@gmail.com`)  
**Indirizzo:** 89 Queens Head Road, Birmingham, Regno Unito

## 1. Elaborazione acustica locale
ChronoBeat (`com.northfield.chronobeat`) elabora l'audio del microfono esclusivamente in memoria utilizzando una pipeline DSP a 48 kHz sul dispositivo (filtro passa-banda a 2-14 kHz, noise gate adattivo, autocorrelazione BPH, scarto di marcia, errore di battito e calcolo dell'ampiezza dell'angolo d'alzata). I buffer audio grezzi **non vengono mai registrati su disco, memorizzati o trasmessi** ad alcun server.

## 2. Memoria locale
I profili della tua cassaforte, le sessioni di cronocomparazione COSC a 6 posizioni, i preset dei calibri, le soglie del noise gate e le preferenze sono memorizzati localmente sul tuo dispositivo tramite Android Room e DataStore. Puoi esportare o importare backup JSON e report CSV/PDF in qualsiasi momento utilizzando il selettore di file di sistema Android.

## 3. Accesso Google opzionale &amp; Sincronizzazione cloud
L'accesso Google (Android Credential Manager + tenant Firebase Auth `chrono-beat-q1slc`) e la sincronizzazione del banco Firestore (database denominato `chrono-beat`) sono strettamente opzionali. Quando scegli di accedere e sincronizzare, solo i profili strutturati della cassaforte e i riepiloghi delle sessioni vengono memorizzati sotto il tuo record utente isolato per tenant.

## 4. Ricerca calibro IA opzionale (Gemini 2.5 Flash)
Quando richiami esplicitamente **Analizza calibro**, la tua query di riferimento digitata e qualsiasi foto del quadrante o del fondello selezionata tramite Android Photo Picker vengono inviate a Firebase AI Logic (`gemini-2.5-flash`) esclusivamente per identificare le specifiche probabili del calibro e la triage di regolazione. Non si verificano registrazioni continue in background.

## 5. Google Play Billing
Gli abbonamenti in-app e gli aggiornamenti a vita (`chronobeat_pro_monthly`, `chronobeat_pro_yearly`, `chronobeat_pro_lifetime`) vengono elaborati in modo sicuro tramite Google Play Billing. Northfield Software LTD non raccoglie né memorizza mai i numeri delle carte di pagamento.

## 6. Cancellazione dei dati &amp; Contatti
Puoi eliminare orologi o sessioni di cronocomparazione direttamente all'interno di ChronoBeat, cancellare i dati locali dell'app nelle impostazioni di Android o richiedere la cancellazione dei record cloud opzionali inviando un'e-mail a **maanindersinghsidhu@gmail.com**.
