# Política de privacidad — ChronoBeat

**Fecha de entrada en vigor:** 27 de diciembre de 2026  
**Desarrollador:** Northfield Software LTD (`maanindersinghsidhu@gmail.com`)  
**Dirección:** 89 Queens Head Road, Birmingham, Reino Unido

## 1. Procesamiento acústico local
ChronoBeat (`com.northfield.chronobeat`) procesa el audio del micrófono exclusivamente en memoria utilizando un canal DSP de 48 kHz en el dispositivo (filtro de paso de banda de 2–14 kHz, puerta de ruido adaptativa, autocorrelación BPH, desviación de marcha, error de referenciado y cálculo de amplitud por ángulo de levantamiento). Los búferes de audio RAW **nunca se graban en disco, se almacenan ni se transmiten** a ningún servidor.

## 2. Almacenamiento local
Tus entradas en la Bóveda de relojes, sesiones de cronometraje COSC de 6 posiciones, preajustes de calibre, umbrales de la puerta de ruido y preferencias se almacenan localmente en tu dispositivo mediante Android Room y DataStore. Puedes exportar o importar copias de seguridad JSON y reportes CSV/PDF en cualquier momento mediante el selector de archivos del sistema Android.

## 3. Inicio de sesión opcional con Google y sincronización en la nube
El inicio de sesión con Google (Android Credential Manager + inquilino Firebase Auth `chrono-beat-q1slc`) y la sincronización de banco con Firestore (base de datos llamada `chrono-beat`) son estrictamente opcionales. Cuando decides iniciar sesión y sincronizar, solo tus perfiles estructurados de la Bóveda de relojes y los resúmenes de sesiones de cronometraje se almacenan bajo tu registro de usuario aislado por inquilino.

## 4. Consulta opcional de calibres por IA (Gemini 2.5 Flash)
Cuando invocas explícitamente **Analizar calibre**, tu consulta de referencia escrita y cualquier foto de esfera o fondo seleccionada mediante el selector de fotos de Android se envían a Firebase AI Logic (`gemini-2.5-flash`) únicamente para identificar las especificaciones probables del calibre y el diagnóstico de regulación. No se produce ninguna captura continua en segundo plano.

## 5. Facturación de Google Play
Las suscripciones in-app y actualizaciones vitalicias (`chronobeat_pro_monthly`, `chronobeat_pro_yearly`, `chronobeat_pro_lifetime`) se procesan de forma segura a través de Google Play Billing. Northfield Software LTD nunca recopila ni almacena números de tarjetas de pago.

## 6. Eliminación de datos y contacto
Puedes eliminar relojes o sesiones de cronometraje directamente dentro de ChronoBeat, borrar los datos locales de la aplicación en los Ajustes de Android o solicitar la eliminación de los registros opcionales en la nube enviando un correo a **maanindersinghsidhu@gmail.com**.