# Microfase 46 — streaming SSE Kilo anonimo

Data: 2 dicembre 2026

## Obiettivo

Preparare il trasporto streaming per il prototipo Kilo, mantenendolo separato dal router di produzione finché la probe anonima live e l'audit delle condizioni d'uso non saranno superati.

## Modifiche

- Esteso `services/api/src/app/providers/kilo_anonymous.py` con `stream_chat(messages)`.
- Il metodo rilegge il catalogo pubblico e seleziona un solo modello con suffisso `:free` e prezzi prompt/completion espressamente pari a zero.
- Invia una sola richiesta `POST /chat/completions` con `stream: true`, senza Authorization, API key o account.
- Decodifica gli eventi SSE usando il parser bounded già presente nel router, con limite di 64 KiB per riga.
- Emette eventi `delta` progressivi; emette `done` soltanto dopo `[DONE]` e almeno un delta testuale.
- Errori, stream vuoti/incompleti, 401/402/403/429 e risposte HTTP non valide interrompono il tentativo. Nessun retry, modello alternativo o fallback a pagamento.

## Test aggiunti

- Due delta e terminatore `[DONE]` producono due eventi `delta` e un evento `done`.
- Verifica assenza dell'header Authorization e richiesta con `stream: true`.
- Stream senza terminatore e stream senza testo vengono rifiutati.
- I test usano `httpx.MockTransport`: non contattano Kilo e non dimostrano che l'endpoint remoto sia attualmente disponibile.

## Stato e gate

- Codice e test aggiunti al branch `main`.
- I test non sono stati eseguiti in questa sessione e l'esito CI non è stato verificato.
- La probe live anonima della microfase 44 resta da eseguire.
- Il prototipo non è collegato a `FreeOnlyRouter` e Kilo non è incluso in `PRODUCTION_PROVIDER_ORDER`.
- Non è stato eseguito alcun deploy; nessun provider è attivo in produzione.
- Nessun APK creato. Il gate resta: prima una risposta AI reale in SuperIA, poi una seconda domanda nella stessa conversazione.

## Commit

- Adapter streaming: `6592aab830406e9eee6d1cbff6b98bc937bd1fba`.
- Test streaming: `61df3a1bd2ccf46fd89c5e7dff65baa99537f105` (versione finale dopo la correzione delle fixture).
- Rapporto aggiornato microfase 45: `e07a41d59cb63e5341f3d98a57e335ffce05b11d`.
