# Microfase 59 — test integrato del trasporto anonimo AI Horde — 3 dicembre 2026

## Obiettivo
Verificare il percorso Android completo dell'invio anonimo senza consumare richieste reali e senza dipendere dalla disponibilità variabile dei worker volontari.

## Modifiche
- Estratto `streamAnonymousHordeInternal` con factory di connessione iniettabile; il metodo pubblico continua a usare le normali connessioni HTTPS e mantiene invariati endpoint, chiave anonima pubblica, timeout e comportamento.
- Aggiunto un test end-to-end di trasporto simulato che verifica:
  - GET del catalogo modelli e selezione del modello gratuito con worker disponibili;
  - POST al percorso OpenAI-compatible;
  - header anonimo pubblicato e tipo di contenuto SSE;
  - invio della conversazione completa con ruoli system/user/assistant e due turni utente;
  - opzioni `context_fit=truncate_oldest`, `include_reasoning=false` e streaming;
  - lettura dei delta e completamento `[DONE]`.
- Il test usa connessioni HTTP simulate: non contatta AI Horde, non consuma quota e non prova l'inferenza di un modello reale.

## Stato
- Commit trasporto iniettabile: `8a5a85f5981a4d159eb5e47f634e121ba9dc7cbb`.
- Commit test: `a93b305621ae43a9d808a6dc7a5314871163b295`.
- CI sul commit test: Android fast checks run `47191402840` **success** (step Android unit tests completato con successo); Backend tests run `47191402947` **success**. Il workflow separato `SuperIA Android tests` run `47191402689` risulta ancora `pending` senza job avviati al controllo del 3 dicembre.
- Nessun APK creato; nessun account, token privato o pagamento aggiunto.

## Gate ancora aperto
Il test simulato dimostra che l'app costruisce e trasmette correttamente la conversazione completa al trasporto AI Horde, ma non dimostra che i worker online completino davvero due turni consecutivi. Serve ancora il test live sul telefono.
