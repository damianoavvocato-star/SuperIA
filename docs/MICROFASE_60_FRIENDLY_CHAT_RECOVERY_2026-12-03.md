# Microfase 60 — messaggi di recupero chat comprensibili

Data: 3 dicembre 2026

## Obiettivo
Sostituire gli errori tecnici del provider online con indicazioni brevi e comprensibili, mantenendo recuperabili il messaggio inviato e l'eventuale risposta parziale.

## Modifiche
- `friendlyChatFailure` classifica timeout, limiti anonimi, assenza di worker/modelli, interruzione dello stream e problemi di rete.
- I dettagli grezzi del provider non vengono mostrati nell'interfaccia.
- `AssistantChatPanel` mostra il messaggio amichevole restituito dal classificatore, sia nell'invio sia nel comando Continua.
- Aggiunti test per le categorie di errore e per verificare che token e dettagli interni non vengano esposti.
- Nessuna modifica alla schermata approvata, al sistema di account o alla selezione provider; nessun retry automatico e nessun fallback a pagamento.

## Commit
- `06cc1b47efa7ef66290d858e3fb649c7e1bdae97` — classificazione errori.
- `d920ad64cb711c688860ba54adef8293c2746b83` — visualizzazione messaggi recupero.
- `47c1a6dae7d8f741b21fc1baad31226aa53c435f` — test classificazione.
- `ebf877442f8220537a74f0f1f707ae8991e5ca22` — correzione nullability Compose.

## CI
Sul commit `ebf877442f8220537a74f0f1f707ae8991e5ca22`:
- Backend tests `47192230246`: **success**.
- Android fast checks `47192230185`: **success**.
- SuperIA Android tests `47192230168`: **success**.

## Limiti e gate aperti
I test sono automatici e non dimostrano che il servizio AI Horde completi davvero una conversazione su rete reale. Rimane necessario il test sul telefono: due messaggi consecutivi nella stessa chat e verifica che la seconda risposta ricordi il primo turno. Nessun APK creato.
