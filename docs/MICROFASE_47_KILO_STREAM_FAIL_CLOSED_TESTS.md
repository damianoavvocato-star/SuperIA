# Microfase 47 — hardening test streaming Kilo

Data: 2 dicembre 2026

## Lavoro completato

- Estesi i test mock di `KiloAnonymousClient.stream_chat()` per gli status HTTP 401, 402, 403, 429 e 500.
- Ogni caso verifica che il client effettui soltanto GET del catalogo e una POST, senza retry.
- Verificata l'assenza dell'header Authorization sia nella lettura catalogo sia nella richiesta di inferenza.
- Aggiunto un caso in cui il catalogo espone un prezzo mancante: la richiesta deve fermarsi dopo il GET, senza inviare il prompt.
- Le prove sono isolate con `httpx.MockTransport`; non contattano Kilo e non costituiscono una prova di disponibilità live.

## Limiti

- I test sono stati aggiunti ma non eseguiti in questa sessione; il risultato GitHub Actions non è stato verificato.
- La probe anonima live della microfase 44 resta da eseguire.
- L'adapter resta fuori da `PRODUCTION_PROVIDER_ORDER`; nessuna attivazione o deploy.
- Nessun APK. Prima risposta AI reale e secondo turno restano i gate obbligatori.

## Commit

- Test hardening: `44a3d00fbcbab05ff54c1cb37db82e15c5bda43a`.
