# ChronoBeat (`com.northfield.chronobeat`)

Cronocomparador acústico profissional para relojoaria e analisador de marcha de relógios mecânicos para Android, construído com Kotlin, Jetpack Compose, Material 3 e um motor de áudio DSP de alta performance a 48 kHz.

## Visão Geral
O ChronoBeat preenche a lacuna entre os caros cronocomparadores eletrônicos de bancada e a conveniência móvel. Ao processar os ticks acústicos do escape ao vivo por meio de um filtro passa-faixa ajustável de 2 a 14 kHz e uma porta de ruído adaptativa, o ChronoBeat calcula o desvio de marcha instantâneo (segundos/dia), o erro de referenciação (milissegundos) e a amplitude compensada pelo ângulo de levantamento em 6 posições distintas do relógio.

## Arquitetura Chave e Destaques
- **Console de Latão Horológico e Saphir**: Osciloscópio ao vivo de painel duplo e tela de traço de papel térmico com matriz de pontos deslizante.
- **Motor de Áudio DSP a 48 kHz**: Buffer circular com inspeção FFT de latência zero e autodetecção de BPH por autocorrelação (18000–36000 BPH).
- **Superpoderes Nativos do Android**:
- Atalho de Configurações Rápidas para o fluxo COSC de 6 posições.
- Widget Glance para resumo de precisão do relógio mecânico ativo.
- Comutação de perfil de ganho piezo / USB-C.
- **Monetização de Nível Duplo**:
- *Versão Gratuita*: Cronocomparador acústico ilimitado 100% offline, predefinições de calibre comuns e exportação de CSV de sessão única.
- *Versão Pro*: Pesquisa fotográfica de calibres com Firebase AI Logic (`gemini-2.5-flash`), sincronização em nuvem via Firebase Auth & Firestore e certificados de cronometragem COSC em PDF com marca.

## Comandos de Build e Verificação
```powershell
# Compilar variante FOSS de depuração
.\gradlew :app:assembleFossDebug

# Executar verificação completa de QA
.\scripts\verify-app.ps1 -AppSlug chrono-beat
```

## Licença
Licença Apache 2.0 - Copyright 2026 Northfield Software LTD.