# ChronoBeat (`com.northfield.chronobeat`)

Cronocomparador acústico profesional para relojería y analizador de marcha de relojes mecánicos para Android, construido con Kotlin, Jetpack Compose, Material 3 y un motor de audio DSP de alta rendimiento a 48 kHz.

## Resumen
ChronoBeat reduce la distancia entre los costosos cronocomparadores electrónicos de banco y la comodidad móvil. Al procesar los ticks acústicos del escape en directo mediante un filtro de paso de banda ajustable de 2 a 14 kHz y una puerta de ruido adaptativa, ChronoBeat calcula la desviación de marcha instantánea (segundos/día), el error de referenciado (milisegundos) y la amplitud compensada por el ángulo de levantamiento en 6 posiciones distintas del reloj.

## Arquitectura clave y puntos destacados
- **Consola de Latón Horológico y Saphir**: Osciloscopio en directo de doble panel y lienzo de trazo de papel térmico de matriz de puntos deslizante.
- **Motor de audio DSP a 48 kHz**: Búfer circular con inspección FFT de latencia cero y autodetección BPH por autocorrelación (18000–36000 BPH).
- **Superpoderes nativos de Android**:
  - Mosaico de Ajustes Rápidos para el flujo COSC de 6 posiciones.
  - Widget de Glance para el resumen de precisión del reloj mecánico activo.
  - Conmutación de perfiles de ganancia piezo / USB-C.
- **Monetización de doble nivel**:
  - *Nivel Gratuito*: Cronocomparador acústico ilimitado 100% offline, preajustes de calibre comunes y exportación CSV de sesión única.
  - *Nivel Pro*: Búsqueda fotográfica de calibres con Firebase AI Logic (`gemini-2.5-flash`), sincronización en la nube mediante Firebase Auth y Firestore, y certificados de cronometraje COSC en PDF con marca.

## Comandos de compilación y verificación
```powershell
# Compilar variante FOSS de depuración
.\gradlew :app:assembleFossDebug

# Ejecutar verificación completa de QA
.\scripts\verify-app.ps1 -AppSlug chrono-beat
```

## Licencia
Licencia Apache 2.0 - Copyright 2026 Northfield Software LTD.