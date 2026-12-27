# Política de Privacidade — ChronoBeat

**Data de Vigência:** 27 de dezembro de 2026  
**Desenvolvedor:** Northfield Software LTD (`maanindersinghsidhu@gmail.com`)  
**Endereço:** 89 Queens Head Road, Birmingham, Reino Unido

## 1. Processamento Acústico Local
O ChronoBeat (`com.northfield.chronobeat`) processa o áudio do microfone exclusivamente na memória usando um pipeline DSP de 48 kHz no dispositivo (filtro passa-faixa de 2–14 kHz, porta de ruído adaptativa, autocorrelação BPH, desvio de marcha, erro de referenciação e cálculo de amplitude por ângulo de levantamento). Os buffers de áudio RAW **nunca são gravados em disco, armazenados ou transmitidos** para nenhum servidor.

## 2. Armazenamento Local
Seus cadastros no Cofre de Relógios, sessões de cronometragem COSC de 6 posições, predefinições de calibre, limites de porta de ruído e preferências são armazenados localmente em seu dispositivo usando o Android Room e DataStore. Você pode exportar ou importar backups em JSON e relatórios CSV/PDF a qualquer momento usando o seletor de arquivos do sistema Android.

## 3. Login Opcional com Google e Sincronização em Nuvem
O Login do Google (Android Credential Manager + locatário Firebase Auth `chrono-beat-q1slc`) e a sincronização de bancada via Firestore (banco de dados chamado `chrono-beat`) são estritamente opcionais. Quando você escolhe entrar e sincronizar, apenas seus perfis estruturados no Cofre de Relógios e os resumos das sessões de cronometragem são armazenados sob o seu registro de usuário isolado por locatário.

## 4. Consulta Opcional de Calibre por IA (Gemini 2.5 Flash)
Quando você invoca explicitamente **Analisar Calibre**, sua consulta de referência digitada e qualquer foto de mostrador ou tampa traseira selecionada pelo Seletor de Fotos do Android são enviadas ao Firebase AI Logic (`gemini-2.5-flash`) exclusivamente para identificar as especificações prováveis do calibre e a triagem de regulação. Nenhuma captura contínua em segundo plano ocorre.

## 5. Faturamento do Google Play
Assinaturas no aplicativo e atualizações vitalícias (`chronobeat_pro_monthly`, `chronobeat_pro_yearly`, `chronobeat_pro_lifetime`) são processadas com segurança por meio do Google Play Billing. A Northfield Software LTD nunca coleta ou armazena números de cartões de pagamento.

## 6. Exclusão de Dados e Contato
Você pode excluir relógios ou sessões de cronometragem diretamente no ChronoBeat, limpar os dados locais do aplicativo nas Configurações do Android ou solicitar a exclusão de registros opcionais em nuvem enviando um e-mail para **maanindersinghsidhu@gmail.com**.